package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The one line on Today, the crash file behind it, and the report: when each speaks, and what it never says. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NoticeTest {

    private static final long D = Notice.DAY, NOW = 1000 * D;

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void theWorstAlarmProblemSpeaksFirst() {
        assertEquals(Notice.NOTIFY, Notice.alarmProblem(false, false, false));
        assertEquals(Notice.EXACT, Notice.alarmProblem(true, false, false));
        assertEquals(Notice.BATTERY, Notice.alarmProblem(true, true, false));
        assertEquals(Notice.NONE, Notice.alarmProblem(true, true, true));
    }

    @Test public void theBackupLineWaitsForARosterWorthKeeping() {
        assertEquals("a roster and no copy", Notice.BACKUP, Notice.backup(NOW, NOW - 5 * D, 15, false, 0, 0));
        assertEquals("the first days are left alone", Notice.NONE, Notice.backup(NOW, NOW - D, 15, false, 0, 0));
        assertEquals("nothing to lose yet", Notice.NONE, Notice.backup(NOW, NOW - 5 * D, 2, false, 0, 0));
        assertEquals("a copy by hand this month", Notice.NONE, Notice.backup(NOW, NOW - 90 * D, 15, false, NOW - 9 * D, 0));
        assertEquals("put away", Notice.NONE, Notice.backup(NOW, NOW - 5 * D, 15, false, 0, NOW + D));
        assertEquals("weekly and working", Notice.NONE, Notice.backup(NOW, NOW - 90 * D, 15, true, NOW - 7 * D, 0));
        assertEquals("weekly and stopped", Notice.BACKUP_STALLED, Notice.backup(NOW, NOW - 90 * D, 15, true, NOW - 30 * D, 0));
    }

    @Test public void aCrashIsKeptWithoutItsMessageAndSaidOnce() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertNull("no crash, no file", CrashLog.last(a));
        CrashLog.write(a, new IllegalStateException("مستشفى النور", new RuntimeException("سر")), NOW);
        String s = CrashLog.last(a);
        assertTrue(s, s.contains("IllegalStateException") && s.contains("caused by java.lang.RuntimeException"));
        assertFalse("a message can quote his data: " + s, s.contains("النور") || s.contains("سر"));
        assertTrue(CrashLog.unseen(a, a.sp));
        CrashLog.markSeen(a, a.sp);
        assertFalse("said once", CrashLog.unseen(a, a.sp));
    }

    @Test public void theReportCarriesThePhoneAndNothingOfTheRoster() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "مستشفى النور").commit();
        a.hidsC = null;
        String r = Report.text(a);
        Report.open(a);
        assertEquals("one tap goes to the group", Report.GROUP,
                org.robolectric.Shadows.shadowOf(a).getNextStartedActivity().getDataString());
        assertTrue(r, r.contains(a.ver()) && r.contains("exact alarms"));
        assertFalse("no hospital in it: " + r, r.contains("النور"));
    }
}
