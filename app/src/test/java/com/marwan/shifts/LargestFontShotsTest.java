package com.marwan.shifts;

import android.content.res.Configuration;
import android.os.Looper;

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
}
