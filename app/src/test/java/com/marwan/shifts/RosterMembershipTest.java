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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A hospital is defined once and a roster selects it (item 9). So membership is a list, not one number: the same
 * hospital can be in two rosters, and its record, its name, its unit, its days and its shifts stay one thing.
 * An install from before this carries a single number in hr{h}, and reads as a membership of one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterMembershipTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity two() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aHospitalInTwoRostersIsInBoth() {
        MainActivity a = two();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 0, Arrays.asList(1, 2));
        e.commit();
        a.hidsC = null;
        assertEquals("both rosters exist", Arrays.asList(1, 2), a.rosters());
        a.switchRoster(2);
        assertEquals("and the hospital is in the second one", Arrays.asList(0), a.hids());
        a.switchRoster(1);
        assertEquals("and still in the first", Arrays.asList(0, 1), a.hids());
    }

    @Test public void theSameDayCountsInBothRosters() {
        MainActivity a = two();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 0, Arrays.asList(1, 2));
        e.commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, 2);
        a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        int[] one = a.db().shiftCounts();
        a.switchRoster(2);
        int[] two = a.db().shiftCounts();
        assertEquals("the same record, so the same day counts", Arrays.toString(one), Arrays.toString(two));
        assertTrue("and the shift is there at all", one[0] > 0);
    }

    @Test public void anOldInstallIsAMembershipOfOne() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").putInt("hr0", 2).commit();
        a.hidsC = null;
        assertEquals("hr alone still reads", Arrays.asList(2), a.rostersOf(0));
        assertTrue("and it is in that roster", a.inRoster(0, 2));
        assertFalse("and not in the first", a.inRoster(0, 1));
    }

    @Test public void namesClashOnlyWhereTheRostersMeet() {
        MainActivity a = two();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 0, Arrays.asList(1, 2));
        DataLayer.setRosters(e, 1, Arrays.asList(1));
        e.commit();
        assertTrue("two hospitals in one roster share it", a.sharesRoster(0, 1));
        android.content.SharedPreferences.Editor e2 = a.sp.edit();
        DataLayer.setRosters(e2, 1, Arrays.asList(3));
        e2.commit();
        assertFalse("apart, they do not", a.sharesRoster(0, 1));
    }

    @Test public void removingARosterFromTheListLeavesTheRecord() {
        MainActivity a = two();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 0, Arrays.asList(1, 2));
        e.commit();
        a.sp.edit().putInt("roster", 2).commit();
        a.hidsC = null;
        android.content.SharedPreferences.Editor e2 = a.sp.edit();
        DataLayer.setRosters(e2, 0, Arrays.asList(1));
        e2.commit();
        a.hidsC = null;
        // an empty roster is not a roster: it leaves the list and the app falls back to the first one
        assertFalse("the second roster is gone", a.rosters().contains(2));
        assertEquals("so the app shows the first", 1, a.activeRoster());
        assertEquals("and the hospital and its name are still there", "صيدناوي", a.sp.getString("h0", ""));
        a.switchRoster(1);
        assertEquals("and it is still in the first", Arrays.asList(0, 1), a.hids());
    }
}
