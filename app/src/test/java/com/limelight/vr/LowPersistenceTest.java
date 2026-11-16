package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LowPersistenceTest {
    private static final long HZ_120 = 1_000_000_000L / 120;
    private static final long HZ_60 = 1_000_000_000L / 60;

    @Test
    public void everyRefreshIsLitWhenItIsOffOrTheDisplayIsSlow() {
        LowPersistence lp = new LowPersistence();
        for (int i = 0; i < 10; i++) {
            assertTrue(lp.next(false, HZ_120, true));
            assertTrue(lp.next(true, HZ_60, true));
            assertTrue(lp.next(true, 1_000_000_000L / 96, true));
        }
        assertFalse(lp.isActive());
    }

    @Test
    public void at120HzLitAndBlackRefreshesAlternate() {
        LowPersistence lp = new LowPersistence();
        boolean last = true;
        int lit = 0;
        for (int i = 0; i < 100; i++) {
            // New frames on the lit refreshes, so nothing shifts
            boolean now = lp.next(true, HZ_120, !last);
            assertEquals(!last, now);
            last = now;
            lit += now ? 1 : 0;
        }
        assertTrue(lp.isActive());
        assertEquals(50, lit);
        assertEquals(0, lp.shifts());
    }

    @Test
    public void theFirstRefreshAfterItStartsIsBlack() {
        // The refresh before was lit, so starting with a lit one would show two in a row: a flash
        LowPersistence lp = new LowPersistence();
        assertTrue(lp.next(true, HZ_60, false));
        assertFalse(lp.next(true, HZ_120, false));
        assertTrue(lp.next(true, HZ_120, false));
    }

    @Test
    public void aMeasuredRefreshNearTheLimitDoesNotToggleIt() {
        LowPersistence lp = new LowPersistence();
        lp.next(true, 1_000_000_000L / 100, false);
        assertTrue(lp.isActive());
        lp.next(true, 1_000_000_000L / 95, false);
        assertTrue(lp.isActive());
        lp.next(true, 1_000_000_000L / 85, false);
        assertFalse(lp.isActive());
        // It doesn't come back at 95 Hz
        lp.next(true, 1_000_000_000L / 95, false);
        assertFalse(lp.isActive());
    }

    @Test
    public void framesThatArriveOnBlackRefreshesShiftThePatternOnce() {
        LowPersistence lp = new LowPersistence();
        boolean frameDue = false;
        boolean last = true;
        int doubleBlack = 0, doubleLit = 0, framesOnLit = 0, framesOnBlack = 0;
        for (int i = 0; i < 4 * LowPersistence.PHASE_WINDOW; i++) {
            // A 60 fps stream: a new frame every other refresh, starting on a black one
            frameDue = !frameDue;
            boolean now = lp.next(true, HZ_120, frameDue);
            doubleBlack += !now && !last && i > 0 ? 1 : 0;
            doubleLit += now && last ? 1 : 0;
            if (i >= 2 * LowPersistence.PHASE_WINDOW && frameDue) {
                framesOnLit += now ? 1 : 0;
                framesOnBlack += now ? 0 : 1;
            }
            last = now;
        }
        assertEquals(1, lp.shifts());
        assertEquals(1, doubleBlack);
        assertEquals(0, doubleLit);
        assertEquals(0, framesOnBlack);
        assertEquals(LowPersistence.PHASE_WINDOW, framesOnLit);
    }

    @Test
    public void framesOnEveryRefreshOrOnLitOnesShiftNothing() {
        LowPersistence lp = new LowPersistence();
        for (int i = 0; i < 4 * LowPersistence.PHASE_WINDOW; i++) {
            lp.next(true, HZ_120, true);
        }
        assertEquals(0, lp.shifts());
        // A still desktop: a few frames, all on black refreshes, aren't enough to judge
        lp = new LowPersistence();
        for (int i = 0; i < 4 * LowPersistence.PHASE_WINDOW; i++) {
            lp.next(true, HZ_120, i % 48 == 0);
        }
        assertEquals(0, lp.shifts());
    }

    @Test
    public void theViewAsksForARefreshRateFastEnough() {
        assertEquals(RefreshRate.HIGHEST, LowPersistence.refreshRateFor(60));
        assertEquals(RefreshRate.HIGHEST, LowPersistence.refreshRateFor(96));
        assertEquals(RefreshRate.HIGHEST, LowPersistence.refreshRateFor(RefreshRate.HIGHEST));
        assertEquals(120, LowPersistence.refreshRateFor(120));
        assertTrue(LowPersistence.isFastEnough(119.88f));
        assertFalse(LowPersistence.isFastEnough(96f));
        assertFalse(LowPersistence.isFastEnough(60f));
    }
}
