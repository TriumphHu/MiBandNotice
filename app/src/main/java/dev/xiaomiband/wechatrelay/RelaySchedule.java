package dev.xiaomiband.wechatrelay;

final class RelaySchedule {
    static final int DEFAULT_START_MINUTE = 9 * 60;
    static final int DEFAULT_END_MINUTE = 18 * 60;

    private RelaySchedule() {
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
