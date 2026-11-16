package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScreenBoundsTest {
    // A Galaxy S22 Ultra at WQHD+: each eye 1544x1440, 156.4 mm across 3088 pixels
    private static final int SCREEN_WIDTH = 3088, EYE_WIDTH = 1544, HEIGHT = 1440;
    private static final float METERS_PER_PIXEL = 0.1564f / SCREEN_WIDTH;
    private static final float DISTANCE = 2f;

    private static float halfWidth(float degrees) {
        return (float) (DISTANCE * Math.tan(Math.toRadians(degrees / 2.0)));
    }

    /** Head turned by yaw (left positive), then pitch (up positive), then roll, in degrees: the eye-to-scene rotation. */
    private static float[] head(double yaw, double pitch, double roll) {
        double y = Math.toRadians(yaw), p = Math.toRadians(pitch), r = Math.toRadians(roll);
        float[] ry = {(float) Math.cos(y), 0, (float) Math.sin(y), 0, 1, 0, (float) -Math.sin(y), 0, (float) Math.cos(y)};
        float[] rx = {1, 0, 0, 0, (float) Math.cos(p), (float) -Math.sin(p), 0, (float) Math.sin(p), (float) Math.cos(p)};
        float[] rz = {(float) Math.cos(r), (float) -Math.sin(r), 0, (float) Math.sin(r), (float) Math.cos(r), 0, 0, 0, 1};
        return HeadPose.multiply(HeadPose.multiply(ry, rx), rz);
    }

    private static boolean bounds(ViewerProfile viewer, int eye, float[] head, float halfW, float halfH, int[] out) {
        float[] eyePos = new float[3];
        HeadPose.transform(head, (eye == LensDistortion.LEFT_EYE ? -0.5f : 0.5f) * viewer.interLensDistance, 0f, 0f, eyePos);
        return ScreenBounds.compute(head, eyePos, -halfW, halfW, -halfH, halfH, DISTANCE,
                LensDistortion.lensCenterX(eye, SCREEN_WIDTH, METERS_PER_PIXEL, viewer), LensDistortion.lensCenterY(HEIGHT),
                LensDistortion.pixelsPerTan(METERS_PER_PIXEL, viewer), viewer.k1, viewer.k2, EYE_WIDTH, HEIGHT, out);
    }

    /**
     * What the eye shader does for the pixel centered at (x + 0.5, y + 0.5): whether it shows the screen at all,
     * counting the anti-aliased edge, which reaches half a pixel outside it.
     */
    private static boolean showsScreen(ViewerProfile viewer, int eye, float[] head, float halfW, float halfH, int x, int y) {
        double[] uv = uv(viewer, eye, head, halfW, halfH, x + 0.5, y + 0.5);
        if (uv == null) {
            return false;
        }
        // The shader's footprint: how far uv moves over one pixel
        double[] right = uv(viewer, eye, head, halfW, halfH, x + 1.5, y + 0.5);
        double[] up = uv(viewer, eye, head, halfW, halfH, x + 0.5, y + 1.5);
        double fx = right == null || up == null ? Double.MAX_VALUE : Math.abs(right[0] - uv[0]) + Math.abs(up[0] - uv[0]);
        double fy = right == null || up == null ? Double.MAX_VALUE : Math.abs(right[1] - uv[1]) + Math.abs(up[1] - uv[1]);
        if (fx > 0.25 || fy > 0.25) {
            // Along the horizon of the screen's plane (a ray nearly parallel to it, the next pixel's may miss it)
            // one pixel spans more than the screen, and the shader's edge blend is meaningless there: a line a
            // pixel wide, far from the screen
            return uv[0] >= 0 && uv[0] <= 1 && uv[1] >= 0 && uv[1] <= 1;
        }
        double edge = Math.min(Math.min(uv[0], 1 - uv[0]) / Math.max(fx, 1e-9), Math.min(uv[1], 1 - uv[1]) / Math.max(fy, 1e-9));
        return edge + 0.5 > 0;
    }

    /** The eye shader's screen coordinate for a point of the eye's viewport, or null where it looks away from the screen. */
    private static double[] uv(ViewerProfile viewer, int eye, float[] head, float halfW, float halfH, double px, double py) {
        double pixelsPerTan = LensDistortion.pixelsPerTan(METERS_PER_PIXEL, viewer);
        double sx = (px - LensDistortion.lensCenterX(eye, SCREEN_WIDTH, METERS_PER_PIXEL, viewer)) / pixelsPerTan;
        double sy = (py - LensDistortion.lensCenterY(HEIGHT)) / pixelsPerTan;
        double r2 = sx * sx + sy * sy;
        double scale = 1 + viewer.k1 * r2 + viewer.k2 * r2 * r2;
        double tx = sx * scale, ty = sy * scale;
        double dx = head[0] * tx + head[1] * ty - head[2];
        double dy = head[3] * tx + head[4] * ty - head[5];
        double dz = head[6] * tx + head[7] * ty - head[8];
        if (dz >= 0) {
            return null;
        }
        float[] eyePos = new float[3];
        HeadPose.transform(head, (eye == LensDistortion.LEFT_EYE ? -0.5f : 0.5f) * viewer.interLensDistance, 0f, 0f, eyePos);
        double t = (-DISTANCE - eyePos[2]) / dz;
        return new double[] {(eyePos[0] + t * dx) / (2 * halfW) + 0.5, (eyePos[1] + t * dy) / (2 * halfH) + 0.5};
    }

    @Test
    public void straightAheadWithoutALensItIsTheScreensRectangle() {
        // The viewer and screen of the 4K tests on 14 Nov 2026: no lens correction, 39 mm, lenses 67 mm apart, 90°
        ViewerProfile viewer = ViewerProfile.fromPreferences("none", 67, 0);
        float halfW = halfWidth(90f), halfH = halfW * 9 / 16;
        int[] rect = new int[4];
        assertTrue(bounds(viewer, LensDistortion.LEFT_EYE, HeadPose.identity(), halfW, halfH, rect));
        double pixelsPerTan = 0.039 / METERS_PER_PIXEL;
        double lensX = EYE_WIDTH - 0.0335 / METERS_PER_PIXEL;
        // The left eye sits 33.5 mm left of the screen's middle, 2 m away
        double left = lensX + (-halfW + 0.0335) / DISTANCE * pixelsPerTan;
        double bottom = HEIGHT / 2.0 - halfH / DISTANCE * pixelsPerTan;
        assertEquals(left - ScreenBounds.MARGIN_PIXELS, rect[0], 1.0);
        assertEquals(bottom - ScreenBounds.MARGIN_PIXELS, rect[1], 1.0);
        // The screen's right edge is past this eye's part of the phone
        assertEquals(EYE_WIDTH, rect[0] + rect[2]);
        assertEquals(2 * halfH / DISTANCE * pixelsPerTan + 2 * ScreenBounds.MARGIN_PIXELS, rect[3], 2.0);
        // A little over half of the eye's pixels: the rest no longer runs the eye shader
        double share = rect[2] * (double) rect[3] / (EYE_WIDTH * HEIGHT);
        assertTrue("share " + share, share > 0.5 && share < 0.6);
    }

    @Test
    public void everyPixelThatShowsTheScreenIsInside() {
        ViewerProfile[] viewers = {
                ViewerProfile.fromPreferences("none", 67, 0),
                ViewerProfile.CARDBOARD_V2,
                ViewerProfile.CARDBOARD_V1,
                ViewerProfile.fromPreferences("cardoo_vr_go", 0, 50f),
        };
        double[][] poses = {{0, 0, 0}, {25, 0, 0}, {-30, 10, 0}, {10, -20, 15}, {0, 35, -8}, {44, 5, 3}};
        float[] widths = {60f, 90f, 110f};
        int[] rect = new int[4];
        int checked = 0;
        for (ViewerProfile viewer : viewers) {
            for (double[] pose : poses) {
                float[] head = head(pose[0], pose[1], pose[2]);
                for (float width : widths) {
                    float halfW = halfWidth(width), halfH = halfW * 9 / 16;
                    for (int eye = LensDistortion.LEFT_EYE; eye <= LensDistortion.RIGHT_EYE; eye++) {
                        if (!bounds(viewer, eye, head, halfW, halfH, rect)) {
                            // Unbounded: the eye shader draws everything, which is always right
                            continue;
                        }
                        checked++;
                        for (int y = 0; y < HEIGHT; y += 5) {
                            for (int x = 0; x < EYE_WIDTH; x += 5) {
                                boolean inside = x >= rect[0] && x < rect[0] + rect[2] && y >= rect[1] && y < rect[1] + rect[3];
                                if (!inside && showsScreen(viewer, eye, head, halfW, halfH, x, y)) {
                                    throw new AssertionError("pixel " + x + "," + y + " shows the screen outside " +
                                            java.util.Arrays.toString(rect) + ": eye " + eye + ", pose " +
                                            java.util.Arrays.toString(pose) + ", " + width + " degrees, k1 " + viewer.k1);
                                }
                            }
                        }
                    }
                }
            }
        }
        // Most of these poses keep the whole screen in front of the eye
        assertTrue("checked " + checked, checked > 100);
    }

    @Test
    public void itIsTightAroundTheScreen() {
        // Each side of the rectangle has a pixel that shows the screen within a few pixels of it
        ViewerProfile viewer = ViewerProfile.CARDBOARD_V2;
        float halfW = halfWidth(60f), halfH = halfW * 9 / 16;
        float[] head = head(5, -3, 4);
        int[] rect = new int[4];
        assertTrue(bounds(viewer, LensDistortion.RIGHT_EYE, head, halfW, halfH, rect));
        assertTrue(rect[0] > 0 && rect[1] > 0 && rect[0] + rect[2] < EYE_WIDTH && rect[1] + rect[3] < HEIGHT);
        int slack = 2 * ScreenBounds.MARGIN_PIXELS + 2;
        boolean left = false, right = false, bottom = false, top = false;
        for (int y = rect[1]; y < rect[1] + rect[3]; y++) {
            for (int i = 0; i < slack; i++) {
                left |= showsScreen(viewer, LensDistortion.RIGHT_EYE, head, halfW, halfH, rect[0] + i, y);
                right |= showsScreen(viewer, LensDistortion.RIGHT_EYE, head, halfW, halfH, rect[0] + rect[2] - 1 - i, y);
            }
        }
        for (int x = rect[0]; x < rect[0] + rect[2]; x++) {
            for (int i = 0; i < slack; i++) {
                bottom |= showsScreen(viewer, LensDistortion.RIGHT_EYE, head, halfW, halfH, x, rect[1] + i);
                top |= showsScreen(viewer, LensDistortion.RIGHT_EYE, head, halfW, halfH, x, rect[1] + rect[3] - 1 - i);
            }
        }
        assertTrue(left && right && bottom && top);
    }

    @Test
    public void aScreenBesideOrBehindTheViewIsNotBounded() {
        ViewerProfile viewer = ViewerProfile.CARDBOARD_V2;
        float halfW = halfWidth(90f), halfH = halfW * 9 / 16;
        int[] rect = new int[4];
        // Turned 70 degrees: the screen's far edge is 115 degrees from where the eye looks
        assertFalse(bounds(viewer, LensDistortion.LEFT_EYE, head(70, 0, 0), halfW, halfH, rect));
        assertFalse(bounds(viewer, LensDistortion.LEFT_EYE, head(180, 0, 0), halfW, halfH, rect));
    }

    @Test
    public void aScreenOutOfViewLeavesNoPixels() {
        // A narrow screen, the head turned up: the screen is in front of the eye's plane but below the phone's edge
        ViewerProfile viewer = ViewerProfile.fromPreferences("none", 64, 0);
        float halfW = halfWidth(30f), halfH = halfW * 9 / 16;
        int[] rect = new int[4];
        assertTrue(bounds(viewer, LensDistortion.LEFT_EYE, head(0, 60, 0), halfW, halfH, rect));
        assertEquals(0, rect[3]);
    }

    @Test
    public void theStripsAroundCoverTheRestOnce() {
        int[][] strips = new int[4][4];
        int[] inner = {100, 200, 300, 400};
        int n = ScreenBounds.around(inner, 1000, 800, strips);
        assertEquals(4, n);
        long area = 0;
        for (int i = 0; i < n; i++) {
            area += (long) strips[i][2] * strips[i][3];
            // No strip overlaps the inner rectangle or another strip
            assertFalse(overlap(strips[i], inner));
            for (int j = 0; j < i; j++) {
                assertFalse(overlap(strips[i], strips[j]));
            }
        }
        assertEquals(1000L * 800 - 300L * 400, area);
        // Touching the viewport's edges: only the sides that have pixels
        assertEquals(2, ScreenBounds.around(new int[] {0, 200, 1000, 400}, 1000, 800, strips));
        assertEquals(0, ScreenBounds.around(new int[] {0, 0, 1000, 800}, 1000, 800, strips));
        // Nothing inside: one strip, the whole viewport
        assertEquals(1, ScreenBounds.around(new int[] {0, 0, 0, 0}, 1000, 800, strips));
        assertEquals(1000L * 800, (long) strips[0][2] * strips[0][3]);
    }

    private static boolean overlap(int[] a, int[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }
}
