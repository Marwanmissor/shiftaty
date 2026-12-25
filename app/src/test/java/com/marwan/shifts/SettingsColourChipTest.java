package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A colour another hospital of this roster already wears is shown locked in the editor: dimmed, not tappable, and with
 * the owner's name on it. It used to be offered as free like the other nine, so he could pick a colour that was taken
 * and end up with two hospitals in one colour on the calendar (video 3, item 4). The first run's step already did this;
 * both now read the same function.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SettingsColourChipTest {

    MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Beta1CountingTest.install("0");
    }

    static View dotOf(View chip) { return ((ViewGroup) chip).getChildAt(0); }

    @Test public void theOtherHospitalsColourIsFoundInTheSameRoster() {
        int second = a.createHospital();
        assertTrue("the fixture needs a second hospital", second > 0);
        a.sp.edit().putInt("hc0", MainActivity.PALETTE[0]).putInt("hc" + second, MainActivity.PALETTE[5]).apply();
        a.hidsC = null;
        assertEquals("the colour the first wears is known to the second's editor",
                0, a.colourOwner(MainActivity.PALETTE[0], a.rosterOf(second), second));
    }

    @Test public void aTakenColourIsDimmedAndNamed() {
        int second = a.createHospital();
        SettingsScreen s = new SettingsScreen(a);
        View chip = s.colourChip(MainActivity.PALETTE[0], second, false, 0);
        assertTrue("the dot is dimmed so it reads as unavailable", dotOf(chip).getAlpha() < 0.5f);
        assertNotNull("and it says whose it is", chip.getContentDescription());
        assertTrue("by name: " + chip.getContentDescription(),
                chip.getContentDescription().toString().contains(a.hospName(0)));
        assertTrue("and it does not take a tap", !chip.isClickable());
    }

    @Test public void aFreeColourStillTakesTheTap() {
        int second = a.createHospital();
        SettingsScreen s = new SettingsScreen(a);
        View chip = s.colourChip(MainActivity.PALETTE[5], second, false, -1);
        assertTrue("a free colour is tappable", chip.isClickable());
        assertEquals("and is drawn at full strength", 1.0f, dotOf(chip).getAlpha(), 0.001f);
    }
}
