package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The search sheet answers what he typed, after he stops typing.
 *
 * The walk over three months of roster now waits for a 180ms pause and runs off the screen thread, so the sheet has
 * to come back with the results when the walk is done - and with the results of the text in the field now, not of a
 * letter he has already replaced.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SearchSheetTest {

    @Test public void theSheetShowsWhatItFindsAfterATypedPause() throws Exception {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, 2);
        String k = a.key(d);
        a.saveShifts(k, new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})), false);

        new CalendarScreen(a).searchSheet();
        AlertDialog dlg = (AlertDialog) ShadowDialog.getLatestDialog();
        View root = dlg.getWindow().getDecorView();
        EditText field = first(root, EditText.class);
        ScrollView sc = first(root, ScrollView.class);
        ViewGroup out = (ViewGroup) sc.getChildAt(0);

        field.setText("صيدناوي");
        // the debounce, then the walk on the worker thread, then the sheet
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250));
        for (int i = 0; i < 100 && out.getChildCount() == 0; i++) {
            Thread.sleep(20);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue("the sheet shows the day it found", out.getChildCount() > 0);
    }

    private static <T extends View> T first(View v, Class<T> type) {
        List<View> all = new ArrayList<>();
        collect(v, all);
        for (View x : all) if (type.isInstance(x)) return type.cast(x);
        throw new AssertionError("no " + type.getSimpleName() + " in the sheet");
    }

    private static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
