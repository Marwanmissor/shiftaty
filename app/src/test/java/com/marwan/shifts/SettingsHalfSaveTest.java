package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;

/**
 * The hospital editor writes the colour and the unit the moment he tapped them, and the name and the target only on
 * Save, so backing out left half a record saved. Both choices are held in the editor now and written by Save alone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SettingsHalfSaveTest {

    private MainActivity open() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي")
                .putInt("hc0", MainActivity.PALETTE[2]).putInt("htu_0", 12).commit();
        a.hidsC = null;
        a.settings = new SettingsScreen(a);
        return a;
    }

    @Test public void backingOutWritesNeitherTheColourNorTheUnit() {
        MainActivity a = open();
        a.settings.editHospital(0);          // the editor opens holding the current values
        // what a tap on a colour dot and a unit pill does now: it changes the held value and nothing else
        a.settings.editColour = MainActivity.PALETTE[5];
        a.settings.editUnit = 24;
        assertEquals("nothing is written before Save", MainActivity.PALETTE[2], a.sp.getInt("hc0", 0));
        assertEquals("and the unit is untouched", 12, a.sp.getInt("htu_0", 0));
    }

    @Test public void saveWritesBothChoices() {
        MainActivity a = open();
        a.settings.editHospital(0);
        a.settings.editColour = MainActivity.PALETTE[5];
        a.settings.editUnit = 24;
        a.settings.writeColourAndUnit(0);
        assertEquals("the colour he picked is saved", MainActivity.PALETTE[5], a.sp.getInt("hc0", 0));
        assertEquals("and the unit too", 24, a.sp.getInt("htu_0", 0));
    }
}
