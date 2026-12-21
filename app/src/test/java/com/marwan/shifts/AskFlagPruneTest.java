package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * Muse's finding: the flags that stop a shift being asked about twice are written per shift and were never removed,
 * so a long install collected one for every shift it ever asked about. A flag for a day already behind him can never
 * be consulted again.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AskFlagPruneTest {

    @Test public void anOldFlagGoesAndAUsefulOneStays() {
        MainActivity a = AbsentPayTest.app();
        Calendar old = (Calendar) a.today().clone();
        old.add(Calendar.DAY_OF_MONTH, -30);
        Calendar next = (Calendar) a.today().clone();
        next.add(Calendar.DAY_OF_MONTH, 1);
        String oldFlag = "asked_" + MainActivity.key(old) + "_0_0";
        String newFlag = "asked_" + MainActivity.key(next) + "_0_0";
        a.sp.edit().putBoolean(oldFlag, true).putBoolean(newFlag, true).commit();
        Reminder.pruneAskFlags(a);
        assertFalse("a flag from a month ago is gone", a.sp.contains(oldFlag));
        assertTrue("the flag for tomorrow's shift stays", a.sp.contains(newFlag));
    }
}
