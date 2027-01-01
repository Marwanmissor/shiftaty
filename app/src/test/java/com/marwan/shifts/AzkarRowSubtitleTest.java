package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The adhkar row said «قبل الأذان وعنده» - the prayer row's own word - under a title that already reads «أذكار الصباح
 * والمساء». His word on 29 December: they stay, and they are of the morning and the evening; so the subtitle said it
 * twice and is dropped while the switch is on. The off state keeps its one word, because that is the state.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AzkarRowSubtitleTest {

    static List<String> texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
        return out;
    }

    /**
     * The row that carries the title: the title's own parent is the text column, and the column's parent is the row -
     * the row is what holds the column and the switch.
     */
    static View rowFor(View v, String title) {
        if (v instanceof TextView && title.equals(((TextView) v).getText().toString())) {
            View col = (View) v.getParent();
            return col == null ? null : (View) col.getParent();
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View row = rowFor(g.getChildAt(i), title);
                if (row != null) return row;
            }
        }
        return null;
    }

    @Test public void theAdhkarRowDoesNotRepeatItsOwnTitle() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putBoolean(AzkarNotif.ON, true).commit();
        LinearLayout root = new LinearLayout(a);
        new SettingsScreen(a).board(root);
        View row = rowFor(root, Loc.s(R.string.az_set));
        assertNotNull("the adhkar row is on the page", row);
        List<String> t = texts(row, new ArrayList<String>());
        assertEquals("title and nothing else while it is on: " + t, 1, t.size());
        assertEquals("and the title is the row's own", Loc.s(R.string.az_set), t.get(0));
    }
}
