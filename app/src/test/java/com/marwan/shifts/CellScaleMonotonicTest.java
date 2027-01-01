package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.res.Configuration;
import android.content.res.Resources;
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
 * A larger font never gives a smaller cell: the day number and the code under it hold their size or grow as the phone's
 * font scale goes 0.85 -> 1.0 -> 1.3. His rule of 27 December, after a frame where the numbers at 1.3 were smaller than
 * at the default - he turned the font up to read more easily, so a cell that shrinks is the opposite of what it is for.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CellScaleMonotonicTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private MainActivity open(String lang, float scale) {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        Resources r = RuntimeEnvironment.getApplication().getResources();
        Configuration c = new Configuration(r.getConfiguration());
        c.fontScale = scale;
        r.updateConfiguration(c, r.getDisplayMetrics());
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("lang", lang)
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
        idle();
        View d = a.getWindow().getDecorView();
        int w = r.getDisplayMetrics().widthPixels, h = r.getDisplayMetrics().heightPixels;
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

    private void walk(String lang) {
        float[] scales = {0.85f, 1.0f, 1.3f};
        // by the cell's own place in the month: a blank day is skipped, so a list would pair a day with another one
        java.util.Map<Integer, float[]> seen = new java.util.HashMap<>();
        int[] widths = new int[scales.length];
        for (int k = 0; k < scales.length; k++) {
            MainActivity a = open(lang, scales[k]);
            List<View> list = new ArrayList<>();
            cells(a.root, list);
            assertTrue(lang + ": cells are on the page at " + scales[k], list.size() >= 20);
            widths[k] = list.get(0).getWidth();
            int kept = 0;
            for (int i = 0; i < list.size(); i++) {
                View c = list.get(i);
                if (!(c instanceof ViewGroup) || ((ViewGroup) c).getChildCount() < 2) continue;
                float num = ((TextView) ((ViewGroup) c).getChildAt(0)).getTextSize();
                float code = ((TextView) ((ViewGroup) c).getChildAt(1)).getTextSize();
                if (!seen.containsKey(i)) seen.put(i, new float[]{num, code});
                else {
                    float[] was = seen.get(i);
                    assertTrue(lang + ": cell " + i + " keeps its number from " + scales[k - 1] + " to " + scales[k]
                            + " (" + Math.round(was[0]) + " -> " + Math.round(num) + ")", num >= was[0] - 0.5f);
                    assertTrue(lang + ": cell " + i + " keeps its code from " + scales[k - 1] + " to " + scales[k]
                            + " (" + Math.round(was[1]) + " -> " + Math.round(code) + ")", code >= was[1] - 0.5f);
                    seen.put(i, new float[]{num, code});
                    kept++;
                }
            }
            StringBuilder tb = new StringBuilder();
            for (int i = 0; i < Math.min(5, list.size()); i++) {
                View c = list.get(i);
                if (!(c instanceof ViewGroup)) continue;
                ViewGroup g = (ViewGroup) c;
                tb.append(" | c").append(i).append(' ');
                for (int j = 0; j < g.getChildCount(); j++) {
                    View ch = g.getChildAt(j);
                    if (ch instanceof TextView)
                        tb.append("L").append(j).append('=').append(Math.round(((TextView) ch).getTextSize())).append(' ');
                }
            }
            System.out.println("SCALE " + lang + " " + scales[k] + " cell=" + widths[k] + " cells=" + list.size()
                    + " compared=" + kept + tb);
        }
        assertTrue(lang + ": the cell grows with the font (" + widths[0] + ", " + widths[1] + ", " + widths[2] + ")",
                widths[2] >= widths[1] && widths[1] >= widths[0]);
    }

    @Test public void arabic() { walk("ar"); }

    @Test public void english() { walk("en"); }
}
