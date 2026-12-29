package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Creating a roster (item 9): he ticks hospitals that already exist, they come with their days, their unit and their
 * target because the record does not move, and then he is asked whether they leave the roster they were in.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterCreateTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity two() {
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0,1")
                .putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("hsl_0", "17/1").putInt("roster", 1).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, 2);
        a.db().putRaw("d_" + a.key(d), ShiftStore.encode(Arrays.asList(new int[][]{{0, 0, 0, 0}})));
        return a;
    }

    @Test public void aTickedHospitalComesWithItsDaysAndTarget() {
        MainActivity a = two();
        a.makeRoster(Arrays.asList(0));
        assertEquals("the second roster exists", Arrays.asList(1, 2), a.rosters());
        assertEquals("and it holds the hospital he ticked", 2, a.activeRoster());
        assertEquals("only that one", Arrays.asList(0), a.hids());
        assertEquals("with its name", "صيدناوي", a.hospName(0));
        assertEquals("and its unit", 12, a.unitOf(0));
        assertEquals("and its target", "17/1", a.sp.getString("hsl_0", ""));
        assertEquals("and its shifts are the same shifts", 1, a.db().shiftCounts()[0]);
    }

    @Test public void theOldRosterKeepsThemUntilHeSaysOtherwise() {
        MainActivity a = two();
        a.makeRoster(Arrays.asList(0));
        assertTrue("still in the first roster too", a.inRoster(0, 1));
        a.takeOut(Arrays.asList(0), Arrays.asList(1));
        assertTrue("out of the first", !a.inRoster(0, 1));
        assertEquals("still in the new one", Arrays.asList(0), a.hids());
        a.switchRoster(1);
        assertEquals("and the first roster now holds only the other hospital", Arrays.asList(1), a.hids());
        assertEquals("whose record is untouched", "الجوي", a.sp.getString("h1", ""));
    }

    /**
     * Replaced rule: "an empty pick still gets one blank hospital". The sealed plan's makeRoster item sends an empty
     * pick to the guided setup instead, so nothing is saved until he has named the hospital - a nameless record is
     * exactly what SetupNoNamelessHospitalTest exists to stop.
     */
    @Test public void anEmptyPickOpensTheSetupAndSavesNothing() {
        MainActivity a = two();
        a.makeRoster(new java.util.ArrayList<Integer>());
        assertTrue("the guided setup is running", a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertTrue("and it is the new-roster path", a.sp.getInt(SetupScreen.K_NEW_ROSTER, 0) > 0);
        assertEquals("no roster was made", 1, a.activeRoster());
        assertEquals("and no hospital was created", Arrays.asList(0, 1), a.hids());
    }
}
