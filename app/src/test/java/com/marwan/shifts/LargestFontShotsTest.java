package com.marwan.shifts;

import android.content.res.Configuration;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;

/** The two screens the cut findings name, at the largest font, to be looked at rather than argued about. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LargestFontShotsTest {

    /**
     * A day that takes a shift at each hospital: the cell he sent on 27 December (day 7, two shifts, the capsule), so
     * the frame that answers it has to hold one of those days - a month of one-shift days cannot show the marker.
     */
    private void twoShiftDays(MainActivity a) {
        for (int d : new int[]{7, 12}) {
            java.util.Calendar c = (java.util.Calendar) a.today().clone();
            c.set(java.util.Calendar.DAY_OF_MONTH, d);
            String k = a.key(c);
            java.util.List<int[]> l = a.shiftsOnL("d_", k);
            a.putShift(k, l, 0, 0);
            a.putShift(k, l, 1, 1);
            a.saveShifts(k, l);
        }
    }

    private MainActivity open(String locale) { return open(locale, true); }

    private MainActivity open(String locale, boolean big) {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open(locale, UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        if (big) {
            Configuration cfg = new Configuration(a.getResources().getConfiguration());
            cfg.fontScale = 1.3f;
            a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        }
        return a;
    }

    @Test public void today() throws Exception {
        MainActivity a = open("ar-rEG");
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "big-today-ar");
        TestClock.real();
    }

    @Test public void calendar() throws Exception {
        MainActivity a = open("ar-rEG");
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "big-calendar-ar");
        TestClock.real();
    }

    @Test public void calendarEnglish() throws Exception {
        MainActivity a = open("en");
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "big-calendar-en");
        TestClock.real();
    }

    @Test public void calendarSmallArabic() throws Exception {
        MainActivity a = open("ar-rEG", false);
        twoShiftDays(a);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "cal-ar-1.0");
        TestClock.real();
    }

    @Test public void calendarSmallEnglish() throws Exception {
        MainActivity a = open("en", false);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "cal-en-1.0");
        TestClock.real();
    }

    @Test public void settingsArabic() throws Exception {
        MainActivity a = open("ar-rEG", false);
        a.openSettings();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "settings-ar");
        TestClock.real();
    }

    @Test public void settingsEnglish() throws Exception {
        MainActivity a = open("en", false);
        a.openSettings();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "settings-en");
        TestClock.real();
    }

    @Test public void calendarBigDark() throws Exception {
        // the look is written before the activity is built, so the night side is what every screen is created in:
        // written afterwards, the window ground stayed the day one and the frame came out pale while the skin was dark
        MainActivity a = ShotTest.openLook("ar-rEG", 0, Selection.NIGHT);
        Configuration cfg = new Configuration(a.getResources().getConfiguration());
        cfg.fontScale = 1.3f;
        a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        twoShiftDays(a);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "cal-big-dark-ar");
        TestClock.real();
    }

    @Test public void calendarBigLight() throws Exception {
        MainActivity a = open("ar-rEG", true);
        twoShiftDays(a);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        ShotTest.shot(a, "cal-big-light-ar");
        TestClock.real();
    }

    /**
     * The month scrolled to its last row at the largest font, dark: the frame that answers whether the grid's last
     * row clears the floating tab bar or comes to rest behind it.
     */
    @Test public void calendarBigDarkBottom() throws Exception {
        MainActivity a = ShotTest.openLook("ar-rEG", 0, Selection.NIGHT);
        Configuration cfg = new Configuration(a.getResources().getConfiguration());
        cfg.fontScale = 1.3f;
        a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        twoShiftDays(a);
        a.tab = 1;
        ShotTest.shotAfter(a, "cal-big-dark-bottom-ar", () -> {
            android.widget.ScrollView sv = a.sv != null ? a.sv : ShotTest.findScroll(a.root);
            if (sv != null) {
                sv.scrollTo(0, Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight()));
            }
        });
        TestClock.real();
    }
}
