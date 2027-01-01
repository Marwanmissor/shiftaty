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
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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
        // setQualifiers only reaches the configuration once the looper runs, so a pass that did not idle here built its
        // views from the previous pass's language: that is the one-pass lag the frames showed
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        // the language goes into the preferences before the activity exists: the app reads it once, when it attaches
        // its strings and its direction, so a frame whose language was written afterwards was drawn in the language of
        // the pass before it - the lag the three frames showed, and the reason two Arabic frames disagreed
        RuntimeEnvironment.getApplication().getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE)
                .edit().clear().putString("lang", lang).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // his own names, one of them the long one that makes the cell honest
        a.sp.edit().putString("hids", "0,1")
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
        // and the same again after the theme, so the theme's own reads and the draw see one language
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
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

    /**
     * One real assertion, and the one the picture exists to prove: a day carrying two shifts draws both codes. Without
     * it this class drew whatever it drew and stayed green - a picture, not a check (his decision, 1 January).
     */
    @Test public void theTwoShiftCellDrawsBothCodes() {
        MainActivity a = seeded("ar");
        a.tab = MainActivity.TAB_CAL;
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        Calendar d1 = (Calendar) a.periodStart().clone();
        d1.add(Calendar.DAY_OF_MONTH, 9);
        android.view.View cell = a.cellViews.get(a.key(d1));
        assertNotNull("the two-shift day is drawn", cell);
        StringBuilder sb = new StringBuilder();
        texts(cell, sb);
        String t = sb.toString();
        assertTrue("both shifts' codes are on the cell: " + t,
                t.contains(MainActivity.KIND_NAME[2]) && t.contains(MainActivity.KIND_NAME[1]));
    }

    private static void texts(android.view.View v, StringBuilder out) {
        if (v instanceof android.widget.TextView) out.append(((android.widget.TextView) v).getText()).append('\n');
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }
}
