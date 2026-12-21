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
 * DeepSeek's finding 2: a note on a hospital whose id is 10 or more was written under the roster file's own key,
 * which is one character - "a" for 10 - and read back under the number, so the note was never found and the report
 * printed that day blank.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NoteTenthHospitalTest {

    @Test public void aNoteOnTheTenthHospitalReachesTheReport() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        // the tenth hospital, and one below it, so the two key shapes are both exercised
        a.sp.edit().putString("hids", "0,a").putString("ha", "المستشفى العاشر").putInt("htu_a", 12).commit();
        a.hidsC = null;
        Calendar d = AbsentPayTest.day(a, 1);
        a.db().putRaw("d_" + MainActivity.key(d), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, 10, 0, 0}})));
        a.db().setNote(MainActivity.key(d), 0, 10, "ملاحظة على العاشر");
        // and one shift at the first hospital on the next day, so the one-character key is checked too
        Calendar d2 = (Calendar) d.clone();
        d2.add(Calendar.DAY_OF_MONTH, 1);
        a.db().putRaw("d_" + MainActivity.key(d2), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        a.db().setNote(MainActivity.key(d2), 0, 0, "ملاحظة على الأول");
        assertEquals("the note is stored and read back for the tenth hospital", "ملاحظة على العاشر",
                a.db().getNote(MainActivity.key(d), 0, 10));
        Extras.St s = new Extras(a).stats();
        boolean tenth = false, first = false;
        for (String[] rec : s.all) {
            if (rec.length < 5) continue;
            if ("ملاحظة على العاشر".equals(rec[4])) tenth = true;
            if ("ملاحظة على الأول".equals(rec[4])) first = true;
        }
        assertTrue("the tenth hospital's note is in the report's rows", tenth);
        assertTrue("and so is the first hospital's", first);
    }
}
