package local.bravia.keyremap;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static local.bravia.keyremap.VideoKeyFilter.Decision.CONSUME;
import static local.bravia.keyremap.VideoKeyFilter.Decision.LAUNCH;
import static local.bravia.keyremap.VideoKeyFilter.Decision.PASS;

public class VideoKeyFilterTest {
    private final VideoKeyFilter filter = new VideoKeyFilter();

    @Test
    public void onlySonyVideoKeyMatches() {
        assertTrue(VideoKeyFilter.matches(203, 595, false, false));
        assertFalse(VideoKeyFilter.matches(165, 358, false, false));
        assertFalse(VideoKeyFilter.matches(203, 358, false, false));
        assertFalse(VideoKeyFilter.matches(165, 595, false, false));
        assertFalse(VideoKeyFilter.matches(203, 595, true, false));
        assertFalse(VideoKeyFilter.matches(203, 595, false, true));
        assertFalse(VideoKeyFilter.matches(23, 0, false, false));
    }

    @Test
    public void enabledPressLaunchesOnceAndConsumesRepeatsAndRelease() {
        assertEquals(LAUNCH, filter.handle(2, 0, 0, false, true, 1000));
        assertEquals(CONSUME, filter.handle(2, 0, 1, false, true, 1500));
        assertEquals(CONSUME, filter.handle(2, 0, 2, false, true, 2500));
        assertEquals(CONSUME, filter.handle(2, 1, 0, false, true, 2600));
    }

    @Test
    public void rapidPressesExtendQuietInterval() {
        assertEquals(LAUNCH, filter.handle(2, 0, 0, false, true, 1000));
        assertEquals(CONSUME, filter.handle(2, 1, 0, false, true, 1100));
        assertEquals(CONSUME, filter.handle(2, 0, 0, false, true, 1800));
        assertEquals(CONSUME, filter.handle(2, 1, 0, false, true, 1850));
        assertEquals(LAUNCH, filter.handle(2, 0, 0, false, true, 2650));
    }

    @Test
    public void pausedPressPassesThroughEvenIfEnabledWhileHeld() {
        assertEquals(PASS, filter.handle(2, 0, 0, false, false, 1000));
        assertEquals(PASS, filter.handle(2, 0, 1, false, true, 1200));
        assertEquals(PASS, filter.handle(2, 1, 0, false, true, 1300));
        assertEquals(LAUNCH, filter.handle(2, 0, 0, false, true, 1400));
    }

    @Test
    public void mappedPressStaysConsumedIfPausedWhileHeld() {
        assertEquals(LAUNCH, filter.handle(2, 0, 0, false, true, 1000));
        assertEquals(CONSUME, filter.handle(2, 1, 0, false, false, 1100));
        assertEquals(PASS, filter.handle(2, 0, 0, false, false, 2000));
        assertEquals(PASS, filter.handle(2, 1, 0, false, false, 2100));
    }

    @Test
    public void firstRepeatAndCanceledDownAreConsumedWithoutLaunch() {
        assertEquals(CONSUME, filter.handle(2, 0, 1, false, true, 1000));
        assertEquals(CONSUME, filter.handle(2, 1, 0, false, true, 1100));
        assertEquals(CONSUME, filter.handle(2, 0, 0, true, true, 2000));
    }

    @Test
    public void heldDecisionsArePerDeviceAndResetOnReconnect() {
        assertEquals(PASS, filter.handle(2, 0, 0, false, false, 1000));
        assertEquals(LAUNCH, filter.handle(3, 0, 0, false, true, 1100));
        assertEquals(PASS, filter.handle(2, 1, 0, false, true, 1200));
        filter.reset();
        assertEquals(LAUNCH, filter.handle(3, 0, 0, false, true, 1200));
    }
}
