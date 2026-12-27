package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The custom panel's save: the days it was opened for land in the roster with the pair it was holding, the selection
 * is cleared, and the panel does not leave anything half written.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CustomDaysTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private View find(View v, String text) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).startsWith(text)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = find(g.getChildAt(i), text);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    @Test public void thePanelSavesEveryDayItOpenedFor() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        a.tab = 1;
        a.render();
        idle();
        List<String> days = new ArrayList<>();
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) { days.add(a.key(c)); c.add(Calendar.DAY_OF_MONTH, 1); }
        a.selMode = true;
        a.selected.clear();
        a.selected.addAll(days);
        a.selKind = 1;
        a.selHosp = 0;
        a.customDialog();
        idle();
        assertEquals("the panel opens one row per selected day", 3, a.customChosen.size());
        android.app.AlertDialog dlg = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNotNull("the panel is up", dlg);
        View save = find(dlg.getWindow().getDecorView(), Loc.s(R.string.custom_save).split("%")[0]);
        assertNotNull("the panel carries its save", save);
        save.performClick();
        idle();
        for (String k : days) {
            List<int[]> l = a.shiftsOn(k);
            assertEquals("the day holds one shift", 1, l.size());
            assertEquals("with the shift the panel held", 1, l.get(0)[0]);
            assertEquals("and the hospital the panel held", 0, l.get(0)[1]);
        }
        assertTrue("the selection is done with", a.selected.isEmpty());
    }
}
