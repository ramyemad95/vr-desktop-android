package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DepthBlendTest {
    private static final long MS = 1_000_000L;

    private static DepthStream.Map map(int width, int height, int value) {
        byte[] data = new byte[width * height];
        java.util.Arrays.fill(data, (byte) value);
        return new DepthStream.Map(width, height, 1, 0, data);
    }

    @Test
    public void theFirstMapIsShownAtOnceAndThenLeftAlone() {
        DepthBlend blend = new DepthBlend();
        assertNull(blend.update(null, 0, 0));
        DepthStream.Map first = map(16, 9, 200);
        byte[] shown = blend.update(first, 0, 5 * MS);
        assertEquals(200, shown[0] & 0xFF);
        assertEquals(16, blend.width());
        assertEquals(9, blend.height());
        // Nothing new: nothing to upload
        assertNull(blend.update(first, 0, 21 * MS));
        // The PC's bytes aren't touched
        assertEquals(200, first.data[0] & 0xFF);
    }

    @Test
    public void aNewMapIsReachedGraduallyOverTheTimeBetweenMaps() {
        DepthBlend blend = new DepthBlend();
        blend.update(map(16, 9, 100), 0, 0);
        // The next one arrives 66 ms later: reached over 66 ms from this refresh
        DepthStream.Map next = map(16, 9, 200);
        assertEquals(100, blend.update(next, 66 * MS, 70 * MS)[0] & 0xFF);
        assertEquals(150, blend.update(next, 66 * MS, 103 * MS)[0] & 0xFF);
        assertEquals(200, blend.update(next, 66 * MS, 136 * MS)[0] & 0xFF);
        assertNull(blend.update(next, 66 * MS, 150 * MS));
        // A map that comes in the middle of a glide starts from what is shown then
        DepthStream.Map back = map(16, 9, 0);
        blend.update(back, 132 * MS, 160 * MS);
        byte[] half = blend.update(back, 132 * MS, 193 * MS);
        assertEquals(100, half[0] & 0xFF);
        DepthStream.Map up = map(16, 9, 200);
        assertEquals(100, blend.update(up, 198 * MS, 200 * MS)[0] & 0xFF);
    }

    @Test
    public void remappingSpreadsASqueezedSceneAndKeepsItsOrder() {
        // Most of the scene squeezed into 100..119, a near part at 255, as an estimator gives with a car's hood
        byte[] data = new byte[192 * 108];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (i < data.length / 10 ? 255 : 100 + (i % 20));
        }
        DepthBlend blend = new DepthBlend();
        byte[] out = blend.remap(data);
        int min = 255, max = 0, sceneMin = 255, sceneMax = 0;
        for (int i = 0; i < out.length; i++) {
            int v = out[i] & 0xFF;
            min = Math.min(min, v);
            max = Math.max(max, v);
            if ((data[i] & 0xFF) < 255) {
                sceneMin = Math.min(sceneMin, v);
                sceneMax = Math.max(sceneMax, v);
            }
        }
        // The scene's 20 levels now span far more of the range, the near part stays nearest, and order is kept
        assertTrue("scene spans " + (sceneMax - sceneMin), sceneMax - sceneMin > 80);
        assertEquals(255, max);
        assertTrue(min < 20);
        int[] byLevel = new int[256];
        java.util.Arrays.fill(byLevel, -1);
        for (int i = 0; i < out.length; i++) {
            byLevel[data[i] & 0xFF] = out[i] & 0xFF;
        }
        for (int level = 0, last = -1; level < 256; level++) {
            if (byLevel[level] >= 0) {
                assertTrue("level " + level, byLevel[level] >= last);
                last = byLevel[level];
            }
        }
        // A flat picture isn't blown up into fake depth
        byte[] flat = new byte[192 * 108];
        java.util.Arrays.fill(flat, (byte) 128);
        byte[] flatOut = new DepthBlend().remap(flat);
        assertEquals(flatOut[0], flatOut[flatOut.length - 1]);
        // Through update(): the PC's bytes stay as they were
        DepthStream.Map map = new DepthStream.Map(192, 108, 1, 0, data);
        new DepthBlend().update(map, 0, 0, true);
        assertEquals(100 + (data.length / 10) % 20, data[data.length / 10] & 0xFF);
    }

    @Test
    public void theGlideIsNeverLongerThanItsLimitAndASizeChangeJumps() {
        DepthBlend blend = new DepthBlend();
        blend.update(map(16, 9, 0), 0, 0);
        // Four maps a second: 250 ms apart, but reached within the limit
        DepthStream.Map slow = map(16, 9, 240);
        blend.update(slow, 250 * MS, 250 * MS);
        assertEquals(120, blend.update(slow, 250 * MS, 250 * MS + DepthBlend.MAX_RAMP_NANOS / 2)[0] & 0xFF);
        assertEquals(240, blend.update(slow, 250 * MS, 250 * MS + DepthBlend.MAX_RAMP_NANOS)[0] & 0xFF);
        // Another size: shown at once
        byte[] other = blend.update(map(32, 18, 77), 300 * MS, 400 * MS);
        assertNotNull(other);
        assertEquals(32 * 18, other.length);
        assertEquals(77, other[5] & 0xFF);
        blend.reset();
        assertEquals(0, blend.width());
    }
}
