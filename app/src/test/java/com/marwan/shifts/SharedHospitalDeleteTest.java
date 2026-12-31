package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * D6: a hospital record is one thing for every roster, so deleting it from the roster on screen used to take it out
 * of a roster he was not looking at - its name, its unit, its target and every shift of it. It is refused instead,
 * and said so in words.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SharedHospitalDeleteTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // hospital 0 sits in two rosters, hospital 1 in the first one only
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("hrs0", "1,2").putString("hrs1", "1").putInt("roster", 1).commit();
        a.hidsC = null;
    }

    @After public void real() { TestClock.real(); Sync.OFF = false; }

    @Test public void aHospitalInTwoRostersIsNotDeletedFromOne() {
        assertTrue("the fixture has it in two rosters", a.rostersOf(0).size() > 1);
        a.deleteHospital(0);
        assertTrue("it is still on the phone", a.allHids().contains(0));
        assertEquals("with its name", "مستشفى أ", a.sp.getString("h0", ""));
        assertEquals("and its unit", 12, a.sp.getInt("htu_0", 0));
    }

    @Test public void aHospitalInOneRosterStillGoes() {
        assertEquals("the fixture has it in one roster", 1, a.rostersOf(1).size());
        a.deleteHospital(1);
        assertFalse("it is gone", a.allHids().contains(1));
    }
}
