package com.marwan.shifts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The alarm signature decides whether a save has to re-book the alarms. It used to be built from map.toString(),
 * which prints each int[] as an identity hash, so two runs over the same shifts never matched: every save re-booked
 * every alarm. The signature is built from the values now, and these are the three things it has to get right.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmSigTest {

    static Map<String, List<int[]>> map(int code) {
        Map<String, List<int[]>> m = new HashMap<>();
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{code, 0, 0, 0});
        m.put("2026-12-20", l);
        return m;
    }

    @Test public void theSameShiftsSignTheSame() {
        assertEquals("a second read of the same shifts must match the first, or every save re-books",
                Reminder.alarmSig(new int[]{720}, map(1)), Reminder.alarmSig(new int[]{720}, map(1)));
    }

    @Test public void aDifferentShiftSignsDifferently() {
        assertNotEquals(Reminder.alarmSig(new int[]{720}, map(1)), Reminder.alarmSig(new int[]{720}, map(2)));
    }

    @Test public void aDifferentLeadSignsDifferently() {
        // the lead is part of the signature even though it is not part of the alarm's name: a new lead re-books,
        // and the same lead does not
        assertNotEquals(Reminder.alarmSig(new int[]{720}, map(1)), Reminder.alarmSig(new int[]{60}, map(1)));
        assertEquals(Reminder.alarmSig(new int[]{60}, map(1)), Reminder.alarmSig(new int[]{60}, map(1)));
    }
}
