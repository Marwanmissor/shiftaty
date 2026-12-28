package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The look page is one list. His decision of 26 December is that a theme and its shape are one thing, so the six looks
 * come first and a palette on its own is under advanced colours - not a palette grid above a template section, which
 * is what the page was.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LookPageOneListTest {

    private MainActivity a;
    private SettingsScreen s;
    private LinearLayout root;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        s = new SettingsScreen(a);
        root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        s.lookPage(root);
    }

    @org.junit.After public void real() { TestClock.real(); }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(String.valueOf(((TextView) v).getText()));
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void theSixLooksComeBeforeAnyPaletteGrid() {
        List<String> all = new ArrayList<>();
        texts(root, all);
        String joined = String.join(" | ", all);
        assertTrue("the page carries the advanced colours section: " + joined, joined.contains(Loc.s(R.string.look_advanced)));
        assertTrue("and the looks themselves: " + joined, joined.contains(Loc.s(R.string.preset_label)));
        int looks = indexOf(joined, Loc.s(R.string.preset_label));
        int advanced = indexOf(joined, Loc.s(R.string.look_advanced));
        assertTrue("the looks come before the palettes: looks at " + looks + ", advanced at " + advanced,
                looks >= 0 && advanced >= 0 && looks < advanced);
    }

    private static int indexOf(String haystack, String needle) { return haystack.indexOf(needle); }

    /**
     * The rule this replaces was "six looks on the page". The sealed release plan's looks table has twenty rows and the
     * page lists one card per row, so the count follows the table: twenty.
     */
    @Test public void everyLookOnThePageIsOneOfTheTwenty() {
        List<String> all = new ArrayList<>();
        texts(root, all);
        for (Presets.Preset p : Presets.ALL)
            assertTrue("the page lists " + p.name(), all.contains(p.name()));
        assertEquals("twenty looks on the page", 20, Presets.ALL.length);
    }
}
