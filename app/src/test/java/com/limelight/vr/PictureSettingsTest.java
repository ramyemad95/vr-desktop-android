package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PictureSettingsTest {
    private static final float EPS = 1e-4f;

    @Test
    public void standardSettingsChangeNothing() {
        PictureSettings p = PictureSettings.STANDARD;
        assertTrue(p.colorIsNeutral());
        float[] out = p.adjust(0.2f, 0.5f, 0.9f);
        assertEquals(0.2f, out[0], EPS);
        assertEquals(0.5f, out[1], EPS);
        assertEquals(0.9f, out[2], EPS);
        // The HDR conversion with the standard settings is the one that was there before
        float pq = HdrToneMap.nitsToPq(400f);
        float[] a = HdrToneMap.toSdr(pq, pq * 0.9f, pq * 0.8f, false);
        float[] b = HdrToneMap.toSdr(pq, pq * 0.9f, pq * 0.8f, false, p);
        for (int i = 0; i < 3; i++) {
            assertEquals(a[i], b[i], 1e-6f);
        }
    }

    @Test
    public void colorLeavesGraysAloneAndStrengthensColors() {
        PictureSettings strong = new PictureSettings(203f, 0.75f, 1.3f, 2.2f);
        float[] gray = strong.adjust(0.4f, 0.4f, 0.4f);
        assertEquals(0.4f, gray[0], EPS);
        assertEquals(0.4f, gray[2], EPS);
        float[] green = strong.adjust(0.3f, 0.6f, 0.2f);
        assertTrue(green[1] - green[0] > 0.3f);
        assertTrue(green[1] - green[2] > 0.4f);
        for (float c : strong.adjust(0.05f, 0.95f, 0.05f)) {
            assertTrue(c >= 0f && c <= 1f);
        }
        float[] none = new PictureSettings(203f, 0.75f, 0f, 2.2f).adjust(0.3f, 0.6f, 0.2f);
        assertEquals(none[0], none[1], EPS);
    }

    @Test
    public void contrastDeepensMidtonesAndKeepsBlackAndWhite() {
        PictureSettings tv = new PictureSettings(203f, 0.75f, 1f, 2.4f);
        assertFalse(tv.colorIsNeutral());
        assertTrue(tv.adjust(0.5f, 0.5f, 0.5f)[0] < 0.5f);
        assertEquals(0f, tv.adjust(0f, 0f, 0f)[0], EPS);
        assertEquals(1f, tv.adjust(1f, 1f, 1f)[0], EPS);
    }

    private static PictureSettings shadows(float amount) {
        return PictureSettings.STANDARD.withShadows(amount);
    }

    @Test
    public void shadowDetailLiftsOnlyTheDarkTones() {
        PictureSettings p = shadows(1f);
        assertFalse(p.colorIsNeutral());
        assertEquals(0f, p.adjust(0f, 0f, 0f)[0], 0f);
        // From the pivot up, nothing changes
        for (float v : new float[] {PictureSettings.SHADOW_PIVOT, 0.6f, 0.8f, 1f}) {
            assertEquals(v, p.adjust(v, v, v)[0], 0f);
        }
        // Below it everything is brighter, the darkest tones the most: 1 + SHADOW_MAX_LIFT times as steep at black
        assertEquals(0.001f * (1f + PictureSettings.SHADOW_MAX_LIFT), p.adjust(0.001f, 0.001f, 0.001f)[0], 1e-5f);
        assertEquals(0.196f, p.adjust(0.1f, 0.1f, 0.1f)[0], 1e-4f);
        assertEquals(0.308f, p.adjust(0.2f, 0.2f, 0.2f)[0], 1e-4f);
        assertTrue(p.adjust(0.4f, 0.4f, 0.4f)[0] < 0.43f);
        // Half the setting, half the lift
        assertEquals(0.148f, shadows(0.5f).adjust(0.1f, 0.1f, 0.1f)[0], 1e-4f);
        // No bend where the curve meets the untouched one
        float below = p.adjust(0.499f, 0.499f, 0.499f)[0];
        assertEquals(0.499f, below, 1e-5f);
    }

    @Test
    public void shadowDetailNeverSwapsTwoBrightnesses() {
        PictureSettings p = shadows(1f);
        float[][] colors = {{1f, 1f, 1f}, {0.2f, 0.4f, 1f}, {1f, 0.1f, 0.05f}, {0.3f, 1f, 0.3f}};
        for (float[] color : colors) {
            float previous = -1f;
            for (int i = 0; i <= 2000; i++) {
                float t = i / 2000f;
                float[] out = p.adjust(color[0] * t, color[1] * t, color[2] * t);
                float brightest = Math.max(out[0], Math.max(out[1], out[2]));
                assertTrue("at " + t, brightest > previous || i == 0 && brightest == 0f);
                previous = brightest;
            }
        }
    }

    @Test
    public void shadowDetailKeepsEachPixelsColorAndNeverPassesWhite() {
        PictureSettings p = shadows(1f);
        float[] out = p.adjust(0.05f, 0.1f, 0.2f);
        assertTrue(out[2] > 0.2f);
        assertEquals(0.05f / 0.2f, out[0] / out[2], 1e-5f);
        assertEquals(0.1f / 0.2f, out[1] / out[2], 1e-5f);
        // A strong blue or red is dark by its luma, but it is no shadow: nothing clips
        for (int r = 0; r <= 20; r++) {
            for (int g = 0; g <= 20; g++) {
                for (int b = 0; b <= 20; b++) {
                    for (float c : p.adjust(r / 20f, g / 20f, b / 20f)) {
                        assertTrue(r + "," + g + "," + b + " -> " + c, c >= 0f && c <= 1f);
                    }
                }
            }
        }
        assertEquals(1f, p.adjust(0f, 0f, 1f)[2], 0f);
        // The dark blue of a night scene is lifted nearly as much as a gray of the same luma
        float[] night = p.adjust(0.03f, 0.05f, 0.2f);
        assertTrue(night[2] / 0.2f > 1.7f);
    }

    @Test
    public void shadowDetailComesAfterContrastAndColor() {
        PictureSettings both = new PictureSettings(203f, 0.75f, 1.2f, 2.4f, 0f, 0.6f);
        float[] plain = new PictureSettings(203f, 0.75f, 1.2f, 2.4f).adjust(0.1f, 0.15f, 0.12f);
        float[] lifted = both.adjust(0.1f, 0.15f, 0.12f);
        float gain = lifted[1] / plain[1];
        assertTrue(gain > 1.3f);
        assertEquals(gain, lifted[0] / plain[0], 1e-5f);
        assertEquals(gain, lifted[2] / plain[2], 1e-5f);
    }

    @Test
    public void shadowDetailInTheShaderCostsNoPowOnItsOwn() {
        String alone = shadows(0.4f).shaderFunction();
        assertTrue(alone.contains("vec3 adjustPicture(vec3 c)"));
        assertFalse(alone.contains("pow("));
        assertTrue(alone.contains(PictureSettings.glsl(0.4f * PictureSettings.SHADOW_MAX_LIFT)));
        // Without it, the shader is the one from before the setting existed
        PictureSettings tv = new PictureSettings(203f, 0.75f, 1.25f, 2.4f);
        assertEquals("vec3 adjustPicture(vec3 c) {\n" +
                "    float luma = dot(c, " + HdrToneMap.glslVec3(HdrToneMap.BT709_LUMA) + ");\n" +
                "    c = clamp(vec3(luma) + (c - vec3(luma)) * 1.250000, 0.0, 1.0);\n" +
                "    return pow(c, vec3(" + PictureSettings.glsl(2.4f / 2.2f) + "));\n" +
                "}\n", tv.shaderFunction());
        String all = tv.withShadows(0.4f).shaderFunction();
        assertTrue(all.contains("c = pow(c, vec3(" + PictureSettings.glsl(2.4f / 2.2f) + "));"));
        assertTrue(all.indexOf("pow(") < all.indexOf("dark * dark"));
        for (boolean pq : new boolean[] {false, true}) {
            assertFalse(VrShaders.prefilterFragmentShader(false, PictureSettings.STANDARD, pq, false).contains("adjustPicture"));
            assertTrue(VrShaders.prefilterFragmentShader(false, shadows(0.4f), pq, false).contains("c = adjustPicture(c);"));
        }
        assertTrue(shadows(0.4f).toString().endsWith(", shadow detail 40%"));
        assertFalse(PictureSettings.STANDARD.toString().contains("shadow"));
    }

    @Test
    public void higherWhiteLevelDarkensMidtonesAndKeepsHighlightContrast() {
        float mid = HdrToneMap.nitsToPq(100f);
        float bright = HdrToneMap.nitsToPq(600f);
        float brighter = HdrToneMap.nitsToPq(900f);
        PictureSettings standard = PictureSettings.STANDARD;
        PictureSettings high = new PictureSettings(300f, 0.75f, 1f, 2.2f);
        assertTrue(HdrToneMap.toSdr(mid, mid, mid, false, high)[0] < HdrToneMap.toSdr(mid, mid, mid, false, standard)[0]);
        // The step from 600 to 900 nits stays more visible with the higher white level
        float stepStandard = HdrToneMap.toSdr(brighter, brighter, brighter, false, standard)[0] -
                HdrToneMap.toSdr(bright, bright, bright, false, standard)[0];
        float stepHigh = HdrToneMap.toSdr(brighter, brighter, brighter, false, high)[0] -
                HdrToneMap.toSdr(bright, bright, bright, false, high)[0];
        assertTrue("standard " + stepStandard + ", high " + stepHigh, stepHigh > stepStandard);
    }

    @Test
    public void punchierCompressionKeepsMoreOfTheUpperRange() {
        float v = HdrToneMap.nitsToPq(180f); // 0.89 of the standard white
        PictureSettings soft = new PictureSettings(203f, 0.6f, 1f, 2.2f);
        PictureSettings punchy = new PictureSettings(203f, 0.9f, 1f, 2.2f);
        assertTrue(HdrToneMap.toSdr(v, v, v, false, punchy)[0] > HdrToneMap.toSdr(v, v, v, false, soft)[0]);
        assertEquals(0.9f, HdrToneMap.rollOff(0.9f, 0.9f), 1e-6f);
        assertTrue(HdrToneMap.rollOff(50f, 0.9f) <= 1f);
    }

    @Test
    public void shadersCarryTheSettingsAsPlainLiterals() {
        PictureSettings p = new PictureSettings(300f, 0.9f, 1.25f, 2.4f);
        String hdr = HdrToneMap.shaderFunction(true, p);
        assertTrue(hdr.contains(String.valueOf(10000f / 300f)));
        assertTrue(hdr.contains("0.9"));
        String color = p.shaderFunction();
        assertTrue(color.contains("vec3 adjustPicture(vec3 c)"));
        assertTrue(color.contains("1.250000"));
        assertTrue(color.contains(PictureSettings.glsl(2.4f / 2.2f)));
        assertFalse((hdr + color).matches("(?s).*\\d[eE]-?\\d.*"));
    }

    @Test
    public void outOfRangeValuesAreClamped() {
        PictureSettings p = new PictureSettings(5f, 2f, -1f, 9f);
        assertEquals(50f, p.hdrWhiteNits, EPS);
        assertEquals(0.95f, p.hdrKnee, EPS);
        assertEquals(0f, p.saturation, EPS);
        assertEquals(2.8f, p.gamma, EPS);
        assertEquals(1f, shadows(7f).shadows, 0f);
        assertEquals(0f, shadows(-1f).shadows, 0f);
        assertEquals(0f, shadows(Float.NaN).shadows, 0f);
    }
}
