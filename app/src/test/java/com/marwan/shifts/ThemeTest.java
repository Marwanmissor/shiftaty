package com.marwan.shifts;

import static org.junit.Assert.*;

import android.graphics.Color;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The theme table is the whole of the look: every screen reads it and nothing else. So the table itself has to be
 * complete, readable and stable, and a theme added to it later has to pass these checks without the test changing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ThemeTest {

    static final int N = 13;

    /** WCAG relative luminance of an opaque colour. */
    static double lum(int c) {
        double[] v = new double[3];
        int[] ch = {Color.red(c), Color.green(c), Color.blue(c)};
        for (int i = 0; i < 3; i++) {
            double s = ch[i] / 255.0;
            v[i] = s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    static double contrast(int a, int b) {
        double la = lum(a), lb = lum(b);
        double hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05) / (lo + 0.05);
    }

    @Test public void everyThemeCarriesAFullOpaquePalette() {
        assertTrue("the table is never empty", UiKit.themeCount() > 0);
        for (int t = 0; t < UiKit.themeCount(); t++) {
            UiKit.Theme th = UiKit.THEME_TABLE[t];
            assertNotNull("row " + t, th.pal);
            assertEquals("row " + t + " has every colour", N, th.pal.length);
            for (int i = 0; i < N; i++)
                assertEquals("row " + t + " colour " + i + " is opaque", 0xFF, Color.alpha(th.pal[i]));
        }
    }

    @Test public void textStaysReadableOnEveryTheme() {
        for (int t = 0; t < UiKit.themeCount(); t++) {
            UiKit.Theme th = UiKit.THEME_TABLE[t];
            int bg = th.pal[0], card = th.pal[1], txt = th.pal[5], muted = th.pal[6], accent = th.pal[2];
            assertTrue("row " + t + ": text on background " + contrast(txt, bg), contrast(txt, bg) >= 4.5);
            assertTrue("row " + t + ": text on a card " + contrast(txt, card), contrast(txt, card) >= 4.5);
            assertTrue("row " + t + ": muted text " + contrast(muted, bg), contrast(muted, bg) >= 3.0);
            assertTrue("row " + t + ": the accent reads on the background " + contrast(accent, bg), contrast(accent, bg) >= 3.0);
            // a card has to be perceivable, not necessarily lighter: it lifts off the ground, or the theme draws
            // a rule round it that reads at 3:1 against both the ground and the card's own interior
            boolean lifts = bg != card;
            boolean outlined = th.m.bordered && contrast(th.pal[7], bg) >= 3.0 && contrast(th.pal[7], card) >= 3.0;
            assertTrue("row " + t + ": a card has to be perceivable, by lifting off the background or by a rule "
                    + "round it that reads (rule " + contrast(th.pal[7], bg) + " on the ground, "
                    + contrast(th.pal[7], card) + " on the card)", lifts || outlined);
        }
    }

    /**
     * The second route to a surface, and it is structure only. A bordered direction builds every panel out of its
     * rule: the panels are flat, the rule has a weight, and it is neither the card nor the ground it is drawn on.
     * Nothing here asks the rule to clear a contrast ratio: a pale rule on a pale ground is the direction itself,
     * and Paper would fail for being exactly what it is. Structure on this route, contrast on the one above.
     */
    @Test public void aBorderedDirectionBuildsItsSurfacesFromTheRule() {
        for (int t = 0; t < UiKit.themeCount(); t++) {
            UiKit.Theme th = UiKit.THEME_TABLE[t];
            if (!th.m.bordered) continue;
            assertTrue("row " + t + ": a bordered direction draws flat panels, not a glass edge", th.m.flat);
            assertTrue("row " + t + ": a bordered direction draws a rule", th.m.rule >= 1);
            assertNotEquals("row " + t + ": the rule is not the card it is drawn on", th.pal[7], th.pal[1]);
            assertNotEquals("row " + t + ": the rule is not the ground it is drawn on", th.pal[7], th.pal[0]);
        }
    }

    /** One row per look in the picker, the merged look included, and a row's night side rides the system. */
    @Test public void thePickerIsOneRowPerLookAndNightRidesTheSystem() {
        // the number of rows is the design's to change: what holds is one row per look, no look twice, and a night
        // side of its own. Asserting 21 broke the moment the picker lost the family that used to be the default.
        java.util.Set<Integer> looks = new java.util.HashSet<>();
        for (int id : UiKit.PICK) looks.add(id);
        assertEquals("one row per look, the merged one included", looks.size(), UiKit.PICK.length);
        assertTrue("the picker is not empty", UiKit.PICK.length > 1);
        assertEquals(UiKit.PICK.length, UiKit.PAIR_DAY.length);
        assertEquals(UiKit.PICK.length, UiKit.PAIR_NIGHT.length);
        for (int i = 0; i < UiKit.PICK.length; i++) {
            assertEquals("row " + i + " belongs to itself", i, UiKit.pickRowOf(UiKit.PICK[i]));
            assertEquals("row " + i + " is pickable at its own id", i, UiKit.pickIndex(UiKit.PICK[i]));
            assertEquals("row " + i + ": the pair is one look, so it shares one set of metrics",
                    UiKit.themeAt(UiKit.PAIR_DAY[i]).m, UiKit.themeAt(UiKit.PAIR_NIGHT[i]).m);
            if (UiKit.PICK[i] > 5)
                assertNotEquals("row " + i + " has a night side of its own", UiKit.PAIR_DAY[i], UiKit.PAIR_NIGHT[i]);
        }
        for (int t = 6; t < UiKit.themeCount(); t++) {
            int n = 0;
            for (int i = 0; i < UiKit.PICK.length; i++)
                if (UiKit.PAIR_DAY[i] == t || UiKit.PAIR_NIGHT[i] == t) n++;
            // at most once: the six families' own sides are looks the grid draws and the picker does not list, so
            // "exactly once" stopped being true when the families arrived
            assertTrue("row " + t + " appears in the picker at most once: " + n, n <= 1);
        }
    }

    @Test public void theSixIdsThatAreAlreadyStoredKeepTheirMeaning() {
        assertEquals(0, UiKit.THEME_DARK);
        assertEquals(1, UiKit.THEME_LIGHT);
        assertEquals(2, UiKit.THEME_SYSTEM);
        assertEquals(3, UiKit.THEME_MONET_DARK);
        assertEquals(4, UiKit.THEME_MONET_LIGHT);
        assertEquals(5, UiKit.THEME_AMOLED);
        assertFalse(UiKit.themeAt(0).light);
        assertTrue(UiKit.themeAt(1).light);
        assertTrue(UiKit.themeAt(4).light);
        assertTrue(UiKit.themeAt(3).dynamic);
        assertTrue(UiKit.themeAt(4).dynamic);
        assertTrue(UiKit.themeAt(5).amoled);
        assertEquals("true black", 0xFF000000, UiKit.themeAt(5).pal[0]);
        // an old stored value still lands on the theme it meant
        // 4.2 stored 7 and 10 to mean the light look; those numbers are real directions now, so the old value
        // is translated where the setting is read, and the table itself stays positional
        android.content.SharedPreferences sp = org.robolectric.RuntimeEnvironment.getApplication()
                .getSharedPreferences("theme-migration", 0);
        // 4.2's 10 is a look the eight families do not hold. The rule this replaces was "it lands on the app's own
        // family, Liquid Glass"; the sealed release plan names AMOLED as the default, so a dropped look lands there,
        // following the phone, which is what it did before.
        sp.edit().clear().putInt("theme", 10).commit();
        Selection s = Selection.read(sp);
        assertEquals("a look no family holds lands on the plan's default", Selection.AMOLED_FAMILY, s.family);
        assertEquals("and follows the phone, which is what it did before", Selection.FOLLOW, s.mode);
        // 7 and 6 are looks the eight families no longer offer either
        sp.edit().clear().putInt("theme", 7).commit();
        assertEquals(Selection.AMOLED_FAMILY, Selection.read(sp).family);
        sp.edit().clear().putInt("theme", 6).commit();
        assertEquals(Selection.AMOLED_FAMILY, Selection.read(sp).family);
        // Timetable is one of the four looks the six families dropped: a phone that stored it lands on the default
        // family, the same as the other dropped looks, and keeps the side it was on
        sp.edit().clear().putInt("theme", 16).commit();
        assertEquals("Timetable", Selection.AMOLED_FAMILY, Selection.read(sp).family);
        sp.edit().clear().putInt("theme", 17).commit();
        assertEquals(Selection.AMOLED_FAMILY, Selection.read(sp).family);
        // a look a family still holds keeps the side it was on: Ink's night side
        sp.edit().clear().putInt("theme", UiKit.THEME_INK_NIGHT).commit();
        assertEquals("a night side stays the night side", Selection.NIGHT, Selection.read(sp).mode);
        // a fresh install follows the phone
        sp.edit().clear().commit();
        assertEquals(Selection.FOLLOW, Selection.read(sp).mode);
        assertEquals(0, UiKit.norm(999));
        assertEquals(0, UiKit.norm(-3));
        for (int t = 0; t < UiKit.themeCount(); t++) assertEquals(t, UiKit.norm(t));
    }

    @Test public void noTwoThemesAreTheSamePalette() {
        for (int a = 0; a < UiKit.themeCount(); a++)
            for (int b = a + 1; b < UiKit.themeCount(); b++) {
                if (UiKit.THEME_TABLE[a].dynamic && UiKit.THEME_TABLE[b].dynamic) continue;   // the phone's own colours
                if (a == UiKit.THEME_SYSTEM || b == UiKit.THEME_SYSTEM) continue;             // a mode, not a look: it draws dark or light
                assertFalse("rows " + a + " and " + b + " are the same theme",
                        java.util.Arrays.equals(UiKit.THEME_TABLE[a].pal, UiKit.THEME_TABLE[b].pal));
            }
    }

    @Test public void applyingAThemePutsThatRowOnScreen() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        for (int t = 0; t < UiKit.themeCount(); t++) {
            UiKit.Theme th = UiKit.THEME_TABLE[t];
            if (th.dynamic) continue;                     // Material You asks the phone for its colours; that is tested below
            if (t == UiKit.THEME_SYSTEM) continue;        // it resolves to dark or light before anything is drawn
            UiKit.applyTheme(ctx, t);
            assertEquals("row " + t + " background", th.pal[0], UiKit.skin().bg);
            assertEquals("row " + t + " card", th.pal[1], UiKit.skin().card);
            assertEquals("row " + t + " text", th.pal[5], UiKit.skin().txt);
            assertEquals("row " + t + " muted", th.pal[6], UiKit.skin().muted);
            // Replaced rule: "the drawn line is the row's own, always". The AMOLED guard (work order 90, section 4)
            // lifts a hairline that does not reach 2.0:1 on true black, so the drawn line is the row's own unless the
            // row is AMOLED and its hairline falls short - and then it is deeper, never lighter, and it reads.
            if (th.amoled && UiKit.contrast(th.pal[7], th.pal[0]) < 2.0) {
                assertTrue("row " + t + " line reads on its ground: " + UiKit.contrast(UiKit.skin().line, th.pal[0]),
                        UiKit.contrast(UiKit.skin().line, th.pal[0]) >= 2.0);
            } else {
                assertEquals("row " + t + " line", th.pal[7], UiKit.skin().line);
            }
            assertEquals("row " + t + " light flag", th.light, UiKit.LIGHT);
            assertEquals("row " + t + " amoled flag", th.amoled, UiKit.AMOLED);
            if (th.acc != 0) assertEquals("row " + t + " accent", th.acc, UiKit.skin().acc);
            else assertEquals("row " + t + " accent from the palette", th.pal[2], UiKit.skin().acc);
            // The rule this replaces was "the ink on the accent is the row's own onAcc". The sealed plan holds the
            // ink at the body-text floor of 4.5:1, so a row whose own ink does not reach it takes the derived one.
            assertTrue("row " + t + " ink on the accent reads at 4.5",
                    UiKit.contrast(UiKit.skin().onAcc, UiKit.skin().acc) >= 4.5);
            assertNotEquals("row " + t + " always has an accent", 0, UiKit.skin().acc);
        }
    }

    @Test public void materialYouDrawsThePhonesOwnPalette() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        // Android 12 and up answers with the wallpaper tones; below that, and on a stripped ROM, with the fixed pair
        UiKit.applyTheme(ctx, UiKit.THEME_MONET_DARK);
        assertEquals(UiKit.palette(ctx, UiKit.THEME_MONET_DARK)[0], UiKit.skin().bg);
        assertFalse(UiKit.LIGHT);
        assertNotEquals(0, UiKit.skin().acc);
        UiKit.applyTheme(ctx, UiKit.THEME_MONET_LIGHT);
        assertEquals(UiKit.palette(ctx, UiKit.THEME_MONET_LIGHT)[0], UiKit.skin().bg);
        assertTrue(UiKit.LIGHT);
        // the fixed pair is what a phone without Material You gets, and it has to be usable on its own
        for (int[] pal : UiKit.MONET_FALLBACK) {
            assertEquals(13, pal.length);
            assertTrue(contrast(pal[5], pal[0]) >= 4.5);
        }
    }

    /**
     * The rule this replaces was "following the system resolves to the two legacy matte ids, dark or light". The
     * sealed plan makes AMOLED the default look, so the phone's side resolves to that family's own two sides.
     */
    @Test public void followingTheSystemResolvesToTheDefaultFamilySide() {
        android.content.Context ctx = RuntimeEnvironment.getApplication();
        int r = UiKit.resolve(ctx, UiKit.THEME_SYSTEM);
        UiKit.Family def = UiKit.FAMILIES[Selection.AMOLED_FAMILY];
        assertTrue("system resolves to a real theme, not to itself",
                r == def.day || r == def.night);
        assertEquals(UiKit.THEME_AMOLED, UiKit.resolve(ctx, UiKit.THEME_AMOLED));
        assertEquals(4, UiKit.resolve(ctx, 4));
        // and it draws exactly the row it resolved to, with nothing of its own
        UiKit.applyTheme(ctx, UiKit.THEME_SYSTEM);
        int bgSystem = UiKit.skin().bg, txtSystem = UiKit.skin().txt;
        boolean lightSystem = UiKit.LIGHT;
        UiKit.applyTheme(ctx, r);
        assertEquals(UiKit.skin().bg, bgSystem);
        assertEquals(UiKit.skin().txt, txtSystem);
        assertEquals(UiKit.LIGHT, lightSystem);
    }

    @Test public void theChooserHasOneSwatchAndOneNamePerTheme() {
        assertEquals(UiKit.themeCount(), UiKit.THEME_NAME.length);
        for (int t = 0; t < UiKit.themeCount(); t++) {
            int[] p = UiKit.previewOf(t);
            assertEquals("row " + t + " preview", 4, p.length);
            for (int c : p) assertEquals("row " + t + " preview is opaque", 0xFF, Color.alpha(c));
            int[] pal = UiKit.THEME_TABLE[t].dynamic ? UiKit.MONET_FALLBACK[UiKit.THEME_TABLE[t].light ? 1 : 0] : UiKit.THEME_TABLE[t].pal;
            assertEquals("row " + t + " preview starts with the background", pal[0], p[0]);
            assertEquals("row " + t + " preview shows the accent", pal[2], p[1]);
        }
    }
}
