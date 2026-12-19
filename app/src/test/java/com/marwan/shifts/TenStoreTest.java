package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Hand-written December 2026 roster. Hospitals are synthetic: record 0 is «مستشفى أ», record 1 is «مستشفى ب». */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TenStoreTest {

    static String key(int day) { return String.format("2026-12-%02d", day); }

    static List<String> days(int from, int to) {
        List<String> out = new ArrayList<>();
        for (int d = from; d <= to; d++) out.add(key(d));
        return out;
    }

    static int[] sh(int kind, int hosp, int st) { return new int[]{kind, hosp, st, -1}; }

    static void put(Map<String, List<int[]>> m, int day, int[]... shifts) {
        m.put(key(day), new ArrayList<>(Arrays.asList(shifts)));
    }

    @Test public void workingMeansNotOffNorLeaveNorAbsence() {
        assertTrue(TenStore.working(sh(0, 0, 0)));
        assertFalse(TenStore.working(sh(3, 0, 0)));              // off
        assertFalse(TenStore.working(sh(0, 0, ShiftStore.ST_LEAVE)));
        assertFalse(TenStore.working(sh(1, 0, ShiftStore.ST_ABSENT)));
        assertTrue(TenStore.working(sh(0, 0, ShiftStore.ST_LATE)));  // a late mark still worked
    }

    @Test public void freeRunsCountLeaveAsFree() {
        Map<String, List<int[]>> m = new HashMap<>();
        put(m, 3, sh(0, 0, 0));
        put(m, 4, sh(0, 0, 0));
        put(m, 8, sh(3, 0, 0));
        put(m, 9, sh(0, 0, ShiftStore.ST_LEAVE));
        List<int[]> r = TenStore.runs(days(1, 10), m, TenStore.MODE_FREE);
        // days 5 to 9 are free (leave counts as free), days 1 and 2 are free: longest first. Day 10 is past the
        // last day anybody entered, so it is not a day off, it is a day not written yet (R-40)
        assertEquals(2, r.size());
        assertArrayEquals(new int[]{4, 5}, r.get(0));
        assertArrayEquals(new int[]{0, 2}, r.get(1));
    }

    @Test public void workRunsAndNightRuns() {
        Map<String, List<int[]>> m = new HashMap<>();
        put(m, 1, sh(1, 0, 0));
        put(m, 2, sh(1, 0, 0));
        put(m, 3, sh(0, 0, 0));
        put(m, 4, sh(2, 0, 0));    // X runs into the night, so it is a night too
        put(m, 5, sh(3, 0, 0));
        List<int[]> work = TenStore.runs(days(1, 5), m, TenStore.MODE_WORK);
        assertEquals(1, work.size());
        assertArrayEquals(new int[]{0, 4}, work.get(0));
        List<int[]> night = TenStore.runs(days(1, 5), m, TenStore.MODE_NIGHT);
        assertEquals(2, night.size());
        assertArrayEquals(new int[]{0, 2}, night.get(0));
        assertArrayEquals(new int[]{3, 1}, night.get(1));
    }

    @Test public void weekdayIsCorrect() {
        // 2026-12-18 is a Friday
        assertEquals(Calendar.FRIDAY, TenStore.weekday("2026-12-18"));
        assertEquals(Calendar.SATURDAY, TenStore.weekday("2026-12-19"));
        assertEquals(-1, TenStore.weekday("2026-02-30"));
    }

    @Test public void fridaysAndNightsPerHospital() {
        Map<String, List<int[]>> m = new HashMap<>();
        put(m, 18, sh(0, 0, 0), sh(1, 1, 0));   // Friday: day at 0, night at 1
        put(m, 19, sh(1, 0, 0));                 // Saturday night at 0
        int[][] r = TenStore.fridaysAndNights(days(18, 19), m);
        assertEquals(1, r[0][0]);
        assertEquals(1, r[1][0]);
        assertEquals(1, r[0][1]);
        assertEquals(1, r[1][1]);
    }

    @Test public void reviewFindsDeductionClashAndAbsence() {
        Map<String, List<int[]>> m = new HashMap<>();
        put(m, 1, sh(0, 0, ShiftStore.ST_DEDUCT));          // deducted, no note
        put(m, 2, sh(0, 0, ShiftStore.ST_DEDUCT));          // deducted, has a note
        put(m, 3, sh(1, 0, 0));                              // night 20:00 to 08:00
        put(m, 4, sh(0, 0, 0));                              // day after: no clash
        put(m, 5, sh(0, 0, 0), sh(5, 1, 0));                 // day and A (8-14) at once: clash
        put(m, 6, sh(0, 0, ShiftStore.ST_ABSENT));           // absence
        Set<String> notes = new HashSet<>(Arrays.asList(TenStore.noteKey(key(2), sh(0, 0, 0))));
        List<int[]> r = TenStore.review(days(1, 6), m, notes);
        assertEquals(3, r.size());
        assertArrayEquals(new int[]{0, TenStore.R_DEDUCT}, r.get(0));
        assertArrayEquals(new int[]{4, TenStore.R_CLASH}, r.get(1));
        assertArrayEquals(new int[]{5, TenStore.R_ABSENT}, r.get(2));
    }

    @Test public void nightDoesNotClashWithNextMorningAtEight() {
        Map<String, List<int[]>> m = new HashMap<>();
        put(m, 1, sh(1, 0, 0));
        put(m, 2, sh(0, 0, 0));
        assertFalse(TenStore.clashAt(m.get(key(2)), m.get(key(1))));
    }

    @Test public void nextShiftAtHospital() {
        Map<String, List<int[]>> m = new HashMap<>();
        put(m, 2, sh(0, 1, 0));
        int[] n = TenStore.nextShift(days(1, 3), m, 1, 0);
        assertArrayEquals(new int[]{1, 0}, n);
        assertNull(TenStore.nextShift(days(1, 3), m, 5, 0));
    }

    @Test public void departureClockWrapsPastMidnight() {
        assertEquals(435, TenStore.departMin(480, 45));   // 08:00 minus 45 min is 07:15
        assertEquals(1410, TenStore.departMin(0, 30));    // 00:00 minus 30 min is 23:30
    }

    @Test public void dialableKeepsDigitsAndPlus() {
        assertEquals("+966551234567", TenStore.dialable("+٩٦٦ 55-123 4567"));
        assertEquals("0551", TenStore.dialable(" 055 1"));
    }

    @Test public void dayCountsAndFlag() {
        assertEquals(0L, TenStore.epochDay("1970-01-01"));
        assertEquals(5L, TenStore.daysLeft("2026-12-20", "2026-12-15"));
        assertTrue(TenStore.flagged(5));
        assertTrue(TenStore.flagged(-3));                 // already passed
        assertFalse(TenStore.flagged(31));
        assertEquals(Long.MIN_VALUE, TenStore.daysLeft("2026-02-30", "2026-12-15"));
        assertFalse(TenStore.flagged(Long.MIN_VALUE));
    }

    @Test public void papersSortByWhatEndsFirstAndSkipBadDates() throws Exception {
        JSONArray a = new JSONArray();
        a.put(new JSONObject().put("n", "ب").put("e", "2027-03-01"));
        a.put(new JSONObject().put("n", "أ").put("e", "2026-12-20"));
        a.put(new JSONObject().put("n", "x").put("e", "bad"));
        List<String[]> r = TenStore.sortDocs(a);
        assertEquals(2, r.size());
        assertEquals("أ", r.get(0)[0]);
        assertEquals("ب", r.get(1)[0]);
    }

    @Test public void missionsInRangeInDateOrder() throws Exception {
        JSONArray a = new JSONArray();
        a.put(new JSONObject().put("d", "2026-12-20").put("t", 1).put("n", "ب"));
        a.put(new JSONObject().put("d", "2026-12-02").put("t", 0).put("n", "أ"));
        a.put(new JSONObject().put("d", "2027-01-01").put("t", 2).put("n", "خارج"));
        List<String[]> r = TenStore.missionsIn(a, "2026-12-01", "2026-12-31");
        assertEquals(2, r.size());
        assertEquals("2026-12-02", r.get(0)[0]);
        assertEquals("2026-12-20", r.get(1)[0]);
    }

    @Test public void corruptOrOversizedStorageReadsEmpty() {
        assertEquals(0, TenStore.readArr("{oops").length());
        assertEquals(0, TenStore.readArr(null).length());
        assertEquals(1, TenStore.readArr("[{\"t\":\"x\"}]").length());
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < TenStore.CAP; i++) big.append('a');
        assertEquals(0, TenStore.readArr("[\"" + big + "\"]").length());
    }

    @Test public void writeRefusesPastTheCap() throws Exception {
        JSONArray ok = new JSONArray().put("short");
        assertNotNull(TenStore.writeArr(ok));
        StringBuilder big = new StringBuilder();
        for (int i = 0; i < TenStore.CAP; i++) big.append('a');
        assertNull(TenStore.writeArr(new JSONArray().put(big.toString())));
    }

    /**
     * R-38: a date typed on an Arabic keyboard is written in the one form the store compares and sorts. «٢٠٢٦-١٢-٢٠»
     * used to be accepted and then sorted after «9999-12-31», so the record vanished from every list, and the store
     * now refuses a date that is not ASCII.
     */
    @Test public void anArabicDigitDateIsStoredInTheFormThatSorts() {
        String d = TenStore.asciiDate("\u0662\u0660\u0662\u0666-\u0661\u0662-\u0662\u0660");
        assertEquals("2026-12-20", d);
        assertEquals(TenStore.epochDay("2026-12-20"), TenStore.epochDay(d));
        assertTrue("it sorts where it belongs", d.compareTo("9999-12-31") < 0);
        assertEquals("a date the store may not hold", -1, TenStore.epochDay("\u0662\u0660\u0662\u0666-\u0661\u0662-\u0662\u0660"));
        assertEquals(-1, TenStore.epochDay("2026-13-01"));
        assertEquals(-1, TenStore.epochDay("2026/12/20"));
    }
}
