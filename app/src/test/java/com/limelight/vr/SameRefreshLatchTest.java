package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.limelight.vr.SameRefreshLatch.Plan;

import org.junit.Test;

public class SameRefreshLatchTest {
    private static final long REFRESH_NS = 1_000_000_000L / 60;
    private static final long T0 = 1_000_000_000_000L;

    @Test
    public void aFrameIsShownInTheRefreshItIsSentWhenTheSurfaceIsEmpty() {
        SameRefreshLatch latch = new SameRefreshLatch();
        for (int i = 0; i < 1000; i++) {
            assertEquals(Plan.SHOW_NOW, latch.plan(T0 + i * REFRESH_NS, false));
        }
    }

    @Test
    public void aFrameStillOnTheSurfaceIsDrawnFirstAndTheNextWaitsARefresh() {
        SameRefreshLatch latch = new SameRefreshLatch();
        assertEquals(Plan.SHOW_NOW, latch.plan(T0, false));
        // The frame sent at T0 came too late for that draw: it's latched at the start of the next ones
        assertEquals(Plan.SHOW_NEXT, latch.plan(T0 + REFRESH_NS, true));
        assertEquals(Plan.SHOW_NEXT, latch.plan(T0 + 2 * REFRESH_NS, true));
        // A refresh with nothing left on the surface: back in step
        assertEquals(Plan.SHOW_NOW, latch.plan(T0 + 3 * REFRESH_NS, false));
    }

    @Test
    public void oneFrameIsSkippedToCatchUpWhenNoGapComes() {
        SameRefreshLatch latch = new SameRefreshLatch();
        long t = T0;
        for (int i = 1; i < SameRefreshLatch.CATCH_UP_AFTER_REFRESHES; i++) {
            assertEquals("refresh " + i, Plan.SHOW_NEXT, latch.plan(t += REFRESH_NS, true));
        }
        assertEquals(Plan.CATCH_UP, latch.plan(t += REFRESH_NS, true));
        // Caught up: the surface is empty at the next draw
        assertEquals(Plan.SHOW_NOW, latch.plan(t += REFRESH_NS, false));
        // If it wasn't (the frame missed again), the count starts over
        assertEquals(Plan.SHOW_NEXT, latch.plan(t + REFRESH_NS, true));
    }

    @Test
    public void repeatedMissesPauseShowingAtOnceLongerEachTime() {
        SameRefreshLatch latch = new SameRefreshLatch();
        long t = T0;
        assertFalse(latch.missed(t));
        assertFalse(latch.missed(t += 1_000_000_000L));
        assertTrue(latch.missed(t += 1_000_000_000L));
        assertTrue(latch.paused(t));
        assertEquals(Plan.SHOW_NEXT, latch.plan(t + REFRESH_NS, false));
        assertEquals(Plan.SHOW_NEXT, latch.plan(t + 2 * REFRESH_NS, true));
        assertTrue(latch.paused(t + SameRefreshLatch.FIRST_PAUSE_NS - 1));

        t += SameRefreshLatch.FIRST_PAUSE_NS;
        assertFalse(latch.paused(t));
        assertEquals(Plan.SHOW_NOW, latch.plan(t, false));

        // The second pause is twice as long
        assertFalse(latch.missed(t));
        assertFalse(latch.missed(t));
        assertTrue(latch.missed(t));
        assertTrue(latch.paused(t + 2 * SameRefreshLatch.FIRST_PAUSE_NS - 1));
        assertFalse(latch.paused(t + 2 * SameRefreshLatch.FIRST_PAUSE_NS));
    }

    @Test
    public void missesFarApartDoNotPause() {
        SameRefreshLatch latch = new SameRefreshLatch();
        long t = T0;
        for (int i = 0; i < 20; i++) {
            assertFalse(latch.missed(t));
            t += SameRefreshLatch.MISS_WINDOW_NS / 2 + 1;
        }
        assertFalse(latch.paused(t));
    }

    @Test
    public void theWaitIsAFractionOfARefresh() {
        assertEquals(REFRESH_NS / SameRefreshLatch.WAIT_DIVISOR, SameRefreshLatch.waitNanos(REFRESH_NS));
        assertTrue(SameRefreshLatch.waitNanos(REFRESH_NS) < 5_000_000L);
    }
}
