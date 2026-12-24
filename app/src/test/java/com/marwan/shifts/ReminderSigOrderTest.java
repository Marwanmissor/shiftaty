package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * The alarm signature stands for alarms that are actually booked (the security review, 24 December).
 *
 * It used to be written before the booking loop. One booking that threw was swallowed, the signature was already
 * on disk, and the next save read it as "everything is booked" and booked nothing until the nine-day window rolled
 * over. It is written after the loop now, so a pass that did not finish leaves no signature behind and the next
 * save tries again.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReminderSigOrderTest {

    private static void oneShiftTomorrow(MainActivity a) {
        Calendar c = (Calendar) a.today().clone();
        c.add(Calendar.DAY_OF_MONTH, 1);
        String k = a.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
    }

    @Test public void aPassThatFinishedRecordsItsSignature() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.sp.edit().putString("leads", "720").remove("alarmSig").commit();
        oneShiftTomorrow(a);
        Reminder.reschedule(a, false);
        String sig = a.sp.getString("alarmSig", "");
        assertTrue("a finished pass records its signature", sig.length() > 0);
        String codes = a.sp.getString("pre_codes", "");
        assertTrue("and it booked the alarms that signature stands for: " + codes, codes.length() > 0);
    }

    /**
     * The signature and the codes it stands for are written by the same finished pass, so the two always agree: a
     * signature on disk with no codes beside it is the state the reorder removed. (A booking that throws cannot be
     * forced in this harness - Robolectric's alarm manager does not fail on schedule - so the failure path is the
     * reorder itself, read in Reminder.reschedule.)
     */
    @Test public void theSignatureAndItsCodesAreWrittenTogether() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.sp.edit().putString("leads", "720").remove("alarmSig").remove("pre_codes").commit();
        oneShiftTomorrow(a);
        Reminder.reschedule(a, false);
        boolean sig = a.sp.getString("alarmSig", "").length() > 0;
        boolean codes = a.sp.getString("pre_codes", "").length() > 0;
        assertEquals("a signature without its alarms is the broken state: sig=" + sig + " codes=" + codes,
                codes, sig);
    }
}
