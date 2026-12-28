package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Two hospitals that wear different colours read differently in the calendar. Both were blue on his phone (video 3):
 * the calendar reads the stored colour (DataLayer.hospColor), so this pins the path from what setup writes to what the
 * calendar draws, and it says whether the fallback alone can make two hospitals the same colour.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class HospitalColourTest {

    MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Beta1CountingTest.install("0");
    }

    @Test public void theColourSetupStoresIsTheColourTheCalendarReads() {
        int second = a.createHospital();
        assertTrue("the fixture needs a second hospital", second > 0);
        int purple = MainActivity.PALETTE[5];
        a.sp.edit().putInt("hc0", MainActivity.PALETTE[0]).putInt("hc" + second, purple).apply();
        a.hidsC = null;
        assertNotEquals("the two hospitals do not read as one colour",
                a.hospColor(0), a.hospColor(second));
        assertEquals("the second hospital wears the colour he picked", a.matte(purple), a.hospColor(second));
    }

    @Test public void aHospitalWithNoStoredColourFallsBackToItsOwnPaletteSlot() {
        int second = a.createHospital();
        a.sp.edit().remove("hc0").remove("hc" + second).apply();
        a.hidsC = null;
        int p0 = MainActivity.PALETTE[0 % MainActivity.PALETTE.length];
        int p1 = MainActivity.PALETTE[second % MainActivity.PALETTE.length];
        assertEquals("the first falls back to its slot", a.matte(p0), a.hospColor(0));
        assertEquals("the second to its own", a.matte(p1), a.hospColor(second));
        assertNotEquals("and two ids in one roster do not share a slot", p0, p1);
    }
}
