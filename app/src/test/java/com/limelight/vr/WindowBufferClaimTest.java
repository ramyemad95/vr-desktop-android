package com.limelight.vr;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WindowBufferClaimTest {
    private static final long REFRESH_NS = 1_000_000_000L / 60;
    private static final long MS = 1_000_000L;

    private static boolean run(WindowBufferClaim claim, int draws, long claimNs, long renderNs) {
        boolean switched = false;
        for (int i = 0; i < draws; i++) {
            switched |= claim.sample(claimNs, renderNs, REFRESH_NS);
        }
        return switched;
    }

    @Test
    public void aWaitAtTheClearNeedsNoFlush() {
        WindowBufferClaim claim = new WindowBufferClaim();
        assertFalse(run(claim, 10 * WindowBufferClaim.WINDOW, 12 * MS, 2 * MS));
        assertFalse(claim.flush());
    }

    @Test
    public void aWaitBetweenDrawsNeedsNoFlush() {
        // The driver waited in eglSwapBuffers: the clear and the eyes are both quick
        WindowBufferClaim claim = new WindowBufferClaim();
        assertFalse(run(claim, 10 * WindowBufferClaim.WINDOW, 100_000, 2 * MS));
        assertFalse(claim.flush());
    }

    @Test
    public void aWaitWhileTheEyesAreDrawnSwitchesFlushingOn() {
        WindowBufferClaim claim = new WindowBufferClaim();
        assertFalse(run(claim, WindowBufferClaim.WINDOW - 1, 100_000, 12 * MS));
        assertFalse(claim.flush());
        assertTrue(claim.sample(100_000, 12 * MS, REFRESH_NS));
        assertTrue(claim.flush());
        // Reported once, and it stays on
        assertFalse(run(claim, 5 * WindowBufferClaim.WINDOW, 12 * MS, 2 * MS));
        assertTrue(claim.flush());
    }

    @Test
    public void aFewSlowDrawsDoNotSwitchFlushingOn() {
        WindowBufferClaim claim = new WindowBufferClaim();
        for (int i = 0; i < 20 * WindowBufferClaim.WINDOW; i++) {
            assertFalse(claim.sample(100_000, i % 10 == 0 ? 12 * MS : 2 * MS, REFRESH_NS));
        }
        assertFalse(claim.flush());
    }
}
