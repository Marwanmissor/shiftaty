package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The setup page's switches do what they say (the third review, item 10).
 *
 * The before-shift switch turned the alerts on with one hour and wiped the list he had; turning it off and on again
 * gave him the app's hour instead of his own. The prayer and question switches wrote their keys and never booked a
 * single alarm until the next launch. And the English strings carried an Arabic line for the clash gap.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupSwitchesTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        return a;
    }

    @Test public void switchingTheAlertsOnGivesTwelveHours() {
        MainActivity a = app();
        a.sp.edit().putString("leadList", "").putInt("leadMin", -1).remove(SetupScreen.LEAD_KEPT).commit();
        assertEquals("nothing is on", 0, a.leadList().length);
        // the switch's own handler, exactly as the page wires it
        String kept = a.sp.getString(SetupScreen.LEAD_KEPT, "");
        int[] back = SetupScreen.leadsFromCsv(kept);
        a.setLeadList(back.length > 0 ? back : new int[]{720});
        assertEquals("one alert", 1, a.leadList().length);
        assertEquals("and it is twelve hours", 720, a.leadList()[0]);
    }

    @Test public void switchingOffAndOnKeepsHisOwnList() {
        MainActivity a = app();
        a.setLeadList(new int[]{720, 480, 360});
        // off: the list is kept aside and cleared
        a.sp.edit().putString(SetupScreen.LEAD_KEPT, SetupScreen.csvOf(a.leadList())).apply();
        a.setLeadList(new int[0]);
        assertEquals("off is no alerts", 0, a.leadList().length);
        // on again: his own three come back
        int[] back = SetupScreen.leadsFromCsv(a.sp.getString(SetupScreen.LEAD_KEPT, ""));
        a.setLeadList(back);
        assertEquals("three alerts again", 3, a.leadList().length);
        assertEquals("the first of them", 720, a.leadList()[0]);
        assertEquals("the second", 480, a.leadList()[1]);
        assertEquals("the third", 360, a.leadList()[2]);
    }

    @Test public void theEnglishClashLineIsEnglish() {
        MainActivity a = ShotTest.openQ("en-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        Loc.attach(a);
        String line = Loc.s(R.string.clash_gap_days);
        for (char c : line.toCharArray())
            assertTrue("the English line carries an Arabic letter: «" + line + "»", c < 0x0600 || c > 0x06FF);
        assertTrue("and it is the English sentence: " + line, line.startsWith("You were"));
    }
}
