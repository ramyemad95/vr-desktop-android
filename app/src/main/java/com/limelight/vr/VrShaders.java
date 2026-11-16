package com.limelight.vr;

/**
 * The VR renderer's shader sources (GLSL ES 1.0), built from the settings. Kept apart from {@link VrRenderer} so
 * they can be built and checked without a GL context.
 */
final class VrShaders {
    private VrShaders() {
    }

    /**
     * Mip level bias for the frame at a Picture softness of 0, the sharpest the setting goes ({@link #lodBias} adds
     * the setting). Trilinear filtering picks a level whose texels match the pixel's footprint and then blends,
     * which is softer than a box over the footprint; half a level sharper keeps text crisp without visible shimmer.
     */
    static final float LOD_BIAS = -0.5f;
    /**
     * Sharpening that high-quality scaling adds by itself, on top of the Sharpness setting: none. It was 0.25 until
     * a side-by-side test in the headset, where the picture without it won; debug builds can still set it
     * ({@link VrDebugTuning}).
     */
    static final float HQ_SHARPENING = 0f;
    /**
     * Mip level offset of high-quality scaling's four samples, on top of the frame's bias. Half a level finer: a
     * whole level (the first tuning) left gaps between the samples, which showed as shimmer on fine detail.
     */
    static final float HQ_LOD = -0.5f;
    /** How far apart high-quality scaling's four samples are, as a multiple of their rotated-grid offsets. */
    static final float HQ_SPREAD = 1f;
    /** How many mip levels the Picture softness setting adds to {@link #LOD_BIAS} at 100%. */
    static final float SOFTNESS_LOD_RANGE = 2f;

    /** The frame's mip level bias for a Picture softness of 0 (as sharp as it goes) to 1. */
    static float lodBias(float softness) {
        return LOD_BIAS + SOFTNESS_LOD_RANGE * Math.max(0f, Math.min(1f, softness));
    }

    /**
     * The sRGB curve's numbers (IEC 61966-2-1), from light to a coded value: {@code SLOPE * light} below
     * {@code LINEAR_LIMIT}, else {@code (1 + OFFSET) * light^(1 / EXPONENT) - OFFSET}.
     */
    static final float SRGB_LINEAR_LIMIT = 0.0031308f, SRGB_LINEAR_SLOPE = 12.92f, SRGB_OFFSET = 0.055f,
            SRGB_EXPONENT = 2.4f;

    /**
     * Linear-light scaling: shrinking the picture averages several of its pixels into one of the screen's. The
     * pixels' coded values aren't proportional to light (a value of one half is about a fifth of white's light),
     * so averaging the values makes thin bright detail too dark: one white pixel among two black ones comes out at
     * 9% of white's light instead of 33%. With the setting, the frame texture is an sRGB texture: the GPU turns
     * every texel into light before it filters, so the mipmaps, the trilinear and anisotropic filtering and
     * high-quality scaling's four samples all average light. This function takes a sample back to the screen's
     * coding. It is the inverse of the GPU's conversion exactly, so a pixel that wasn't averaged with anything
     * comes out as it went in, and everything after it (sharpening, anti screen-door) works on coded values as it
     * does without the setting.
     */
    static final String FRAME_TO_SCREEN_FUNCTION =
            "vec3 frameToScreen(vec3 light) {\n" +
            "    return mix(light * " + SRGB_LINEAR_SLOPE + ", " + (1f + SRGB_OFFSET) + " * pow(max(light, vec3(" +
                    SRGB_LINEAR_LIMIT + ")), vec3(1.0 / " + SRGB_EXPONENT + ")) - " + SRGB_OFFSET + ", step(vec3(" +
                    SRGB_LINEAR_LIMIT + "), light));\n" +
            "}\n";

    /** What {@link #FRAME_TO_SCREEN_FUNCTION} computes for one channel: light, 0 to 1, to the screen's coding. */
    static float frameToScreen(float light) {
        return light < SRGB_LINEAR_LIMIT ? light * SRGB_LINEAR_SLOPE :
                (1f + SRGB_OFFSET) * (float) Math.pow(Math.max(light, SRGB_LINEAR_LIMIT), 1.0 / SRGB_EXPONENT) - SRGB_OFFSET;
    }

    /**
     * AI 3D: the depth value that stays in the virtual screen's plane. Nearly all of the picture lies behind the
     * screen, as through a window, and only the nearest fifth of the depth range comes out of it: a near part that
     * the screen's edge cuts off looks wrong when it floats in front of that edge.
     */
    static final float DEPTH_ZERO = 0.8f;
    /**
     * AI 3D: how far apart the two eyes see the farthest part of the picture at a strength of 100%, in degrees
     * behind the screen's plane. The screen is 2 m away, where the eyes turn in about 2 degrees; a part shifted
     * by more than that would need them to turn outward, which they can't, and the picture would split in two.
     * (The first build shifted the farthest part by up to 2.8 degrees at 100% on an 80 degree screen.)
     */
    static final float DEPTH_MAX_FAR_DEGREES = 1.5f;
    /**
     * AI 3D: how much more a part in front of the screen's plane is shifted per unit of depth than one behind it.
     * Behind the screen the eyes' limit caps the depth; in front of it there is room, so the nearest fifth of the
     * depth range comes out by 0.8 of what the farthest part goes in (1.2 degrees at 100%). With the same shift
     * on both sides the user found 3D on and off hard to tell apart (16 Nov 2026).
     */
    static final float DEPTH_NEAR_GAIN = 4f;

    /**
     * The eye's {@code uDepthShift} for AI 3D, as a share of the screen's width per unit of depth: nearer parts
     * move right for the left eye and left for the right eye.
     *
     * @param screenWidthDegrees the virtual screen's width, to turn the angle into a share of it
     */
    static float depthShift(int eye, float strength, float screenWidthDegrees) {
        return depthShift(eye, strength, screenWidthDegrees, DEPTH_MAX_FAR_DEGREES, DEPTH_ZERO);
    }

    /**
     * As above, with the farthest part {@code farDegrees} apart between the eyes and the screen's plane at depth
     * {@code zero} (0 to 1).
     */
    static float depthShift(int eye, float strength, float screenWidthDegrees, float farDegrees, float zero) {
        double farPerEye = Math.tan(Math.toRadians(farDegrees / 2.0)) /
                (2.0 * Math.tan(Math.toRadians(screenWidthDegrees / 2.0)));
        return (eye == LensDistortion.LEFT_EYE ? -1f : 1f) * (float) (farPerEye / Math.max(0.05f, zero)) *
                Math.max(0f, Math.min(1f, strength));
    }

    /**
     * How far apart the eyes see something at infinity compared with the virtual screen: the angle the eyes turn
     * in to look at the screen. Nothing can be shown deeper than that behind the screen without the picture
     * splitting. 2 m away with eyes 70 mm apart: 2.0 degrees.
     */
    static float screenVergenceDegrees(float screenDistanceMeters, float eyeSeparationMeters) {
        return (float) Math.toDegrees(2.0 * Math.atan(eyeSeparationMeters / 2.0 / screenDistanceMeters));
    }

    /** AI 3D's default far depth: this share of the screen's vergence, so the farthest part stays easy to fuse. */
    static final float DEPTH_FAR_SHARE = 0.75f;

    static final String PRECISION =
            "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
            "precision highp float;\n" +
            "#else\n" +
            "precision mediump float;\n" +
            "#endif\n";

    /** How many steps a color channel has on the screen: 8 bits, or 10 on the phone's HDR screen. */
    static final float DITHER_STEPS_SDR = 255f, DITHER_STEPS_HDR = 1023f;
    /** How far the dither pattern moves each refresh, and after how many refreshes it repeats. */
    static final float DITHER_PHASE_STEP = 5.588238f;
    static final int DITHER_PHASE_COUNT = 64;

    /**
     * Smooth gradients: noise of half a step either way, added before a color is rounded to the texture's or the
     * screen's bits. A dark sky or shadow that would show as a few flat bands with visible edges (which an OLED
     * screen shows most, near black) becomes a fine grain that the eye averages to the shade in between. The noise
     * is "interleaved gradient noise" (Jimenez 2014): evenly spread, one multiply-add per pixel, and moved by
     * {@code uDither} every refresh so it never sits still. It is less than half a step, so a color that is exactly
     * on a step stays there: black stays black, with the pixel off.
     */
    private static final String DITHER_NOISE_FUNCTION =
            "uniform vec2 uDither;\n" +
            "float ditherNoise() {\n" +
            "    return fract(52.9829189 * fract(dot(gl_FragCoord.xy + uDither, vec2(0.06711056, 0.00583715)))) - 0.5;\n" +
            "}\n";

    private static String ditherStep(boolean pqOutput) {
        return "#define DITHER_STEP (1.0 / " + (pqOutput ? DITHER_STEPS_HDR : DITHER_STEPS_SDR) + ")\n";
    }

    /** The offset of the dither pattern ({@code uDither}, both axes) at a refresh. */
    static float ditherPhase(long refresh) {
        return DITHER_PHASE_STEP * (refresh % DITHER_PHASE_COUNT);
    }

    static final String QUAD_VERTEX_SHADER =
            "attribute vec2 aPosition;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "    vUv = aPosition * 0.5 + 0.5;\n" +
            "    gl_Position = vec4(aPosition, 0.0, 1.0);\n" +
            "}\n";

    static String prefilterFragmentShader(boolean nativeColors, PictureSettings picture, boolean pqOutput) {
        return prefilterFragmentShader(nativeColors, picture, pqOutput, false);
    }

    /**
     * @param dither Smooth gradients: the tone mapping, the picture settings and the decoder's YUV conversion all
     *               give shades between the frame texture's steps, which are dithered instead of rounded
     */
    static String prefilterFragmentShader(boolean nativeColors, PictureSettings picture, boolean pqOutput, boolean dither) {
        boolean adjust = !picture.colorIsNeutral();
        String ditherFunction = dither ? ditherStep(pqOutput) + DITHER_NOISE_FUNCTION : "";
        String ditherLine = dither ? "    c += ditherNoise() * DITHER_STEP;\n" : "";
        if (pqOutput) {
            // HDR screen: HDR frames stay PQ BT.2020 (with the Color setting); SDR frames are converted to PQ with
            // their white at the HDR white level. The display does the tone mapping.
            return "#extension GL_OES_EGL_image_external : require\n" +
                    PRECISION +
                    "uniform samplerExternalOES uVideo;\n" +
                    "uniform mat4 uTexMatrix;\n" +
                    "uniform float uHdr;\n" +
                    "varying vec2 vUv;\n" +
                    "\n" +
                    HdrToneMap.pqShaderFunctions(picture, nativeColors) +
                    (adjust ? picture.shaderFunction() : "") +
                    ditherFunction +
                    "\n" +
                    "void main() {\n" +
                    "    vec3 c = texture2D(uVideo, (uTexMatrix * vec4(vUv, 0.0, 1.0)).xy).rgb;\n" +
                    "    if (uHdr > 0.5) {\n" +
                    "        c = hdrForPq(c);\n" +
                    "    }\n" +
                    "    else {\n" +
                    (adjust ? "        c = adjustPicture(c);\n" : "") +
                    "        c = sdrToPq(c);\n" +
                    "    }\n" +
                    ditherLine +
                    "    gl_FragColor = vec4(c, 1.0);\n" +
                    "}\n";
        }
        return "#extension GL_OES_EGL_image_external : require\n" +
                PRECISION +
                "uniform samplerExternalOES uVideo;\n" +
                "uniform mat4 uTexMatrix;\n" +
                "uniform float uHdr;\n" +
                "varying vec2 vUv;\n" +
                "\n" +
                HdrToneMap.shaderFunction(nativeColors, picture) +
                (adjust ? picture.shaderFunction() : "") +
                ditherFunction +
                "\n" +
                "void main() {\n" +
                // One output texel per video pixel, so a single tap reads each pixel exactly
                "    vec3 c = texture2D(uVideo, (uTexMatrix * vec4(vUv, 0.0, 1.0)).xy).rgb;\n" +
                "    if (uHdr > 0.5) {\n" +
                "        c = hdrToSdr(c);\n" +
                "    }\n" +
                (adjust ? "    c = adjustPicture(c);\n" : "") +
                ditherLine +
                "    gl_FragColor = vec4(c, 1.0);\n" +
                "}\n";
    }

    static final String EYE_VERTEX_SHADER =
            "attribute vec2 aPosition;\n" +
            "attribute vec2 aTan;\n" +
            "varying vec2 vTan;\n" +
            "void main() {\n" +
            "    vTan = aTan;\n" +
            "    gl_Position = vec4(aPosition, 0.0, 1.0);\n" +
            "}\n";

    /**
     * Where the HDR screen's color functions go in the eye shader (after the declarations, before main), or
     * Linear-light scaling's {@link #FRAME_TO_SCREEN_FUNCTION}.
     */
    private static final String PQ_FUNCTIONS_PLACEHOLDER = "// PQ functions\n";

    /**
     * The start of the eye shaders' main(): the lens's fade toward its edge, the pixel's view ray in the scene, and
     * the dim surroundings' color there. Shared by the eye shader and {@link #surroundingsFragmentShader}, so a
     * pixel outside the screen gets the same color from either.
     *
     * <p>Black surroundings ({@code BLACK_SURROUNDINGS}): no light at all around the screen. The dim gradient is lit
     * pixels on most of an OLED screen, and in a dark scene their light, scattered in the viewer's lenses, lies
     * over the picture's blacks; black pixels are off.</p>
     */
    private static final String SURROUNDINGS_COLOR =
            "    float r2 = dot(vTan, vTan);\n" +
            "    float lensFade = 1.0 - smoothstep(uMaxTan2 * 0.85, uMaxTan2, r2);\n" +
            "    vec3 dir = uEyeToScene * vec3(vTan, -1.0);\n" +
            "#ifdef BLACK_SURROUNDINGS\n" +
            "    vec3 color = vec3(0.0);\n" +
            "#else\n" +
            // A dim gradient around the horizon gives a sense of orientation.
            "    vec3 color = mix(vec3(0.015, 0.015, 0.02), vec3(0.05, 0.05, 0.065), smoothstep(-0.25, 0.25, normalize(dir).y));\n" +
            "#ifdef PQ_OUTPUT\n" +
            "    color = sdrToPq(color);\n" +
            "#endif\n" +
            "#endif\n";

    /** The end of the eye shaders' main(): the lens fade, the dither and the output. Shared like the start. */
    private static final String EYE_OUTPUT =
            "    color *= lensFade;\n" +
            "#ifdef DITHER\n" +
            // Smooth gradients: the dim surroundings, the lens fade and every shade the scaling makes between two
            // of the frame's steps are dithered to the screen's bits instead of rounded
            "    color += ditherNoise() * DITHER_STEP * DITHER_AMOUNT;\n" +
            "#endif\n" +
            "    gl_FragColor = vec4(color, 1.0);\n" +
            "}\n";

    private static final String EYE_FRAGMENT_SHADER_HEAD =
            PRECISION +
            "uniform sampler2D uFrame;\n" +
            "uniform mat3 uEyeToScene;\n" +
            "uniform vec3 uEyePos;\n" +
            "uniform vec2 uScreenHalfSize;\n" +
            "uniform float uScreenDistance;\n" +
            "uniform float uMaxTan2;\n" +
            "uniform float uHasFrame;\n" +
            "uniform float uSharpness;\n" +
            "uniform sampler2D uPanelTex;\n" +
            "uniform float uPanel;\n" +
            "uniform vec2 uPanelCenter;\n" +
            "uniform vec2 uPanelHalfSize;\n" +
            "#ifdef STEREO_3D\n" +
            // 3D Mode: this eye's picture in the frame, {offset, scale}, and how far to keep from its edges
            "uniform vec4 uEyeRegion;\n" +
            "uniform vec2 uRegionInset;\n" +
            "#endif\n" +
            "#ifdef DEPTH_3D\n" +
            // AI 3D: the PC's depth map of the picture (255 nearest), and this eye's shift per unit of depth
            "uniform sampler2D uDepth;\n" +
            "uniform float uDepthShift;\n" +
            // The depth that stays in the screen's plane, and how much more parts in front of it are shifted
            "uniform float uDepthZero;\n" +
            "uniform float uDepthNear;\n" +
            "#endif\n" +
            "varying vec2 vTan;\n" +
            "\n" +
            PQ_FUNCTIONS_PLACEHOLDER +
            "#ifdef DITHER\n" +
            DITHER_NOISE_FUNCTION +
            "#endif\n" +
            "void main() {\n" +
            SURROUNDINGS_COLOR +
            // Intersect with the plane z = -distance, for every pixel (clamped when looking away from the screen).
            "    float dz = min(dir.z, -1e-4);\n" +
            "    float t = (-uScreenDistance - uEyePos.z) / dz;\n" +
            "    vec2 uv = (uEyePos.xy + t * dir.xy) / (2.0 * uScreenHalfSize) + 0.5;\n" +
            "#ifdef STEREO_3D\n" +
            // 3D Mode: sample only this eye's picture, stretched over the whole screen. The clamp keeps the mip
            // levels from blending in the other eye's picture at the seam. The coordinate's derivatives shrink with
            // the region, so the level and anisotropy still follow the texels each pixel covers.
            "    vec2 fuv = uEyeRegion.xy + clamp(uv, uRegionInset, 1.0 - uRegionInset) * uEyeRegion.zw;\n" +
            "#else\n" +
            "    vec2 fuv = uv;\n" +
            "#ifdef DEPTH_3D\n" +
            // AI 3D: each eye reads the picture a little to the side, by how near that part is. The map's first row
            // is the picture's top, where v is 1.
            // The depth is looked up a second time where the first one points, and the nearer of the two counts:
            // next to a near object's edge the object is drawn over the background instead of the background
            // being stretched into a halo.
            // Parts in front of the screen's plane are shifted uDepthNear times as far per unit of depth.
            "    vec2 duv = vec2(uv.x, 1.0 - uv.y);\n" +
            "    float depth = texture2D(uDepth, duv).r - uDepthZero;\n" +
            "    depth *= depth > 0.0 ? uDepthNear : 1.0;\n" +
            "    float depth2 = texture2D(uDepth, vec2(duv.x + uDepthShift * depth, duv.y)).r - uDepthZero;\n" +
            "    depth = max(depth, depth2 * (depth2 > 0.0 ? uDepthNear : 1.0));\n" +
            "    fuv.x += uDepthShift * depth;\n" +
            "#endif\n" +
            "#endif\n";

    /**
     * The part of the eye shader that reads the frame at {@code fuv} into {@code vec3 screen}. The numbers are
     * parameters only for {@link VrDebugTuning}; everything else passes the constants above.
     *
     * @param sharpness the GLSL expression for the Sharpness setting
     * @param linear    Linear-light scaling: the frame's samples are light, and each is taken back to the screen's
     *                  coding once it is averaged (see {@link #FRAME_TO_SCREEN_FUNCTION})
     */
    private static String frameSampling(float lodBias, float hqLod, float hqSharpening, float hqSpread, String sharpness,
                                        boolean linear) {
        float near = 0.125f * hqSpread, far = 0.375f * hqSpread;
        String open = linear ? "frameToScreen(" : "", close = linear ? ")" : "";
        return
            // The frame has mipmaps, so it's sampled for every pixel, in uniform control flow, where the hardware
            // can pick the level from the coordinate's derivatives. Outside the screen the result is unused.
            "#ifdef HQ_SCALING\n" +
            // High-quality scaling: four samples on a rotated grid inside the pixel's footprint, each HQ_LOD mip
            // levels finer than a single sample would use, plus HQ_SHARPENING of sharpening. One sample alone
            // keeps detail but aliases; four are closer to a careful (Lanczos) downscale.
            "    vec2 du = dFdx(fuv);\n" +
            "    vec2 dv = dFdy(fuv);\n" +
            "    vec3 screen = " + open + "0.25 * (texture2D(uFrame, fuv + " + near + " * du + " + far + " * dv, " + (lodBias + hqLod) + ").rgb +\n" +
            "            texture2D(uFrame, fuv - " + far + " * du + " + near + " * dv, " + (lodBias + hqLod) + ").rgb +\n" +
            "            texture2D(uFrame, fuv - " + near + " * du - " + far + " * dv, " + (lodBias + hqLod) + ").rgb +\n" +
            "            texture2D(uFrame, fuv + " + far + " * du - " + near + " * dv, " + (lodBias + hqLod) + ").rgb)" + close + ";\n" +
            "    float sharpen = " + sharpness + " + " + hqSharpening + ";\n" +
            "#else\n" +
            "    vec3 screen = " + open + "texture2D(uFrame, fuv, " + lodBias + ").rgb" + close + ";\n" +
            "    float sharpen = " + sharpness + ";\n" +
            "#endif\n" +
            "#ifdef ANTI_SCREEN_DOOR\n" +
            // Anti screen-door: brightness detail from the sharp sample, color from the next mip level. The Galaxy
            // S22 Ultra's diamond PenTile panel has half as many red and blue subpixels as green ones, so sharp color
            // detail sparkles and shows a colored mesh through the lenses; brightness (mostly green) stays sharp.
            // Sharpness then applies to brightness only, which also avoids color halos.
            "    vec3 wide = " + open + "texture2D(uFrame, fuv, " + (lodBias + 1f) + ").rgb" + close + ";\n" +
            "    float detail = dot(screen - wide, LUMA_WEIGHTS);\n" +
            "    screen = clamp(wide + vec3(detail * (1.0 + sharpen)), 0.0, 1.0);\n" +
            "#else\n" +
            // Unsharp mask against the next mip level: the lens and the downscale both soften text.
            "    if (sharpen > 0.0) {\n" +
            "        vec3 wide = " + open + "texture2D(uFrame, fuv, " + (lodBias + 1f) + ").rgb" + close + ";\n" +
            "        screen = clamp(screen + sharpen * (screen - wide), 0.0, 1.0);\n" +
            "    }\n" +
            "#endif\n";
    }

    private static final String EYE_FRAGMENT_SHADER_TAIL =
            "    if (uHasFrame < 0.5) {\n" +
            "        screen = vec3(0.10, 0.10, 0.12);\n" +
            "#ifdef PQ_OUTPUT\n" +
            "        screen = sdrToPq(screen);\n" +
            "#endif\n" +
            "    }\n" +
            "#ifdef DERIVATIVES\n" +
            // Anti-aliased screen edges: how far inside the screen this pixel is, in pixels.
            "    vec2 footprint = max(abs(dFdx(uv)) + abs(dFdy(uv)), vec2(1e-6));\n" +
            "    vec2 edge = min(uv, 1.0 - uv) / footprint;\n" +
            "    float coverage = clamp(min(edge.x, edge.y) + 0.5, 0.0, 1.0);\n" +
            "#else\n" +
            "    float coverage = (uv.x >= 0.0 && uv.x <= 1.0 && uv.y >= 0.0 && uv.y <= 1.0) ? 1.0 : 0.0;\n" +
            "#endif\n" +
            "    if (dir.z < 0.0) {\n" +
            "        color = mix(color, screen, coverage);\n" +
            "    }\n" +
            // The stats panel lies in the same plane, below the screen. Its bitmap is premultiplied and has mipmaps;
            // the branch is on a uniform, so the texture's derivatives stay defined.
            "    if (uPanel > 0.5) {\n" +
            "        vec2 puv = (uEyePos.xy + t * dir.xy - uPanelCenter) / (2.0 * uPanelHalfSize) + 0.5;\n" +
            "        vec4 panel = texture2D(uPanelTex, vec2(puv.x, 1.0 - puv.y));\n" +
            "        float inside = (dir.z < 0.0 && puv.x >= 0.0 && puv.x <= 1.0 && puv.y >= 0.0 && puv.y <= 1.0) ? 1.0 : 0.0;\n" +
            "#ifdef PQ_OUTPUT\n" +
            "        color = color * (1.0 - panel.a * inside) + sdrToPq(panel.rgb) * inside;\n" +
            "#else\n" +
            "        color = color * (1.0 - panel.a * inside) + panel.rgb * inside;\n" +
            "#endif\n" +
            "    }\n" +
            EYE_OUTPUT;

    /**
     * The eye pass's fragment shader: anti-aliased screen edges with {@code derivatives}
     * (GL_OES_standard_derivatives), PQ output for the phone's HDR screen with {@code pqOutput}, and each eye's own
     * part of a 3D frame with {@code stereo} (see {@link StereoMode}).
     */
    static String eyeFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                    boolean antiScreenDoor, boolean stereo, boolean hqScaling, boolean derivatives) {
        return eyeFragmentShader(pqOutput, picture, nativeColors, antiScreenDoor, stereo, hqScaling, derivatives,
                LOD_BIAS, VrDebugTuning.NONE);
    }

    /**
     * The eye shader with a debug build's live tuning (see {@link VrDebugTuning}); with {@link VrDebugTuning#NONE}
     * it is the settings' shader exactly. {@code antiScreenDoor}, {@code hqScaling} and {@code lodBias} (from the
     * Picture softness setting, see {@link #lodBias}) are the real settings.
     */
    static String eyeFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                    boolean antiScreenDoor, boolean stereo, boolean hqScaling, boolean derivatives,
                                    float lodBias, VrDebugTuning tuning) {
        return eyeFragmentShader(pqOutput, picture, nativeColors, antiScreenDoor, stereo, hqScaling, derivatives,
                lodBias, tuning, false);
    }

    /** As above, with the Smooth gradients setting ({@code dither}); see {@link #DITHER_NOISE_FUNCTION}. */
    static String eyeFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                    boolean antiScreenDoor, boolean stereo, boolean hqScaling, boolean derivatives,
                                    float lodBias, VrDebugTuning tuning, boolean dither) {
        return eyeFragmentShader(pqOutput, picture, nativeColors, antiScreenDoor, stereo, hqScaling, derivatives,
                lodBias, tuning, dither, false);
    }

    /**
     * As above, with Linear-light scaling ({@code linearLight}): the frame texture is an sRGB texture, so its
     * samples are light; see {@link #FRAME_TO_SCREEN_FUNCTION}. It is what the frame texture is, not a tuning: the
     * debug split view has it on both halves. Not on the HDR screen, whose frame texture holds PQ.
     */
    static String eyeFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                    boolean antiScreenDoor, boolean stereo, boolean hqScaling, boolean derivatives,
                                    float lodBias, VrDebugTuning tuning, boolean dither, boolean linearLight) {
        return eyeFragmentShader(pqOutput, picture, nativeColors, antiScreenDoor, stereo, hqScaling, derivatives,
                lodBias, tuning, dither, linearLight, false);
    }

    /**
     * As above, with the Black surroundings setting ({@code blackSurroundings}): a pixel that doesn't show the
     * screen is black instead of the dim gradient; see {@link #SURROUNDINGS_COLOR}.
     */
    static String eyeFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                    boolean antiScreenDoor, boolean stereo, boolean hqScaling, boolean derivatives,
                                    float lodBias, VrDebugTuning tuning, boolean dither, boolean linearLight,
                                    boolean blackSurroundings) {
        return eyeFragmentShader(pqOutput, picture, nativeColors, antiScreenDoor, stereo, hqScaling, derivatives,
                lodBias, tuning, dither, linearLight, blackSurroundings, false);
    }

    /**
     * As above, with AI 3D ({@code depth3d}): the picture is shifted sideways by the PC's depth map, per eye; see
     * {@link #DEPTH_ZERO}. Not with 3D Mode, whose frames already hold a picture for each eye.
     */
    static String eyeFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                    boolean antiScreenDoor, boolean stereo, boolean hqScaling, boolean derivatives,
                                    float lodBias, VrDebugTuning tuning, boolean dither, boolean linearLight,
                                    boolean blackSurroundings, boolean depth3d) {
        boolean linear = linearLight && !pqOutput;
        String tuned = frameSampling(tuning.lodBias(lodBias), tuning.hqLod(), tuning.hqSharpening(), tuning.hqSpread(),
                tuning.split && !Float.isNaN(tuning.sharp) ? String.valueOf(tuning.sharp) : "uSharpness", linear);
        String sampling = tuned;
        boolean split = tuning.split;
        if (split) {
            // Debug split view: the real settings on the screen's left half, the tuned ones on its right half.
            // Both are computed for every pixel (texture reads must stay in uniform control flow), each in its own
            // block with its own HQ_SCALING and ANTI_SCREEN_DOOR.
            sampling = "    vec3 screenA;\n" +
                    "    vec3 screenB;\n" +
                    samplingDefines(hqScaling && derivatives, antiScreenDoor) +
                    "    {\n" +
                    frameSampling(lodBias, HQ_LOD, HQ_SHARPENING, HQ_SPREAD, "uSharpness", linear) +
                    "    screenA = screen;\n" +
                    "    }\n" +
                    samplingDefines(tuning.hq(hqScaling) && derivatives, tuning.asd(antiScreenDoor)) +
                    "    {\n" +
                    tuned +
                    "    screenB = screen;\n" +
                    "    }\n" +
                    "    vec3 screen = uv.x < 0.5 ? screenA : screenB;\n";
        }
        else {
            antiScreenDoor = tuning.asd(antiScreenDoor);
            hqScaling = tuning.hq(hqScaling);
        }
        String eyeBody = EYE_FRAGMENT_SHADER_HEAD + sampling + EYE_FRAGMENT_SHADER_TAIL;
        String body = pqOutput ?
                "#define PQ_OUTPUT 1\n" + eyeBody.replace(PQ_FUNCTIONS_PLACEHOLDER,
                        HdrToneMap.pqShaderFunctions(picture, nativeColors)) :
                linear ? eyeBody.replace(PQ_FUNCTIONS_PLACEHOLDER, FRAME_TO_SCREEN_FUNCTION) : eyeBody;
        if (split) {
            // The blocks define ANTI_SCREEN_DOOR and HQ_SCALING themselves
            body = "#define LUMA_WEIGHTS " +
                    lumaWeights(pqOutput) + "\n" + body;
            antiScreenDoor = false;
            hqScaling = false;
        }
        if (antiScreenDoor) {
            body = "#define ANTI_SCREEN_DOOR 1\n#define LUMA_WEIGHTS " +
                    lumaWeights(pqOutput) + "\n" + body;
        }
        boolean tunedDither = tuning.dither(dither);
        if (tunedDither || (split && dither)) {
            // Debug split view: the setting on the left half, the tuned one on the right half
            String amount = split && dither != tunedDither ?
                    "(uv.x < 0.5 ? " + (dither ? "1.0" : "0.0") + " : " + (tunedDither ? "1.0" : "0.0") + ")" : "1.0";
            body = "#define DITHER 1\n" + ditherStep(pqOutput) + "#define DITHER_AMOUNT " + amount + "\n" + body;
        }
        if (stereo) {
            body = "#define STEREO_3D 1\n" + body;
        }
        if (blackSurroundings) {
            body = "#define BLACK_SURROUNDINGS 1\n" + body;
        }
        if (depth3d && !stereo) {
            body = "#define DEPTH_3D 1\n" + body;
        }
        if (hqScaling && derivatives) {
            // The four samples are placed with the coordinate's derivatives
            body = "#define HQ_SCALING 1\n" + body;
        }
        return derivatives ? "#extension GL_OES_standard_derivatives : require\n#define DERIVATIVES 1\n" + body : body;
    }

    /**
     * The eye pass's shader for the pixels that can't show the screen (see {@link ScreenBounds}): the eye shader
     * without the frame, the screen and the stats panel, so without a texture read. It is built from the same
     * pieces, and gives those pixels the color the eye shader gives a pixel outside the screen.
     *
     * @param dither the Smooth gradients setting, as the eye shader was built with
     */
    static String surroundingsFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                             boolean dither) {
        return surroundingsFragmentShader(pqOutput, picture, nativeColors, dither, false);
    }

    /** As above, with the Black surroundings setting, as the eye shader was built with. */
    static String surroundingsFragmentShader(boolean pqOutput, PictureSettings picture, boolean nativeColors,
                                             boolean dither, boolean blackSurroundings) {
        String body = PRECISION +
                "uniform mat3 uEyeToScene;\n" +
                "uniform float uMaxTan2;\n" +
                "varying vec2 vTan;\n" +
                "\n" +
                (pqOutput ? HdrToneMap.pqShaderFunctions(picture, nativeColors) : "") +
                "#ifdef DITHER\n" +
                DITHER_NOISE_FUNCTION +
                "#endif\n" +
                "void main() {\n" +
                SURROUNDINGS_COLOR +
                EYE_OUTPUT;
        if (dither) {
            body = "#define DITHER 1\n" + ditherStep(pqOutput) + "#define DITHER_AMOUNT 1.0\n" + body;
        }
        if (blackSurroundings) {
            body = "#define BLACK_SURROUNDINGS 1\n" + body;
        }
        return pqOutput ? "#define PQ_OUTPUT 1\n" + body : body;
    }

    /** Luminance weights of the frame's colors: BT.2020 on the HDR screen, BT.709 otherwise. */
    private static String lumaWeights(boolean pqOutput) {
        return HdrToneMap.glslVec3(pqOutput ? HdrToneMap.BT2020_LUMA : HdrToneMap.BT709_LUMA);
    }

    /** Debug split view: sets HQ_SCALING and ANTI_SCREEN_DOOR for the block that follows. */
    private static String samplingDefines(boolean hqScaling, boolean antiScreenDoor) {
        return "#undef HQ_SCALING\n#undef ANTI_SCREEN_DOOR\n" +
                (hqScaling ? "#define HQ_SCALING 1\n" : "") +
                (antiScreenDoor ? "#define ANTI_SCREEN_DOOR 1\n" : "");
    }
}
