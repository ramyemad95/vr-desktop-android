package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VrShadersTest {
    private static int count(String s, String what) {
        int n = 0;
        for (int i = s.indexOf(what); i >= 0; i = s.indexOf(what, i + 1)) {
            n++;
        }
        return n;
    }

    @Test
    public void preprocessorBlocksAreBalancedInEveryVariant() {
        for (boolean pq : new boolean[] {false, true}) {
            for (boolean anti : new boolean[] {false, true}) {
                for (boolean stereo : new boolean[] {false, true}) {
                    for (boolean deriv : new boolean[] {false, true}) {
                        String s = VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, true, anti, stereo, false, deriv);
                        assertEquals(count(s, "#ifdef"), count(s, "#endif"));
                    }
                }
            }
        }
    }

    @Test
    public void stereoIsOnlyCompiledInWhenAskedFor() {
        String flat = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, false, false, false, true);
        String stereo = VrShaders.eyeFragmentShader(true, PictureSettings.STANDARD, false, true, true, false, true);
        assertFalse(flat.contains("#define STEREO_3D"));
        assertTrue(stereo.contains("#define STEREO_3D 1"));
        // The uniforms are declared only inside the 3D block, and every frame sample reads the eye's coordinate
        assertTrue(stereo.indexOf("#ifdef STEREO_3D\nuniform vec4 uEyeRegion;") > 0);
        assertFalse(stereo.contains("texture2D(uFrame, uv"));
        // (one normal sample, two for sharpening, four for high-quality scaling)
        assertEquals(7, count(stereo, "texture2D(uFrame, fuv"));
        // The extension directive stays ahead of any code
        assertTrue(stereo.startsWith("#extension GL_OES_standard_derivatives"));
    }

    @Test
    public void highQualityScalingNeedsDerivativesAndTakesFourSamples() {
        String hq = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, false, false, true, true);
        assertTrue(hq.contains("#define HQ_SCALING 1"));
        assertTrue(hq.contains(String.valueOf(VrShaders.LOD_BIAS + VrShaders.HQ_LOD)));
        assertTrue(hq.contains(String.valueOf(VrShaders.HQ_SHARPENING)));
        // Without derivatives the four samples can't be placed: the single sample is used
        assertFalse(VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, false, false, true, false)
                .contains("#define HQ_SCALING"));
        assertFalse(VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, false, false, false, true)
                .contains("#define HQ_SCALING"));
        for (boolean anti : new boolean[] {false, true}) {
            String s = VrShaders.eyeFragmentShader(true, PictureSettings.STANDARD, true, anti, true, true, true);
            assertEquals(count(s, "#ifdef"), count(s, "#endif"));
        }
    }

    @Test
    public void antiScreenDoorIsOnlyCompiledInWhenAskedFor() {
        String off = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, false, false, false, true);
        String sdr = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, false, true);
        String hdr = VrShaders.eyeFragmentShader(true, PictureSettings.STANDARD, false, true, false, false, true);
        assertFalse(off.contains("#define ANTI_SCREEN_DOOR"));
        assertTrue(sdr.contains("#define ANTI_SCREEN_DOOR 1"));
        assertTrue(sdr.contains("0.7152"));
        assertTrue(hdr.contains("#define LUMA_WEIGHTS " + HdrToneMap.glslVec3(HdrToneMap.BT2020_LUMA)));
        // The extension directive stays ahead of any code
        assertTrue(hdr.startsWith("#extension GL_OES_standard_derivatives"));
    }

    @Test
    public void pictureSoftnessMovesEverySampleCoarser() {
        assertEquals(VrShaders.LOD_BIAS, VrShaders.lodBias(0f), 0f);
        assertEquals(1.1f, VrShaders.lodBias(0.8f), 1e-6f);
        assertEquals(VrShaders.lodBias(1f), VrShaders.lodBias(3f), 0f);
        // At no softness the shader is the one without the setting
        assertEquals(VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, true, true),
                VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, true, true,
                        VrShaders.lodBias(0f), VrDebugTuning.NONE));
        String soft = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, true, true,
                1f, VrDebugTuning.NONE);
        // The four samples half a level finer than the bias, the wide one a level coarser
        assertEquals(4, count(soft, ", 0.5).rgb"));
        assertEquals(2, count(soft, "texture2D(uFrame, fuv, 2.0)"));
        assertFalse(soft.contains(String.valueOf(VrShaders.LOD_BIAS)));
    }

    @Test
    public void smoothGradientsIsOnlyCompiledInWhenAskedFor() {
        for (boolean pq : new boolean[] {false, true}) {
            String off = VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, false, false, false, false, true,
                    VrShaders.LOD_BIAS, VrDebugTuning.NONE, false);
            String on = VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, false, false, false, false, true,
                    VrShaders.LOD_BIAS, VrDebugTuning.NONE, true);
            assertFalse(off.contains("#define DITHER"));
            assertEquals(off, VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, false, false, false, false, true));
            assertTrue(on.contains("#define DITHER 1\n"));
            // One step of the surface's bits: 8, or 10 on the HDR screen
            assertTrue(on.contains("#define DITHER_STEP (1.0 / " + (pq ? "1023.0" : "255.0") + ")"));
            assertTrue(on.contains("#define DITHER_AMOUNT 1.0\n"));
            // The extension line has to stay first
            assertTrue(on.startsWith("#extension"));

            String prefilterOff = VrShaders.prefilterFragmentShader(false, PictureSettings.STANDARD, pq, false);
            String prefilterOn = VrShaders.prefilterFragmentShader(false, PictureSettings.STANDARD, pq, true);
            assertEquals(prefilterOff, VrShaders.prefilterFragmentShader(false, PictureSettings.STANDARD, pq));
            assertFalse(prefilterOff.contains("ditherNoise"));
            assertTrue(prefilterOn.contains("c += ditherNoise() * DITHER_STEP;"));
            assertTrue(prefilterOn.indexOf("float ditherNoise()") < prefilterOn.indexOf("void main()"));
            assertTrue(prefilterOn.startsWith("#extension"));
        }
    }

    @Test
    public void linearLightTakesEverySampleBackToTheScreensCoding() {
        for (boolean anti : new boolean[] {false, true}) {
            for (boolean hq : new boolean[] {false, true}) {
                for (boolean deriv : new boolean[] {false, true}) {
                    String off = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, anti, false, hq, deriv,
                            VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, false);
                    String on = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, anti, false, hq, deriv,
                            VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, true);
                    // Off, it is the shader from before the setting
                    assertEquals(off, VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, anti, false, hq, deriv,
                            VrShaders.LOD_BIAS, VrDebugTuning.NONE, true));
                    assertFalse(off.contains("frameToScreen"));
                    assertEquals(count(on, "#ifdef"), count(on, "#endif"));
                    assertTrue(on.contains(VrShaders.FRAME_TO_SCREEN_FUNCTION));
                    assertTrue(on.indexOf("vec3 frameToScreen(vec3 light)") < on.indexOf("void main()"));
                    // Every read of the frame is converted, and an average of four is converted once, as light:
                    // the single sample, high-quality scaling's four, and the wide sample of sharpening and of
                    // anti screen-door (the source holds every #ifdef branch)
                    assertEquals(7, count(on, "texture2D(uFrame"));
                    assertEquals(3, count(on, "frameToScreen(texture2D(uFrame, fuv, "));
                    assertEquals(1, count(on, "frameToScreen(0.25 * (texture2D(uFrame, fuv + "));
                    assertEquals(1 + 4, count(on, "frameToScreen("));
                    if (deriv) {
                        // The extension line has to stay first
                        assertTrue(on.startsWith("#extension"));
                    }
                }
            }
        }
        // Both halves of the debug split view read the one frame texture
        String split = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, true, true,
                VrShaders.LOD_BIAS, VrDebugTuning.parse(java.util.Collections.singletonMap("split", "1")), false, true);
        assertEquals(14, count(split, "texture2D(uFrame"));
        assertEquals(1 + 8, count(split, "frameToScreen("));
        // The HDR screen's frame texture holds PQ, which isn't converted
        assertEquals(VrShaders.eyeFragmentShader(true, PictureSettings.STANDARD, false, true, false, true, true,
                        VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, false),
                VrShaders.eyeFragmentShader(true, PictureSettings.STANDARD, false, true, false, true, true,
                        VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, true));
    }

    @Test
    public void blackSurroundingsLightsNothingAroundTheScreen() {
        for (boolean pq : new boolean[] {false, true}) {
            for (boolean dither : new boolean[] {false, true}) {
                String eyeOff = VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, false, false, false, false, true,
                        VrShaders.LOD_BIAS, VrDebugTuning.NONE, dither, false, false);
                String eyeOn = VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, false, false, false, false, true,
                        VrShaders.LOD_BIAS, VrDebugTuning.NONE, dither, false, true);
                String aroundOff = VrShaders.surroundingsFragmentShader(pq, PictureSettings.STANDARD, false, dither, false);
                String aroundOn = VrShaders.surroundingsFragmentShader(pq, PictureSettings.STANDARD, false, dither, true);
                // Off, they are the shaders without the setting
                assertEquals(eyeOff, VrShaders.eyeFragmentShader(pq, PictureSettings.STANDARD, false, false, false, false, true,
                        VrShaders.LOD_BIAS, VrDebugTuning.NONE, dither));
                assertEquals(aroundOff, VrShaders.surroundingsFragmentShader(pq, PictureSettings.STANDARD, false, dither));
                for (String off : new String[] {eyeOff, aroundOff}) {
                    assertFalse(off.contains("#define BLACK_SURROUNDINGS"));
                }
                for (String on : new String[] {eyeOn, aroundOn}) {
                    assertTrue(on.contains("#define BLACK_SURROUNDINGS 1\n"));
                    // Black, not the gradient taken to PQ: the pixels are off on either screen
                    assertTrue(on.contains("#ifdef BLACK_SURROUNDINGS\n    vec3 color = vec3(0.0);\n#else\n"));
                    assertEquals(count(on, "#ifdef"), count(on, "#endif"));
                }
                // The extension line has to stay first
                assertTrue(eyeOn.startsWith("#extension"));
                // The setting only adds the define: both shaders still share the surroundings' source
                assertEquals(eyeOff, eyeOn.replace("#define BLACK_SURROUNDINGS 1\n", ""));
                assertEquals(aroundOff, aroundOn.replace("#define BLACK_SURROUNDINGS 1\n", ""));
            }
        }
    }

    @Test
    public void ai3dShiftsEachEyesPictureByThePcsDepth() {
        String off = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, false, true,
                VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, true, false, false);
        String on = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, false, true,
                VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, true, false, true);
        // Off, it is the shader without the setting
        assertEquals(off, VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, false, false, true,
                VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, true, false));
        assertFalse(off.contains("#define DEPTH_3D"));
        assertEquals(off, on.replace("#define DEPTH_3D 1\n", ""));
        assertTrue(on.contains("#define DEPTH_3D 1\n"));
        assertTrue(on.contains("float depth = texture2D(uDepth, duv).r - uDepthZero;"));
        assertTrue(on.contains("depth *= depth > 0.0 ? uDepthNear : 1.0;"));
        // The default far depth is the share of the screen's turn-in that the first tuned build used: 1.5 degrees
        assertEquals(2.0, VrShaders.screenVergenceDegrees(2f, 0.07f), 0.01);
        assertEquals(VrShaders.DEPTH_MAX_FAR_DEGREES,
                VrShaders.DEPTH_FAR_SHARE * VrShaders.screenVergenceDegrees(2f, 0.07f), 0.02f);
        // A screen half as far leaves twice the room behind it
        assertEquals(2 * VrShaders.screenVergenceDegrees(2f, 0.07f), VrShaders.screenVergenceDegrees(1f, 0.07f), 0.01);
        assertEquals(VrShaders.depthShift(LensDistortion.LEFT_EYE, 0.6f, 80f),
                VrShaders.depthShift(LensDistortion.LEFT_EYE, 0.6f, 80f, VrShaders.DEPTH_MAX_FAR_DEGREES, VrShaders.DEPTH_ZERO), 0f);
        assertTrue(on.contains("fuv.x += uDepthShift * depth;"));
        // The nearest part comes out of the screen by less than the farthest goes in
        assertTrue((1f - VrShaders.DEPTH_ZERO) * VrShaders.DEPTH_NEAR_GAIN <= VrShaders.DEPTH_ZERO + 1e-6f);
        assertEquals(2, count(on, "texture2D(uDepth, "));
        assertEquals(count(on, "#ifdef"), count(on, "#endif"));
        assertTrue(on.startsWith("#extension"));
        // 3D Mode's frames already hold a picture for each eye
        String stereo = VrShaders.eyeFragmentShader(false, PictureSettings.STANDARD, false, true, true, false, true,
                VrShaders.LOD_BIAS, VrDebugTuning.NONE, true, true, false, true);
        assertFalse(stereo.contains("#define DEPTH_3D"));
        // Nearer parts (depth above the zero plane) move right for the left eye, left for the right eye: the left
        // eye reads the picture further left there
        assertTrue(VrShaders.depthShift(LensDistortion.LEFT_EYE, 1f, 80f) < 0f);
        assertEquals(-VrShaders.depthShift(LensDistortion.LEFT_EYE, 0.5f, 80f), VrShaders.depthShift(LensDistortion.RIGHT_EYE, 0.5f, 80f), 0f);
        assertEquals(VrShaders.depthShift(LensDistortion.RIGHT_EYE, 1f, 80f), VrShaders.depthShift(LensDistortion.RIGHT_EYE, 3f, 80f), 0f);
        assertEquals(0f, VrShaders.depthShift(LensDistortion.RIGHT_EYE, 0f, 80f), 0f);
        // At full strength the farthest part (depth 0) is DEPTH_MAX_FAR_DEGREES apart between the eyes, whatever
        // the screen's size: less than the 2 degrees the eyes turn in for a screen 2 m away
        for (float degrees : new float[] {60f, 80f, 120f}) {
            double perEye = VrShaders.depthShift(LensDistortion.RIGHT_EYE, 1f, degrees) * VrShaders.DEPTH_ZERO;
            double screenWidthOverDistance = 2.0 * Math.tan(Math.toRadians(degrees / 2.0));
            assertEquals(VrShaders.DEPTH_MAX_FAR_DEGREES, 2.0 * Math.toDegrees(Math.atan(perEye * screenWidthOverDistance)), 1e-3);
        }
        assertTrue(VrShaders.DEPTH_MAX_FAR_DEGREES < 2.0f);
    }

    /** The GPU turns an sRGB texel into light with the sRGB curve; the shader's way back has to be its inverse. */
    @Test
    public void frameToScreenIsTheInverseOfTheGpusConversion() {
        for (int code = 0; code <= 255; code++) {
            // IEC 61966-2-1, written out here on its own
            double coded = code / 255.0;
            double light = coded <= 0.04045 ? coded / 12.92 : Math.pow((coded + 0.055) / 1.055, 2.4);
            // Far closer than half of one of the screen's 255 steps: a pixel that wasn't averaged is unchanged
            assertEquals(coded, VrShaders.frameToScreen((float) light), 1e-4);
        }
        // The shader's numbers are the Java ones
        String f = VrShaders.FRAME_TO_SCREEN_FUNCTION;
        assertTrue(f, f.contains("mix(light * 12.92, 1.055 * pow(max(light, vec3(0.0031308)), vec3(1.0 / 2.4)) - 0.055, " +
                "step(vec3(0.0031308), light));"));
        // What the setting is for: one white pixel averaged with two black ones is a third of white's light,
        // which the screen shows at a coded value of 0.61; averaging the coded values gives 0.33, 9% of the light
        assertEquals(0.613f, VrShaders.frameToScreen(1f / 3f), 0.002f);
        assertEquals(0.09, Math.pow((1 / 3.0 + 0.055) / 1.055, 2.4), 0.002);
    }

    /** The noise the shaders add: less than half a step, so a color exactly on a step (black above all) stays there. */
    @Test
    public void ditherNoiseStaysUnderHalfAStepAndAveragesToNothing() {
        double sum = 0, min = 1, max = -1;
        int n = 0;
        for (int refresh = 0; refresh < VrShaders.DITHER_PHASE_COUNT; refresh++) {
            float phase = VrShaders.ditherPhase(refresh);
            for (int y = 0; y < 48; y++) {
                for (int x = 0; x < 48; x++) {
                    double d = (x + 0.5 + phase) * 0.06711056 + (y + 0.5 + phase) * 0.00583715;
                    double v = 52.9829189 * (d - Math.floor(d));
                    double noise = v - Math.floor(v) - 0.5;
                    sum += noise;
                    min = Math.min(min, noise);
                    max = Math.max(max, noise);
                    n++;
                }
            }
        }
        assertTrue(min >= -0.5 && max < 0.5);
        assertTrue("uses the whole range", min < -0.49 && max > 0.49);
        assertEquals(0, sum / n, 0.01);
        assertEquals(0f, VrShaders.ditherPhase(VrShaders.DITHER_PHASE_COUNT), 0f);
    }
}
