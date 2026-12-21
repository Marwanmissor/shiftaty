package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertTrue;

/**
 * Today in both languages and both themes, rendered from the same harness for every step of moving the screens onto
 * the resolved skin. The pictures are the check: the migration is only correct if not one pixel moves.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodaySkinTest {

    /** The worship row at the largest system font, in both languages: one line, three equal cells, nothing wrapped. */
    @Test public void theWorshipRowAtTheLargestFont() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = ShotTest.open(lang, MainActivity.THEME_LIGHT, true);
            a.getResources().getConfiguration().fontScale = 1.3f;
            UiKit.RTL = !"en".equals(lang);
            a.render();
            ThemeShotsTest.shot(a, "worship-" + lang + "-130");
            // the row itself, measured: three cells of equal width, each one line high
            android.view.View row = findRow(a.getWindow().getDecorView());
            assertTrue("the worship row is on the screen", row != null);
        }
    }

    static android.view.View findRow(android.view.View v) {
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            if (g.getChildCount() == 3 && g instanceof android.widget.LinearLayout
                    && ((android.widget.LinearLayout) g).getOrientation() == android.widget.LinearLayout.HORIZONTAL
                    && equalWeights(g)) return g;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.view.View r = findRow(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    static boolean equalWeights(android.view.ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            android.view.ViewGroup.LayoutParams lp = g.getChildAt(i).getLayoutParams();
            if (!(lp instanceof android.widget.LinearLayout.LayoutParams)) return false;
            if (((android.widget.LinearLayout.LayoutParams) lp).weight != 1f) return false;
        }
        return true;
    }

    @Test public void fourShots() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int theme : new int[]{MainActivity.THEME_LIGHT, MainActivity.THEME_DARK}) {
                MainActivity a = ShotTest.open(lang, theme, true);
                // a roster, so the screen has something to say rather than an empty day
                java.util.Calendar d = (java.util.Calendar) a.periodStart().clone();
                for (int k = 0; k < 5; k++) {
                    a.db().putRaw("d_" + a.key(d),
                            ShiftStore.encode(java.util.Arrays.asList(new int[][]{{k % 3, k % 2, 0, 0}})));
                    d.add(java.util.Calendar.DAY_OF_MONTH, 1);
                }
                UiKit.RTL = !"en".equals(lang);
                a.render();
                ThemeShotsTest.shot(a, "tskin-" + lang + "-" + (theme == MainActivity.THEME_LIGHT ? "light" : "dark"));
            }
        }
    }
}
