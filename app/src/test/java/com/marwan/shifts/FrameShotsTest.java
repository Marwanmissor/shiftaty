package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The four frames the release is shown with: Today and the calendar, in Arabic and in English, at the head the
 * build comes from. One test each, so a frame can be drawn again on its own.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FrameShotsTest {

    private static void frame(String lang, int tab, String name) throws Exception {
        MainActivity a = PerHospitalShotTest.seeded(lang);
        UiKit.RTL = !"en".equals(lang);
        // a day shift today and a night tomorrow, so the frame shows the card the screen exists for and not an
        // empty off day
        String k = a.key(a.today());
        java.util.List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        java.util.Calendar tm = (java.util.Calendar) a.today().clone();
        tm.add(java.util.Calendar.DAY_OF_MONTH, 1);
        String kt = a.key(tm);
        java.util.List<int[]> lt = a.shiftsOn(kt);
        a.putShift(kt, lt, 1, 0);
        a.saveShifts(kt, lt);
        a.tab = tab;
        a.render();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void todayArabic() throws Exception { frame("ar", 0, "frame-today-ar"); }

    @Test public void todayEnglish() throws Exception { frame("en", 0, "frame-today-en"); }

    @Test public void calendarArabic() throws Exception { frame("ar", 1, "frame-calendar-ar"); }

    @Test public void calendarEnglish() throws Exception { frame("en", 1, "frame-calendar-en"); }
}
