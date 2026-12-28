package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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
import java.util.Calendar;

/**
 * His screenshot of the roster step: the selection bar and the Back / Skip / Next row drawn on top of each other, with
 * the hint line cut behind them. The bar was handed to setOverlay, which floats it 98dp above the bottom of the glass -
 * right in the app, where the calendar is the whole page, and wrong on the first run, where the footer is page content
 * sitting in the same place.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterStepBarsTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private MainActivity openAtRosterStep() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 2)
                .putInt(SetupScreen.K_HID, 0).commit();
        a.hidsC = null;
        a.selMode = true;
        a.selected.clear();
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) { a.selected.add(a.key(c)); c.add(Calendar.DAY_OF_MONTH, 3); }
        a.render();
        idle();
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        idle();
        return a;
    }

    /** True when this view or one of its children carries the add pill's own words. */
    private static boolean holdsAddPill(View v, String prefix) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).startsWith(prefix)) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (holdsAddPill(g.getChildAt(i), prefix)) return true;
        }
        return false;
    }

    @Test public void theBarAndTheFooterKeepTheirOwnSpace() {
        MainActivity a = openAtRosterStep();
        View page = a.root.getChildAt(0);
        assertTrue("the roster step is on the page", page instanceof ViewGroup);
        ViewGroup pg = (ViewGroup) page;
        String prefix = Loc.s(R.string.s9);
        View bar = null, footer = null;
        for (int i = 0; i < pg.getChildCount(); i++) {
            View ch = pg.getChildAt(i);
            if (bar == null && holdsAddPill(ch, prefix)) bar = ch;
            // the footer is the row that carries the way on: Back / Skip / Next
            if (footer == null && holdsAddPill(ch, Loc.s(R.string.setup_next))) footer = ch;
        }
        assertNotNull("the selection bar is in the page's own column, not floating over it", bar);
        assertNotNull("the footer is on the page", footer);
        assertNull("nothing is floated over the page while it has a footer", a.overlay);
        assertTrue("the bar sits above the footer, not on it: bar " + bar.getTop() + ".." + bar.getBottom()
                        + " footer " + footer.getTop() + ".." + footer.getBottom(),
                bar.getBottom() <= footer.getTop());
        assertTrue("and both are inside the page", footer.getBottom() <= pg.getHeight());
    }
}
