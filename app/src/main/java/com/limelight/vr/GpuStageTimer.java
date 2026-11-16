package com.limelight.vr;

import android.opengl.GLES20;
import android.opengl.GLES30;

import com.limelight.LimeLog;

/**
 * How long the GPU works on each stage of a refresh, for the frame timing log: copying the decoded frame into the
 * frame texture, rebuilding that texture's mipmaps, and drawing the eyes. The phone's GPU load ("gpuBusy") says
 * how busy it is, not on what; this says which stage a change has to make cheaper.
 *
 * <p>GL timer queries ({@code GL_EXT_disjoint_timer_query}) on the GL thread. One refresh in
 * {@link #SAMPLE_EVERY} is measured, and the next only after the last one's results were read, so the queries
 * never pile up. Without the extension, or after any GL error from it, it stays off.</p>
 */
final class GpuStageTimer {
    static final int PREFILTER = 0, MIPMAPS = 1, EYES = 2;
    private static final int STAGES = 3;
    /** One measured refresh in this many: about four a second at 60 Hz. */
    static final int SAMPLE_EVERY = 16;
    private static final int GL_TIME_ELAPSED_EXT = 0x88BF;
    private static final int GL_GPU_DISJOINT_EXT = 0x8FBB;

    private boolean supported;
    private final int[] queries = new int[STAGES];
    /** The stages measured in the refresh being sampled (a refresh without a new frame only draws the eyes). */
    private final boolean[] issued = new boolean[STAGES];
    private boolean sampling, pending;
    private int open = -1;
    private int sinceSample;
    private final int[] value = new int[1];
    private final long[] nanos = new long[STAGES];

    /** GL thread, with a new context: finds out whether the GPU can be timed. */
    void init() {
        supported = false;
        sampling = false;
        pending = false;
        open = -1;
        String version = GLES20.glGetString(GLES20.GL_VERSION);
        String extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS);
        if (version == null || !version.startsWith("OpenGL ES 3") || extensions == null ||
                !extensions.contains("GL_EXT_disjoint_timer_query")) {
            LimeLog.info("VR: no GPU timer queries here (" + version + "), so no GPU time per stage in the frame timing log");
            return;
        }
        clearErrors();
        GLES30.glGenQueries(STAGES, queries, 0);
        if (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
            LimeLog.warning("VR: GPU timer queries failed to start, so no GPU time per stage in the frame timing log");
            return;
        }
        supported = true;
    }

    /**
     * GL thread, at the start of a refresh: hands the last measured refresh's times to {@code log} once the GPU has
     * them, and decides whether this refresh is measured.
     */
    void startRefresh(FrameLog log) {
        if (!supported) {
            return;
        }
        sampling = false;
        if (pending) {
            if (!collect(log)) {
                return;
            }
            pending = false;
        }
        if (log != null && ++sinceSample >= SAMPLE_EVERY) {
            sinceSample = 0;
            sampling = true;
            for (int i = 0; i < STAGES; i++) {
                issued[i] = false;
            }
            // Reading it clears the flag: a disjoint event before this refresh doesn't spoil its queries
            GLES20.glGetIntegerv(GL_GPU_DISJOINT_EXT, value, 0);
        }
    }

    /** GL thread: the commands from here to {@link #end} belong to {@code stage}. At most once per stage a refresh. */
    void begin(int stage) {
        if (!sampling || open >= 0 || issued[stage]) {
            return;
        }
        GLES30.glBeginQuery(GL_TIME_ELAPSED_EXT, queries[stage]);
        open = stage;
        issued[stage] = true;
    }

    void end(int stage) {
        if (open != stage) {
            return;
        }
        GLES30.glEndQuery(GL_TIME_ELAPSED_EXT);
        open = -1;
    }

    /** GL thread, at the end of a refresh's drawing. */
    void endRefresh() {
        if (!sampling) {
            return;
        }
        sampling = false;
        if (GLES20.glGetError() != GLES20.GL_NO_ERROR) {
            LimeLog.warning("VR: GPU timer queries gave a GL error, so they are off from now on");
            supported = false;
            return;
        }
        pending = issued[PREFILTER] || issued[MIPMAPS] || issued[EYES];
    }

    /** @return false while the GPU hasn't finished the measured refresh */
    private boolean collect(FrameLog log) {
        for (int i = 0; i < STAGES; i++) {
            if (issued[i]) {
                GLES30.glGetQueryObjectuiv(queries[i], GLES30.GL_QUERY_RESULT_AVAILABLE, value, 0);
                if (value[0] == 0) {
                    return false;
                }
            }
        }
        for (int i = 0; i < STAGES; i++) {
            nanos[i] = -1;
            if (issued[i]) {
                GLES30.glGetQueryObjectuiv(queries[i], GLES30.GL_QUERY_RESULT, value, 0);
                // An unsigned 32-bit count of nanoseconds
                nanos[i] = value[0] & 0xFFFFFFFFL;
            }
        }
        // Set when the GPU was interrupted (its clock changed, another app took it): the times mean nothing then
        GLES20.glGetIntegerv(GL_GPU_DISJOINT_EXT, value, 0);
        if (value[0] == 0 && log != null) {
            log.gpuTimes(nanos[PREFILTER], nanos[MIPMAPS], nanos[EYES]);
        }
        return true;
    }

    private static void clearErrors() {
        for (int i = 0; i < 8 && GLES20.glGetError() != GLES20.GL_NO_ERROR; i++) {
            // Errors left by earlier calls aren't this class's
        }
    }
}
