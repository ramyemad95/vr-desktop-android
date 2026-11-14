package com.limelight.vr;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Simulates a 60 FPS stream shown on a 60 Hz screen: frames leave the decoder with jitter and, at each refresh,
 * the screen shows a new frame or repeats the last one.
 */
public class FramePacerTest {
    private static final long FRAME_NS = 1_000_000_000L / 60;
    private static final long BASE_NS = 1_000_000_000_000L;
    private static final long WARM_UP_NS = 3_000_000_000L;

    private static final class Result implements FramePacer.Output {
        int refreshes, repeats, dropped, maxHeld;
        final List<Integer> shown = new ArrayList<>();
        final Set<Integer> released = new HashSet<>();
        boolean counting;
        int shownThisRefresh;

        @Override
        public void show(int index) {
            assertTrue("released twice: " + index, released.add(index));
            shown.add(index);
            shownThisRefresh++;
        }

        @Override
        public void drop(int index, boolean overflow) {
            assertTrue("released twice: " + index, released.add(index));
            if (counting) {
                dropped++;
            }
        }
    }

    /**
     * @param decodeDelayNs per-frame time from the frame's PC time to leaving the decoder
     * @param pacer null for no pacing: each frame is shown at the first refresh after it's decoded, the newest wins
     * @param refreshPhaseNs where the refreshes fall within a frame interval
     */
    private static Result simulate(long[] decodeDelayNs, FramePacer pacer, long refreshPhaseNs) {
        int frames = decodeDelayNs.length;
        long[] decodedNs = new long[frames];
        for (int i = 0; i < frames; i++) {
            decodedNs[i] = BASE_NS + i * FRAME_NS + decodeDelayNs[i];
            if (i > 0) {
                // The decoder outputs frames in order
                decodedNs[i] = Math.max(decodedNs[i], decodedNs[i - 1] + 500_000);
            }
        }
        Result r = new Result();
        if (pacer != null) {
            pacer.setOutput(r);
        }
        int next = 0;
        long end = decodedNs[frames - 1];
        for (long t = BASE_NS + refreshPhaseNs; t < end; t += FRAME_NS) {
            r.counting = t - BASE_NS >= WARM_UP_NS;
            r.shownThisRefresh = 0;
            int decodedNow = 0;
            while (next < frames && decodedNs[next] <= t) {
                if (pacer != null) {
                    pacer.onFrameDecoded(next, next * FRAME_NS / 1000, decodedNs[next]);
                }
                next++;
                decodedNow++;
            }
            if (pacer != null) {
                pacer.onRefresh(t, FRAME_NS);
                r.maxHeld = Math.max(r.maxHeld, pacer.heldFrames());
            }
            else if (decodedNow > 0) {
                r.shownThisRefresh = 1;
                if (r.counting) {
                    r.dropped += decodedNow - 1;
                }
            }
            if (r.counting) {
                r.refreshes++;
                if (r.shownThisRefresh == 0) {
                    r.repeats++;
                }
            }
        }
        return r;
    }

    /** 20 ms from the PC to the decoder's output, ± {@code jitterNs}, plus optional late frames. */
    private static long[] delays(int frames, long jitterNs, int lateEvery, long lateNs) {
        Random random = new Random(7);
        long[] d = new long[frames];
        for (int i = 0; i < frames; i++) {
            d[i] = 20_000_000L + (long) ((random.nextDouble() * 2 - 1) * jitterNs);
            if (lateEvery > 0 && i % lateEvery == lateEvery / 2) {
                d[i] += lateNs;
            }
        }
        return d;
    }

    // Refreshes right where the frames nominally leave the decoder (20 ms after their PC time): the worst phase
    private static final long WORST_PHASE_NS = 20_000_000L % FRAME_NS;

    @Test
    public void withoutPacingSmallJitterRepeatsAndDropsFrames() {
        Result r = simulate(delays(1200, 4_000_000L, 0, 0), null, WORST_PHASE_NS);
        assertTrue("repeats " + r.repeats + " of " + r.refreshes, r.repeats > r.refreshes / 10);
        assertTrue(r.dropped > 0);
    }

    @Test
    public void oneFrameBufferAbsorbsJitterAtEveryPhase() {
        for (long phase = 0; phase < FRAME_NS; phase += FRAME_NS / 8) {
            Result r = simulate(delays(1200, 4_000_000L, 0, 0), new FramePacer(1, 60), phase);
            assertEquals("repeats at phase " + phase, 0, r.repeats);
            assertEquals("dropped at phase " + phase, 0, r.dropped);
        }
    }

    @Test
    public void oneFrameBufferAbsorbsFramesAlmostAFrameLateAtEveryPhase() {
        // Every 10th frame leaves the decoder 13 ms later than the others: within the 16.7 ms buffer wherever the
        // refreshes fall (sending frames at the nearest refresh left as little as 8.3 ms)
        for (long phase = 0; phase < FRAME_NS; phase += FRAME_NS / 16) {
            Result r = simulate(delays(1200, 500_000L, 10, 13_000_000L), new FramePacer(1, 60), phase);
            assertEquals("repeats at phase " + phase, 0, r.repeats);
            assertEquals("dropped at phase " + phase, 0, r.dropped);
        }
    }

    @Test
    public void dueTimesOnARefreshDoNotFlipBetweenRefreshes() {
        // Every frame is due right at a refresh, and the refreshes come up to 1.5 ms early or late
        FramePacer pacer = new FramePacer(1, 60);
        Result r = new Result();
        pacer.setOutput(r);
        r.counting = true;
        Random random = new Random(3);
        long delayNs = 5_000_000L;
        int repeats = 0;
        for (int i = 0; i < 1200; i++) {
            pacer.onFrameDecoded(i, i * FRAME_NS / 1000, BASE_NS + i * FRAME_NS + delayNs);
            long jitterNs = (long) ((random.nextDouble() * 2 - 1) * 1_500_000L);
            r.shownThisRefresh = 0;
            pacer.onRefresh(BASE_NS + i * FRAME_NS + delayNs + FRAME_NS + jitterNs, FRAME_NS);
            if (i > 2 && r.shownThisRefresh == 0) {
                repeats++;
            }
        }
        assertEquals(0, repeats);
        assertEquals(0, r.dropped);
    }

    @Test
    public void aFrameIsNotSentBeforeItIsDue() {
        FramePacer pacer = new FramePacer(1, 60);
        Result r = new Result();
        pacer.setOutput(r);
        long decodedNs = BASE_NS + 5_000_000L;
        pacer.onFrameDecoded(0, 0, decodedNs);
        // Due one frame after it was decoded: not at a refresh 6 ms before that, but at the next one
        assertTrue(!pacer.onRefresh(decodedNs + FRAME_NS - 6_000_000L, FRAME_NS));
        assertTrue(pacer.onRefresh(decodedNs + 2 * FRAME_NS - 6_000_000L, FRAME_NS));
    }

    @Test
    public void framesAreShownInOrderAndEveryBufferIsReturned() {
        Result r = simulate(delays(600, 4_000_000L, 50, 40_000_000L), new FramePacer(1, 60), WORST_PHASE_NS);
        for (int i = 1; i < r.shown.size(); i++) {
            assertTrue(r.shown.get(i) > r.shown.get(i - 1));
        }
        // Everything decoded before the last couple of frames was shown or dropped, never kept
        for (int i = 0; i < 590; i++) {
            assertTrue("frame " + i + " was never released", r.released.contains(i));
        }
    }

    @Test
    public void twoFrameBufferAbsorbsALateFrameThatOneFrameDoesNot() {
        long[] d = delays(1200, 1_000_000L, 120, 25_000_000L);
        Result one = simulate(d, new FramePacer(1, 60), WORST_PHASE_NS);
        Result two = simulate(d, new FramePacer(2, 60), WORST_PHASE_NS);
        assertTrue("1-frame buffer repeats " + one.repeats, one.repeats > 0);
        assertEquals(0, two.repeats);
        assertEquals(0, two.dropped);
    }

    @Test
    public void heldFramesStayBounded() {
        // The PC's timestamps run slow against the phone (the PC clock is 1% behind), so frames are decoded faster
        // than they're due; the pacer must drop instead of holding more and more of the decoder's buffers
        FramePacer pacer = new FramePacer(1, 60);
        Result r = new Result();
        pacer.setOutput(r);
        long t = BASE_NS;
        for (int i = 0; i < 2000; i++) {
            pacer.onFrameDecoded(i, (long) (i * FRAME_NS * 0.99 / 1000), t);
            pacer.onRefresh(t, FRAME_NS);
            assertTrue(pacer.heldFrames() <= 1 + FramePacer.MAX_EXTRA_FRAMES);
            t += FRAME_NS;
        }
    }

    @Test
    public void clearForgetsBuffersWithoutReleasingThem() {
        FramePacer pacer = new FramePacer(2, 60);
        Result r = new Result();
        pacer.setOutput(r);
        pacer.onFrameDecoded(1, 0, BASE_NS);
        pacer.onFrameDecoded(2, 16_667, BASE_NS + FRAME_NS);
        pacer.clear();
        assertEquals(0, pacer.heldFrames());
        assertEquals(0, r.released.size());
        assertTrue(!pacer.onRefresh(BASE_NS + 10 * FRAME_NS, FRAME_NS));
    }

    @Test
    public void autoGrowsToAbsorbLateFramesThatOneFrameDoesNot() {
        // Every 8th frame leaves the decoder 22 ms later than the others: more than one frame of buffer holds
        long[] d = delays(1800, 1_000_000L, 8, 22_000_000L);
        Result one = simulate(d, new FramePacer(1, 60), WORST_PHASE_NS);
        FramePacer auto = new FramePacer(FramePacer.AUTO, 60);
        Result adaptive = simulate(d, auto, WORST_PHASE_NS);
        assertTrue("1-frame buffer repeats " + one.repeats, one.repeats > 50);
        assertEquals(0, adaptive.repeats);
        assertEquals(0, adaptive.dropped);
        assertTrue("buffer " + auto.bufferNanos(), auto.bufferNanos() > FRAME_NS);
        assertTrue(auto.bufferNanos() <= FramePacer.MAX_BUFFER_FRAMES * FRAME_NS);
    }

    @Test
    public void autoShrinksOnASteadyConnectionWithoutStutter() {
        // Frames within ±1 ms: after it has shrunk (1 ms a second from one frame), the buffer is a few milliseconds
        FramePacer auto = new FramePacer(FramePacer.AUTO, 60);
        assertTrue(auto.isAuto());
        assertEquals(FRAME_NS, auto.bufferNanos());
        Result r = simulate(delays(1800, 1_000_000L, 0, 0), auto, WORST_PHASE_NS);
        assertTrue("buffer " + auto.bufferNanos(), auto.bufferNanos() < FRAME_NS / 2);
        assertTrue(auto.bufferNanos() >= FRAME_NS / FramePacer.AUTO_MIN_DIVISOR);
        // Shrinking moves the frames' due times across a refresh now and then: a few single repeats, no more
        assertTrue("repeats " + r.repeats, r.repeats <= 3);
        assertTrue("dropped " + r.dropped, r.dropped <= 3);
    }

    @Test
    public void autoIgnoresFramesOffThePcsRhythm() {
        // Every 4th frame is a picture Sunshine re-sent: it is stamped 1 ms after the frame before it, so it looks
        // most of a frame late. Counted, a quarter of the frames would call for more than one frame of buffer
        FramePacer auto = new FramePacer(FramePacer.AUTO, 60);
        Result r = new Result();
        auto.setOutput(r);
        long lastPcUs = 0;
        for (int i = 0; i < 1200; i++) {
            long now = BASE_NS + i * FRAME_NS + 5_000_000L;
            long pcUs = i % 4 == 3 ? lastPcUs + 1_000 : i * FRAME_NS / 1000;
            lastPcUs = pcUs;
            auto.onFrameDecoded(i, pcUs, now);
            auto.onRefresh(now + 1_000_000L, FRAME_NS);
        }
        assertTrue("buffer " + auto.bufferNanos(), auto.bufferNanos() <= FRAME_NS / 2);
    }

    @Test
    public void aFixedBufferNeverChanges() {
        FramePacer pacer = new FramePacer(1, 60);
        simulate(delays(600, 4_000_000L, 20, 40_000_000L), pacer, WORST_PHASE_NS);
        assertTrue(!pacer.isAuto());
        assertEquals(FRAME_NS, pacer.bufferNanos());
    }

    @Test
    public void bufferSetsTheDelay() {
        assertEquals(FRAME_NS, new FramePacer(1, 60).bufferNanos());
        assertEquals(2 * FRAME_NS, new FramePacer(2, 60).bufferNanos());
    }
}
