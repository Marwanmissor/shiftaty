package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * DeepSeek's finding: a new roster was numbered from the rosters that still hold a hospital, so emptying roster 2
 * dropped it from the list and the next new roster took number 2 again, inheriting the name he had given the old one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterNumberReuseTest {

    @Test public void anEmptiedRosterDoesNotGiveItsNumberAway() {
        MainActivity a = AbsentPayTest.app();
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").putInt("hr0", 1)
                .putInt("rn2", 0).putString("rn2", "روستر قديم").commit();
        a.hidsC = null;
        // roster 2 exists only as a name now: nothing holds it any more
        assertFalse("it is not in the list of rosters holding a hospital", a.rosters().contains(2));
        a.makeRoster(new ArrayList<>(Arrays.asList(0)));
        assertFalse("the new roster did not take its number", a.rosters().contains(2) && a.rosters().size() == 1);
        assertEquals("the new roster is number 3", 3, a.rosters().get(a.rosters().size() - 1).intValue());
        assertEquals("and the old name is still its own", "روستر قديم", a.sp.getString("rn2", ""));
    }
}
