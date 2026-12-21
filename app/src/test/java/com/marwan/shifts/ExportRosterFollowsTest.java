package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding: the export sheet initialised its roster only the first time it was opened, so after he switched
 * rosters on the main screen the sheet still exported the previous one, while its own comment calls it the roster he
 * came from.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExportRosterFollowsTest {

    @Test public void theSheetExportsTheRosterHeIsOn() {
        MainActivity a = AbsentPayTest.app();
        a.sp.edit().putString("hids", "0,1").putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("hr0", 1).putInt("hr1", 2).putInt("roster", 1).commit();
        a.hidsC = null;
        a.expRoster = 1;
        a.sp.edit().putInt("roster", 2).commit();
        a.exportDialog();
        assertEquals("the sheet followed him to the other roster", 2, a.expRoster);
        assertEquals("and that is the roster he is on", a.activeRoster(), a.expRoster);
    }
}
