package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The azkar counter is gone (reviewer C2, his decision 24 December: remove it outright).
 *
 * Not hidden and not corrected: a dhikr's row is the book's text and its takhrij, with no tap target, no count, no
 * finished state, and nothing read from storage. A value left under the old counter key is ignored, not migrated and
 * not shown.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AzkarNoCounterTest {

    /** The reader open on chapter 25, the morning and evening adhkar: the chapter the book numbers the most in. */
    private static AzkarReader openChapter25(MainActivity a) {
        a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(25, 0)).commit();
        AzkarReader reader = new AzkarReader(a);
        reader.open();
        return reader;
    }

    private static ListView listIn(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView found = listIn(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    private static void clickable(View v, List<View> out) {
        if (v.isClickable()) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) clickable(g.getChildAt(i), out);
        }
    }

    @Test public void aDhikrRowIsItsTextAndItsTakhrijAndNothingElse() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        AzkarReader reader = openChapter25(a);
        AlertDialog d = reader.dialogForTest();
        assertNotNull("the reader opened", d);
        ListView lv = listIn(d.getWindow().getDecorView());
        assertNotNull("the chapter is a list of adhkar", lv);
        BaseAdapter ad = (BaseAdapter) lv.getAdapter();
        assertTrue("the chapter has adhkar in it: " + ad.getCount(), ad.getCount() > 3);
        for (int i = 0; i < ad.getCount(); i++) {
            View row = ad.getView(i, null, lv);
            List<String> t = new ArrayList<>();
            texts(row, t);
            assertEquals("row " + i + " is the dhikr and its reference: " + t, 2, t.size());
            List<View> taps = new ArrayList<>();
            clickable(row, taps);
            assertTrue("row " + i + " has nothing to tap", taps.isEmpty());
        }
    }

    @Test public void aValueLeftInStorageIsNeverShown() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        // the key the counter used to write: the first dhikr of chapter 25, counted down to nothing
        a.sp.edit().putInt("azk_25_1_1", 0).commit();
        AzkarReader reader = openChapter25(a);
        AlertDialog d = reader.dialogForTest();
        assertNotNull("the reader opened", d);
        List<String> all = new ArrayList<>();
        texts(d.getWindow().getDecorView(), all);
        for (String s : all) {
            assertFalse("nothing on the screen counts a dhikr down: " + s, s.contains("\u2713"));
        }
        ListView lv = listIn(d.getWindow().getDecorView());
        BaseAdapter ad = (BaseAdapter) lv.getAdapter();
        for (int i = 0; i < ad.getCount(); i++) {
            View row = ad.getView(i, null, lv);
            List<String> t = new ArrayList<>();
            texts(row, t);
            assertEquals("the stored value changed nothing in row " + i + ": " + t, 2, t.size());
        }
    }
}
