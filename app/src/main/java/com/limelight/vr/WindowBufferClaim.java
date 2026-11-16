package com.limelight.vr;

/**
 * Finds out how the graphics driver has to be asked for the window's next buffer, so that the VR renderer can take
 * that wait before it picks the video frame and the head pose for a refresh, not after.
 *
 * <p>The window has a few buffers and the renderer draws faster than the screen shows them, so once per refresh
 * the driver waits for a buffer to come free. Some of the time it waits inside {@code eglSwapBuffers}, between two
 * draws, which is harmless. The rest of the time (whole streams: 12 ms of every 16.7 ms refresh on a Galaxy S22
 * Ultra) it waits at the first command that draws to the window, which used to come after the frame and the pose
 * were picked: both were then that much older on screen. The renderer now clears the window first thing in a draw
 * to take the wait there. If the driver puts the clear off and still waits later in the draw, this class notices
 * and has the renderer flush after the clear as well.</p>
 *
 * <p>GL thread only.</p>
 */
final class WindowBufferClaim {
    /** Draws looked at before deciding. */
    static final int WINDOW = 120;
    /** A wait at the start of a draw longer than this fraction of a refresh counts as the driver's wait. */
    static final int CLAIM_WAIT_DIVISOR = 4;
    /** Drawing the eyes for longer than this fraction of a refresh means the driver waited there. */
    static final int RENDER_WAIT_DIVISOR = 2;

    private int draws;
    private int waitedAtClaim;
    private int waitedInRender;
    private boolean flush;

    /** Whether the renderer flushes after the clear at the start of a draw. */
    boolean flush() {
        return flush;
    }

    /**
     * Once per draw.
     *
     * @param claimNs  how long the clear at the start of the draw took
     * @param renderNs how long drawing the eyes took
     * @return whether flushing was switched on just now
     */
    boolean sample(long claimNs, long renderNs, long refreshNs) {
        if (flush) {
            return false;
        }
        draws++;
        if (claimNs > refreshNs / CLAIM_WAIT_DIVISOR) {
            waitedAtClaim++;
        }
        if (renderNs > refreshNs / RENDER_WAIT_DIVISOR) {
            waitedInRender++;
        }
        if (draws < WINDOW) {
            return false;
        }
        // Most draws waited while drawing the eyes, and hardly any at the clear: the clear alone doesn't do it
        flush = waitedInRender > WINDOW / 2 && waitedAtClaim < WINDOW / 10;
        draws = 0;
        waitedAtClaim = 0;
        waitedInRender = 0;
        return flush;
    }
}
