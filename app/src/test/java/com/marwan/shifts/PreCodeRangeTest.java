package com.marwan.shifts;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A pre-shift alarm's code stays inside the range the notification ids use (the fifth review, item 2).
 *
 * The code was built from the day number, the kind, the record and the position: with thirty-six records the day
 * number ran it past two million, and two alarms a month apart could land on the same number.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PreCodeRangeTest {

    @Test public void theCodeStaysUnderTwoMillion() {
        long far = 4102444800000L;   // 2100-01-01, the far end of what a calendar can hold
        for (int rec = 0; rec < ShiftStore.MAX_IDS; rec++)
            for (int pos = 0; pos < DataLayer.MAX_LEADS; pos++) {
                int code = Reminder.preCode(far, 9, rec, pos);
                assertTrue("code for record " + rec + " position " + pos + " is " + code, code >= 0 && code < 2000000);
            }
    }

    @Test public void twoShiftsAMonthApartDoNotShareACode() {
        long a = 1797504000000L;                       // 2026-12-17 08:00 UTC
        long b = a + 31L * 24 * 3600000L;              // a month later
        for (int rec = 0; rec < ShiftStore.MAX_IDS; rec++)
            assertNotEquals("record " + rec, Reminder.preCode(a, 1, rec, 0), Reminder.preCode(b, 1, rec, 0));
    }
}
