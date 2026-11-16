package com.limelight.vr;

/**
 * AI 3D: glides from one depth map to the next instead of jumping. The PC sends between a few and 30 maps a second
 * (few while a game keeps its graphics card busy), and a jump in depth shows as the whole picture twitching
 * sideways. Each new map is reached over the time the maps arrive apart, at most {@link #MAX_RAMP_NANOS}, starting
 * from what is shown at that moment. With remapping, each map's depth levels are spread apart first (see
 * {@link #RANK_SHARE}). Plain Java: the renderer uploads what {@link #update} returns.
 */
final class DepthBlend {
    /** Longer than this and the depth would trail the picture more than the glide is worth. */
    static final long MAX_RAMP_NANOS = 120_000_000L;
    /** One refresh at 30 maps a second: nothing to glide over below this. */
    static final long MIN_RAMP_NANOS = 33_000_000L;

    /**
     * Remapping: how much of the mapping comes from the depth values' ranks (each depth level gets a share of the
     * range as large as the share of the picture at it) rather than from a straight stretch between the 2nd and
     * 98th percentile. Depth estimators squeeze most of a scene into a few levels when one part is very near (a car's
     * hood), which shows as a flat picture with one part in front; the ranks spread the scene's layers apart.
     */
    static final float RANK_SHARE = 0.5f;
    /** How far the remapping moves toward each new map's, so it doesn't pump with every map. */
    static final float REMAP_SMOOTHING = 0.25f;
    /** The stretch never spans fewer levels than this, so a nearly flat picture isn't blown up into fake depth. */
    static final float MIN_STRETCH_LEVELS = 16f;

    private DepthStream.Map target;
    /** The target map's depth as shown: remapped, or the PC's bytes. */
    private byte[] targetData;
    /** The smoothed remapping: the percentiles (lo below 0 before the first map) and the cumulative shares. */
    private float lo = -1f, hi;
    private final float[] cdf = new float[256];
    private byte[] from, shown;
    private long rampStartNanos, rampNanos, lastArrivalNanos;
    private boolean settled;

    /** Forgets everything, for a new GL context. */
    void reset() {
        target = null;
        targetData = null;
        from = null;
        shown = null;
        lo = -1f;
    }

    /** The size of what {@link #update} last returned. */
    int width() {
        return target != null ? target.width : 0;
    }

    int height() {
        return target != null ? target.height : 0;
    }

    /** As {@link #update(DepthStream.Map, long, long, boolean)} without remapping. */
    byte[] update(DepthStream.Map newest, long arrivalNanos, long nowNanos) {
        return update(newest, arrivalNanos, nowNanos, false);
    }

    /**
     * @param newest       the newest map from the PC, or null before the first
     * @param arrivalNanos when it arrived
     * @param nowNanos     this refresh
     * @param remap        spread each new map's depth levels apart; see {@link #RANK_SHARE}
     * @return the depth to show now ({@code width() * height()} bytes), or null if it is what was returned last time
     */
    byte[] update(DepthStream.Map newest, long arrivalNanos, long nowNanos, boolean remap) {
        if (newest == null) {
            return null;
        }
        if (newest != target) {
            boolean sameSize = target != null && target.width == newest.width && target.height == newest.height;
            targetData = remap ? remap(newest.data) : newest.data;
            if (!sameSize) {
                // The first map, or another size: nothing to glide from
                shown = targetData.clone();
                from = shown.clone();
                rampNanos = 0;
            }
            else {
                from = shown.clone();
                rampNanos = Math.max(MIN_RAMP_NANOS, Math.min(MAX_RAMP_NANOS, arrivalNanos - lastArrivalNanos));
            }
            target = newest;
            lastArrivalNanos = arrivalNanos;
            rampStartNanos = nowNanos;
            settled = false;
        }
        else if (settled) {
            return null;
        }
        float t = rampNanos <= 0 ? 1f : Math.max(0f, Math.min(1f, (nowNanos - rampStartNanos) / (float) rampNanos));
        byte[] to = targetData;
        for (int i = 0; i < shown.length; i++) {
            int a = from[i] & 0xFF;
            shown[i] = (byte) Math.round(a + ((to[i] & 0xFF) - a) * t);
        }
        settled = t >= 1f;
        return shown;
    }

    /** The map's depth levels spread apart, with the remapping smoothed over the maps before. */
    byte[] remap(byte[] data) {
        int[] histogram = new int[256];
        for (byte b : data) {
            histogram[b & 0xFF]++;
        }
        float n = Math.max(1, data.length);
        int low = -1, high = 0, sum = 0;
        float[] mapCdf = new float[256];
        for (int v = 0; v < 256; v++) {
            sum += histogram[v];
            mapCdf[v] = sum / n;
            if (low < 0 && mapCdf[v] >= 0.02f) {
                low = v;
            }
            if (high == 0 && mapCdf[v] >= 0.98f) {
                high = v;
            }
        }
        low = Math.max(0, low);
        if (lo < 0f) {
            lo = low;
            hi = high;
            System.arraycopy(mapCdf, 0, cdf, 0, 256);
        }
        else {
            lo += (low - lo) * REMAP_SMOOTHING;
            hi += (high - hi) * REMAP_SMOOTHING;
            for (int v = 0; v < 256; v++) {
                cdf[v] += (mapCdf[v] - cdf[v]) * REMAP_SMOOTHING;
            }
        }
        float range = Math.max(MIN_STRETCH_LEVELS, hi - lo);
        byte[] lut = new byte[256];
        for (int v = 0; v < 256; v++) {
            float stretched = Math.max(0f, Math.min(1f, (v - lo) / range));
            float value = (1f - RANK_SHARE) * stretched + RANK_SHARE * cdf[v];
            lut[v] = (byte) Math.round(255f * Math.max(0f, Math.min(1f, value)));
        }
        byte[] out = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            out[i] = lut[data[i] & 0xFF];
        }
        return out;
    }
}
