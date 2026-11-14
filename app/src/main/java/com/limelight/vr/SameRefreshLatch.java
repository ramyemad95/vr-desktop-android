package com.limelight.vr;

/**
 * Smooth video: decides, at each display refresh, whether the frame the pacer sends is shown in that same refresh.
 *
 * <p>The decoder's surface keeps only its newest frame, so the renderer used to send a frame only after it had
 * latched the one before, and latched the new one at the next refresh: every frame waited a whole refresh (16.7 ms
 * at 60 Hz) between leaving the pacer and being drawn. Sending first and latching right after, in the same draw,
 * removes that wait. The frame is normally on the surface by the time the decoder's release call returns; the
 * renderer waits for it for at most a fraction of a refresh ({@link #waitNanos}).</p>
 *
 * <p>When a frame isn't there in time it is shown at the next refresh, as before, and so are the frames after it
 * (each is sent only after the one before was latched). The first refresh with no frame to send puts the renderer
 * back in step for free; if none comes for {@link #CATCH_UP_AFTER_REFRESHES}, one frame is skipped to catch up.
 * A surface that is too slow again and again ({@link #MISSES_TO_PAUSE} times in {@link #MISS_WINDOW_NS}) pauses
 * all of this for a while, longer each time, so a phone where it doesn't work pays a few hitches, not a steady
 * stream of them.</p>
 *
 * <p>GL thread only.</p>
 */
final class SameRefreshLatch {
    enum Plan {
        /** Send the due frame, then latch and draw it in this refresh. */
        SHOW_NOW,
        /** A frame was latched at the start of this draw, or showing at once is paused: send the next one for the next refresh. */
        SHOW_NEXT,
        /** A frame was latched at the start of this draw; send the next one and draw that instead, to get back in step. */
        CATCH_UP
    }

    /** The renderer waits for a sent frame for at most this fraction of a refresh. */
    static final int WAIT_DIVISOR = 4;
    /** Refreshes shown one late in a row before a frame is skipped to catch up (2 s at 60 Hz). */
    static final int CATCH_UP_AFTER_REFRESHES = 120;
    /** This many frames that missed their refresh within the window pause showing at once. */
    static final int MISSES_TO_PAUSE = 3;
    static final long MISS_WINDOW_NS = 60_000_000_000L;
    /** The first pause; each further one is twice as long, up to the longest. */
    static final long FIRST_PAUSE_NS = 30_000_000_000L;
    static final long LONGEST_PAUSE_NS = 600_000_000_000L;

    private int lateInARow;
    private int misses;
    private long firstMissNs;
    private long pausedUntilNs = Long.MIN_VALUE;
    private long nextPauseNs = FIRST_PAUSE_NS;

    /** How long the renderer may wait for a frame it just sent, given the display's refresh. */
    static long waitNanos(long refreshNs) {
        return refreshNs / WAIT_DIVISOR;
    }

    /**
     * Once per draw, before the pacer is asked for a frame.
     *
     * @param latchedAtStart a frame was already on the surface at the start of this draw (sent at the last refresh)
     */
    Plan plan(long nowNs, boolean latchedAtStart) {
        if (!latchedAtStart) {
            lateInARow = 0;
            return nowNs < pausedUntilNs ? Plan.SHOW_NEXT : Plan.SHOW_NOW;
        }
        if (nowNs < pausedUntilNs) {
            return Plan.SHOW_NEXT;
        }
        if (++lateInARow >= CATCH_UP_AFTER_REFRESHES) {
            lateInARow = 0;
            return Plan.CATCH_UP;
        }
        return Plan.SHOW_NEXT;
    }

    /**
     * A frame sent for this refresh didn't reach the surface in time.
     *
     * @return whether showing at once is now paused
     */
    boolean missed(long nowNs) {
        if (misses == 0 || nowNs - firstMissNs > MISS_WINDOW_NS) {
            misses = 0;
            firstMissNs = nowNs;
        }
        if (++misses < MISSES_TO_PAUSE) {
            return false;
        }
        misses = 0;
        pausedUntilNs = nowNs + nextPauseNs;
        nextPauseNs = Math.min(nextPauseNs * 2, LONGEST_PAUSE_NS);
        return true;
    }

    /** Whether showing at once is paused at this time. */
    boolean paused(long nowNs) {
        return nowNs < pausedUntilNs;
    }
}
