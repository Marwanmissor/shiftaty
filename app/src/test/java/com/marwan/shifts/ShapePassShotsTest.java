package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Calendar;

/**
 * The shape pass as pictures (his voice note, 24 December): softer corners and no outline anywhere, seen on Today, the
 * calendar and the settings board, in a light theme, a dark one, the AMOLED one and one with an accent, in both
 * languages. He sees these before any build.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ShapePassShotsTest {

    /** A roster with something on it, so the screens are not empty. */
    static void seed(MainActivity a) {
        Calendar d = (Calendar) a.periodStart().clone();
        for (int k = 0; k < 9; k++) {
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{k % 3, k % 2, 0, 0}})));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    static void frames(String tag, int theme, boolean night) throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int tab : new int[]{0, 1, 3}) {
                // a dark theme is dark because the phone is in night mode: without the qualifier it resolves to the
                // day theme and the frame is a copy of the light one
                MainActivity a = ShotTest.openQ(night
                        ? lang + "-w411dp-h891dp-night-xxhdpi"
                        : lang + "-w411dp-h891dp-xxhdpi", theme, true);
                seed(a);
                a.sp.edit().putInt("tab", tab).commit();
                // the theme is applied to this process explicitly: the activity's own onCreate resolves it, and a
                // render that relied on that came out as the light theme for two of the four
                UiKit.applyTheme(a, theme);
                UiKit.RTL = !"en".equals(lang);
                a.tab = tab;
                a.render();
                ThemeShotsTest.shot(a, "shape-" + tag + "-" + lang + "-t" + tab);
            }
        }
    }

    @Test public void light() throws Exception { frames("light", UiKit.THEME_LIGHT, false); }
    @Test public void dark() throws Exception { frames("dark", UiKit.THEME_DARK, true); }
    @Test public void amoled() throws Exception { frames("amoled", UiKit.THEME_AMOLED, true); }
    @Test public void accent() throws Exception { frames("accent", UiKit.THEME_EMERALD, false); }

    /**
     * Five rows on a small phone: four hospitals and one track, the case where the rings used to disappear (M13). The
     * frame is here so the card's height can be looked at rather than argued about.
     */
    @Test public void fiveRowsOnASmallPhone() throws Exception {
        MainActivity a = ShotTest.openQ("ar-w360dp-h640dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        a.sp.edit().putString("hids", "0,1,2,3,4").putInt("roster", 1)
                .putInt("hp4", 0).putString("tn4", "\u062a\u0627\u0646\u064a").commit();
        for (int h : new int[]{0, 1, 2, 3, 4}) a.sp.edit().putString("hrs" + h, "1").commit();
        a.hidsC = null;
        java.util.Calendar d = (java.util.Calendar) a.periodStart().clone();
        for (int k = 0; k < 9; k++) {
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(java.util.Arrays.asList(
                    new int[][]{{k % 3, 0, 0, 0}, {k % 3, 1, 0, 0}, {k % 3, 2, 0, 0}, {k % 3, 3, 0, 0}, {k % 3, 4, 0, 0}})));
            d.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        UiKit.RTL = true;
        a.tab = 0;
        a.render();
        ThemeShotsTest.shot(a, "shape-five-rows-ar");
    }
}
