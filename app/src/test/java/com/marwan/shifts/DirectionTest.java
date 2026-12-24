package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.RobolectricTestRunner;

/**
 * The app's own language decides the direction of the window (his note, 24 December).
 *
 * The phone was English and the app Arabic: every string read Arabic, but the window still resolved its direction
 * from the phone, so a row that should run right to left ran left to right. The direction is now forced on the root
 * from the language the app is in, and the phone has no say in it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
public class DirectionTest {

    private static MainActivity open(String lang) {
        RuntimeEnvironment.setQualifiers("en-rUS-w411dp-h891dp-xxhdpi");
        Sync.OFF = true;
        Context app = RuntimeEnvironment.getApplication();
        RosterDb.wipeForTest(app);
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("lang", lang).putInt("theme", UiKit.THEME_LIGHT).putBoolean("sbg", true).commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    @Test public void arabicOnAnEnglishPhoneIsRightToLeft() {
        MainActivity a = open("ar");
        assertTrue("the app reads Arabic", !Loc.en);
        assertTrue("and it lays out right to left", Loc.rtl);
        assertEquals("the window follows the app's language, not the phone's",
                View.LAYOUT_DIRECTION_RTL, a.getWindow().getDecorView().getLayoutDirection());
        View root = a.findViewById(android.R.id.content);
        assertTrue("and so does the root under it", root != null);
        assertEquals("the content root is right to left too",
                View.LAYOUT_DIRECTION_RTL, ((android.view.ViewGroup) root).getChildAt(0).getLayoutDirection());
    }

    @Test public void englishOnAnEnglishPhoneStaysLeftToRight() {
        MainActivity a = open("en");
        assertTrue("the app reads English", Loc.en);
        assertTrue("and lays out left to right", !Loc.rtl);
        assertEquals("the window is left to right",
                View.LAYOUT_DIRECTION_LTR, a.getWindow().getDecorView().getLayoutDirection());
    }
}
