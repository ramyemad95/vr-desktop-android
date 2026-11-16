package com.limelight.vr;

/**
 * Where the virtual screen falls on one eye's part of the phone's screen.
 *
 * <p>The eye pass's shader reads the frame several times per pixel, for every pixel, because its texture reads
 * have to stay in uniform control flow. On a 90° screen in a viewer without lens correction the screen covers a
 * little over half of each eye's pixels (docs/VR-RENDERER.md, "Where the eye pass runs"); the rest shows only the
 * dim surroundings and still paid for those reads. With this rectangle as the scissor the full shader runs only
 * where the screen can be, and a shader without texture reads draws the rest.</p>
 *
 * <p>Pure math, the reverse of the eye shader's: a point of the screen's plane goes into the eye's frame, becomes
 * the tangent of a view angle, passes the lens backwards ({@link LensDistortion#undistort}) and lands on a pixel.</p>
 */
final class ScreenBounds {
    private ScreenBounds() {
    }

    /** Points taken along each edge of the rectangle: a lens bends a straight edge, so the corners aren't enough. */
    static final int SAMPLES_PER_EDGE = 16;
    /**
     * Pixels added on every side: the screen's anti-aliased edge reaches half a pixel out, the eye mesh's linear
     * interpolation of the lens is off by up to about half a pixel, and the rest is for rounding.
     */
    static final int MARGIN_PIXELS = 4;
    /** A point this close to the plane through the eye (as a share of its distance) can't be placed on the phone. */
    private static final double MIN_FORWARD = 0.02;

    /**
     * The pixels of one eye's viewport that can show the rectangle {@code [left, right] x [bottom, top]} of the
     * plane {@code z = -distance} (scene coordinates, meters).
     *
     * @param headToScene  the head's rotation, 3x3 row-major, as the eye shader's {@code uEyeToScene}
     * @param eyePos       the eye's position in the scene, as the eye shader's {@code uEyePos}
     * @param lensXPx      the lens center in the eye's viewport, pixels from its left edge
     * @param lensYPx      the lens center, pixels from the viewport's bottom edge
     * @param pixelsPerTan screen-to-lens distance over the size of a pixel: pixels per unit of tangent on the phone
     * @param out          {x, y, width, height} in the eye's viewport, y up, clipped to it; width or height 0 when
     *                     the rectangle is out of this eye's view
     * @return false when the rectangle can't be bounded because part of it is beside or behind the eye: the eye
     * pass then has to run everywhere
     */
    static boolean compute(float[] headToScene, float[] eyePos, float left, float right, float bottom, float top,
                           float distance, float lensXPx, float lensYPx, float pixelsPerTan, float k1, float k2,
                           int viewportWidth, int viewportHeight, int[] out) {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        for (int edge = 0; edge < 4; edge++) {
            for (int i = 0; i < SAMPLES_PER_EDGE; i++) {
                double f = i / (double) SAMPLES_PER_EDGE;
                double px, py;
                switch (edge) {
                    case 0: // Bottom, left to right
                        px = left + (right - left) * f;
                        py = bottom;
                        break;
                    case 1: // Right, upward
                        px = right;
                        py = bottom + (top - bottom) * f;
                        break;
                    case 2: // Top, right to left
                        px = right + (left - right) * f;
                        py = top;
                        break;
                    default: // Left, downward
                        px = left;
                        py = top + (bottom - top) * f;
                        break;
                }
                // From the eye to the point, in the scene; then into the eye's frame (the rotation's transpose)
                double vx = px - eyePos[0], vy = py - eyePos[1], vz = -distance - eyePos[2];
                double ex = headToScene[0] * vx + headToScene[3] * vy + headToScene[6] * vz;
                double ey = headToScene[1] * vx + headToScene[4] * vy + headToScene[7] * vz;
                double ez = headToScene[2] * vx + headToScene[5] * vy + headToScene[8] * vz;
                double length = Math.sqrt(ex * ex + ey * ey + ez * ez);
                if (-ez <= MIN_FORWARD * length) {
                    return false;
                }
                // The view angle's tangent, as the eye sees it through the lens; then back through the lens
                double tx = ex / -ez, ty = ey / -ez;
                double r = Math.sqrt(tx * tx + ty * ty);
                double scale = r > 1e-9 ? LensDistortion.undistort((float) r, k1, k2) / r : 1.0;
                double x = lensXPx + tx * scale * pixelsPerTan;
                double y = lensYPx + ty * scale * pixelsPerTan;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        int x0 = clamp((long) Math.floor(minX) - MARGIN_PIXELS, viewportWidth);
        int x1 = clamp((long) Math.ceil(maxX) + MARGIN_PIXELS, viewportWidth);
        int y0 = clamp((long) Math.floor(minY) - MARGIN_PIXELS, viewportHeight);
        int y1 = clamp((long) Math.ceil(maxY) + MARGIN_PIXELS, viewportHeight);
        out[0] = x0;
        out[1] = y0;
        out[2] = x1 - x0;
        out[3] = y1 - y0;
        return true;
    }

    private static int clamp(long v, int size) {
        return (int) Math.max(0, Math.min(size, v));
    }

    /**
     * The parts of a {@code width x height} viewport around the rectangle {@code inner} ({x, y, width, height},
     * inside the viewport): below it, above it, to its left and to its right, without overlap.
     *
     * @param out room for 4 rectangles of {x, y, width, height}
     * @return how many of them have pixels
     */
    static int around(int[] inner, int width, int height, int[][] out) {
        int n = 0;
        int x0 = inner[0], y0 = inner[1], x1 = inner[0] + inner[2], y1 = inner[1] + inner[3];
        if (inner[2] <= 0 || inner[3] <= 0) {
            set(out[n++], 0, 0, width, height);
            return n;
        }
        if (y0 > 0) {
            set(out[n++], 0, 0, width, y0);
        }
        if (y1 < height) {
            set(out[n++], 0, y1, width, height - y1);
        }
        if (x0 > 0) {
            set(out[n++], 0, y0, x0, y1 - y0);
        }
        if (x1 < width) {
            set(out[n++], x1, y0, width - x1, y1 - y0);
        }
        return n;
    }

    private static void set(int[] rect, int x, int y, int w, int h) {
        rect[0] = x;
        rect[1] = y;
        rect[2] = w;
        rect[3] = h;
    }
}
