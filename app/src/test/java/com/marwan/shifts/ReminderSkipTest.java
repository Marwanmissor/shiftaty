package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The pre-shift alarm is booked up to 12 hours ahead. If the day changes in between, the alarm has to look
 * at the roster again: a shift marked إجازة or غياب, or deleted, must not ring.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReminderSkipTest {
    static List<int[]> l(int[]... xs) { return new ArrayList<>(Arrays.asList(xs)); }

    @Test public void aShiftMarkedLeaveOrAbsentAfterTheAlarmStaysSilent() {
        assertTrue(Reminder.skipAlarm(l(new int[]{0, 0, ShiftStore.ST_LEAVE}), 0, 0));
        assertTrue(Reminder.skipAlarm(l(new int[]{2, 0, ShiftStore.ST_ABSENT}), 2, 0));
        assertTrue(Reminder.skipAlarm(l(new int[]{8, 1, ShiftStore.ST_LEAVE}), 8, 1));
    }

    @Test public void aNormalShiftStillReminds() {
        assertFalse(Reminder.skipAlarm(l(new int[]{0, 0, 0}), 0, 0));
        assertFalse(Reminder.skipAlarm(l(new int[]{0, 0, ShiftStore.ST_EARLY}), 0, 0));
        assertFalse(Reminder.skipAlarm(l(new int[]{0, 0, ShiftStore.ST_LATE | ShiftStore.ST_DEDUCT}), 0, 0));
    }

    @Test public void aShiftRemovedFromTheDayStaysSilent() {
        assertTrue(Reminder.skipAlarm(l(new int[]{1, 0, 0}), 0, 0));       // that kind is gone
        assertTrue(Reminder.skipAlarm(l(new int[]{0, 1, 0}), 0, 0));       // same kind, other hospital
        assertTrue(Reminder.skipAlarm(new ArrayList<int[]>(), 0, 0));
    }
}
