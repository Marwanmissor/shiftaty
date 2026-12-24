package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;

/**
 * Deleting a hospital leaves nothing of it behind (the fourth review, item 3).
 *
 * Its roster list (hrs) and the mark that says its work type was derived (htypeAuto_) survived the delete, so the
 * next record to take that id inherited them; and the roster numbering read hr alone, so a roster that only a shared
 * hospital named was forgotten.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PurgeHospitalTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1,5").commit();
        a.hidsC = null;
        return a;
    }

    @Test public void nothingOfTheHospitalIsLeftBehind() {
        MainActivity a = app();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 5, Arrays.asList(1, 2));
        e.putBoolean("htypeAuto_5", true).putString("h5", "خمسة").commit();
        a.hidsC = null;
        assertTrue("the hospital has its roster list", a.sp.contains("hrs5"));
        assertTrue("and the derived-type mark", a.sp.contains("htypeAuto_5"));
        a.purgeHospital(5);
        assertFalse("the roster list is gone", a.sp.contains("hrs5"));
        assertFalse("the derived-type mark is gone", a.sp.contains("htypeAuto_5"));
        assertFalse("and the name is gone", a.sp.contains("h5"));
        assertTrue("the hospital is out of the list", !a.allHids().contains(5));
    }

    @Test public void theRosterNumberIsRememberedThroughHrs() {
        MainActivity a = app();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 5, Arrays.asList(1, 3));
        e.remove("hr5").commit();          // only the shared list names roster 3
        a.hidsC = null;
        assertEquals("the highest roster used is three", 3, a.maxRosterUsed());
    }
}
