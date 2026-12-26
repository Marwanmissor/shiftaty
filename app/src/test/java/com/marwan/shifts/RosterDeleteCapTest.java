package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A roster holds four hospitals. Deleting one whose hospitals would not fit in the roster they move to is refused,
 * with the reason - never done by dropping a hospital to make room.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterDeleteCapTest {

    static MainActivity open() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        // six hospitals: four in roster 1, two in roster 2 and nowhere else
        android.content.SharedPreferences.Editor e = a.sp.edit();
        e.putString("hids", "0,1,2,3,4,5");
        for (int h = 0; h <= 3; h++) e.putString("hrs" + h, "1");
        e.putString("hrs4", "2");
        e.putString("hrs5", "2");
        e.commit();
        a.hidsC = null;
        return a;
    }

    @Test public void hospitalsWithNoRoomGoOnlyOnASecondYes() {
        MainActivity a = open();
        assertFalse("deleting the two into the four is not a one-screen delete", a.canDeleteRoster(2));
        assertEquals("both hospitals have nowhere to go", 2, a.homelessIn(2).size());
        a.confirmDeleteRoster(2);   // the second screen, naming them
        assertTrue("the roster is still there until he says yes", a.rosters().contains(2));
        assertEquals("and so are its hospitals", 6, a.allHids().size());
        java.util.List<Integer> homeless = a.homelessIn(2);
        a.deleteRosterWith(2, homeless);
        assertFalse("the roster went on his yes", a.rosters().contains(2));
        assertEquals("its hospitals went with it", 4, a.allHids().size());
    }

    @Test public void aRosterWhoseHospitalsFitGoes() {
        MainActivity a = open();
        // two hospitals in roster 1, two in roster 2: the two fit in the two
        android.content.SharedPreferences.Editor e = a.sp.edit();
        e.putString("hids", "0,1,4,5");
        e.putString("hrs0", "1");
        e.putString("hrs1", "1");
        e.commit();
        a.hidsC = null;
        assertTrue("with room, one confirmation is enough", a.canDeleteRoster(2));
        assertEquals("nothing has nowhere to go", 0, a.homelessIn(2).size());
        a.deleteRoster(2);
        assertFalse("roster 2 is gone", a.rosters().contains(2));
        assertEquals("no hospital was lost", 4, a.allHids().size());
    }
}
