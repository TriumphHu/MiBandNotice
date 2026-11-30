package dev.xiaomiband.wechatrelay;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class RelayScheduleTest {
    @Test
    public void daytimeWindowIncludesStartAndExcludesEnd() {
        assertFalse(RelaySchedule.isWithinWindow(8 * 60 + 59, 9 * 60, 18 * 60));
        assertTrue(RelaySchedule.isWithinWindow(9 * 60, 9 * 60, 18 * 60));
        assertTrue(RelaySchedule.isWithinWindow(12 * 60, 9 * 60, 18 * 60));
        assertTrue(RelaySchedule.isWithinWindow(17 * 60 + 59, 9 * 60, 18 * 60));
        assertFalse(RelaySchedule.isWithinWindow(18 * 60, 9 * 60, 18 * 60));
    }

    @Test
    public void overnightWindowAllowsBothSidesOfMidnight() {
        assertFalse(RelaySchedule.isWithinWindow(21 * 60 + 59, 22 * 60, 7 * 60));
        assertTrue(RelaySchedule.isWithinWindow(22 * 60, 22 * 60, 7 * 60));
        assertTrue(RelaySchedule.isWithinWindow(23 * 60 + 59, 22 * 60, 7 * 60));
        assertTrue(RelaySchedule.isWithinWindow(0, 22 * 60, 7 * 60));
        assertTrue(RelaySchedule.isWithinWindow(6 * 60 + 59, 22 * 60, 7 * 60));
        assertFalse(RelaySchedule.isWithinWindow(7 * 60, 22 * 60, 7 * 60));
        assertFalse(RelaySchedule.isWithinWindow(12 * 60, 22 * 60, 7 * 60));
    }

    @Test
    public void windowCanEndAtMidnight() {
        assertTrue(RelaySchedule.isWithinWindow(23 * 60 + 59, 20 * 60, 0));
        assertFalse(RelaySchedule.isWithinWindow(0, 20 * 60, 0));
        assertFalse(RelaySchedule.isWithinWindow(12 * 60, 20 * 60, 0));
    }

    @Test
    public void windowCanStartAtMidnight() {
        assertTrue(RelaySchedule.isWithinWindow(0, 0, 7 * 60));
        assertTrue(RelaySchedule.isWithinWindow(6 * 60 + 59, 0, 7 * 60));
        assertFalse(RelaySchedule.isWithinWindow(7 * 60, 0, 7 * 60));
        assertFalse(RelaySchedule.isWithinWindow(23 * 60 + 59, 0, 7 * 60));
    }

    @Test
    public void equalStartAndEndAllowsAllDay() {
        for (int minute = 0; minute < 24 * 60; minute++) {
            assertTrue(RelaySchedule.isWithinWindow(minute, 9 * 60, 9 * 60));
        }
    }
}
