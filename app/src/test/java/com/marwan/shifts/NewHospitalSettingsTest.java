package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A hospital made from the Settings editor is written on Save, and the editor writes the unit and the colour the
 * moment he picks them. Both used to be thrown away: the unit was only stored for ids already in the hospital list,
 * and the colour was overwritten with the palette entry for the id.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NewHospitalSettingsTest {

    private MainActivity a;

    private MainActivity fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Beta1CountingTest.install("0");
        return a;
    }

    @Test public void aNewHospitalKeepsTheUnitHePicked() {
        MainActivity a = fresh();
        int nid = SettingsScreen.canAddHospital(a);
        assertTrue("there is a free record", nid > 0);
        a.setUnit(nid, 24);       // the picker, while the editor is still open
        a.persistHospital(nid);   // Save, which is what makes the record
        assertEquals("the unit he picked survives Save", 24, a.unitOf(nid));
    }

    @Test public void aNewHospitalKeepsTheColourHePicked() {
        MainActivity a = fresh();
        int nid = SettingsScreen.canAddHospital(a);
        assertTrue("there is a free record", nid > 0);
        int pick = MainActivity.PALETTE[(nid + 3) % MainActivity.PALETTE.length];
        a.sp.edit().putInt("hc" + nid, pick).commit();
        a.persistHospital(nid);
        assertEquals("the colour he picked survives Save", pick, a.hospColorRaw(nid));
    }
}
