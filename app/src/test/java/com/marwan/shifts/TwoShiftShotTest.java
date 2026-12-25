package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * A day carrying two shifts, drawn at real size in every theme and both languages: one rounded block split down the
 * middle, one code in each half, each half in its hospital's colour (his pick of 24 December, «الاول»).
 *
 * The month carries a long hospital name as well as the two-shift day, so the two cases are always looked at
 * together: the name is the one that has to give way in a single-shift cell, and it must not touch the block.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TwoShiftShotTest {

    static MainActivity seeded(String lang) {
        RuntimeEnvironment.setQualifiers(lang + (lang.equals("ar") ? "-rEG" : "") + "-w411dp-h891dp-xxhdpi");
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // his own names, one of them the long one that makes the cell honest
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "مستشفى صيدناوي").putString("he0", "Sednaoui Hospital")
                .putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "المستشفى الجوي التخصصي").putString("he1", "Air Force Specialist Hospital")
                .putInt("htu_1", 12).putString("hrs1", "1")
                .putString("lang", lang).commit();
        a.hidsC = null;
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        // the four cases he listed, one after another so they are looked at together:
        //  9  X + N        a twenty-four hour and a night on the same day
        // 10  AC + BC      the two long codes, which are the widest the block has to carry
        // 11  three shifts  the block and the count beside it
        // 12  one shift     the single-shift cell, for the comparison
        Calendar d1 = (Calendar) a.periodStart().clone();
        d1.add(Calendar.DAY_OF_MONTH, 9);
        a.db().putRaw("d_" + a.key(d1), ShiftStore.encode(Arrays.asList(new int[][]{{2, 0, 0, 0}, {1, 1, 0, 0}})));
        Calendar d2 = (Calendar) a.periodStart().clone();
        d2.add(Calendar.DAY_OF_MONTH, 10);
        a.db().putRaw("d_" + a.key(d2), ShiftStore.encode(Arrays.asList(new int[][]{{8, 0, 0, 0}, {9, 1, 0, 0}})));
        Calendar d3 = (Calendar) a.periodStart().clone();
        d3.add(Calendar.DAY_OF_MONTH, 11);
        a.db().putRaw("d_" + a.key(d3), ShiftStore.encode(Arrays.asList(
                new int[][]{{1, 0, 0, 0}, {2, 1, 0, 0}, {0, 0, 0, 0}})));
        Calendar d4 = (Calendar) a.periodStart().clone();
        d4.add(Calendar.DAY_OF_MONTH, 12);
        a.db().putRaw("d_" + a.key(d4), ShiftStore.encode(Arrays.asList(new int[][]{{1, 0, 0, 0}})));
        UiKit.RTL = !"en".equals(lang);
        a.getWindow().getDecorView().setLayoutDirection(UiKit.RTL
                ? android.view.View.LAYOUT_DIRECTION_RTL : android.view.View.LAYOUT_DIRECTION_LTR);
        a.tab = MainActivity.TAB_CAL;
        return a;
    }

    static void shot(int theme, String lang) throws Exception { shot(theme, lang, ""); }

    static void shot(int theme, String lang, String suffix) throws Exception {
        MainActivity a = seeded(lang);
        UiKit.applyTheme(a, theme);
        // the theme is applied after the activity exists and it re-reads the direction from the configuration, so the
        // language's direction is stated again here: the frames are drawn in the language they are named after
        UiKit.RTL = !"en".equals(lang);
        a.getWindow().getDecorView().setLayoutDirection(UiKit.RTL
                ? android.view.View.LAYOUT_DIRECTION_RTL : android.view.View.LAYOUT_DIRECTION_LTR);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.tab = MainActivity.TAB_CAL;
        a.render();
        if (a.tabBar != null) a.tabBar.refresh();
        EmptyStateShotTest.shot(a, "twoshift-a-" + theme + "-" + lang + suffix);
    }

    private static final int[] THEMES = {MainActivity.THEME_DARK, MainActivity.THEME_AMOLED, MainActivity.THEME_LIGHT};

    @Test public void theSplitBlockInEveryTheme() throws Exception {
        for (int t : THEMES) { shot(t, "ar"); shot(t, "en"); }
    }

    /** The same month at 1.3x, where a two-letter code has the least room it will ever have. */
    @Test public void theSameCasesAtALargerFont() throws Exception {
        RuntimeEnvironment.getApplication().getResources().getConfiguration().fontScale = 1.3f;
        // the same theme as the normal-size frames, so the two can be compared directly
        shot(1, "ar", "-big");
        shot(1, "en", "-big");
    }
}
