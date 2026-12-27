package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

/**
 * The step counter, screen by screen: «خطوة ٢ من ٤» has to be on the second screen, not the third. He saw the count one
 * behind the page he was on, so this walks the four screens and reads the number the header actually prints.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupStepCountTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    /** The first line of the header: the step count. */
    private static String counter(View v) {
        if (v instanceof TextView) {
            String t = String.valueOf(((TextView) v).getText());
            if (t.contains("من") || t.toLowerCase().contains(" of ")) return t;
            return null;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                String t = counter(g.getChildAt(i));
                if (t != null) return t;
            }
        }
        return null;
    }

    @Test public void everyScreenCountsItself() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 0).commit();
        a.hidsC = null;
        for (int step = 0; step < SetupScreen.STEPS; step++) {
            a.sp.edit().putInt(SetupScreen.K_STEP, step).putBoolean(SetupScreen.K_RUNNING, true).commit();
            a.render();
            idle();
            String seen = counter(a.root);
            assertNotNull("screen " + (step + 1) + " prints a step count", seen);
            String want = MainActivity.ar(step + 1);
            assertTrue("screen " + (step + 1) + " counts itself: it printed «" + seen + "», wanted " + want + " in it",
                    seen.contains(want));
        }
    }
}
