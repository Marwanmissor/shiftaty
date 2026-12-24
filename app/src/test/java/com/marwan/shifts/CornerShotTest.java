package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The corners, drawn in the directions that used to be square: the calendar's cells are the biggest surface on the
 * screen and they were the sharpest (his voice note, 24 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CornerShotTest {

    private static void draw(int theme, String lang, String name) throws Exception {
        // the roster has to be seeded before anything is drawn: an empty harness opens on the first-run steps page and
        // the first attempt at these frames came out on "step 1 of 4" instead of the calendar
        MainActivity a = PerHospitalShotTest.seeded(lang);
        // the frame has to show the month's own furniture: a day with two hospitals on it (the clash pill), and a
        // roster in the month before (the copy button). Without them the calendar renders as an empty month and the
        // two things his picture asked for are simply not on it
        java.util.Calendar cd = (java.util.Calendar) a.periodStart().clone();
        cd.add(java.util.Calendar.DAY_OF_MONTH, 12);
        a.db().putRaw("d_" + a.key(cd), ShiftStore.encode(java.util.Arrays.asList(
                new int[][]{{1, 0, 0, 0}, {2, 1, 0, 0}})));
        java.util.Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        java.util.Calendar pe = PeriodCalc.end(ps);
        for (java.util.Calendar c = (java.util.Calendar) ps.clone(); !c.after(pe); c.add(java.util.Calendar.DAY_OF_MONTH, 1)) {
            a.db().putRaw("d_" + a.key(c), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{1, 0, 0, 0}})));
        }
        UiKit.applyTheme(a, theme);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.tab = MainActivity.TAB_CAL;
        a.render();
        // the tab bar paints its own background when it is made, so a theme applied afterwards left a white bar under
        // a dark page: refresh() is the same call the app makes when the look changes
        if (a.tabBar != null) a.tabBar.refresh();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void calendarDarkArabic() throws Exception { draw(MainActivity.THEME_DARK, "ar", "corner-cal-dark-ar"); }

    @Test public void calendarAmoledArabic() throws Exception { draw(MainActivity.THEME_AMOLED, "ar", "corner-cal-amoled-ar"); }

    @Test public void calendarLightEnglish() throws Exception { draw(MainActivity.THEME_LIGHT, "en", "corner-cal-light-en"); }

    /**
     * The same English page at its foot. The hint wraps to a second line there, and the page carries the tab bar's own
     * space as bottom padding, so the line is reachable by scrolling - this frame is the evidence for that.
     */
    @Test public void calendarLightEnglishFoot() throws Exception {
        MainActivity a = PerHospitalShotTest.seeded("en");
        java.util.Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1);
        java.util.Calendar pe = PeriodCalc.end(ps);
        for (java.util.Calendar c = (java.util.Calendar) ps.clone(); !c.after(pe); c.add(java.util.Calendar.DAY_OF_MONTH, 1)) {
            a.db().putRaw("d_" + a.key(c), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{1, 0, 0, 0}})));
        }
        UiKit.applyTheme(a, MainActivity.THEME_LIGHT);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.tab = MainActivity.TAB_CAL;
        a.render();
        if (a.tabBar != null) a.tabBar.refresh();
        PerHospitalShotTest.shotBottom(a, "corner-cal-light-en-foot");
    }
}
