package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;

/**
 * One name per hospital in a roster, asked the same way in both places (the fifth review, item 4).
 *
 * The hospital editor refused a duplicate name and the first run did not: the same name twice in one roster is two
 * hospitals he cannot tell apart. The rule is one function now, and this holds what it answers.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NameTakenTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString("hids", "0,1,2").putString("h0", "صيدناوي").putString("h1", "الجوي").putString("h2", "الرحمة").commit();
        a.hidsC = null;
        android.content.SharedPreferences.Editor e = a.sp.edit();
        DataLayer.setRosters(e, 0, Arrays.asList(1));
        DataLayer.setRosters(e, 1, Arrays.asList(1));
        DataLayer.setRosters(e, 2, Arrays.asList(2));   // another roster
        e.commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aNameInTheSameRosterIsTaken() {
        MainActivity a = app();
        assertTrue("صيدناوي is already in roster 1", a.nameTakenInRoster(1, "صيدناوي"));
    }

    @Test public void aNameInAnotherRosterIsFree() {
        MainActivity a = app();
        assertFalse("الرحمة is in roster 2, not this one", a.nameTakenInRoster(0, "الرحمة"));
    }

    @Test public void theHospitalsOwnNameIsNotItsDuplicate() {
        MainActivity a = app();
        assertFalse("a hospital may keep its own name", a.nameTakenInRoster(0, "صيدناوي"));
    }

    @Test public void anEmptyNameIsNotAClash() {
        MainActivity a = app();
        assertFalse("an empty name is the caller's business, not this rule's", a.nameTakenInRoster(0, "  "));
    }
}
