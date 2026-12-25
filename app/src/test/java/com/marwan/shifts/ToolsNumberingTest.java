package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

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

/**
 * The tools page is numbered modules, and the numbers run without a hole.
 *
 * The Quran module was labelled 09 while nothing on the page was 08, which reads as a module that failed to load
 * (Gemini raised it, 25 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ToolsNumberingTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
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

    /** The module numbers on the page, in the order they are drawn. */
    private List<Integer> numbers() {
        ((ToolsScreen) a.screens[3]).more = true;   // every module, not only the first six
        a.tab = 3;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<String> all = new ArrayList<>();
        texts(a.getWindow().getDecorView(), all);
        List<Integer> n = new ArrayList<>();
        for (String t : all) {
            int cut = t.lastIndexOf(" // ");
            if (cut < 0) continue;
            String num = t.substring(cut + 4).trim();
            int v = 0;
            boolean ok = !num.isEmpty();
            for (int i = 0; i < num.length() && ok; i++) {
                char ch = num.charAt(i);
                if (ch >= '\u0660' && ch <= '\u0669') v = v * 10 + (ch - '\u0660');
                else if (ch >= '0' && ch <= '9') v = v * 10 + (ch - '0');
                else ok = false;
            }
            if (ok && v > 0) n.add(v);
        }
        return n;
    }

    @Test public void theModuleNumbersRunWithoutAHole() {
        List<Integer> n = numbers();
        assertEquals("every module is numbered", 8, n.size());
        for (int i = 0; i < n.size(); i++) {
            assertEquals("module " + (i + 1) + " is numbered " + (i + 1) + ", not " + n.get(i), i + 1, (int) n.get(i));
        }
    }
}
