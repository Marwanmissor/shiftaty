package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import java.util.List;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Two rosters with different hospitals, through the export sheet: the names on screen and in the preview follow the
 * switch, no hospital of the previous roster stays on screen or ticked, and the file prints only what is ticked.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExportRosterSwitchTest {

    @Before public void fresh() { RosterDb.reset(); }

    /** Roster 1 holds hospitals 0 and 1, roster 2 holds 2 and 3, and hospital 0 is in both to prove the overlap. */
    static MainActivity twoRosters() { return twoRosters("ar", UiKit.THEME_LIGHT); }

    /** The same fixture in any language and theme: the language comes from the resources, so the screen is opened in it. */
    static MainActivity twoRosters(String locale, int theme) {
        MainActivity a = ShotTest.open(locale, theme, false);
        android.content.SharedPreferences.Editor e = a.sp.edit();
        e.putString("hids", "0,1,2,3")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putString("h2", "الرحمة").putString("h3", "الحياة")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("htu_2", 12).putInt("htu_3", 12)
                .putInt("roster", 1);
        DataLayer.setRosters(e, 0, java.util.Arrays.asList(1, 2));
        DataLayer.setRosters(e, 1, java.util.Arrays.asList(1));
        DataLayer.setRosters(e, 2, java.util.Arrays.asList(2));
        DataLayer.setRosters(e, 3, java.util.Arrays.asList(2));
        e.commit();
        a.hidsC = null;
        // real shifts on both rosters, so the grid and the cards have something to print
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            String k = a.key(c);
            java.util.List<int[]> l = new java.util.ArrayList<int[]>();
            l.add(new int[]{i % 2 == 0 ? 0 : 1, 0, 0, 0});
            if (i % 3 == 0) l.add(new int[]{0, 2, 0, 0});
            a.db().putRaw("d_" + k, ShiftStore.encode(l));
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        a.render();
        return a;
    }

    @Test public void theSwitchChangesTheNamesAndTheTicks() {
        MainActivity a = twoRosters();
        a.expRoster = 1;
        a.resetPick();
        assertEquals("roster one holds its own hospitals", 2, a.expPick.size());
        assertTrue(a.expPick.contains(0) && a.expPick.contains(1));
        // switch from inside the sheet
        a.expRoster = 2;
        a.resetPick();
        // hospital 0 is in both rosters on purpose, so roster two holds three
        assertEquals("roster two holds its own", 3, a.expPick.size());
        assertTrue("and nothing of the first roster is left ticked", !a.expPick.contains(1));
        assertTrue(a.expPick.contains(2) && a.expPick.contains(3));
    }

    @Test public void thePreviewAndTheFileFollowTheSwitch() {
        MainActivity a = twoRosters();
        a.expRoster = 1;
        a.resetPick();
        RosterPaint.Model m1 = RosterPaint.of(a, a.expPick);
        assertEquals("two cards for roster one", 2, m1.cards.size());
        a.expRoster = 2;
        a.resetPick();
        RosterPaint.Model m2 = RosterPaint.of(a, a.expPick);
        assertEquals("three cards for roster two", 3, m2.cards.size());
        for (RosterPaint.Card c : m2.cards) assertFalse("no card of the other roster's hospital", c.name.contains("الجوي"));
    }

    @Test public void anEmptyTickPrintsNothing() {
        MainActivity a = twoRosters();
        a.expRoster = 1;
        a.resetPick();
        a.expPick.clear();
        RosterPaint.Model m = RosterPaint.of(a, a.expPick);
        assertEquals("nothing ticked, nothing printed", 0, m.cards.size());
    }

    @Test public void oneHospitalAndFourThroughTheSwitch() {
        MainActivity a = twoRosters();
        a.expRoster = 1;
        a.resetPick();
        a.expPick.remove(Integer.valueOf(1));
        assertEquals("one ticked", 1, RosterPaint.of(a, a.expPick).cards.size());
        a.expRoster = 2;
        a.resetPick();
        a.expPick.add(0);
        a.expPick.add(1);
        assertEquals("four ticked", 4, RosterPaint.of(a, a.expPick).cards.size());
    }

    /**
     * A roster this phone is not on still prints its shifts. The grid was read through the active roster, so a day
     * held only by the other roster came out blank while its cards printed.
     */
    @Test public void aRosterThisPhoneIsNotOnStillPrintsItsDays() {
        MainActivity a = twoRosters();
        a.expRoster = 2;
        a.resetPick();
        RosterPaint.Model m = RosterPaint.of(a, a.expPick);
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        c.add(java.util.Calendar.DAY_OF_MONTH, 3);
        RosterPaint.Day day = null;
        for (RosterPaint.Day d : m.days) if (d.inPeriod && d.dom == c.get(java.util.Calendar.DAY_OF_MONTH)) day = d;
        assertTrue("the day is on the page", day != null);
        // the day holds a shift of hospital 0, which is in both rosters, and one of hospital 2, which is only in
        // this one: before the fix the second was dropped and the day printed one shift
        assertEquals("both shifts of the day are painted", 2, day.shifts.size());
        boolean other = false;
        for (int[] s : day.shifts) if (s[1] == 2) other = true;
        assertTrue("and the other roster's hospital is one of them", other);
    }
}
