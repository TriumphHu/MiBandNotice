package dev.xiaomiband.wechatrelay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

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

    @Test
    public void separateWindowsSkipLunchBreak() {
        List<RelaySchedule.Window> windows = List.of(
                new RelaySchedule.Window(9 * 60, 12 * 60),
                new RelaySchedule.Window(14 * 60, 18 * 60));

        assertFalse(RelaySchedule.isWithinAnyWindow(8 * 60 + 59, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(9 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(11 * 60 + 59, windows));
        assertFalse(RelaySchedule.isWithinAnyWindow(12 * 60, windows));
        assertFalse(RelaySchedule.isWithinAnyWindow(13 * 60 + 59, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(14 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(17 * 60 + 59, windows));
        assertFalse(RelaySchedule.isWithinAnyWindow(18 * 60, windows));
    }

    @Test
    public void windowsCanCombineDaytimeAndOvernight() {
        List<RelaySchedule.Window> windows = List.of(
                new RelaySchedule.Window(22 * 60, 7 * 60),
                new RelaySchedule.Window(9 * 60, 12 * 60));

        assertTrue(RelaySchedule.isWithinAnyWindow(0, windows));
        assertFalse(RelaySchedule.isWithinAnyWindow(7 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(10 * 60, windows));
        assertFalse(RelaySchedule.isWithinAnyWindow(12 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(22 * 60, windows));
    }

    @Test
    public void overlappingAndAdjacentWindowsFormContinuousCoverage() {
        List<RelaySchedule.Window> windows = List.of(
                new RelaySchedule.Window(9 * 60, 12 * 60),
                new RelaySchedule.Window(11 * 60, 14 * 60),
                new RelaySchedule.Window(14 * 60, 18 * 60));

        assertTrue(RelaySchedule.isWithinAnyWindow(11 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(12 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(14 * 60, windows));
        assertFalse(RelaySchedule.isWithinAnyWindow(18 * 60, windows));
    }

    @Test
    public void emptyWindowListDoesNotMatch() {
        assertFalse(RelaySchedule.isWithinAnyWindow(0, List.of()));
        assertFalse(RelaySchedule.isWithinAnyWindow(12 * 60, List.of()));
        assertFalse(RelaySchedule.isWithinAnyWindow(23 * 60 + 59, List.of()));
    }

    @Test
    public void anyAllDayWindowAllowsAllDay() {
        List<RelaySchedule.Window> windows = List.of(
                new RelaySchedule.Window(9 * 60, 12 * 60),
                new RelaySchedule.Window(22 * 60, 22 * 60));

        assertTrue(RelaySchedule.isWithinAnyWindow(0, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(15 * 60, windows));
        assertTrue(RelaySchedule.isWithinAnyWindow(23 * 60 + 59, windows));
    }

    @Test
    public void serializedWindowsPreserveValuesAndOrder() {
        List<RelaySchedule.Window> windows = List.of(
                new RelaySchedule.Window(540, 720),
                new RelaySchedule.Window(840, 1080),
                new RelaySchedule.Window(1320, 420),
                new RelaySchedule.Window(0, 1439));

        String encoded = RelaySchedule.serializeWindows(windows);
        assertEquals("540,720;840,1080;1320,420;0,1439", encoded);
        List<RelaySchedule.Window> restored = RelaySchedule.parseWindows(encoded, 1, 2);
        assertEquals(windows.size(), restored.size());
        for (int i = 0; i < windows.size(); i++) {
            assertEquals(windows.get(i).startMinute, restored.get(i).startMinute);
            assertEquals(windows.get(i).endMinute, restored.get(i).endMinute);
        }
    }

    @Test
    public void missingWindowListUsesLegacyTimes() {
        List<RelaySchedule.Window> windows = RelaySchedule.parseWindows(null, 510, 1065);

        assertEquals(1, windows.size());
        assertEquals(510, windows.get(0).startMinute);
        assertEquals(1065, windows.get(0).endMinute);
    }

    @Test
    public void explicitEmptyListDoesNotRestoreLegacyWindow() {
        assertTrue(RelaySchedule.parseWindows("", 540, 1080).isEmpty());
        assertEquals("", RelaySchedule.serializeWindows(List.of()));
    }

    @Test
    public void parserSkipsMalformedAndOutOfRangeWindows() {
        String encoded = "540,720;bad;720;1,2,3;abc,4;-1,5;0,-1;0,1440;1440,0;"
                + "540,;,720;;840,1080";

        List<RelaySchedule.Window> windows = RelaySchedule.parseWindows(encoded, 1, 2);
        assertEquals(2, windows.size());
        assertEquals(540, windows.get(0).startMinute);
        assertEquals(720, windows.get(0).endMinute);
        assertEquals(840, windows.get(1).startMinute);
        assertEquals(1080, windows.get(1).endMinute);
    }

    @Test
    public void whollyInvalidListDoesNotRestoreLegacyWindow() {
        assertTrue(RelaySchedule.parseWindows("bad;1440,0", 540, 1080).isEmpty());
    }
}
