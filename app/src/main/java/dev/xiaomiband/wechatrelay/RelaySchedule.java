package dev.xiaomiband.wechatrelay;

import java.util.ArrayList;
import java.util.List;

final class RelaySchedule {
    static final int DEFAULT_START_MINUTE = 9 * 60;
    static final int DEFAULT_END_MINUTE = 18 * 60;

    private RelaySchedule() {
    }

    static final class Window {
        int startMinute;
        int endMinute;

        Window(int startMinute, int endMinute) {
            this.startMinute = startMinute;
            this.endMinute = endMinute;
        }
    }

    static boolean isWithinAnyWindow(int minuteOfDay, List<Window> windows) {
        for (Window window : windows) {
            if (isWithinWindow(minuteOfDay, window.startMinute, window.endMinute)) {
                return true;
            }
        }
        return false;
    }

    static List<Window> parseWindows(String encoded, int legacyStartMinute, int legacyEndMinute) {
        List<Window> windows = new ArrayList<>();
        if (encoded == null) {
            windows.add(new Window(legacyStartMinute, legacyEndMinute));
            return windows;
        }
        for (String entry : encoded.split(";")) {
            String[] minutes = entry.split(",", -1);
            if (minutes.length != 2) {
                continue;
            }
            try {
                int start = Integer.parseInt(minutes[0]);
                int end = Integer.parseInt(minutes[1]);
                if (start >= 0 && start < 24 * 60 && end >= 0 && end < 24 * 60) {
                    windows.add(new Window(start, end));
                }
            } catch (NumberFormatException ignored) {
                // Ignore malformed persisted entries without allowing extra forwarding time.
            }
        }
        return windows;
    }

    static String serializeWindows(List<Window> windows) {
        StringBuilder encoded = new StringBuilder();
        for (Window window : windows) {
            if (encoded.length() > 0) {
                encoded.append(';');
            }
            encoded.append(window.startMinute).append(',').append(window.endMinute);
        }
        return encoded.toString();
    }

    static boolean isWithinWindow(int minuteOfDay, int startMinute, int endMinute) {
        if (startMinute == endMinute) {
            return true;
        }
        if (startMinute < endMinute) {
            return minuteOfDay >= startMinute && minuteOfDay < endMinute;
        }
        return minuteOfDay >= startMinute || minuteOfDay < endMinute;
    }
}
