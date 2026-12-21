package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The twenty looks he picks from, one Today screen each, in Arabic and English. Rendered from the same harness the
 * contrast pictures use, five looks per test so one run does not hold forty full-size bitmaps at once.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThemePicksTest {

    private void render(int from, int to) throws Exception {
        for (int i = from; i < to; i++) {
            int theme = UiKit.PICK[i];
            for (String lang : new String[]{"ar", "en"}) {
                MainActivity a = ThemeShotsTest.open(theme, lang, 0);
                // a hospital and a few shifts, so the picture is the Today screen he works in and not the first-run
                // page: a clean install has no hospital now
                a.sp.edit().putString("hids", "0,1")
                        .putString("h0", "مستشفى صيدناوي").putString("h1", "المستشفى الجوي")
                        .putInt("htu_0", 15).putInt("htu_1", 17).putString("rate", "400")
                        .putInt("htl_0", 225).putInt("htl_1", 204).apply();
                a.hidsC = null;
                java.util.Calendar d = (java.util.Calendar) a.periodStart().clone();
                d.add(java.util.Calendar.DAY_OF_MONTH, 2);
                for (int k = 0; k < 6; k++) {
                    a.db().putRaw("d_" + a.key(d), ShiftStore.encode(java.util.Arrays.asList(new int[][]{{k % 3, k % 2, 0, 0}})));
                    d.add(java.util.Calendar.DAY_OF_MONTH, 1);
                }
                UiKit.RTL = !"en".equals(lang);
                ThemeShotsTest.shot(a, "theme-" + (i + 1) + "-" + lang);
                System.out.println("PICK " + (i + 1) + " id=" + theme + " " + lang + " name=" + UiKit.THEME_NAME[theme]);
            }
        }
    }

    @Test public void looks1to5() throws Exception { render(0, 5); }
    @Test public void looks6to10() throws Exception { render(5, 10); }
    @Test public void looks11to15() throws Exception { render(10, 15); }
    /** The last rows of the list as it stands: the picker lost the app's own old look, so the count is the list's. */
    @Test public void theLastRows() throws Exception { render(15, UiKit.PICK.length); }
}
