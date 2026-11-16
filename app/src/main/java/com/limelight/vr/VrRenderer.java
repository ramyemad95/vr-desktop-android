package com.limelight.vr;

import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.view.Surface;

import com.limelight.BuildConfig;
import com.limelight.LimeLog;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Draws the stream as a virtual screen in stereo, for a phone VR viewer.
 *
 * <p>Two passes:</p>
 * <ol>
 *   <li><b>Prefilter</b>, once per decoded frame (only when one arrives): the decoder's {@link SurfaceTexture} is
 *   drawn into an RGBA texture at the stream's resolution (or half of it, see {@link VrConfig#halveLargeFrames}),
 *   HDR10 is tone-mapped to SDR on the way (or kept as PQ for the phone's HDR screen), and the texture's mipmaps
 *   are rebuilt. Reading the decoder's YUV texture is the expensive part, so it happens once per
 *   video pixel per frame instead of many times per display pixel per refresh.</li>
 *   <li><b>Eyes</b>, every display refresh: each eye is one mesh that already contains the inverse lens distortion;
 *   for every pixel the fragment shader builds the view ray, rotates it by the head pose, intersects it with the
 *   virtual screen and takes one trilinear (and, if available, anisotropic) sample of the prefiltered frame. The
 *   mipmaps do the downscaling that used to take 9 taps.</li>
 * </ol>
 */
final class VrRenderer implements GLSurfaceView.Renderer, SurfaceTexture.OnFrameAvailableListener {
    interface SurfaceListener {
        /** Called on the GL thread when the decoder's output surface exists, or was recreated. */
        void onVideoSurfaceCreated(Surface surface, boolean recreated);
    }

    /** Distance from the head to the virtual screen. The screen's size is set by its angular width instead. */
    private static final float SCREEN_DISTANCE_METERS = 2.0f;
    private static final int MESH_GRID_SIZE = 40;
    /** The stats panel hangs below the virtual screen, this wide and this far under its bottom edge. */
    private static final float PANEL_WIDTH_DEGREES = 30f;
    private static final float PANEL_GAP_METERS = 0.06f;
    private static final float MAX_ANISOTROPY = 4f;
    private static final int GL_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FE;
    private static final int GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FF;
    /** EXT_sRGB_write_control: whether colors drawn into an sRGB texture are coded on the way in. */
    private static final int GL_FRAMEBUFFER_SRGB_EXT = 0x8DB9;

    private static final float[] QUAD = {-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f};

    private final VrConfig config;
    private final HeadTracker tracker;
    private final SurfaceListener surfaceListener;

    private volatile int displayRotation = Surface.ROTATION_90;
    private volatile boolean recenterRequested = true;

    // GL thread state: eye pass
    private int program;
    private int aPosition, aTan;
    private int uFrame, uEyeToScene, uEyePos, uScreenHalfSize, uScreenDistance, uMaxTan2, uHasFrame, uSharpness;
    // 3D Mode: -1 when it's off (the shader doesn't have them, and GL ignores the calls)
    private int uEyeRegion, uRegionInset;
    // Smooth gradients: -1 when it's off
    private int uDither;
    /** Counts draws, to move the dither pattern every refresh. */
    private long ditherRefresh;
    /** Low persistence: which refreshes show the picture. */
    private final LowPersistence lowPersistence = new LowPersistence();
    private boolean lowPersistenceActive;
    private int lowPersistenceShifts;
    private final float[] eyeRegion = new float[4];
    private final float[] regionInset = new float[2];

    // GL thread state: the eye pass outside the screen (see ScreenBounds); the program is 0 if it didn't build
    private int surroundingsProgram;
    private int sPosition, sTan, sEyeToScene, sMaxTan2, sDither;
    /** Per eye: the pixels of its viewport that can show the screen, and whether they could be worked out. */
    private final int[][] screenRect = new int[2][4];
    private final boolean[] screenBounded = new boolean[2];
    private final int[][] aroundScreen = new int[4][4];
    /** What the last refresh did with the bounds, to say in the log when it changes. */
    private int boundsState = -1;

    // GL thread state: prefilter pass
    private int prefilterProgram;
    private int pPosition, pVideo, pTexMatrix, pHdr, pDither;
    /** Whether the prefilter program was built with dithering, to rebuild it when a debug tuning changes that. */
    private boolean prefilterDither;
    /** The Shadow detail the prefilter program was built with, for the same. */
    private float prefilterShadows;
    private final FloatBuffer quad = ByteBuffer.allocateDirect(QUAD.length * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().put(QUAD);
    private int frameTexture, frameBuffer;
    /** The frame texture's size: the stream's, or half of it for a stream much larger than an eye's screen. */
    private int frameWidth, frameHeight;
    private boolean frameMipmaps;
    private float frameAnisotropyLimit;
    /**
     * Linear-light scaling: the frame texture is an sRGB texture, which the GPU reads as light, so its mipmaps and
     * every sample of it average light, and the eye shader takes the samples back to the screen's coding
     * ({@link VrShaders#FRAME_TO_SCREEN_FUNCTION}). Decided by {@link #linearLightFrame()}.
     */
    private boolean frameLinear;
    private boolean linearLightUnavailableLogged;

    // AI 3D: the PC's depth map as a texture on unit 2; -1 locations when the shader is built without it
    private int uDepth, uDepthShift, uDepthZero, uDepthNear;
    private int depthTexture;
    private volatile DepthClient depthClient;
    /** Glides from each depth map to the next; see {@link DepthBlend}. */
    private final DepthBlend depthBlend = new DepthBlend();
    /** A depth map older than this is no longer applied: the picture goes flat until depth arrives again. */
    private static final long DEPTH_MAX_AGE_NANOS = 2_000_000_000L;

    /** Debug builds only: picture settings switched live over adb (see {@link VrDebugTuning}); null in release builds. */
    private final VrDebugTuning.Poller debugTuningPoller = BuildConfig.DEBUG ? new VrDebugTuning.Poller() : null;
    /** GL thread. Stays {@link VrDebugTuning#NONE}, the real settings, in release builds. */
    private VrDebugTuning tuning = VrDebugTuning.NONE;
    /** The eye shader the program was built from, to rebuild it only when the tuning changes it. */
    private String debugEyeShader;

    private int videoTexture;
    private SurfaceTexture surfaceTexture;
    private Surface videoSurface;
    private final AtomicInteger pendingFrames = new AtomicInteger();
    /** Wakes the GL thread while it waits for a frame it just sent; counts the surface's announcements. */
    private final Object frameSignal = new Object();
    private long frameArrivals;
    /** The surface timestamp of the frame last latched (0: none yet), to tell a new frame from one already latched. */
    private long latchedTimestampNs;
    /** Smooth video: whether the frame sent at a refresh is drawn in that same refresh. */
    private final SameRefreshLatch sameRefresh = new SameRefreshLatch();
    /** How the window's next buffer is claimed at the start of a draw, before the frame and the pose are picked. */
    private final WindowBufferClaim bufferClaim = new WindowBufferClaim();
    /** GPU time per stage, for the frame timing log. */
    private final GpuStageTimer gpuTimer = new GpuStageTimer();
    /** When this draw started on the eyes, to tell a wait there from a wait at the start of the draw. */
    private long renderStartNanos;
    private volatile FramePacer framePacer;
    /** Frame timing log, or null: told what each refresh latched and how long each draw took. */
    private volatile FrameLog frameLog;
    /** The view draws to a 10-bit BT.2020 PQ surface (the phone's HDR screen); set before onSurfaceCreated(). */
    private volatile boolean pqOutput;
    private volatile HdrMetadata hdrMetadata;
    private HdrMetadata appliedHdrMetadata;
    private long lastDrawNanos;
    private long refreshNanos = 1_000_000_000L / 60;
    private boolean hasFrame;
    private final float[] texMatrix = new float[16];

    private final FloatBuffer[] meshVertices = new FloatBuffer[2];
    private final ShortBuffer[] meshIndices = new ShortBuffer[2];
    private int viewWidth, viewHeight;

    private final float[] deviceToWorld = new float[9];
    private float[] worldToScene = HeadPose.identity();
    private float[] headToScene = HeadPose.identity();
    private final float[] headToSceneColumnMajor = new float[9];
    private final float[] eyePos = new float[3];

    // Stats panel: null when it's off in the settings
    private final VrStatsPanel statsPanel;
    private final AtomicReference<VrStats> pendingStats = new AtomicReference<>();
    private volatile boolean connectionPoor;
    private volatile boolean hdr;
    private boolean shownHdr;
    private int uPanelTex, uPanel, uPanelCenter, uPanelHalfSize;
    private int panelTexture;
    private VrStats shownStats;
    private boolean shownConnectionPoor;
    private boolean panelDirty;
    private long fpsWindowStartNanos;
    private int fpsWindowFrames;
    private float vrFps = -1f;

    VrRenderer(VrConfig config, HeadTracker tracker, boolean statsPanel, SurfaceListener surfaceListener) {
        this.config = config;
        this.tracker = tracker;
        this.statsPanel = statsPanel ? new VrStatsPanel(config.stereoMode) : null;
        this.surfaceListener = surfaceListener;
        quad.position(0);
    }

    /** Any thread. Shows {@code stats} on the stats panel at the next frame, if the panel is on. */
    void postStats(VrStats stats) {
        pendingStats.set(stats);
    }

    /** Any thread. Moonlight's own verdict on the connection (CONN_STATUS_POOR or OKAY). */
    void setConnectionPoor(boolean poor) {
        connectionPoor = poor;
    }

    /** GL thread, by the EGL surface factory: whether the window surface it made is the phone's HDR screen. */
    void setPqOutput(boolean pq) {
        pqOutput = pq;
    }

    /**
     * Any thread. Whether the PC is sending HDR10 (PQ, BT.2020), which the prefilter then tone-maps to SDR or passes
     * to the HDR screen, and the stream's HDR metadata (null if the PC sent none).
     */
    void setHdr(boolean enabled, HdrMetadata metadata) {
        hdr = enabled;
        if (enabled && metadata != null) {
            hdrMetadata = metadata;
        }
    }

    /**
     * GL thread. On the HDR screen, tells the display how bright the stream was made to go (HDR10 static metadata on
     * the window surface), as a video player does for HDR video, so it doesn't have to assume.
     */
    private void applyHdrMetadata() {
        HdrMetadata metadata = hdrMetadata;
        if (!pqOutput || metadata == null || metadata == appliedHdrMetadata) {
            return;
        }
        appliedHdrMetadata = metadata;
        android.opengl.EGLDisplay display = EGL14.eglGetCurrentDisplay();
        android.opengl.EGLSurface surface = EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW);
        int set = 0;
        int[][] attributes = metadata.eglAttributes(Math.round(config.picture.hdrPeakNits));
        for (int[] attribute : attributes) {
            if (EGL14.eglSurfaceAttrib(display, surface, attribute[0], attribute[1])) {
                set++;
            }
        }
        // Clear the error flag a refused attribute leaves behind
        int error = EGL14.eglGetError();
        LimeLog.info("VR: HDR metadata from the PC: " + metadata + "; set " + set + " of " + attributes.length +
                " values on the HDR screen" + (error != EGL14.EGL_SUCCESS ? " (EGL error 0x" + Integer.toHexString(error) + ")" : ""));
    }

    void setDisplayRotation(int rotation) {
        displayRotation = rotation;
    }

    /**
     * Puts the virtual screen straight ahead of where the user is looking now: level with the horizon, or also up or
     * down when {@link VrConfig#recenterVertically} is set.
     */
    void requestRecenter() {
        recenterRequested = true;
    }

    /** Releases the decoder's surface. Call once the GL thread has stopped. */
    void release() {
        if (videoSurface != null) {
            videoSurface.release();
            videoSurface = null;
        }
        if (surfaceTexture != null) {
            surfaceTexture.release();
            surfaceTexture = null;
        }
    }

    @Override
    public void onFrameAvailable(SurfaceTexture st) {
        pendingFrames.incrementAndGet();
        synchronized (frameSignal) {
            frameArrivals++;
            frameSignal.notifyAll();
        }
    }

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig eglConfig) {
        // Called again only if the EGL context was lost, which also loses the old textures.
        boolean recreated = surfaceTexture != null;
        release();
        // A new window surface needs the HDR metadata again
        appliedHdrMetadata = null;

        tuning = VrDebugTuning.NONE;
        frameLinear = linearLightFrame();
        program = buildEyeProgram();
        if (debugTuningPoller != null) {
            // The next draw applies the properties again
            debugTuningPoller.reset();
            debugEyeShader = debugEyeShader(tuning);
        }
        findEyeProgramLocations();
        // The old context's program went with it
        surroundingsProgram = 0;
        buildSurroundingsProgram();
        config.stereoMode.regionInset(config.videoWidth, config.videoHeight, regionInset);

        // The old context's program went with it
        prefilterProgram = 0;
        buildPrefilterProgram();
        gpuTimer.init();

        if (statsPanel != null) {
            int[] panelTex = new int[1];
            GLES20.glGenTextures(1, panelTex, 0);
            panelTexture = panelTex[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, panelTexture);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, statsPanel.draw(shownStats, shownConnectionPoor, vrFps, shownHdr), 0);
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
            panelDirty = false;
        }

        createFrameTarget();

        // AI 3D: one mid-gray texel (no shift) until the first depth map arrives
        int[] depthTex = new int[1];
        GLES20.glGenTextures(1, depthTex, 0);
        depthTexture = depthTex[0];
        depthBlend.reset();
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, depthTexture);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, 1, 1, 0, GLES20.GL_LUMINANCE,
                GLES20.GL_UNSIGNED_BYTE, ByteBuffer.wrap(new byte[] {(byte) Math.round(VrShaders.DEPTH_ZERO * 255f)}));
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);

        int[] tex = new int[1];
        GLES20.glGenTextures(1, tex, 0);
        videoTexture = tex[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTexture);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

        surfaceTexture = new SurfaceTexture(videoTexture);
        surfaceTexture.setDefaultBufferSize(config.videoWidth, config.videoHeight);
        surfaceTexture.setOnFrameAvailableListener(this);
        videoSurface = new Surface(surfaceTexture);
        pendingFrames.set(0);
        latchedTimestampNs = 0;
        hasFrame = false;
        android.opengl.Matrix.setIdentityM(texMatrix, 0);

        surfaceListener.onVideoSurfaceCreated(videoSurface, recreated);
    }

    /** Builds the prefilter program for the settings and the debug tuning; the previous one is deleted. */
    private void buildPrefilterProgram() {
        boolean dither = tuning.dither(config.dither);
        PictureSettings picture = tuning.picture(config.picture);
        int p = linkProgram(VrShaders.QUAD_VERTEX_SHADER,
                VrShaders.prefilterFragmentShader(config.nativeColors, picture, pqOutput, dither));
        if (p == 0 && dither) {
            LimeLog.warning("VR: the prefilter shader doesn't build with dithering, so without it");
            dither = false;
            p = linkProgram(VrShaders.QUAD_VERTEX_SHADER,
                    VrShaders.prefilterFragmentShader(config.nativeColors, picture, pqOutput, false));
        }
        if (p == 0) {
            throw new IllegalStateException("VR: could not build the prefilter shader");
        }
        if (prefilterProgram != 0) {
            GLES20.glDeleteProgram(prefilterProgram);
        }
        prefilterProgram = p;
        prefilterDither = dither;
        prefilterShadows = picture.shadows;
        pPosition = GLES20.glGetAttribLocation(prefilterProgram, "aPosition");
        pVideo = GLES20.glGetUniformLocation(prefilterProgram, "uVideo");
        pTexMatrix = GLES20.glGetUniformLocation(prefilterProgram, "uTexMatrix");
        pHdr = GLES20.glGetUniformLocation(prefilterProgram, "uHdr");
        pDither = GLES20.glGetUniformLocation(prefilterProgram, "uDither");
    }

    /**
     * Builds the shader for the pixels around the screen, to match the eye program just built: dithered if that one
     * is. If it doesn't build, the eye program draws every pixel, as it did before {@link ScreenBounds}.
     */
    private void buildSurroundingsProgram() {
        if (surroundingsProgram != 0) {
            GLES20.glDeleteProgram(surroundingsProgram);
        }
        // The eye program has uDither only when it was built with dithering
        surroundingsProgram = linkProgram(VrShaders.EYE_VERTEX_SHADER,
                VrShaders.surroundingsFragmentShader(pqOutput, config.picture, config.nativeColors, uDither >= 0,
                        blackSurroundings()));
        if (surroundingsProgram == 0) {
            LimeLog.warning("VR: the shader for the surroundings doesn't build, so the eye shader draws every pixel");
            return;
        }
        sPosition = GLES20.glGetAttribLocation(surroundingsProgram, "aPosition");
        sTan = GLES20.glGetAttribLocation(surroundingsProgram, "aTan");
        sEyeToScene = GLES20.glGetUniformLocation(surroundingsProgram, "uEyeToScene");
        sMaxTan2 = GLES20.glGetUniformLocation(surroundingsProgram, "uMaxTan2");
        sDither = GLES20.glGetUniformLocation(surroundingsProgram, "uDither");
    }

    /** Black surroundings: the setting, or a debug build's tuning. Nothing is lit around the virtual screen. */
    private boolean blackSurroundings() {
        return tuning.blackSurroundings(config.blackSurroundings);
    }

    /** The dither pattern's offset at this refresh; still while a debug build's freeze_pose is on, for screenshots. */
    private float ditherPhase() {
        return tuning.freezePose ? 0f : VrShaders.ditherPhase(ditherRefresh);
    }

    /**
     * Whether the frame texture is to be an sRGB texture: with the Linear-light scaling setting (or a debug build's
     * tuning), where the GPU can do it. That takes GLES 3, for an sRGB texture that can be drawn into and has
     * mipmaps, and EXT_sRGB_write_control, so the prefilter's colors are stored as they are, as in the usual
     * texture, instead of being coded a second time on the way in. The HDR screen's frame texture holds PQ, which
     * has no such format.
     */
    private boolean linearLightFrame() {
        if (!tuning.linearLight(config.linearLight) || pqOutput) {
            return false;
        }
        String version = GLES20.glGetString(GLES20.GL_VERSION);
        String extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS);
        boolean available = version != null && version.startsWith("OpenGL ES 3") &&
                extensions != null && extensions.contains("GL_EXT_sRGB_write_control");
        if (!available && !linearLightUnavailableLogged) {
            linearLightUnavailableLogged = true;
            LimeLog.warning("VR: no linear-light scaling: it needs OpenGL ES 3 and EXT_sRGB_write_control (" + version + ")");
        }
        return available;
    }

    /**
     * The RGBA texture the prefilter draws each frame into, at {@link #frameTargetSize()}, and its framebuffer. Mipmaps
     * of a non-power-of-two texture need GLES 3 or OES_texture_npot; without them the eye pass still works, with
     * bilinear filtering only.
     */
    private void createFrameTarget() {
        String version = GLES20.glGetString(GLES20.GL_VERSION);
        String extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS);
        if (extensions == null) {
            extensions = "";
        }
        frameMipmaps = (version != null && version.startsWith("OpenGL ES 3")) || extensions.contains("GL_OES_texture_npot");
        int[] size = frameTargetSize();
        frameWidth = size[0];
        frameHeight = size[1];

        int[] ids = new int[1];
        GLES20.glGenTextures(1, ids, 0);
        frameTexture = ids[0];
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, frameTexture);
        if (pqOutput) {
            // PQ needs 10 bits per channel, or smooth gradients band
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_RGB10_A2, frameWidth, frameHeight, 0,
                    GLES20.GL_RGBA, GLES30.GL_UNSIGNED_INT_2_10_10_10_REV, null);
        }
        else if (frameLinear) {
            // The same bytes as the usual texture, which the GPU reads as light: see linearLightFrame()
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES30.GL_SRGB8_ALPHA8, frameWidth, frameHeight, 0,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        }
        else {
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, frameWidth, frameHeight, 0,
                    GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        }
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER,
                frameMipmaps ? GLES20.GL_LINEAR_MIPMAP_LINEAR : GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        float anisotropy = 1f;
        frameAnisotropyLimit = tuning.anisotropy(MAX_ANISOTROPY);
        if (frameMipmaps && extensions.contains("GL_EXT_texture_filter_anisotropic")) {
            float[] max = new float[1];
            GLES20.glGetFloatv(GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT, max, 0);
            anisotropy = Math.min(tuning.anisotropy(MAX_ANISOTROPY), max[0]);
            GLES20.glTexParameterf(GLES20.GL_TEXTURE_2D, GL_TEXTURE_MAX_ANISOTROPY_EXT, anisotropy);
        }
        if (frameMipmaps) {
            // Allocates the mip chain
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        }

        GLES20.glGenFramebuffers(1, ids, 0);
        frameBuffer = ids[0];
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frameBuffer);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D,
                frameTexture, 0);
        int status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("VR: frame buffer incomplete: 0x" + Integer.toHexString(status));
        }
        LimeLog.info("VR: prefiltered frame " + config.videoWidth + "x" + config.videoHeight +
                (frameWidth != config.videoWidth ? " at " + frameWidth + "x" + frameHeight : "") +
                (frameMipmaps ? ", mipmaps, anisotropy " + anisotropy : ", no mipmaps (" + version + ")") +
                (pqOutput ? ", HDR screen (10-bit BT.2020 PQ), colors " + (config.nativeColors ? "native (stretched)" : "accurate") :
                        ", HDR colors " + (config.nativeColors ? "native (Display P3)" : "sRGB")) + ", " + config.picture +
                (config.antiScreenDoor ? ", anti screen-door" : "") + (config.hqScaling ? ", high-quality scaling" : "") +
                ", softness " + Math.round(config.softness * 100) + "%" +
                (frameLinear ? ", linear-light scaling" : "") +
                (blackSurroundings() ? ", black surroundings" : "") +
                (depth3dStrength() > 0f ? ", AI 3D " + Math.round(depth3dStrength() * 100) + "%" : "") +
                (prefilterDither ? ", smooth gradients (dithered)" : "") +
                (config.lowPersistence ? ", low persistence" : "") +
                (config.stereoMode.isStereo() ? ", " + config.stereoMode.label() : ""));
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        viewWidth = width;
        viewHeight = height;
        for (int eye = LensDistortion.LEFT_EYE; eye <= LensDistortion.RIGHT_EYE; eye++) {
            LensDistortion.EyeMesh mesh = LensDistortion.buildEyeMesh(eye, width, height,
                    config.metersPerPixel, config.viewer, MESH_GRID_SIZE);
            meshVertices[eye] = ByteBuffer.allocateDirect(mesh.vertices.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            meshVertices[eye].put(mesh.vertices).position(0);
            meshIndices[eye] = ByteBuffer.allocateDirect(mesh.indices.length * 2)
                    .order(ByteOrder.nativeOrder()).asShortBuffer();
            meshIndices[eye].put(mesh.indices).position(0);
        }
        LimeLog.info("VR: surface " + width + "x" + height + ", " + (config.metersPerPixel * 1000 * width) +
                " mm wide, screen " + config.screenWidthDegrees + " degrees");
    }

    /** Smooth video: decides which decoded frames to show at each refresh, or null to show the newest. */
    void setFramePacer(FramePacer pacer) {
        framePacer = pacer;
    }

    /** AI 3D: where the PC's depth maps arrive, or null for none. */
    void setDepthClient(DepthClient client) {
        depthClient = client;
    }

    /** AI 3D's strength: the setting or a debug build's tuning; 0 (off) with 3D Mode, whose frames hold both eyes. */
    private float depth3dStrength() {
        return config.stereoMode.isStereo() ? 0f : tuning.depth3d(config.depth3d);
    }

    /** Uploads the depth to show at this refresh, if it changed, and leaves the depth texture bound on unit 2. */
    private void updateDepthTexture() {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, depthTexture);
        DepthClient client = depthClient;
        byte[] depth = client != null ? depthBlend.update(client.latest(), client.latestNanos(), System.nanoTime(),
                tuning.depthRemap(true)) : null;
        if (depth != null) {
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1);
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, depthBlend.width(), depthBlend.height(), 0,
                    GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, ByteBuffer.wrap(depth));
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 4);
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    }

    /** Frame timing log: reports what each refresh latched and how long it took to draw, or null for none. */
    void setFrameLog(FrameLog log) {
        frameLog = log;
    }

    /** The length of a display refresh, measured between draws (they're paced by the display). */
    private void measureRefresh(long now) {
        if (lastDrawNanos != 0) {
            long interval = now - lastDrawNanos;
            if (interval > 3_000_000L && interval < 40_000_000L) {
                refreshNanos = (refreshNanos * 15 + interval) / 16;
            }
        }
        lastDrawNanos = now;
    }

    /**
     * Latches the frames the surface announced since the last draw.
     *
     * @return how many, or 0 if none was new (an announcement for a frame latched right after it was sent)
     */
    private int latchPendingFrames() {
        int frames = pendingFrames.getAndSet(0);
        if (frames <= 0 || surfaceTexture == null) {
            return 0;
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        for (int i = 0; i < frames; i++) {
            surfaceTexture.updateTexImage();
        }
        return useLatchedFrame() ? frames : 0;
    }

    /**
     * Latches the frame the pacer just sent, waiting for the surface to have it until {@code deadlineNs}. The
     * decoder usually queues it before its release call returns, so the first try finds it.
     */
    private boolean latchSentFrame(long deadlineNs) {
        if (surfaceTexture == null) {
            return false;
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        while (true) {
            long seen;
            synchronized (frameSignal) {
                seen = frameArrivals;
            }
            surfaceTexture.updateTexImage();
            if (useLatchedFrame()) {
                return true;
            }
            synchronized (frameSignal) {
                while (frameArrivals == seen) {
                    long remainingNs = deadlineNs - System.nanoTime();
                    if (remainingNs <= 0) {
                        return false;
                    }
                    try {
                        frameSignal.wait(remainingNs / 1_000_000, (int) (remainingNs % 1_000_000));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return false;
                    }
                }
            }
        }
    }

    /** After updateTexImage(): if the surface's frame is a new one, prepares it for drawing. */
    private boolean useLatchedFrame() {
        long timestampNs = surfaceTexture.getTimestamp();
        if (timestampNs == latchedTimestampNs) {
            return false;
        }
        latchedTimestampNs = timestampNs;
        surfaceTexture.getTransformMatrix(texMatrix);
        prefilterFrame();
        hasFrame = true;
        return true;
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        long entered = System.nanoTime();
        claimWindowBuffer();
        // The refresh starts here, after the driver's wait for a buffer: the frame and the pose are picked now
        long now = System.nanoTime();
        renderStartNanos = now;
        gpuTimer.startRefresh(frameLog);
        drawFrame(now);
        gpuTimer.endRefresh();
        long end = System.nanoTime();
        long claimNanos = now - entered;
        long renderNanos = end - renderStartNanos;
        boolean flushNow = bufferClaim.sample(claimNanos, renderNanos, refreshNanos);
        FrameLog log = frameLog;
        if (log != null) {
            if (flushNow) {
                log.event(end, "the driver waits for the screen's buffer while the eyes are drawn, not at the first clear: flushing after the clear from now on");
            }
            FramePacer pacer = framePacer;
            log.drawn(now, end, refreshNanos, pacer != null ? pacer.heldFrames() : -1,
                    pacer != null ? pacer.bufferNanos() : 0, claimNanos, renderNanos);
        }
    }

    /**
     * Clears the window before anything else in a draw. The driver waits for the window's next buffer at the first
     * command that draws to it (when it didn't already wait in eglSwapBuffers); taken here, that wait comes before
     * the video frame and the head pose are picked instead of after (see {@link WindowBufferClaim}).
     */
    private void claimWindowBuffer() {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        if (bufferClaim.flush()) {
            GLES20.glFlush();
        }
    }

    private void drawFrame(long now) {
        measureRefresh(now);
        applyHdrMetadata();
        if (debugTuningPoller != null) {
            applyDebugTuning(now);
        }
        // Latch every frame the decoder queued since the last draw; the last one wins. Head motion is
        // drawn at the display's refresh rate even when the desktop isn't changing.
        int frames = latchPendingFrames();
        FrameLog log = frameLog;
        FramePacer pacer = framePacer;
        // Smooth video: the decoder's surface keeps only its newest frame, so a frame is sent only after the last
        // one sent was latched. With nothing left on the surface, the frame due now is sent and drawn in this same
        // refresh; a frame that was still on it is drawn now and the next one waits a refresh (SameRefreshLatch).
        SameRefreshLatch.Plan plan = pacer == null ? null : sameRefresh.plan(now, frames > 0);
        if (plan == null || plan == SameRefreshLatch.Plan.SHOW_NEXT) {
            if (log != null) {
                // Before the pacer sends the next frame: the surface's timestamp is the render time it was sent with
                log.latched(now, frames, frames > 0 ? latchedTimestampNs : 0);
            }
            if (pacer != null) {
                pacer.onRefresh(now, refreshNanos);
            }
        }
        else {
            if (pacer.onRefresh(now, refreshNanos)) {
                if (latchSentFrame(now + SameRefreshLatch.waitNanos(refreshNanos))) {
                    frames++;
                }
                else {
                    // It's latched at the next refresh
                    boolean paused = sameRefresh.missed(now);
                    if (log != null) {
                        log.event(now, paused
                                ? "a frame wasn't on the surface in time again: frames are shown a refresh after they're sent for a while"
                                : "a frame wasn't on the surface in time to be shown in the refresh it was sent");
                    }
                }
            }
            if (log != null) {
                // Two frames here: the one latched at the start was replaced by the one just sent (catching up)
                log.latched(now, frames, frames > 0 ? latchedTimestampNs : 0);
            }
        }

        ditherRefresh++;
        boolean lit = lowPersistence.next(tuning.lowPersistence(config.lowPersistence), refreshNanos, frames > 0);
        logLowPersistence(now, log);

        updateHeadPose();
        measureFrameRate();
        updateStatsPanel();

        renderStartNanos = System.nanoTime();
        gpuTimer.begin(GpuStageTimer.EYES);
        GLES20.glViewport(0, 0, viewWidth, viewHeight);
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        GLES20.glClearColor(0f, 0f, 0f, 1f);
        // Again: a new video frame was drawn into its own texture since the clear at the start of the draw
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
        if (meshVertices[0] == null || !lit) {
            // Low persistence: this refresh stays black. The frame latched above is shown at the next one.
            gpuTimer.end(GpuStageTimer.EYES);
            return;
        }

        GLES20.glUseProgram(program);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, frameTexture);
        GLES20.glUniform1i(uFrame, 0);
        HeadPose.toColumnMajor(headToScene, headToSceneColumnMajor);
        GLES20.glUniformMatrix3fv(uEyeToScene, 1, false, headToSceneColumnMajor, 0);
        float screenDistance = tuning.screenDistance(SCREEN_DISTANCE_METERS);
        float halfWidth = (float) (screenDistance * Math.tan(Math.toRadians(config.screenWidthDegrees / 2.0)));
        GLES20.glUniform2f(uScreenHalfSize, halfWidth, halfWidth * config.videoHeight / config.videoWidth);
        GLES20.glUniform1f(uScreenDistance, screenDistance);
        float maxTan = (float) Math.tan(Math.toRadians(config.viewer.halfFovDegrees));
        GLES20.glUniform1f(uMaxTan2, maxTan * maxTan);
        GLES20.glUniform1f(uHasFrame, hasFrame ? 1f : 0f);
        GLES20.glUniform1f(uSharpness, tuning.sharpnessUniform(config.sharpness));
        GLES20.glUniform2f(uRegionInset, regionInset[0], regionInset[1]);
        float phase = ditherPhase();
        GLES20.glUniform2f(uDither, phase, phase);
        GLES20.glUniform1i(uPanelTex, 1);
        // AI 3D: the newest depth map; without a fresh one both eyes read the picture unshifted
        float depthStrength = depth3dStrength();
        // AI 3D's shape: the farthest part stays within the eyes' turn-in for the screen, so a nearer screen leaves
        // more room behind it
        float depthZero = tuning.depthZero(VrShaders.DEPTH_ZERO);
        float depthFar = tuning.depthFar(VrShaders.DEPTH_FAR_SHARE *
                VrShaders.screenVergenceDegrees(screenDistance, config.viewer.interLensDistance));
        GLES20.glUniform1f(uDepthZero, depthZero);
        GLES20.glUniform1f(uDepthNear, tuning.depthNear(VrShaders.DEPTH_NEAR_GAIN));
        if (uDepth >= 0) {
            updateDepthTexture();
            GLES20.glUniform1i(uDepth, 2);
            DepthClient client = depthClient;
            if (client == null || client.latest() == null || System.nanoTime() - client.latestNanos() > DEPTH_MAX_AGE_NANOS) {
                depthStrength = 0f;
            }
        }
        if (statsPanel != null) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, panelTexture);
            float panelHalfWidth = (float) (screenDistance * Math.tan(Math.toRadians(PANEL_WIDTH_DEGREES / 2.0)));
            float panelHalfHeight = panelHalfWidth * VrStatsPanel.HEIGHT / VrStatsPanel.WIDTH;
            float screenHalfHeight = halfWidth * config.videoHeight / config.videoWidth;
            GLES20.glUniform1f(uPanel, 1f);
            GLES20.glUniform2f(uPanelCenter, 0f, -(screenHalfHeight + PANEL_GAP_METERS * screenDistance / SCREEN_DISTANCE_METERS + panelHalfHeight));
            GLES20.glUniform2f(uPanelHalfSize, panelHalfWidth, panelHalfHeight);
            // SurfaceTexture.updateTexImage() binds to the active unit, so leave unit 0 active for the next frame
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        }
        else {
            GLES20.glUniform1f(uPanel, 0f);
        }

        int eyeWidth = viewWidth / 2;
        // The eye shader reads the frame for every pixel it draws, so it is kept to the pixels that can show the
        // screen (and the stats panel below it); a shader without texture reads draws the rest (ScreenBounds).
        // The debug split view dithers by the side of the screen a pixel is on, so there it draws everything.
        boolean bounded = surroundingsProgram != 0 && !tuning.split && tuning.screenBounds();
        float boundsHalfWidth = halfWidth, boundsBottom = -halfWidth * config.videoHeight / config.videoWidth;
        if (statsPanel != null) {
            float panelHalfWidth = (float) (screenDistance * Math.tan(Math.toRadians(PANEL_WIDTH_DEGREES / 2.0)));
            boundsHalfWidth = Math.max(halfWidth, panelHalfWidth);
            boundsBottom -= PANEL_GAP_METERS * screenDistance / SCREEN_DISTANCE_METERS + 2f * panelHalfWidth * VrStatsPanel.HEIGHT / VrStatsPanel.WIDTH;
        }
        boolean surroundings = false;
        for (int eye = LensDistortion.LEFT_EYE; eye <= LensDistortion.RIGHT_EYE; eye++) {
            float eyeOffset = (eye == LensDistortion.LEFT_EYE ? -0.5f : 0.5f) * config.viewer.interLensDistance;
            HeadPose.transform(headToScene, eyeOffset, 0f, 0f, eyePos);
            GLES20.glUniform3f(uEyePos, eyePos[0], eyePos[1], eyePos[2]);
            GLES20.glUniform1f(uDepthShift, VrShaders.depthShift(eye, depthStrength, config.screenWidthDegrees,
                    depthFar, depthZero));
            // 3D Mode: this eye's picture in the frame
            config.stereoMode.eyeRegion(eye, eyeRegion);
            GLES20.glUniform4f(uEyeRegion, eyeRegion[0], eyeRegion[1], eyeRegion[2], eyeRegion[3]);

            GLES20.glViewport(eye * eyeWidth, 0, eyeWidth, viewHeight);
            int[] rect = screenRect[eye];
            screenBounded[eye] = bounded && ScreenBounds.compute(headToScene, eyePos, -boundsHalfWidth, boundsHalfWidth,
                    boundsBottom, halfWidth * config.videoHeight / config.videoWidth, screenDistance,
                    LensDistortion.lensCenterX(eye, viewWidth, config.metersPerPixel, config.viewer),
                    LensDistortion.lensCenterY(viewHeight), LensDistortion.pixelsPerTan(config.metersPerPixel, config.viewer),
                    config.viewer.k1, config.viewer.k2, eyeWidth, viewHeight, rect);
            if (screenBounded[eye]) {
                surroundings |= rect[2] < eyeWidth || rect[3] < viewHeight;
                if (rect[2] <= 0 || rect[3] <= 0) {
                    // The screen is out of this eye's view
                    continue;
                }
                GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
                GLES20.glScissor(eye * eyeWidth + rect[0], rect[1], rect[2], rect[3]);
            }
            else {
                GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
            }
            drawEyeMesh(eye, aPosition, aTan);
        }
        GLES20.glDisableVertexAttribArray(aPosition);
        GLES20.glDisableVertexAttribArray(aTan);

        boolean black = blackSurroundings();
        // Black surroundings: the clear at the start of the draw already left those pixels black
        if (surroundings && !black) {
            GLES20.glUseProgram(surroundingsProgram);
            GLES20.glUniformMatrix3fv(sEyeToScene, 1, false, headToSceneColumnMajor, 0);
            GLES20.glUniform1f(sMaxTan2, maxTan * maxTan);
            GLES20.glUniform2f(sDither, phase, phase);
            GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
            for (int eye = LensDistortion.LEFT_EYE; eye <= LensDistortion.RIGHT_EYE; eye++) {
                if (!screenBounded[eye]) {
                    continue;
                }
                GLES20.glViewport(eye * eyeWidth, 0, eyeWidth, viewHeight);
                int strips = ScreenBounds.around(screenRect[eye], eyeWidth, viewHeight, aroundScreen);
                for (int i = 0; i < strips; i++) {
                    int[] strip = aroundScreen[i];
                    GLES20.glScissor(eye * eyeWidth + strip[0], strip[1], strip[2], strip[3]);
                    drawEyeMesh(eye, sPosition, sTan);
                }
            }
            GLES20.glDisableVertexAttribArray(sPosition);
            GLES20.glDisableVertexAttribArray(sTan);
        }
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        logScreenBounds(now, log, bounded, eyeWidth);

        // A thin line between the eyes helps to center the phone in the viewer. Black surroundings leaves it out
        // too: it is lit pixels between the lenses.
        GLES20.glViewport(0, 0, viewWidth, viewHeight);
        if (!black) {
            GLES20.glEnable(GLES20.GL_SCISSOR_TEST);
            int lineWidth = Math.max(2, viewWidth / 800);
            GLES20.glScissor(viewWidth / 2 - lineWidth / 2, 0, lineWidth, viewHeight / 8);
            GLES20.glClearColor(0.35f, 0.35f, 0.35f, 1f);
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);
            GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        }
        gpuTimer.end(GpuStageTimer.EYES);
    }

    /** Draws one eye's mesh with the program in use, whose attributes are at these locations. */
    private void drawEyeMesh(int eye, int positionAttribute, int tanAttribute) {
        FloatBuffer vb = meshVertices[eye];
        vb.position(0);
        GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT, false, LensDistortion.EyeMesh.FLOATS_PER_VERTEX * 4, vb);
        GLES20.glEnableVertexAttribArray(positionAttribute);
        vb.position(2);
        GLES20.glVertexAttribPointer(tanAttribute, 2, GLES20.GL_FLOAT, false, LensDistortion.EyeMesh.FLOATS_PER_VERTEX * 4, vb);
        GLES20.glEnableVertexAttribArray(tanAttribute);
        ShortBuffer ib = meshIndices[eye];
        ib.position(0);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, ib.capacity(), GLES20.GL_UNSIGNED_SHORT, ib);
    }

    /**
     * Says in the log, when it changes, whether the eye shader is kept to the screen's pixels, with the share of
     * the eyes' pixels it draws at that moment (it moves with the head; this is one sample).
     */
    private void logScreenBounds(long now, FrameLog log, boolean bounded, int eyeWidth) {
        int state = !bounded ? 0 : screenBounded[0] && screenBounded[1] ? 1 : 2;
        if (state == boundsState) {
            return;
        }
        boundsState = state;
        String text;
        if (state == 0) {
            text = "the eye shader draws every pixel" + (surroundingsProgram == 0 ? " (the surroundings' shader didn't build)" :
                    tuning.split ? " (debug split view)" : " (debug tuning bounds=0)");
        }
        else if (state == 2) {
            text = "the eye shader draws every pixel: part of the screen is beside or behind the view";
        }
        else {
            long pixels = (long) screenRect[0][2] * screenRect[0][3] + (long) screenRect[1][2] * screenRect[1][3];
            text = "the eye shader draws only where the screen is: " +
                    Math.round(100.0 * pixels / (2.0 * eyeWidth * viewHeight)) + "% of the eyes' pixels (left eye " +
                    screenRect[0][2] + "x" + screenRect[0][3] + " at " + screenRect[0][0] + "," + screenRect[0][1] +
                    " of " + eyeWidth + "x" + viewHeight + ")";
        }
        LimeLog.info("VR: " + text);
        if (log != null) {
            log.event(now, text);
        }
    }

    /** Draws the latest decoded frame into the RGBA frame texture (tone-mapping HDR10) and rebuilds its mipmaps. */
    private void prefilterFrame() {
        gpuTimer.begin(GpuStageTimer.PREFILTER);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frameBuffer);
        GLES20.glViewport(0, 0, frameWidth, frameHeight);
        GLES20.glUseProgram(prefilterProgram);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, videoTexture);
        GLES20.glUniform1i(pVideo, 0);
        GLES20.glUniformMatrix4fv(pTexMatrix, 1, false, texMatrix, 0);
        GLES20.glUniform1f(pHdr, hdr ? 1f : 0f);
        float phase = ditherPhase();
        GLES20.glUniform2f(pDither, phase, phase);
        if (frameLinear) {
            // The shader's colors are coded already: store them as they are (only this draw; the mipmaps below
            // are the GPU's own work on the sRGB texture)
            GLES20.glDisable(GL_FRAMEBUFFER_SRGB_EXT);
        }
        quad.position(0);
        GLES20.glVertexAttribPointer(pPosition, 2, GLES20.GL_FLOAT, false, 0, quad);
        GLES20.glEnableVertexAttribArray(pPosition);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES20.glDisableVertexAttribArray(pPosition);
        if (frameLinear) {
            GLES20.glEnable(GL_FRAMEBUFFER_SRGB_EXT);
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        gpuTimer.end(GpuStageTimer.PREFILTER);

        if (frameMipmaps) {
            gpuTimer.begin(GpuStageTimer.MIPMAPS);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, frameTexture);
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
            gpuTimer.end(GpuStageTimer.MIPMAPS);
        }
    }

    /** Says in the log when low persistence starts or stops (it follows the display's refresh rate) or shifts. */
    private void logLowPersistence(long now, FrameLog log) {
        boolean active = lowPersistence.isActive();
        int shifts = lowPersistence.shifts();
        if (active == lowPersistenceActive && shifts == lowPersistenceShifts) {
            return;
        }
        String text;
        if (active != lowPersistenceActive) {
            text = active ? "low persistence on: the picture is lit every other refresh (" +
                    Math.round(1e9 / refreshNanos) + " Hz display)" :
                    "low persistence off: every refresh is lit (it needs a display of " + LowPersistence.MIN_HZ + " Hz or more)";
        }
        else {
            text = "low persistence: lit refreshes moved to the ones new frames arrive on";
        }
        lowPersistenceActive = active;
        lowPersistenceShifts = shifts;
        LimeLog.info("VR: " + text);
        if (log != null) {
            log.event(now, text);
        }
    }

    /** How often this view is actually redrawn, over one-second windows. Shown on the stats panel. */
    private void measureFrameRate() {
        long now = System.nanoTime();
        if (fpsWindowStartNanos == 0) {
            fpsWindowStartNanos = now;
            return;
        }
        fpsWindowFrames++;
        long elapsed = now - fpsWindowStartNanos;
        if (elapsed >= 1_000_000_000L) {
            vrFps = fpsWindowFrames * 1e9f / elapsed;
            fpsWindowFrames = 0;
            fpsWindowStartNanos = now;
        }
    }

    /** Redraws the panel's texture when new stats arrive (about once a second) or the connection verdict flips. */
    private void updateStatsPanel() {
        if (statsPanel == null) {
            return;
        }
        VrStats stats = pendingStats.getAndSet(null);
        if (stats != null) {
            shownStats = stats;
            panelDirty = true;
        }
        boolean poor = connectionPoor;
        if (poor != shownConnectionPoor) {
            shownConnectionPoor = poor;
            panelDirty = true;
        }
        boolean hdrNow = hdr;
        if (hdrNow != shownHdr) {
            shownHdr = hdrNow;
            panelDirty = true;
        }
        if (!panelDirty) {
            return;
        }
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, panelTexture);
        GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, statsPanel.draw(shownStats, shownConnectionPoor, vrFps, shownHdr));
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        panelDirty = false;
    }

    private void updateHeadPose() {
        if (tuning.freezePose) {
            // Debug builds: straight at the screen's centre, whatever the phone's orientation, for repeatable screenshots
            System.arraycopy(HeadPose.identity(), 0, headToScene, 0, 9);
            return;
        }
        if (!tracker.getDeviceToWorld(displayRotation, deviceToWorld)) {
            return;
        }
        if (recenterRequested) {
            recenterRequested = false;
            worldToScene = HeadPose.recenterFrame(deviceToWorld, config.recenterVertically);
        }
        HeadPose.multiply(worldToScene, deviceToWorld, headToScene);
    }

    /** The eye program's attribute and uniform locations, after it was built or rebuilt. */
    private void findEyeProgramLocations() {
        aPosition = GLES20.glGetAttribLocation(program, "aPosition");
        aTan = GLES20.glGetAttribLocation(program, "aTan");
        uFrame = GLES20.glGetUniformLocation(program, "uFrame");
        uEyeToScene = GLES20.glGetUniformLocation(program, "uEyeToScene");
        uEyePos = GLES20.glGetUniformLocation(program, "uEyePos");
        uScreenHalfSize = GLES20.glGetUniformLocation(program, "uScreenHalfSize");
        uScreenDistance = GLES20.glGetUniformLocation(program, "uScreenDistance");
        uMaxTan2 = GLES20.glGetUniformLocation(program, "uMaxTan2");
        uHasFrame = GLES20.glGetUniformLocation(program, "uHasFrame");
        uSharpness = GLES20.glGetUniformLocation(program, "uSharpness");
        uPanelTex = GLES20.glGetUniformLocation(program, "uPanelTex");
        uPanel = GLES20.glGetUniformLocation(program, "uPanel");
        uPanelCenter = GLES20.glGetUniformLocation(program, "uPanelCenter");
        uPanelHalfSize = GLES20.glGetUniformLocation(program, "uPanelHalfSize");
        uEyeRegion = GLES20.glGetUniformLocation(program, "uEyeRegion");
        uRegionInset = GLES20.glGetUniformLocation(program, "uRegionInset");
        uDither = GLES20.glGetUniformLocation(program, "uDither");
        uDepth = GLES20.glGetUniformLocation(program, "uDepth");
        uDepthShift = GLES20.glGetUniformLocation(program, "uDepthShift");
        uDepthZero = GLES20.glGetUniformLocation(program, "uDepthZero");
        uDepthNear = GLES20.glGetUniformLocation(program, "uDepthNear");
    }

    /**
     * Debug builds: reads the debug.vrdesktop.* properties about twice a second and, when they changed, rebuilds
     * what they affect: the eye program, the prefilter program for dither and shadows, and the frame texture for
     * frame_half, aniso and linear.
     */
    private void applyDebugTuning(long now) {
        VrDebugTuning changed = debugTuningPoller.poll(now);
        if (changed == null) {
            return;
        }
        tuning = changed;
        String result = "";
        boolean wasLinear = frameLinear;
        frameLinear = linearLightFrame();
        String shader = debugEyeShader(changed);
        if (!shader.equals(debugEyeShader)) {
            int p = tryBuildEyeProgram(pqOutput, config, changed, frameLinear, blackSurroundings());
            if (p != 0) {
                GLES20.glDeleteProgram(program);
                program = p;
                findEyeProgramLocations();
                buildSurroundingsProgram();
                debugEyeShader = shader;
                result = ", shader rebuilt";
            }
            else {
                result = ", shader FAILED (still the previous one)";
                // The previous shader reads the frame texture as it was
                frameLinear = wasLinear;
            }
        }
        boolean prefilterRebuilt = changed.dither(config.dither) != prefilterDither ||
                changed.picture(config.picture).shadows != prefilterShadows;
        if (prefilterRebuilt) {
            buildPrefilterProgram();
            result += ", prefilter rebuilt";
        }
        int[] size = frameTargetSize();
        if (size[0] != frameWidth || size[1] != frameHeight || changed.anisotropy(MAX_ANISOTROPY) != frameAnisotropyLimit ||
                frameLinear != wasLinear) {
            GLES20.glDeleteFramebuffers(1, new int[] {frameBuffer}, 0);
            GLES20.glDeleteTextures(1, new int[] {frameTexture}, 0);
            createFrameTarget();
            if (hasFrame) {
                // The decoder's texture still holds the last frame: a still desktop may not send another for a while
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
                prefilterFrame();
            }
            result += ", frame texture recreated";
        }
        else if (prefilterRebuilt && hasFrame) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            prefilterFrame();
        }
        LimeLog.info("VR: debug tuning " + changed + ": frame " + frameWidth + "x" + frameHeight +
                (frameLinear ? " (linear light)" : "") + ", anisotropy up to " + frameAnisotropyLimit +
                (blackSurroundings() ? ", black surroundings" : "") +
                (depth3dStrength() > 0f ? ", AI 3D " + Math.round(depth3dStrength() * 100) + "%" : "") + result);
    }

    /** What the eye program is built from with this tuning; compared to tell whether it has to be rebuilt. */
    private String debugEyeShader(VrDebugTuning t) {
        return VrShaders.eyeFragmentShader(pqOutput, config.picture, config.nativeColors, config.antiScreenDoor,
                config.stereoMode.isStereo(), config.hqScaling, true, VrShaders.lodBias(config.softness), t, config.dither,
                frameLinear, t.blackSurroundings(config.blackSurroundings), t.depth3d(config.depth3d) > 0f);
    }

    /** The frame texture's size: see {@link VrConfig#frameTargetSize}, or what a debug build's frame_half forces. */
    private int[] frameTargetSize() {
        android.util.DisplayMetrics metrics = android.content.res.Resources.getSystem().getDisplayMetrics();
        int[] size = config.halveLargeFrames ?
                VrConfig.frameTargetSize(config.videoWidth, config.videoHeight,
                        Math.max(metrics.widthPixels, metrics.heightPixels) / 2, config.stereoMode.isStereo()) :
                new int[] {config.videoWidth, config.videoHeight};
        return tuning.frameSize(size, config.videoWidth, config.videoHeight);
    }

    /**
     * The eye program for the settings. If the shader doesn't build for a linear-light frame texture, the frame
     * texture stays the usual one ({@link #frameLinear} is cleared).
     */
    private int buildEyeProgram() {
        int p = tryBuildEyeProgram(pqOutput, config, VrDebugTuning.NONE, frameLinear, blackSurroundings());
        if (p == 0 && frameLinear) {
            LimeLog.warning("VR: the renderer's shader doesn't build with linear-light scaling, so without it");
            frameLinear = false;
            p = tryBuildEyeProgram(pqOutput, config, VrDebugTuning.NONE, false, blackSurroundings());
        }
        if (p == 0) {
            throw new IllegalStateException("VR: could not build the renderer's shader");
        }
        return p;
    }

    /**
     * @param linear whether the frame texture is an sRGB texture (see {@link #frameLinear})
     * @param black  Black surroundings (see {@link #blackSurroundings()})
     * @return the program, or 0 if no variant of the shader compiles
     */
    private static int tryBuildEyeProgram(boolean pqOutput, VrConfig config, VrDebugTuning tuning, boolean linear,
                                          boolean black) {
        int p = tryBuildEyeProgram(pqOutput, config, tuning, config.dither, linear, black);
        if (p == 0 && tuning.dither(config.dither)) {
            LimeLog.warning("VR: the renderer's shader doesn't build with dithering, so without it");
            p = tryBuildEyeProgram(pqOutput, config, tuning.dither < 0 ? tuning : VrDebugTuning.NONE, false, linear, black);
        }
        return p;
    }

    private static int tryBuildEyeProgram(boolean pqOutput, VrConfig config, VrDebugTuning tuning, boolean dither,
                                          boolean linear, boolean black) {
        // Prefer the shader with anti-aliased screen edges; it needs derivatives, which a few old GPUs lack in
        // ESSL 1.0.
        boolean stereo = config.stereoMode.isStereo();
        int p = linkProgram(VrShaders.EYE_VERTEX_SHADER, VrShaders.eyeFragmentShader(pqOutput, config.picture, config.nativeColors, config.antiScreenDoor, stereo,
                config.hqScaling, true, VrShaders.lodBias(config.softness), tuning, dither, linear, black,
                tuning.depth3d(config.depth3d) > 0f));
        if (p == 0) {
            LimeLog.warning("VR: derivatives unavailable, screen edges won't be anti-aliased");
            p = linkProgram(VrShaders.EYE_VERTEX_SHADER, VrShaders.eyeFragmentShader(pqOutput, config.picture, config.nativeColors, config.antiScreenDoor, stereo,
                    config.hqScaling, false, VrShaders.lodBias(config.softness), tuning, dither, linear, black,
                    tuning.depth3d(config.depth3d) > 0f));
        }
        return p;
    }

    private static int linkProgram(String vertexSource, String fragmentSource) {
        int vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource);
        int fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
        if (vs == 0 || fs == 0) {
            GLES20.glDeleteShader(vs);
            GLES20.glDeleteShader(fs);
            return 0;
        }
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, vs);
        GLES20.glAttachShader(p, fs);
        GLES20.glLinkProgram(p);
        GLES20.glDeleteShader(vs);
        GLES20.glDeleteShader(fs);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) {
            LimeLog.warning("VR: program link failed: " + GLES20.glGetProgramInfoLog(p));
            GLES20.glDeleteProgram(p);
            return 0;
        }
        return p;
    }

    private static int compileShader(int type, String source) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, source);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            LimeLog.warning("VR: shader compile failed: " + GLES20.glGetShaderInfoLog(s));
            GLES20.glDeleteShader(s);
            return 0;
        }
        return s;
    }
}
