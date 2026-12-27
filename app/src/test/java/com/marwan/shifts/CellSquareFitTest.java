package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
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
import java.util.List;

/**
 * The day cell as a shape and as a fit, at the smallest font, the default and the largest, in both languages.
 *
 * His decision of 27 December: the cell stays a square at every font, so the circle of a marked day stays a circle,
 * and the lines inside give up size instead. A cell without its second line is worse than a pill, so the second line is
 * asserted to be there and to have height.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CellSquareFitTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private MainActivity open(String locale, float scale) {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        RuntimeEnvironment.getApplication().getResources().getConfiguration().fontScale = scale;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        ShotTest.seed(a);
        a.tab = 1;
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

    private void cells(View v, List<View> out) {
        if (v instanceof ViewGroup && v.getClass().getSimpleName().equals("SquareCell")) { out.add(v); return; }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) cells(g.getChildAt(i), out);
        }
    }

    private void check(String where, float scale) {
        List<View> list = new ArrayList<>();
        cells(a.root, list);
        assertTrue(where + " draws day cells", list.size() >= 20);
        for (View c : list) {
            assertEquals(where + " at " + scale + ": the cell is a square, " + c.getWidth() + "x" + c.getHeight(),
                    c.getWidth(), c.getHeight(), 1f);
            ViewGroup g = (ViewGroup) c;
            for (int i = 0; i < g.getChildCount(); i++) {
                View ch = g.getChildAt(i);
                assertTrue(where + " at " + scale + ": line " + i + " has height inside the cell",
                        ch.getHeight() > 0);
                assertTrue(where + " at " + scale + ": line " + i + " stays inside the cell",
                        ch.getBottom() <= c.getHeight());
                if (ch instanceof TextView)
                    assertTrue(where + " at " + scale + ": line " + i + " has words",
                            String.valueOf(((TextView) ch).getText()).trim().length() > 0);
            }
        }
    }

    private MainActivity a;

    /**
     * The card holds the grid evenly: the same air above and below, and every row the same height, so a short last row
     * does not leave the grid floating high in a card taller than it needs.
     */
    @Test public void theCardHoldsTheGridEvenly() {
        for (float scale : new float[]{0.85f, 1.3f}) {
            MainActivity a = open("ar-rEG", scale);
            java.util.List<View> rows = new ArrayList<>();
            findCard(a.root, rows);
            assertTrue("the grid rows are on the page", rows.size() >= 4);
            ViewGroup card = (ViewGroup) rows.get(0).getParent();
            assertEquals("the card's air above and below is the same at " + scale,
                    card.getPaddingTop(), card.getPaddingBottom());
            int h0 = rows.get(0).getHeight();
            for (View r : rows)
                assertEquals("every row is the same height at " + scale, h0, r.getHeight());
        }
    }

    private void findCard(View v, java.util.List<View> rows) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int squares = 0;
            for (int i = 0; i < g.getChildCount(); i++)
                if (g.getChildAt(i) instanceof ViewGroup
                        && g.getChildAt(i).getClass().getSimpleName().equals("SquareCell")) squares++;
            if (squares >= 5) rows.add(g);
            for (int i = 0; i < g.getChildCount(); i++) findCard(g.getChildAt(i), rows);
        }
    }

    @Test public void squareAndFittingInArabicAtThreeScales() {
        for (float scale : new float[]{0.85f, 1f, 1.3f}) {
            a = open("ar-rEG", scale);
            check("arabic", scale);
        }
    }

    @Test public void squareAndFittingInEnglishAtThreeScales() {
        for (float scale : new float[]{0.85f, 1f, 1.3f}) {
            a = open("en-rEG", scale);
            check("english", scale);
        }
    }
}
