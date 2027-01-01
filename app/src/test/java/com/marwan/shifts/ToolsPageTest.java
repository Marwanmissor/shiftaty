package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Every tool is on the tools page in every theme, with nothing behind a second tap and nothing listed twice. The
 * calendar export is gone, by the owner's word on 1 January 2027.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ToolsPageTest {

    private static final int[] TOOLS = {R.string.k84, R.string.k86, R.string.k88, R.string.k90, R.string.k92, R.string.k94,
            R.string.review_title, R.string.k100, R.string.k96, R.string.k98, R.string.k104, R.string.check_title, R.string.sh_tile};

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView && ((TextView) v).getText() != null) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void everyThemeListsEveryToolOnce() {
        for (int f = 0; f < UiKit.FAMILIES.length; f++) {
            MainActivity a = ShotTest.openLook("ar-rEG", f, Selection.NIGHT);
            a.tab = 3;
            a.render();
            List<String> all = new ArrayList<>();
            texts(a.getWindow().getDecorView(), all);
            for (int t : TOOLS)
                assertEquals("theme " + f + " lists «" + Loc.s(t) + "» once", 1, java.util.Collections.frequency(all, Loc.s(t)));
            for (String s : all) assertFalse("no module numbers: " + s, s.contains("//"));
        }
    }

    @Test public void everyToolIsAFingerTall() {
        for (int f = 0; f < UiKit.FAMILIES.length; f++) {
            MainActivity a = ShotTest.openLook("ar-rEG", f, Selection.DAY);
            a.tab = 3;
            a.render();
            View root = a.getWindow().getDecorView();
            int w = a.dp(411), h = a.dp(891);
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            List<View> tools = new ArrayList<>();
            described(root, Loc.s(R.string.s17), tools);
            assertTrue("theme " + f + " drew its tools", tools.size() >= TOOLS.length);
            for (View v : tools) assertTrue("theme " + f + ": " + v.getContentDescription() + " is " + v.getHeight(), v.getHeight() >= a.dp(48));
        }
    }

    private static void described(View v, String mark, List<View> out) {
        if (v.isClickable() && v.getContentDescription() != null && v.getContentDescription().toString().contains(mark)) out.add(v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) described(((ViewGroup) v).getChildAt(i), mark, out);
    }
}
