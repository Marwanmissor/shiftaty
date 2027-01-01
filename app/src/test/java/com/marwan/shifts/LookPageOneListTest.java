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

    /** One list of six. The page carried twenty templates and then six colour cards that left the shape behind. */
    @Test public void thePageListsTheSixThemesOnce() {
        List<String> all = new ArrayList<>();
        texts(root, all);
        for (int f = 0; f < UiKit.FAMILIES.length; f++)
            assertEquals("the page lists " + Presets.ALL[f].name() + " once", 1,
                    java.util.Collections.frequency(all, Presets.ALL[f].name()));
        for (int f = UiKit.FAMILIES.length; f < Presets.ALL.length; f++)
            assertEquals("and no other template: " + Presets.ALL[f].name(), 0,
                    java.util.Collections.frequency(all, Presets.ALL[f].name()));
    }
}
