package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The direction of the calendar's chrome, read off the real view tree rather than off a picture: the title against the
 * icon row, and the first weekday column against the last, in Arabic and in English on one build.
 *
 * The frames drawn for him disagreed with each other about this while the two-shift cell agreed, so the question is
 * whether the app or the harness carries the wrong direction. These are the app's own views, laid out by the app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CalendarDirectionTest {

    static View build(String lang) throws Exception {
        MainActivity a = TwoShiftShotTest.seeded(lang);
        UiKit.applyTheme(a, MainActivity.THEME_LIGHT);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        // the same restatement the frame harness makes, so this measures the tree the frames are drawn from
        UiKit.RTL = !"en".equals(lang);
        a.getWindow().getDecorView().setLayoutDirection(UiKit.RTL
                ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        a.tab = MainActivity.TAB_CAL;
        // the first-run step draws this calendar without its key, and these tests are about the calendar screen
        a.inSetup = false;
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        a.render();
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        return v;
    }

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static int[] xy(View v) {
        int[] p = new int[2];
        v.getLocationInWindow(p);
        return p;
    }

    private static TextView title(View root, String want) {
        List<TextView> all = new ArrayList<TextView>();
        collect(root, all);
        for (TextView t : all) if (want.contentEquals(t.getText())) return t;
        return null;
    }

    /** The weekday header: the first and last column's letters, as the grid lays them out. */
    private static int[] weekHeader(View root) {
        List<TextView> all = new ArrayList<TextView>();
        collect(root, all);
        int firstX = -1, firstY = -1, lastX = -1, lastY = -1;
        for (TextView t : all) {
            String s = String.valueOf(t.getText());
            if (s.equals(MainActivity.DAYS_SHORT[0]) && firstX < 0) { int[] p = xy(t); firstX = p[0]; firstY = p[1]; }
            if (s.equals(MainActivity.DAYS_SHORT[6]) && lastX < 0) { int[] p = xy(t); lastX = p[0]; lastY = p[1]; }
        }
        assertTrue("the weekday header is on the screen", firstX >= 0 && lastX >= 0);
        assertEquals("both ends of the header are on one line", firstY, lastY);
        return new int[]{firstX, lastX};
    }

    private static TextView firstIcon(View root, String titleText) {
        // the icon row is the action strip beside the title: the first view on the title's line that is a glyph
        // button, which the header builds as a TextView carrying one character
        List<TextView> all = new ArrayList<TextView>();
        collect(root, all);
        TextView title = null;
        for (TextView t : all) if (titleText.contentEquals(t.getText())) { title = t; break; }
        assertNotNull(title);
        int[] tp = xy(title);
        TextView best = null;
        int bestX = -1;
        for (TextView t : all) {
            if (t == title) continue;
            if (String.valueOf(t.getText()).length() != 1) continue;
            int[] p = xy(t);
            if (Math.abs(p[1] - tp[1]) > 40) continue;
            if (best == null || p[0] < bestX) { best = t; bestX = p[0]; }
        }
        return best;
    }

    @Test public void everyLanguageDrawsItsOwnChrome() throws Exception {
        // the order the frames were drawn in, because the lag only showed up across passes
        for (String lang : new String[]{"ar", "ar", "en"}) {
            View root = build(lang);
            String want = Loc.s(R.string.k2);
            TextView t = title(root, want);
            assertNotNull("the calendar's title is on the screen in " + lang, t);
            int[] tp = xy(t);
            TextView icon = firstIcon(root, want);
            assertNotNull("the icon row is beside the title in " + lang, icon);
            int[] ip = xy(icon);
            int[] wk = weekHeader(root);
            System.out.println("DIR lang=" + lang + " rtl=" + UiKit.RTL
                    + " titleX=" + tp[0] + " iconX=" + ip[0]
                    + " satX=" + wk[0] + " friX=" + wk[1]);
            if ("ar".equals(lang)) {
                assertTrue("Arabic puts the title on the right of the icon row: titleX=" + tp[0] + " iconX=" + ip[0],
                        tp[0] > ip[0]);
                assertTrue("Arabic puts Saturday on the right of Friday: satX=" + wk[0] + " friX=" + wk[1],
                        wk[0] > wk[1]);
            } else {
                assertTrue("English puts the title on the left of the icon row: titleX=" + tp[0] + " iconX=" + ip[0],
                        tp[0] < ip[0]);
                assertTrue("English puts Saturday on the left of Friday: satX=" + wk[0] + " friX=" + wk[1],
                        wk[0] < wk[1]);
            }
        }
    }
}
