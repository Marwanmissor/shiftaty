package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.HashSet;
import java.util.Set;

/**
 * The weekly chart's record buttons wrap (reviewer M14).
 *
 * They sat in one row that neither wrapped nor scrolled, so with five records the last buttons ran off the card and
 * could not be tapped at all. They are laid out in lines now, and every one of them is inside the card's width.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WeeklyChipsWrapTest {

    private static MainActivity withRecords(String hids) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", hids).putInt("roster", 1).commit();
        for (String x : hids.split(",")) {
            int h = ShiftStore.idOf(x.charAt(0));
            a.sp.edit().putString("h" + h, "مستشفى " + (h + 1)).putInt("htu_" + h, 12).putString("hrs" + h, "1").commit();
        }
        a.hidsC = null;
        return a;
    }

    private static FlowRow findFlow(View v) {
        if (v instanceof FlowRow) return (FlowRow) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                FlowRow r = findFlow(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void fiveRecordButtonsSitOnMoreThanOneLineInsideTheCard() {
        // four hospitals and one track: the case the reviewer named
        MainActivity a = withRecords("0,1,2,3,4");
        a.sp.edit().putInt("hp4", 0).putString("tn4", "تاني").commit();
        a.hidsC = null;
        assertEquals("five records", 5, a.records().size());
        InsightsScreen ins = new InsightsScreen(a);
        FlowRow flow = (FlowRow) ins.weekPicker(a.records(), 0);
        assertEquals("one button per record", 5, flow.getChildCount());
        int width = a.dp(320);
        flow.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(400), View.MeasureSpec.AT_MOST));
        flow.layout(0, 0, flow.getMeasuredWidth(), flow.getMeasuredHeight());
        Set<Integer> lines = new HashSet<>();
        for (int i = 0; i < flow.getChildCount(); i++) {
            View ch = flow.getChildAt(i);
            lines.add(ch.getTop());
            assertTrue("button " + i + " stays inside the row: " + ch.getRight() + " of " + flow.getMeasuredWidth(),
                    ch.getLeft() >= 0 && ch.getRight() <= flow.getMeasuredWidth());
        }
        assertTrue("they take more than one line: " + lines, lines.size() > 1);
    }
}
