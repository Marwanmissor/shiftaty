package com.marwan.shifts;

/**
 * When the two adhkar reminders fire: the same clock times every day, not counted from when he switches them on.
 *
 * His decision of 27 December: fixed hours, and the two that matter are the morning and the evening. Where the app
 * already holds that day's prayer times they are anchored to Fajr and to Asr, which is what the adhkar are tied to;
 * without them the two fixed hours stand. Nothing fires at night - no reminder before 05:00 or after 22:00, whatever
 * the setting says - so a Fajr that lands outside the window is moved to its edge instead of being dropped.
 */
final class AzkarTimes {
    private AzkarTimes() {}

    static final int MORNING = 0, EVENING = 1;
    /** The fixed hours, in minutes of the day, used when the day's prayer times are not known. */
    static final int MORNING_FIXED = 7 * 60, EVENING_FIXED = 18 * 60;
    /** The window a reminder may fire in: 05:00 up to and including 22:00. */
    static final int DAY_FROM = 5 * 60, DAY_TO = 22 * 60;

    /** The two slots in minutes of the day, from that day's Fajr and Asr as the app prints them ("HH:MM"), or null. */
    static int[] slots(String fajr, String asr) {
        int m = Prayer.min(fajr);
        int e = Prayer.min(asr);
        return new int[]{clamp(m >= 0 ? m : MORNING_FIXED), clamp(e >= 0 ? e : EVENING_FIXED)};
    }

    /** Inside the window, or on the nearest edge of it: a time at 03:40 is reminded at 05:00, never at night. */
    static int clamp(int minute) {
        if (minute < DAY_FROM) return DAY_FROM;
        if (minute > DAY_TO) return DAY_TO;
        return minute;
    }

    /** The next dhikr to show, so the same one is not sent twice running: the cursor walks the book and wraps. */
    static int next(int cursor, int count) {
        if (count <= 0) return 0;
        int c = cursor % count;
        if (c < 0) c += count;
        return c;
    }
}
