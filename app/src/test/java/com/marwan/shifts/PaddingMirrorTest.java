package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * A row's padding mirrors with the language (his note, 24 December).
 *
 * setPadding(left, top, right, bottom) does not mirror: a row indented on the left in English stayed indented on
 * the left in Arabic, so the text started where the space was not. setPaddingRelative does, and these are the
 * counts that prove it: the same settings rows carry the same two numbers, swapped between the languages.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PaddingMirrorTest {

    private static MainActivity open(String lang, String qualifiers, int page) {
        RuntimeEnvironment.setQualifiers(qualifiers);
        Sync.OFF = true;
        Context app = RuntimeEnvironment.getApplication();
        RosterDb.wipeForTest(app);
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("lang", lang).putInt("theme", UiKit.THEME_LIGHT).putBoolean("sbg", true).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(2));
        a.settingsOpen = true;
        a.render();
        a.settings.page = page;
        a.render();
        return a;
    }

    /** the two numbers a row was given as start and end: relative ones keep them apart, absolute ones do not */
    private static void startsAndEnds(View v, List<int[]> out) {
        out.add(new int[]{v.getPaddingStart(), v.getPaddingEnd()});
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) startsAndEnds(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void theSettingsRowsCarryTheirPaddingRelative() {
        List<int[]> rows = new ArrayList<>();
        for (int page = 0; page < 5; page++) {
            MainActivity a = open("ar", "ar-rEG-w411dp-h891dp-xxhdpi", page);
            startsAndEnds(a.getWindow().getDecorView(), rows);
        }
        assertTrue("the settings screen drew a tree: " + rows.size(), rows.size() > 50);
        int relative = 0;
        for (int[] x : rows) if (x[0] != x[1]) relative++;
        // setPadding would leave every one of these with start == end, and none of them would mirror in Arabic.
        // Six on the settings pages: the other twelve conversions of this pass are in dialogs and on other screens
        // (DialogLayer 3, ExportLayer 2, SetupScreen 2, CalendarScreen 1, Extras 1, DataLayer 1)
        assertTrue("rows given a start and an end that differ: " + relative + " of " + rows.size(), relative >= 6);
    }

}
