package com.marwan.shifts;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Beta 1, item 2: the target becomes the count he typed, and every number he already has must read the same after
 * the upgrade. The fixtures here are the values an older install holds (hours targets under ht_ and htl_, with
 * their unit), and each expectation is worked out by hand, not by the code under test. Synthetic hospitals only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class Beta1CountingTest {

    static MainActivity install(String hids) {
        MainActivity a = ShotTest.open("ar", 1, false);
        a.sp.edit().clear().putString("hids", hids)
                .putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putString("h2", "مستشفى ج").putString("h3", "مستشفى د").commit();
        a.hidsC = null;
        return a;
    }

    static String period(MainActivity a) { return MainActivity.key(a.periodStart()); }

    /** Every hours target an older install can hold shows the same count after the upgrade as before it. */
    @Test public void olderHourTargetsReadAsTheSameCount() {
        // {stored hours, unit, the count the old screens showed as a fraction}
        int[][] cases = {{180, 12, 15, 1}, {204, 12, 17, 1}, {180, 18, 10, 1}, {216, 24, 9, 1},
                         {100, 12, 25, 3}, {150, 18, 25, 3}, {6, 12, 1, 2}, {0, 12, 0, 1}};
        for (int[] c : cases) {
            MainActivity a = install("0");
            a.sp.edit().putInt("htu_0", c[1]).putInt("htl_0", c[0]).commit();
            assertEquals(c[0] + " hours at " + c[1] + " (latest)", TargetCount.of(c[2], c[3]), a.target(0));
            a.sp.edit().remove("htl_0").putInt("ht_0_" + period(a), c[0]).commit();
            assertEquals(c[0] + " hours at " + c[1] + " (this period)", TargetCount.of(c[2], c[3]), a.target(0));
        }
    }

    /** The period's own value wins over the latest one, as it always did. */
    @Test public void thisPeriodsTargetStillWinsOverTheLatest() {
        MainActivity a = install("0");
        a.sp.edit().putInt("htu_0", 12).putInt("htl_0", 240).putInt("ht_0_" + period(a), 180).commit();
        assertEquals(TargetCount.of(15, 1), a.target(0));
    }

    /** A unit change turns the hours into the count first, so 204 at twelve stays seventeen, in every period. */
    @Test public void aUnitChangeFreezesEveryPeriodAtItsOldCount() {
        MainActivity a = install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htl_0", 204).putInt("ht_0_2026-11-01", 180)
                .putInt("htu_1", 12).putInt("htl_1", 180).commit();
        a.setUnit(0, 24);
        assertEquals("the latest target", TargetCount.of(17, 1), a.target(0));
        assertEquals("an older period kept its fifteen", "15/1", a.sp.getString("hs_0_2026-11-01", ""));
        assertFalse("and the hours are gone", a.sp.contains("ht_0_2026-11-01") || a.sp.contains("htl_0"));
        assertEquals("the other hospital is not touched", 180, a.sp.getInt("htl_1", 0));
        assertEquals(TargetCount.of(15, 1), a.target(1));
    }

    /** Saving a count stores it as typed, a half included, and it reads back exactly. */
    @Test public void aTypedCountIsStoredExactly() {
        MainActivity a = install("0");
        a.setTarget(0, TargetCount.parse("٨٫٥"));
        assertEquals("17/2", a.sp.getString("hsl_0", ""));
        assertEquals(TargetCount.of(17, 2), a.target(0));
        a.setUnit(0, 18);
        assertEquals("and a unit change does not move it", TargetCount.of(17, 2), a.target(0));
    }

    /** The roster figure counts an absence and a leave shift; attended counts neither, nor a day still ahead. */
    @Test public void attendedAndRosterAgreeWithTheRules() {
        MainActivity a = install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12).putInt("htl_0", 60).commit();
        ShotTest.clearPeriod(a);
        Calendar ps = a.periodStart(), td = (Calendar) ps.clone();
        td.add(Calendar.DAY_OF_MONTH, 3);
        put(a, ps, 0, 0, 0);                              // a night attended
        put(a, ps, 1, 2, 0);                              // an X attended: two units at twelve
        put(a, ps, 2, 0, ShiftStore.ST_ABSENT);           // absent: roster only
        put(a, ps, 3, 0, ShiftStore.ST_LEAVE);            // a night taken as leave: roster only
        put(a, ps, 5, 0, 0);                              // still ahead of "today": roster only
        PeriodAgg g = PeriodAgg.of(a, ps, a.periodEnd(), td);
        Attendance at = Attendance.of(a, g, 0);
        assertEquals("one night and one X attended", 3.0, at.attended, 1e-9);
        assertEquals("plus the absence, the leave shift and the night ahead", 6.0, at.roster, 1e-9);
        // his decision of 27 December: the ring counts leave as attended, the way the remaining line always did. Three
        // attended and one night taken as leave of six is four of six, not half.
        assertEquals("attended and the leave together, of the roster", 67, at.percent());
        assertEquals("sixty hours at twelve is a target of five, and six covers it", 1, at.coverage());
        assertEquals(1.0, at.gap(), 1e-9);
        assertEquals("the other hospital has nothing rostered", 0.0, Attendance.of(a, g, 1).roster, 1e-9);
    }

    /** C-5: a rostered shift marked leave spends a day of the balance, once per date. */
    @Test public void aShiftTakenAsLeaveSpendsTheBalance() {
        MainActivity a = install("0");
        ShotTest.clearPeriod(a);
        Calendar ps = a.periodStart();
        put(a, ps, 0, 0, ShiftStore.ST_LEAVE);            // a night taken as leave
        put(a, ps, 1, 3, ShiftStore.ST_LEAVE);            // a plain leave day
        int year = ps.get(Calendar.YEAR);
        Calendar d1 = (Calendar) ps.clone(); d1.add(Calendar.DAY_OF_MONTH, 1);
        int expected = d1.get(Calendar.YEAR) == year ? 2 : 1;
        assertEquals(expected, a.ex.leaveUsed(year, null));
    }

    /** A backup carries the typed count and refuses anything that is not one. */
    @Test public void aBackupCarriesTheCountAndRefusesJunk() throws Exception {
        JSONObject doc = new JSONObject()
                .put("hsl_0", new JSONObject().put("t", "s").put("v", "17/2"))
                .put("hs_1_2026-12-01", new JSONObject().put("t", "s").put("v", "15/1"))
                .put("hsl_1", new JSONObject().put("t", "s").put("v", "abc"))
                .put("hsl_2", new JSONObject().put("t", "s").put("v", "5/0"));
        java.util.LinkedHashMap<String, Object> prefs = new java.util.LinkedHashMap<>();
        ExportLayer.readBackup(doc, prefs, new java.util.LinkedHashMap<String, String>());
        assertEquals("17/2", prefs.get("hsl_0"));
        assertEquals("15/1", prefs.get("hs_1_2026-12-01"));
        assertFalse("text that is not a count is dropped", prefs.containsKey("hsl_1"));
        assertFalse("a zero denominator is dropped", prefs.containsKey("hsl_2"));
    }

    /** Deleting a hospital takes its counts with it, so a new one in the same slot starts with no target. */
    @Test public void aDeletedHospitalLeavesNoCountBehind() {
        MainActivity a = HospitalSwitchTest.openRoster();
        a.setTarget(2, TargetCount.of(9, 1));
        a.settings.removeHospital(2);
        assertFalse(a.sp.contains("hsl_2") || a.sp.contains("hs_2_" + period(a)));
    }

    /** The countdown is a time on the clock or a number of days, never hours and minutes. */
    @Test public void theCountdownSaysWhenNotHowLong() {
        TimeZone tz = TimeZone.getTimeZone("Africa/Cairo");
        Calendar now = Calendar.getInstance(tz);
        now.clear();
        now.set(2026, Calendar.DECEMBER, 31, 22, 0);
        Calendar t = (Calendar) now.clone();
        t.set(Calendar.HOUR_OF_DAY, 23);
        assertEquals("النهاردة ١١م", TodayScreen.when(now, t.getTimeInMillis()));
        t.add(Calendar.DAY_OF_MONTH, 1);
        t.set(Calendar.HOUR_OF_DAY, 8);
        assertEquals("across the year end", "بكرة ٨ص", TodayScreen.when(now, t.getTimeInMillis()));
        t.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals("بعد يومين", TodayScreen.when(now, t.getTimeInMillis()));
        t.add(Calendar.DAY_OF_MONTH, 1);
        assertEquals("بعد ٣ أيام", TodayScreen.when(now, t.getTimeInMillis()));
    }

    /** The PDF prints Latin digits on every line; the shared Arabic lines are converted, the point included. */
    @Test public void latinDigitsForThePdf() {
        assertEquals("15 / 8.5", Extras.latinDigits("١٥ / ٨٫٥"));
    }

    /** Rule 1: no hour figure on Today, Calendar or Statistics with a full roster and targets in place. */
    @Test public void noScreenShowsAnHourFigure() {
        MainActivity a = ShotTest.open("ar", 1, true);
        ShotTest.seed(a);
        ShotTest.seedTargets(a);
        java.util.regex.Pattern hours = java.util.regex.Pattern.compile("ساعة|ساعات|ساعتين|[0-9٠-٩]\\s*س\\b");
        for (int t = 0; t < 4; t++) {
            a.tab = t;
            a.render();
            TargetEditorTest.idle();
            for (android.view.View v : TargetEditorTest.all(a.getWindow().getDecorView())) {
                if (!(v instanceof android.widget.TextView)) continue;
                String txt = ((android.widget.TextView) v).getText().toString();
                assertFalse("tab " + t + " shows «" + txt + "»", hours.matcher(txt).find());
            }
        }
    }

    /** The PDF key is built from the shift times in Settings, with clock times only. */
    @Test public void thePdfKeyHasClockTimesOnly() {
        ShotTest.open("ar", 1, false);
        String k = ExportLayer.legend();
        assertTrue(k, k.contains("٨ص–٨م"));
        assertFalse(k, k.contains("ساع"));
    }

    // ---------- item 3: the wishes planning line ----------

    static Attendance wished(double roster, TargetCount t) { return new Attendance(0, roster, t); }

    /** Every row of the approved mockup table, word for word. */
    @Test public void theWishesLineReadsAsTheMockup() {
        TargetCount t17 = TargetCount.of(17, 1);
        assertEquals("١٦ من ١٧، ناقصك شيفت", DataLayer.wishLine(wished(16, t17)));
        assertEquals("١٥ من ١٧، ناقصك شيفتين", DataLayer.wishLine(wished(15, t17)));
        assertEquals("١٤ من ١٧، ناقصك ٣ شيفتات", DataLayer.wishLine(wished(14, t17)));
        assertEquals("١٧ من ١٧، مظبوط على التارجت", DataLayer.wishLine(wished(17, t17)));
        assertEquals("١٨ من ١٧، زيادة شيفت", DataLayer.wishLine(wished(18, t17)));
        assertEquals("٢١ من ١٧، زيادة ٤", DataLayer.wishLine(wished(21, t17)));
        // a decimal figure is isolated as one left-to-right run so it cannot be reordered inside the Arabic line
        assertEquals("٦ من \u2066٤٫٥\u2069، زيادة \u2066١٫٥\u2069", DataLayer.wishLine(wished(6, TargetCount.of(9, 2))));
        assertEquals("٩ شيفتات، مفيش تارجت متحدد", DataLayer.wishLine(wished(9, TargetCount.NONE)));
        assertEquals("a count past ten takes the singular, never a dual", "٦ من ١٧، ناقصك ١١ شيفت",
                DataLayer.wishLine(wished(6, t17)));
    }

    static List<String> texts(MainActivity a) {
        List<String> out = new java.util.ArrayList<>();
        for (android.view.View v : TargetEditorTest.all(a.getWindow().getDecorView()))
            if (v instanceof android.widget.TextView) out.add(((android.widget.TextView) v).getText().toString());
        return out;
    }

    static boolean shows(MainActivity a, String s) { return texts(a).contains(s); }

    /** On the wishes calendar only, one line per hospital, moving with each wish and following the filter. */
    @Test public void theWishesLineFollowsTapsAndTheFilter() {
        MainActivity a = install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12).putInt("htl_0", 24).putInt("htl_1", 12).commit();
        a.tab = 1;
        a.reqMode = true;
        a.periodOffset = 1;
        a.render();
        TargetEditorTest.idle();
        assertTrue(texts(a).toString(), shows(a, "مستشفى أ: ٠ من ٢، ناقصك شيفتين"));
        assertTrue(shows(a, "مستشفى ب: ٠ من ١، ناقصك شيفت"));

        // one wish at the first hospital, as the day sheet saves it, then the screen it re-renders
        String k = MainActivity.key(a.periodStart());
        List<int[]> l = a.shiftsOnL("r_", k);
        l.add(new int[]{0, 0});
        a.saveShifts(k, l);
        a.render();
        TargetEditorTest.idle();
        assertTrue(texts(a).toString(), shows(a, "مستشفى أ: ١ من ٢، ناقصك شيفت"));

        a.sp.edit().putString("hfilt", "1").commit();
        a.render();
        TargetEditorTest.idle();
        assertFalse("a hospital hidden by the filter has no line", shows(a, "مستشفى ب: ٠ من ١، ناقصك شيفت"));
        assertTrue(shows(a, "مستشفى أ: ١ من ٢، ناقصك شيفت"));

        a.reqMode = false;
        a.periodOffset = 0;
        a.render();
        TargetEditorTest.idle();
        for (String s : texts(a)) assertFalse("the actual roster never says what is short: «" + s + "»", s.contains("ناقصك"));
    }

    static void put(MainActivity a, Calendar ps, int off, int kind, int status) {
        Calendar c = (Calendar) ps.clone();
        c.add(Calendar.DAY_OF_MONTH, off);
        String k = MainActivity.key(c);
        List<int[]> l = a.shiftsOnL("d_", k);
        l.add(status == 0 ? new int[]{kind, 0} : new int[]{kind, 0, status});
        a.saveShifts(k, l);
    }
}
