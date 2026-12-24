package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The two shape defects he found on build 79, as pictures: the borders still drawn on the calendar's day cells, its
 * date bar and its chips, and the six attendance buttons on Today that had lost their gaps. Four frames, the two
 * screens he sent, in the two themes and the two languages.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ShapeFixShotsTest {

    static void frame(String lang, int theme, boolean night, int tab, String name) throws Exception {
        MainActivity a = ShotTest.openQ(night
                ? lang + "-w411dp-h891dp-night-xxhdpi"
                : lang + "-w411dp-h891dp-xxhdpi", theme, true);
        ShotTest.seed(a);
        // the answers belong to a shift that has begun: this morning the night that started yesterday evening is
        // the one running, which is the state his screenshot was taken in
        java.util.Calendar y = (java.util.Calendar) a.today().clone();
        y.add(java.util.Calendar.DAY_OF_MONTH, -1);
        String ky = a.key(y);
        java.util.List<int[]> ly = a.shiftsOnL("d_", ky);
        a.putShift(ky, ly, 1, 0);
        a.saveShifts(ky, ly);
        UiKit.applyTheme(a, theme);
        UiKit.RTL = !"en".equals(lang);
        a.tab = tab;
        a.render();
        ThemeShotsTest.shot(a, name);
    }

    @Test public void calendarLightAr() throws Exception { frame("ar", UiKit.THEME_LIGHT, false, 1, "fix-cal-light-ar"); }
    @Test public void calendarDarkAr() throws Exception { frame("ar", UiKit.THEME_DARK, true, 1, "fix-cal-dark-ar"); }
    @Test public void todayAr() throws Exception { frame("ar", UiKit.THEME_LIGHT, false, 0, "fix-today-ar"); }
    @Test public void todayEn() throws Exception { frame("en", UiKit.THEME_LIGHT, false, 0, "fix-today-en"); }

    /** The bottom of the page at the largest font, scrolled to its end: where the last line comes to rest. */
    @Test @Config(fontScale = 1.3f) public void todayBottomAtLargestFont() throws Exception {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = true;
        a.tab = 0;
        a.render();
        a.sv.scrollTo(0, 100000);
        ThemeShotsTest.shot(a, "fix-today-ar-1_3-bottom");
    }

    /** The largest font Android offers: the six labels are longer than their chips at this scale. */
    @Test @Config(fontScale = 1.3f) public void todayArLargestFont() throws Exception {
        frame("ar", UiKit.THEME_LIGHT, false, 0, "fix-today-ar-1_3");
    }
}
