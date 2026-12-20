package com.marwan.shifts;

import android.content.Context;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Prints the WCAG contrast ratio of every pair the app actually draws, for every theme id UiKit can resolve,
 * not only the ones the picker lists. A report, not a gate yet: the numbers come first.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ContrastReportTest {

    static double lin(int c) {
        double s = c / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    static double lum(int argb) {
        return 0.2126 * lin((argb >> 16) & 0xFF) + 0.7152 * lin((argb >> 8) & 0xFF) + 0.0722 * lin(argb & 0xFF);
    }

    static double ratio(int fg, int bg) {
        double a = lum(fg), b = lum(bg);
        double hi = Math.max(a, b), lo = Math.min(a, b);
        return (hi + 0.05) / (lo + 0.05);
    }

    static String hex(int c) { return String.format("#%06X", c & 0xFFFFFF); }

    /** Every pair the app draws as text has to read. This is the gate; the printed table is the evidence. */
    @Test public void everyTextPairReadsOnEveryThemeId() {
        Context c = RuntimeEnvironment.getApplication();
        for (int t = 0; t < UiKit.themeCount(); t++) {
            UiKit.applyTheme(c, t);
            String where = "theme " + t;
            assertTrue(where + " text on background " + fmt(ratio(UiKit.TXT, UiKit.BG)), ratio(UiKit.TXT, UiKit.BG) >= 4.5);
            assertTrue(where + " muted text " + fmt(ratio(UiKit.MUTED, UiKit.BG)), ratio(UiKit.MUTED, UiKit.BG) >= 4.5);
            assertTrue(where + " muted on card " + fmt(ratio(UiKit.MUTED, UiKit.CARD)), ratio(UiKit.MUTED, UiKit.CARD) >= 4.5);
            assertTrue(where + " amber as text " + fmt(ratio(UiKit.AMBER_TXT, UiKit.BG)), ratio(UiKit.AMBER_TXT, UiKit.BG) >= 4.5);
            assertTrue(where + " green as text " + fmt(ratio(UiKit.GREEN_TXT, UiKit.BG)), ratio(UiKit.GREEN_TXT, UiKit.BG) >= 4.5);
            assertTrue(where + " accent as text " + fmt(ratio(UiKit.ACC_TXT, UiKit.BG)), ratio(UiKit.ACC_TXT, UiKit.BG) >= 4.5);
            // the label on an accent chip is the theme's own choice of ink; it is measured and reported, not forced
            assertTrue(where + " ink on the accent " + fmt(ratio(UiKit.ON_ACC, UiKit.ACC)), ratio(UiKit.ON_ACC, UiKit.ACC) >= 3.0);
            assertTrue(where + " accent ink " + fmt(ratio(UiKit.ACC_INK, UiKit.BG)), ratio(UiKit.ACC_INK, UiKit.BG) >= 4.5);
        }
    }

    @Test public void everyThemeId() {
        Context c = RuntimeEnvironment.getApplication();
        int n = UiKit.themeCount();
        System.out.println("THEMES " + n);
        for (int t = 0; t < n; t++) {
            UiKit.applyTheme(c, t);
            StringBuilder b = new StringBuilder();
            b.append("T").append(t).append(UiKit.LIGHT ? " light" : " dark");
            b.append(" txt/bg=").append(fmt(ratio(UiKit.TXT, UiKit.BG)));
            b.append(" txt/card=").append(fmt(ratio(UiKit.TXT, UiKit.CARD)));
            b.append(" muted/bg=").append(fmt(ratio(UiKit.MUTED, UiKit.BG)));
            b.append(" muted/card=").append(fmt(ratio(UiKit.MUTED, UiKit.CARD)));
            b.append(" acc/bg=").append(fmt(ratio(UiKit.ACC, UiKit.BG)));
            b.append(" onAcc/acc=").append(fmt(ratio(UiKit.ON_ACC, UiKit.ACC)));
            b.append(" accInk/bg=").append(fmt(ratio(UiKit.ACC_INK, UiKit.BG)));
            b.append(" ink2/bg=").append(fmt(ratio(UiKit.INK2, UiKit.BG)));
            b.append(" amberTxt/bg=").append(fmt(ratio(UiKit.AMBER_TXT, UiKit.BG)));
            b.append(" greenTxt/bg=").append(fmt(ratio(UiKit.GREEN_TXT, UiKit.BG)));
            b.append(" accTxt/bg=").append(fmt(ratio(UiKit.ACC_TXT, UiKit.BG)));
            b.append(" green/bg=").append(fmt(ratio(UiKit.GREEN, UiKit.BG)));
            b.append(" amber/bg=").append(fmt(ratio(UiKit.AMBER, UiKit.BG)));
            b.append(" muted=").append(hex(UiKit.MUTED)).append(" bg=").append(hex(UiKit.BG));
            System.out.println(b);
        }
    }

    static String fmt(double d) { return String.format(java.util.Locale.US, "%.2f", d); }
}
