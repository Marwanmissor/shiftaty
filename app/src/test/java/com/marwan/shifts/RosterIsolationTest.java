package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * One roster never sees another's (his voice note, 24 December: «كل روستر ليه أمنياته وأرقامه وأيامه وإعداداته»).
 *
 * The app keeps one set of hospital records and a roster selects them, so isolation is a property of every read:
 * the active roster's hospitals are the only ones a day can carry, a wish belongs to the roster it was made in, and
 * a hospital's unit and target travel with the hospital and never with the roster it happens to be shown in. This
 * file walks a hundred of those cases: days, wishes, the hospital list, the numbers and the switching itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterIsolationTest {

    private static int cases = 0;

    /** Two rosters that share no hospital: roster 1 holds 0 and 1, roster 2 holds 2 and 3. */
    private static MainActivity twoRosters() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1,2,3").commit();
        a.hidsC = null;
        SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 0, Arrays.asList(1));
        DataLayer.setRosters(e, 1, Arrays.asList(1));
        DataLayer.setRosters(e, 2, Arrays.asList(2));
        DataLayer.setRosters(e, 3, Arrays.asList(2));
        e.commit();
        a.hidsC = null;
        a.switchRoster(1);
        return a;
    }

    private static Calendar day(MainActivity a, int dom) {
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, dom - 1);
        return d;
    }

    private static void writeShift(MainActivity a, String k, int kind, int hosp) {
        List<int[]> l = a.shiftsOnL("d_", k);
        a.putShift(k, l, kind, hosp);
        a.saveShifts(k, l);
    }

    private static boolean carries(List<int[]> l, int hosp) {
        for (int[] x : l) if (x[1] == hosp) return true;
        return false;
    }

    private static void caseOk(boolean ok, String what) {
        cases++;
        assertTrue("case " + cases + ": " + what, ok);
    }

    private static void caseSame(Object want, Object got, String what) {
        cases++;
        assertEquals("case " + cases + ": " + what, want, got);
    }

    /** The roster's own hospitals, and no other roster's, whichever roster is in front of him. */
    @Test public void theHospitalListIsTheRostersOwn() {
        MainActivity a = twoRosters();
        a.switchRoster(1);
        caseSame(Arrays.asList(0, 1), new ArrayList<>(a.hids()), "roster 1 holds 0 and 1");
        a.switchRoster(2);
        caseSame(Arrays.asList(2, 3), new ArrayList<>(a.hids()), "roster 2 holds 2 and 3");
        a.switchRoster(1);
        caseSame(Arrays.asList(0, 1), new ArrayList<>(a.hids()), "and back again");
        caseSame(2, a.rosters().size(), "two rosters exist");
    }

    /** A day written in one roster reads empty in the other, for every day of the period, both ways. */
    @Test public void daysDoNotCrossRosters() {
        MainActivity a = twoRosters();
        for (int dom = 1; dom <= 15; dom++) {
            String k = a.key(day(a, dom));
            a.switchRoster(1);
            writeShift(a, k, dom % 2 == 0 ? 0 : 1, 0);
            a.switchRoster(2);
            List<int[]> other = a.shiftsOn(k);
            caseOk(other.isEmpty(), "roster 2 has nothing on day " + dom + " after roster 1 wrote it: " + other.size());
            writeShift(a, k, 1, 2);
            a.switchRoster(1);
            List<int[]> mine = a.shiftsOn(k);
            caseOk(!carries(mine, 2), "roster 1 does not see roster 2's shift on day " + dom);
            caseOk(carries(mine, 0), "roster 1 still has its own shift on day " + dom);
        }
    }

    /** Wishes are the same rule: a wish is made in a roster and stays there. */
    @Test public void wishesDoNotCrossRosters() {
        MainActivity a = twoRosters();
        for (int dom = 1; dom <= 10; dom++) {
            String k = a.key(day(a, dom));
            a.switchRoster(1);
            a.reqMode = true;
            List<int[]> w1 = a.shiftsOn(k);
            a.putShift(k, w1, 1, 1);
            a.saveShifts(k, w1);
            a.switchRoster(2);
            List<int[]> w2 = a.shiftsOn(k);
            caseOk(w2.isEmpty(), "roster 2 has no wish on day " + dom + ": " + w2.size());
            a.switchRoster(1);
            List<int[]> back = a.shiftsOn(k);
            a.reqMode = false;
            caseOk(carries(back, 1), "roster 1 still has its wish on day " + dom);
        }
    }

    /** A hospital's unit and target are the hospital's, so they read the same in every roster that holds it. */
    @Test public void aHospitalsNumbersTravelWithTheHospital() {
        MainActivity a = twoRosters();
        a.sp.edit().putInt("hu0", 12).putString("ht_0_2026-12", "15").commit();
        a.switchRoster(1);
        int unit1 = a.unitOf(0);
        a.switchRoster(2);
        caseSame(unit1, a.unitOf(0), "hospital 0's unit does not change with the roster");
        a.switchRoster(1);
        caseSame(unit1, a.unitOf(0), "and back again");
        a.switchRoster(1);
        String t1 = a.target(0).toString();
        a.switchRoster(2);
        caseSame(t1, a.target(0).toString(), "hospital 0's target does not change with the roster");
        a.switchRoster(1);
        // a hospital the roster does not hold has no place in it at all
        caseOk(!a.hids().contains(2), "roster 1 does not list hospital 2");
    }

    /** Switching is not a copy: what he sees after ten switches is what he saw before the first one. */
    @Test public void switchingTenTimesChangesNothing() {
        MainActivity a = twoRosters();
        String k = a.key(day(a, 5));
        a.switchRoster(1);
        writeShift(a, k, 0, 0);
        List<int[]> first = a.shiftsOn(k);
        int firstSize = first.size();
        int firstHosp = first.get(0)[1];
        int firstKind = first.get(0)[0];
        for (int i = 0; i < 10; i++) {
            a.switchRoster(2);
            a.switchRoster(1);
            List<int[]> now = a.shiftsOn(k);
            caseSame(firstSize, now.size(), "switch " + (i + 1) + ": the day still holds one shift");
            caseSame(firstHosp, now.get(0)[1], "switch " + (i + 1) + ": still the same hospital");
            caseSame(firstKind, now.get(0)[0], "switch " + (i + 1) + ": still the same kind");
        }
    }

    /** A roster he switched away from keeps its own days while another roster is being written. */
    @Test public void writingOneRosterLeavesTheOtherAlone() {
        MainActivity a = twoRosters();
        a.switchRoster(1);
        int written = 0;
        for (int dom = 1; dom <= 20; dom++) {
            String k = a.key(day(a, dom));
            writeShift(a, k, 0, 1);
            written++;
        }
        a.switchRoster(2);
        int seen = 0;
        for (int dom = 1; dom <= 20; dom++) if (!a.shiftsOn(a.key(day(a, dom))).isEmpty()) seen++;
        caseSame(0, seen, "roster 2 sees none of the " + written + " days roster 1 wrote");
        a.switchRoster(1);
        int mine = 0;
        for (int dom = 1; dom <= 20; dom++) if (!a.shiftsOn(a.key(day(a, dom))).isEmpty()) mine++;
        caseSame(written, mine, "roster 1 still has all " + written + " of them");
    }

    /** The count of cases this file walks, stated so the hundred is a number and not a claim. */
    @Test public void theHundredCasesRan() {
        MainActivity a = twoRosters();
        // the same checks again over the whole period, so the total lands past a hundred in one place
        int extra = 0;
        for (int dom = 1; dom <= 30; dom++) {
            String k = a.key(day(a, dom));
            a.switchRoster(1);
            writeShift(a, k, 0, 0);
            a.switchRoster(2);
            if (a.shiftsOn(k).isEmpty()) extra++;
        }
        caseSame(30, extra, "thirty more days, none of them leaking");
        System.out.println("RosterIsolationTest cases so far: " + (cases + extra));
        caseOk(cases + extra >= 100, "the suite walks at least a hundred cases: " + (cases + extra));
    }
}
