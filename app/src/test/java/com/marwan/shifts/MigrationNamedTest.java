package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Reviewer item 8, second half: the one-time move of the roster into the new storage is named once, with what it
 * moved, instead of happening silently.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MigrationNamedTest {

    @Before public void fresh() { RosterDb.reset(); }

    static String all(View v) {
        StringBuilder b = new StringBuilder();
        collect(v, b);
        return b.toString();
    }

    static void collect(View v, StringBuilder b) {
        if (v instanceof TextView) b.append(((TextView) v).getText()).append("|");
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), b);
        }
    }

    /** The search list stops at its own limit and says so, instead of reading as "that is everything". */
    @Test public void aCappedSearchSaysItIsCapped() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        // four months of the same shift: more days than the search will list
        java.util.Calendar d = (java.util.Calendar) a.today().clone();
        for (int i = 0; i < 130; i++) {
            String k = a.key(d);
            java.util.List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            a.saveShifts(k, l);
            d.add(java.util.Calendar.DAY_OF_MONTH, -1);
        }
        a.tab = 1;
        a.render();
        new CalendarScreen(a).searchSheet();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.Dialog dlg = null;
        for (android.app.Dialog g : org.robolectric.shadows.ShadowDialog.getShownDialogs()) {
            // the search sheet is the one that carries its own title
            if (g.getWindow() != null && all(g.getWindow().getDecorView()).contains(Loc.s(R.string.search_title))) dlg = g;
        }
        assertTrue("the search sheet opened", dlg != null);
        android.widget.EditText q = find(dlg.getWindow().getDecorView(), android.widget.EditText.class);
        assertTrue("the search field is there", q != null);
        q.setText("صيدناوي");
        // The results used to arrive on the same turn as the letter. They now wait for a 180ms pause and come back
        // from DataLayer.WORK, so the test waits for the walk the same way the sheet does. The rule it holds - a
        // capped list says it is capped - is unchanged.
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250));
        for (int i = 0; i < 100 && !all(dlg.getWindow().getDecorView())
                .contains(Loc.f(R.string.search_capped, MainActivity.ar(RosterSearch.LIMIT))); i++) {
            Thread.sleep(20);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        String shown = all(dlg.getWindow().getDecorView());
        assertTrue("the cap is named: " + shown,
                shown.contains(Loc.f(R.string.search_capped, MainActivity.ar(RosterSearch.LIMIT))));
    }

    static <T extends View> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T t = find(g.getChildAt(i), type);
                if (t != null) return t;
            }
        }
        return null;
    }

    @Test public void theMoveIsCountedAndSaidOnce() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear()
                .putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12)
                .putString("d_2026-12-01", "00").putString("d_2026-12-02", "00")
                .putString("n_2026-12-01_00", "ملاحظة")
                .commit();
        // the old keys are read by the one-time move the first time the roster is opened
        RosterDb.reset();
        RosterDb.get(c);
        assertEquals("two days moved", 2, sp.getInt("migDays", 0));
        assertEquals("one note moved", 1, sp.getInt("migNotes", 0));

        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.tab = 3;   // Tools
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        String shown = all(a.getWindow().getDecorView());
        assertTrue("the move is named on the screen: " + shown, shown.contains(a.numLoc(2)) && shown.contains(a.numLoc(1)));
        assertTrue("and it is the migration's own line",
                shown.contains(Loc.f(R.string.mig_line, a.numLoc(2), a.numLoc(1))));
        assertTrue("it is marked as said, so it is not said every time", a.sp.getBoolean("migShown", false));
    }
}
