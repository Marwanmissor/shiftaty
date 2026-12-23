package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An off day in a roster that does not hold the first hospital he added.
 *
 * An off day is the day's own state and names no hospital, so it is stored with hospital 0. The save kept every
 * entry belonging to another roster by asking whether the entry's hospital is one this roster holds - and hospital 0
 * is not, in the second roster - so the off entry was treated as another roster's, kept, and written back. Removing
 * the off day put it straight back, and every save added another copy of it to the stored day.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OffDaySecondRosterTest {

    @Before public void fresh() { RosterDb.reset(); }

    /** Hospital 0 is the first he added and sits in roster 1 only; roster 2 holds hospital 1 alone, and is active. */
    private MainActivity secondRoster() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        android.content.SharedPreferences.Editor e = a.sp.edit();
        e.putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putInt("roster", 2);
        DataLayer.setRosters(e, 0, Arrays.asList(1));
        DataLayer.setRosters(e, 1, Arrays.asList(2));
        e.commit();
        a.hidsC = null;
        return a;
    }

    /** The day as it is actually stored, every entry of it. */
    private static List<int[]> stored(MainActivity a, String k) {
        return ShiftStore.parseAll(a.db().getDay(a.pre(), k));
    }

    private static int offs(List<int[]> l) {
        int n = 0;
        for (int[] x : l) if (ShiftStore.off(x[0])) n++;
        return n;
    }

    @Test public void anOffDayCanBeRemovedInTheSecondRoster() {
        MainActivity a = secondRoster();
        String k = a.key(a.today());

        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 3, 0);
        a.saveShifts(k, l);
        assertEquals("the off day is saved", 1, offs(stored(a, k)));

        // he takes it off again, the way the day sheet does: the off entries leave the day's list
        List<int[]> l2 = new ArrayList<int[]>(a.shiftsOn(k));
        for (int i = l2.size() - 1; i >= 0; i--) if (ShiftStore.off(l2.get(i)[0])) l2.remove(i);
        a.saveShifts(k, l2);
        assertEquals("and it stays removed", 0, offs(stored(a, k)));
        assertTrue("the day is empty again", stored(a, k).isEmpty());
    }

    @Test public void savingRepeatedlyDoesNotMultiplyTheOffDay() {
        MainActivity a = secondRoster();
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 3, 0);
        a.saveShifts(k, l);
        // every further edit in this roster saves the day again, as a status tap does
        for (int i = 0; i < 5; i++) {
            List<int[]> again = new ArrayList<int[]>(a.shiftsOn(k));
            a.saveShifts(k, again);
        }
        assertEquals("one off day, however many times the day is saved", 1, offs(stored(a, k)));
    }

    @Test public void theOtherRostersShiftsOnTheSameDayAreStillKept() {
        MainActivity a = secondRoster();
        String k = a.key(a.today());
        // roster 1 works hospital 0 that day, and roster 2 is the one on screen
        List<int[]> other = new ArrayList<int[]>();
        other.add(new int[]{0, 0, 0, 0});
        a.db().putRaw("d_" + k, ShiftStore.encode(other));
        a.render();
        List<int[]> l = a.shiftsOn(k);
        assertTrue("roster two sees none of roster one's shifts", l.isEmpty());
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
        List<int[]> raw = stored(a, k);
        int kept = 0;
        for (int[] x : raw) if (x[0] == 0 && x[1] == 0) kept++;
        assertEquals("roster one's shift on that day survives a save made in roster two", 1, kept);
    }
}
