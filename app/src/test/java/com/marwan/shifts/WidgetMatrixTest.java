package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/**
 * The widget with one, two, three and four hospitals, in every size, in both languages.
 *
 * Same standard as the screens: nothing cut to fit, nothing drawn outside its box, and every hospital the row is
 * about still named or counted.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetMatrixTest {

    static final int[] LAYOUTS = {R.layout.widget, R.layout.widget_m, R.layout.widget_l, R.layout.widget_xs};
    static final int[][] SIZE = {{320, 130}, {320, 180}, {320, 250}, {150, 70}};

    static View draw(MainActivity a, int layout, int wDp, int hDp) {
        android.widget.RemoteViews rv = ShiftWidget.render(a, ShiftWidget.load(a), layout);
        FrameLayout host = new FrameLayout(a);
        View v = rv.apply(a, host);
        host.addView(v, new FrameLayout.LayoutParams(a.dp(wDp), a.dp(hDp)));
        a.setContentView(host);
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(a.dp(wDp), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(hDp), View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, a.dp(wDp), a.dp(hDp));
        return decor;
    }

    @Test public void theWidgetHoldsOneToFourHospitalsInEverySize() {
        List<String> bad = new ArrayList<String>();
        for (int n = 1; n <= 4; n++) {
            for (String lang : new String[]{"ar", "en"}) {
                MainActivity a = HospitalsMatrixTest.open(n, lang, 0);
                // every hospital on today, so the row the widget draws is about all of them
                String today = a.key(a.today());
                List<int[]> l = new ArrayList<int[]>();
                for (int h = 0; h < n; h++) l.add(new int[]{0, h, 0, 0});
                a.db().putRaw("d_" + today, ShiftStore.encode(l));
                a.hidsC = null;
                a.render();
                for (int i = 0; i < LAYOUTS.length; i++) {
                    String where = n + " hospitals, " + lang + ", " + a.getResources().getResourceEntryName(LAYOUTS[i]);
                    View root = draw(a, LAYOUTS[i], SIZE[i][0], SIZE[i][1]);
                    bad.addAll(HospitalsMatrixTest.problems(root, where));
                    // the row is about all of them: each hospital is either named or counted
                    List<String> texts = LeaveCycleTest.texts(root);
                    String all = texts.toString();
                    int named = 0;
                    // a hospital has two names, and the widget prints the one for the language on screen
                    for (int h = 0; h < n; h++)
                        if (all.contains(HospitalsMatrixTest.NAMES[h]) || all.contains("Hospital " + (h + 1))) named++;
                    assertTrue(where + ": the widget names or counts every hospital, named " + named + " of " + n
                            + " in " + all, named == n || all.contains("+" + MainActivity.ar(n - 1)));
                }
            }
        }
        assertEquals("nothing cut and nothing outside its box: " + bad, 0, bad.size());
    }
}
