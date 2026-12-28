package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Searching the roster: it finds a day by the hospital on it, by the shift's code, by a note he wrote, or by the date,
 * and a result carries the day itself so a tap can open it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterSearchTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        // a day shift at صيدناوي on the third, a night at الجوي on the fourth with a note on it
        Calendar d3 = (Calendar) d.clone(); d3.add(Calendar.DAY_OF_MONTH, 2);
        a.db().putRaw("d_" + a.key(d3), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        Calendar d4 = (Calendar) d.clone(); d4.add(Calendar.DAY_OF_MONTH, 3);
        a.db().putRaw("d_" + a.key(d4), ShiftStore.encode(Arrays.asList(new int[][]{{1, 1, 0, 0}})));
        a.db().setNote(a.key(d4), 1, 1, "تبديل مع زميل");
        return a;
    }

    @Test public void aHospitalNameFindsItsDays() {
        MainActivity a = app();
        List<RosterSearch.Hit> hits = new RosterSearch(a).find("الجوي");
        assertEquals("one day at الجوي", 1, hits.size());
        assertEquals("and it is the night", 1, hits.get(0).shift[0]);
        assertEquals("at that hospital", 1, hits.get(0).shift[1]);
    }

    @Test public void aShiftCodeFindsTheNight() {
        MainActivity a = app();
        List<RosterSearch.Hit> hits = new RosterSearch(a).find("N");
        assertTrue("the night is found by its code: " + hits.size(), hits.size() >= 1);
        for (RosterSearch.Hit h : hits) assertEquals("a night", 1, h.shift[0]);
    }

    @Test public void aNoteFindsItsDay() {
        MainActivity a = app();
        List<RosterSearch.Hit> hits = new RosterSearch(a).find("تبديل");
        assertEquals("the note's day", 1, hits.size());
    }

    @Test public void anEmptyQueryFindsNothingAndNothingIsAWall() {
        MainActivity a = app();
        assertTrue("no query, no list", new RosterSearch(a).find("  ").isEmpty());
        assertTrue("and a query that matches nothing says nothing", new RosterSearch(a).find("ززززز").isEmpty());
    }

    /** The line under a result names the day and what is on it, so a result reads without opening it. */
    @Test public void aResultLineNamesTheDayAndTheShift() {
        MainActivity a = app();
        RosterSearch search = new RosterSearch(a);
        List<RosterSearch.Hit> hits = search.find("الجوي");
        String line = search.line(hits.get(0));
        assertTrue("the day is in the line: " + line, line.contains(a.hospNameShort(1)));
        assertTrue("and the shift's code: " + line, line.contains(a.kindLbl(hits.get(0).shift)));
    }

    /** The month's own name finds its days: he types «ديسمبر», not a number. */
    @Test public void theMonthNameFindsItsDays() {
        MainActivity a = app();
        String m = MainActivity.MONTHS[a.periodStart().get(Calendar.MONTH)];
        List<RosterSearch.Hit> hits = new RosterSearch(a).find(m);
        assertEquals("the two days written in that month", 2, hits.size());
    }

    /** A mark on a shift is found by the word he reads on it: «متأخر», «خصم», «إجازة». */
    @Test public void aMarkOnAShiftIsFoundByItsWord() {
        MainActivity a = app();
        Calendar d = (Calendar) a.periodStart().clone(); d.add(Calendar.DAY_OF_MONTH, 4);
        a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, ShiftStore.ST_LATE, 0}})));
        List<RosterSearch.Hit> hits = new RosterSearch(a).find(UiKit.ST_NAME[1]);
        assertEquals("the late day", 1, hits.size());
    }
}
