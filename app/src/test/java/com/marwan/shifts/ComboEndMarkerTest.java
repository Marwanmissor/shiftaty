package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * A combo shift ends on the clock at its own start, so the roster row in Settings read "08:00 to 08:00": a shift of
 * no length. The Today screen has carried the plus-one for exactly this since it was written; Settings now says it
 * too, and the row must not lose it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ComboEndMarkerTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    @Test public void aComboRowSaysItRunsIntoTheNextDay() {
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        String plus = Loc.rtl ? "+" + MainActivity.ar(1) : "+1";
        assertTrue("the combo row carries the plus-one: " + t, t.contains(plus));
        // and a combo really does end at its own start on the clock, which is why it needs the marker at all
        int ac = -1;
        for (int k = 0; k < MainActivity.KIND_NAME.length; k++)
            if (ShiftStore.END_MIN[k] >= 1440) { ac = k; break; }
        assertTrue("a combo kind exists", ac >= 0);
        assertTrue("and it is marked as crossing midnight", TodayScreen.crossesMidnight(ac));
    }
}
