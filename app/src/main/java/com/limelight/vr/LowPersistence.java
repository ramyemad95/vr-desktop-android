package com.limelight.vr;

/**
 * Low persistence: the picture is lit on every other display refresh and the screen is black in between, the way
 * OLED VR headsets remove the smear a held picture leaves when the head or the eyes move. An OLED pixel turns fully
 * off within the refresh, so the black refresh is really black.
 *
 * <p>It needs a fast display: at 120 Hz the picture flashes 60 times a second (as the Gear VR's did), at 60 Hz it
 * would flash 30 times a second, which flickers. So it only runs while the measured refresh is at least
 * {@link #MIN_HZ}; below that every refresh is lit, as without it. The picture is half as bright while it runs.</p>
 *
 * <p>The lit refreshes strictly alternate, so the brightness stays even. A 60 fps stream gives one new frame per
 * two refreshes; if those keep arriving on the black refreshes they would each wait a refresh to be seen, so the
 * pattern is shifted once by a refresh (two black ones in a row) to light the refreshes the frames arrive on.</p>
 *
 * <p>Plain Java, GL thread only.</p>
 */
final class LowPersistence {
    /** The slowest display refresh it runs at: half of it is how often the picture flashes. */
    static final int MIN_HZ = 100;
    /** It turns on at {@link #MIN_HZ} and off below this, so a measured refresh near the limit doesn't toggle it. */
    static final int OFF_BELOW_HZ = 90;
    /** How many refreshes the arrivals of new frames are counted over before the pattern may be shifted. */
    static final int PHASE_WINDOW = 240;
    /** The pattern is shifted when this many times more new frames arrived on black refreshes than on lit ones. */
    static final int PHASE_RATIO = 3;

    private boolean active;
    private boolean lit = true;
    private int refreshes, framesOnLit, framesOnBlack;
    private boolean shiftDue;
    private int shifts;

    /** The "Refresh rate" to ask the display for when the setting is on: the user's if it is fast enough, else the highest. */
    static int refreshRateFor(int settingHz) {
        return settingHz >= MIN_HZ ? settingHz : RefreshRate.HIGHEST;
    }

    /** Whether a display refresh rate is fast enough for it. */
    static boolean isFastEnough(float hz) {
        return hz >= MIN_HZ - 1;
    }

    /**
     * Once per display refresh, after the new video frames were latched.
     *
     * @param enabled      the setting
     * @param refreshNanos the display refresh the renderer measured
     * @param newFrame     whether a new video frame was latched at this refresh
     * @return whether this refresh shows the picture; false for a black one
     */
    boolean next(boolean enabled, long refreshNanos, boolean newFrame) {
        boolean fast = refreshNanos > 0 && refreshNanos <= 1_000_000_000L / (active ? OFF_BELOW_HZ : MIN_HZ);
        if (!enabled || !fast) {
            if (active) {
                active = false;
                reset();
            }
            return true;
        }
        if (!active) {
            active = true;
            reset();
            // The refresh before this one was lit
            lit = true;
        }
        lit = !lit;
        if (lit && shiftDue) {
            // Black twice in a row: a dim blink is less visible than the flash of two lit refreshes
            shiftDue = false;
            shifts++;
            lit = false;
        }
        if (newFrame) {
            if (lit) {
                framesOnLit++;
            }
            else {
                framesOnBlack++;
            }
        }
        if (++refreshes >= PHASE_WINDOW) {
            shiftDue = framesOnBlack >= PHASE_WINDOW / 8 && framesOnBlack > PHASE_RATIO * framesOnLit;
            refreshes = 0;
            framesOnLit = 0;
            framesOnBlack = 0;
        }
        return lit;
    }

    private void reset() {
        lit = true;
        refreshes = 0;
        framesOnLit = 0;
        framesOnBlack = 0;
        shiftDue = false;
    }

    /** Whether it is running: the setting is on and the display is fast enough. */
    boolean isActive() {
        return active;
    }

    /** How many times the pattern was shifted to the refreshes the frames arrive on. */
    int shifts() {
        return shifts;
    }
}
