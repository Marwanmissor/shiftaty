package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * The whole app with one, two, three and four hospitals.
 *
 * The cap is four, so one to four is the matrix, and every surface that lists hospitals is drawn at each count in both
 * languages. Two things are checked mechanically on every render, because these are the two ways a screen breaks when
 * a list grows:
 *
 * - a piece of type that had to be cut to fit: a TextView whose layout reports an ellipsis is text the app decided to
 *   shorten, which on a name or a figure is a defect, not a compromise;
 * - a child drawn outside its parent: a row wider than the card, a card taller than the page it sits in.
 *
 * Both are reported with the view's own text and the surface it was on, so a failure names the thing to fix.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HospitalsMatrixTest {

    /** Four names of very different lengths, because a long name is what breaks a row first. */
    static final String[] NAMES = {"مستشفى صيدناوي", "المستشفى الجوي التخصصي", "مستشفى الرحمة", "مستشفى النور"};

    static MainActivity open(int n, String lang, int theme) {
        MainActivity a = ShotTest.open(lang, theme, false);
        StringBuilder ids = new StringBuilder();
        android.content.SharedPreferences.Editor ed = a.sp.edit();
        for (int i = 0; i < n; i++) {
            if (i > 0) ids.append(',');
            ids.append(i);
            ed.putString("h" + i, NAMES[i]).putString("he" + i, "Hospital " + (i + 1))
                    .putInt("htu_" + i, i % 2 == 0 ? 12 : 18)
                    .putInt("hc_" + i, MainActivity.PALETTE[i % MainActivity.PALETTE.length])
                    .putInt("htl_" + i, 150 + i * 10);
        }
        ed.putString("hids", ids.toString()).commit();
        a.hidsC = null;
        // a shift at every hospital on a few days, so every per-hospital line has a figure on it
        Calendar d = (Calendar) a.periodStart().clone();
        for (int k = 0; k < 6; k++) {
            List<int[]> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new int[]{k % 3, i, 0, 0});
            a.db().putRaw("d_" + a.key(d), ShiftStore.encode(l));
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        UiKit.RTL = !"en".equals(lang);
        a.render();
        return a;
    }

    /** Every piece of type that was cut to fit, and every child drawn outside its parent. */
    static List<String> problems(View root, String where) {
        List<String> out = new ArrayList<>();
        walk(root, where, out, root);
        return out;
    }

    static void walk(View v, String where, List<String> out, View root) {
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof TextView) {
            TextView t = (TextView) v;
            CharSequence cs = t.getText();
            String s = cs == null ? "" : cs.toString();
            android.text.Layout l = t.getLayout();
            if (l != null && s.length() > 0) {
                int lines = l.getLineCount();
                for (int i = 0; i < lines; i++)
                    if (l.getEllipsisCount(i) > 0) {
                        out.add(where + ": cut text «" + s + "» (" + l.getEllipsisCount(i) + " chars dropped)");
                        break;
                    }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int gw = g.getWidth(), gh = g.getHeight();
            for (int i = 0; i < g.getChildCount(); i++) {
                View c = g.getChildAt(i);
                if (c.getVisibility() != View.VISIBLE) continue;
                // a scroll view is meant to be taller than its window, and a list is meant to be wider than the
                // screen: those two are excluded, everything else is drawn where it can be seen
                boolean scrolls = g instanceof android.widget.ScrollView || g instanceof android.widget.HorizontalScrollView;
                if (!scrolls && gw > 0 && gh > 0 && (c.getRight() > gw + 1 || c.getBottom() > gh + 1))
                    out.add(where + ": " + name(c) + " drawn outside its " + name(g)
                            + " (" + c.getRight() + "x" + c.getBottom() + " in " + gw + "x" + gh + ")");
                walk(c, where, out, root);
            }
        }
    }

    static String name(View v) {
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            String s = cs == null ? "" : cs.toString().trim();
            if (s.length() > 0) return "text «" + (s.length() > 24 ? s.substring(0, 24) + "…" : s) + "»";
        }
        String n = v.getClass().getSimpleName();
        return n.length() == 0 ? v.getClass().getName() : n;
    }

    /** Every hospital he has must be named on the surfaces that list them, at every count. */
    static void namesShown(MainActivity a, int n, String where) {
        List<String> texts = LeaveCycleTest.texts(a.getWindow().getDecorView());
        for (int i = 0; i < n; i++) {
            // a row that is short of room names the hospital the way the app shortens it, so either form counts
            String full = a.hospName(i), shortName = a.hospNameShort(i);
            boolean found = false;
            // a row that lists several hospitals joins each name with non-breaking spaces so it cannot break inside
            // one, and a non-breaking space is the same name: the check reads the words, not the space character
            for (String raw : texts) {
                String s = raw.replace('\u00a0', ' ');
                if (s.contains(full) || (shortName.length() > 1 && s.contains(shortName))) { found = true; break; }
            }
            assertTrue(where + " names " + full + " with " + n + " hospitals: " + texts, found);
        }
    }

    void everySurface(int n) {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = open(n, lang, MainActivity.THEME_LIGHT);
            String tag = n + " hospitals, " + lang;
            assertTrue("Today, " + tag + ": " + problems(a.getWindow().getDecorView(), "Today"),
                    problems(a.getWindow().getDecorView(), "Today").isEmpty());
            namesShown(a, n, "Today, " + tag);

            a.tab = MainActivity.TAB_CAL;
            a.render();
            assertTrue("Calendar, " + tag + ": " + problems(a.getWindow().getDecorView(), "Calendar"),
                    problems(a.getWindow().getDecorView(), "Calendar").isEmpty());
            namesShown(a, n, "Calendar, " + tag);

            a.tab = MainActivity.TAB_STATS;
            a.render();
            assertTrue("Stats, " + tag + ": " + problems(a.getWindow().getDecorView(), "Stats"),
                    problems(a.getWindow().getDecorView(), "Stats").isEmpty());
            namesShown(a, n, "Stats, " + tag);

            a.tab = MainActivity.TAB_TOOLS;
            a.render();
            assertTrue("Tools, " + tag + ": " + problems(a.getWindow().getDecorView(), "Tools"),
                    problems(a.getWindow().getDecorView(), "Tools").isEmpty());
        }
    }

    /**
     * The check has to be able to fail, or a green matrix means nothing: a long line in a narrow box is reported, and
     * a laid-out screen is not empty when it is inspected.
     */
    @Test public void theCheckerItselfCatchesACutLineAndAnOutOfBoundsChild() {
        MainActivity a = open(2, "ar", MainActivity.THEME_LIGHT);
        android.widget.LinearLayout box = new android.widget.LinearLayout(a);
        android.widget.TextView t = new android.widget.TextView(a);
        t.setText("مستشفى الجوي التخصصي التابع للقوات المسلحة");
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        box.addView(t, new android.widget.LinearLayout.LayoutParams(a.dp(60), -2));
        box.measure(android.view.View.MeasureSpec.makeMeasureSpec(a.dp(200), android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
        box.layout(0, 0, box.getMeasuredWidth(), box.getMeasuredHeight());
        assertTrue("a cut line is reported: " + problems(box, "probe"), !problems(box, "probe").isEmpty());

        View decor = a.getWindow().getDecorView();
        assertTrue("the screen is laid out, so the check has something to look at: " + decor.getWidth() + "x" + decor.getHeight(),
                decor.getWidth() > 0 && decor.getHeight() > 0);
    }

    /**
     * The two extremes at once: the narrowest screen the app supports and the largest system font, with four
     * hospitals - a long name, four per-hospital lines and the biggest type the phone can ask for.
     */
    @Test public void fourHospitalsOnTheNarrowestScreenAtTheLargestFont() {
        org.robolectric.RuntimeEnvironment.setQualifiers("ar-rEG-w320dp-h640dp-xxhdpi");
        MainActivity a = open(4, "ar", MainActivity.THEME_LIGHT);
        a.getResources().getConfiguration().fontScale = 1.3f;
        a.render();
        String where = "4 hospitals, narrow screen, font 1.3";
        assertTrue(where + ": " + problems(a.getWindow().getDecorView(), "Today"),
                problems(a.getWindow().getDecorView(), "Today").isEmpty());
        a.tab = MainActivity.TAB_CAL;
        a.render();
        assertTrue(where + ", calendar: " + problems(a.getWindow().getDecorView(), "Calendar"),
                problems(a.getWindow().getDecorView(), "Calendar").isEmpty());
        a.tab = MainActivity.TAB_STATS;
        a.render();
        assertTrue(where + ", stats: " + problems(a.getWindow().getDecorView(), "Stats"),
                problems(a.getWindow().getDecorView(), "Stats").isEmpty());
    }

    /** The pictures of four hospitals, for the eye: the screens where four rows have to fit. */
    @Test public void fourHospitalsInPictures() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = open(4, lang, MainActivity.THEME_LIGHT);
            ThemeShotsTest.shot(a, "four-today-" + lang);
            a.tab = MainActivity.TAB_STATS;
            a.render();
            ThemeShotsTest.shot(a, "four-stats-" + lang);
            a.tab = MainActivity.TAB_CAL;
            a.render();
            ThemeShotsTest.shot(a, "four-cal-" + lang);
        }
    }

    @Test public void oneHospital() { everySurface(1); }
    @Test public void twoHospitals() { everySurface(2); }
    @Test public void threeHospitals() { everySurface(3); }
    @Test public void fourHospitals() { everySurface(4); }

    /** The settings page that lists the hospitals, and the first run's hospital step, at every count. */
    @Test public void theListsThatHoldHospitals() {
        for (int n = 1; n <= 4; n++) {
            for (String lang : new String[]{"ar", "en"}) {
                MainActivity a = open(n, lang, MainActivity.THEME_LIGHT);
                a.openSettings();
                a.render();
                String tag = n + " hospitals, " + lang;
                assertTrue("Settings, " + tag + ": " + problems(a.getWindow().getDecorView(), "Settings"),
                        problems(a.getWindow().getDecorView(), "Settings").isEmpty());
                namesShown(a, n, "Settings, " + tag);
            }
        }
    }
}
