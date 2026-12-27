package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

/**
 * The layout direction has one home: Loc resolves the language, and the window takes its direction from that. Nothing
 * else sets it, so a screen cannot disagree with the app about which way it reads.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DirectionSourceTest {

    private MainActivity open(String lang) {
        RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE)
                .edit().clear().putString("lang", lang).commit();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        return a;
    }

    @Test public void theWindowFollowsTheLanguage() {
        MainActivity ar = open("ar");
        assertEquals("the app in Arabic reads right to left", View.LAYOUT_DIRECTION_RTL, ar.fl.getLayoutDirection());
        assertEquals("and the window with it", View.LAYOUT_DIRECTION_RTL,
                ar.getWindow().getDecorView().getLayoutDirection());
        MainActivity en = open("en");
        assertEquals("the app in English reads left to right", View.LAYOUT_DIRECTION_LTR, en.fl.getLayoutDirection());
        assertEquals("and the window with it", View.LAYOUT_DIRECTION_LTR,
                en.getWindow().getDecorView().getLayoutDirection());
    }

    @Test public void applyDirectionIsTheOnlySetter() {
        MainActivity a = open("ar");
        View plain = new View(a);
        plain.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        Loc.applyDirection(plain);
        assertEquals("Loc sets the direction from the language", View.LAYOUT_DIRECTION_RTL, plain.getLayoutDirection());
        a.sp.edit().putString("lang", "en").commit();
        Loc.attach(a);
        Loc.applyDirection(plain);
        assertEquals("and follows a language change", View.LAYOUT_DIRECTION_LTR, plain.getLayoutDirection());
    }
}
