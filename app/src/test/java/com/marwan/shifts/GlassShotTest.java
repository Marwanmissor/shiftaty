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
 * Liquid Glass drawn at the size of the phone, at night and by day, on the two screens he opens first.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GlassShotTest {

    static MainActivity seeded(String lang) {
        RuntimeEnvironment.setQualifiers(lang + (lang.equals("ar") ? "-rEG" : "") + "-w411dp-h891dp-xxhdpi");
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "مستشفى صيدناوي").putString("he0", "Sednaoui Hospital")
                .putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "المستشفى الجوي التخصصي").putString("he1", "Air Force Specialist Hospital")
                .putInt("htu_1", 12).putString("hrs1", "1")
                .putString("lang", lang).commit();
        a.hidsC = null;
        // a month that looks like his: day, night and off across two hospitals, and the past days answered - a frame
        // drawn off an empty roster showed half a screen of nothing and a month of one colour, which is not the app
        ShotTest.seed(a);
        prayer(a);
        UiKit.RTL = !"en".equals(lang);
        a.getWindow().getDecorView().setLayoutDirection(UiKit.RTL
                ? android.view.View.LAYOUT_DIRECTION_RTL : android.view.View.LAYOUT_DIRECTION_LTR);
        return a;
    }

    /** The month of prayer times the Today screen's strip reads, so the frame shows the row he actually has. */
    static void prayer(MainActivity a) {
        try {
            org.json.JSONObject root = new org.json.JSONObject();
            Calendar c = (Calendar) a.periodStart().clone();
            c.add(Calendar.DAY_OF_MONTH, -10);
            for (int i = 0; i < 70; i++) {
                String k = PrayerCache.key(c), m = k.substring(0, 7);
                org.json.JSONObject mm = root.optJSONObject(m);
                if (mm == null) { mm = new org.json.JSONObject(); root.put(m, mm); }
                mm.put(k, new org.json.JSONArray(new String[]{"05:12", "06:41", "12:03", "15:22", "17:38"}));
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            a.sp.edit().putString(PrayerCache.K_CACHE, root.toString()).commit();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static void shot(int theme, int tab, String name) throws Exception {
        MainActivity a = seeded("ar");
        UiKit.applyTheme(a, theme);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.tab = tab;
        a.render();
        if (a.tabBar != null) a.tabBar.refresh();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void liquidGlassNight() throws Exception {
        shot(UiKit.THEME_GLASS_NIGHT, 0, "glass-night-today");
        shot(UiKit.THEME_GLASS_NIGHT, 1, "glass-night-calendar");
    }

    @Test public void liquidGlassDay() throws Exception {
        shot(UiKit.THEME_GLASS_DAY, 0, "glass-day-today");
        shot(UiKit.THEME_GLASS_DAY, 1, "glass-day-calendar");
    }
}
