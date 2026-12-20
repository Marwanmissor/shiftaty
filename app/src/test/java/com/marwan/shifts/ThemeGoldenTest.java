package com.marwan.shifts;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The golden dump: every token the app draws with, for all sixteen choices, written down once and compared on every
 * run from here on.
 *
 * This is the guard for moving the theme from static fields to one resolved skin. The move touches every screen and
 * every colour in the app; the only way to know that not one rendered number moved is to have the numbers written
 * down before the move starts. If a token changes, this test fails and the diff says which one.
 *
 * The file is {@code app/src/test/resources/theme-golden.txt}. It is written once, reviewed, and committed; it is
 * never rewritten by a passing run. When a token is meant to change, delete the file, run, review the new dump as a
 * diff, and commit both together - so the change is visible in the commit instead of happening silently.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class ThemeGoldenTest {

    /** Every token of one theme, in one line, in a fixed order: the dump is compared as text, so order is the format. */
    static String dump(Context ctx, int id) {
        UiKit.applyTheme(ctx, id);
        UiKit.Skin s = UiKit.skin();
        StringBuilder b = new StringBuilder();
        b.append("theme=").append(id).append(" resolved=").append(UiKit.CUR);
        // the palette, in the order every theme row is written in
        hex(b, "bg", UiKit.BG); hex(b, "card", UiKit.CARD); hex(b, "cyan", UiKit.CYAN);
        hex(b, "mag", UiKit.MAG); hex(b, "aur3", UiKit.AUR3); hex(b, "txt", UiKit.TXT);
        hex(b, "muted", UiKit.MUTED); hex(b, "line", UiKit.LINE); hex(b, "frost", UiKit.FROST);
        hex(b, "deep", UiKit.DEEP); hex(b, "hdr", UiKit.HDR); hex(b, "green", UiKit.GREEN);
        hex(b, "amber", UiKit.AMBER);
        // the inks that are derived from it, and the accent set the settings board draws with
        hex(b, "amberTxt", UiKit.AMBER_TXT); hex(b, "greenTxt", UiKit.GREEN_TXT);
        hex(b, "accTxt", UiKit.ACC_TXT); hex(b, "acc", UiKit.ACC); hex(b, "accSoft", UiKit.ACC_SOFT);
        hex(b, "accInk", UiKit.ACC_INK); hex(b, "onAcc", UiKit.ON_ACC);
        hex(b, "s2", UiKit.S2); hex(b, "ink2", UiKit.INK2);
        // the five status colours, as drawn
        for (int i = 0; i < UiKit.ST_COL.length; i++) hex(b, "st" + i, UiKit.ST_COL[i]);
        // the two widget inks
        hex(b, "labelOnCard", s.labelOnCard); hex(b, "titleOnBg", s.titleOnBg);
        // the flags a screen branches on
        b.append(" light=").append(UiKit.LIGHT).append(" amoled=").append(UiKit.AMOLED)
                .append(" rtl=").append(UiKit.RTL);
        // the dimensions: the type ladder, the line height, the corners, the rhythm, and how a card is built
        UiKit.Metrics m = UiKit.M;
        b.append(" micro=").append(m.micro).append(" small=").append(m.small).append(" body=").append(m.body)
                .append(" title=").append(m.title).append(" display=").append(m.display)
                .append(" num=").append(m.num).append(" lineMul=").append(m.lineMul)
                .append(" radius=").append(m.radius).append(" radiusSmall=").append(m.radiusSmall)
                .append(" radiusPill=").append(m.radiusPill).append(" gutter=").append(m.gutter)
                .append(" cardPad=").append(m.cardPad).append(" cardPadY=").append(m.cardPadY)
                .append(" cardGap=").append(m.cardGap).append(" sectionGap=").append(m.sectionGap)
                .append(" rule=").append(m.rule).append(" rules=").append(m.rules)
                .append(" bordered=").append(m.bordered).append(" flat=").append(m.flat);
        // the named type steps the screens read by name, which are copies of the ladder above
        b.append(" T=").append(UiKit.T_MICRO).append(',').append(UiKit.T_SMALL).append(',')
                .append(UiKit.T_BODY).append(',').append(UiKit.T_TITLE).append(',')
                .append(UiKit.T_DISPLAY).append(',').append(UiKit.T_NUM);
        return b.toString();
    }

    static void hex(StringBuilder b, String name, int c) {
        b.append(' ').append(name).append('=').append(String.format("%08X", c));
    }

    /** The skin and the statics are two views of one theme: if they ever disagree, a screen draws something else. */
    static void assertSkinMatchesStatics(int id) {
        UiKit.Skin s = UiKit.skin();
        assertEquals("skin bg, theme " + id, UiKit.BG, s.bg);
        assertEquals("skin card, theme " + id, UiKit.CARD, s.card);
        assertEquals("skin cyan, theme " + id, UiKit.CYAN, s.cyan);
        assertEquals("skin mag, theme " + id, UiKit.MAG, s.mag);
        assertEquals("skin aur3, theme " + id, UiKit.AUR3, s.aur3);
        assertEquals("skin txt, theme " + id, UiKit.TXT, s.txt);
        assertEquals("skin muted, theme " + id, UiKit.MUTED, s.muted);
        assertEquals("skin line, theme " + id, UiKit.LINE, s.line);
        assertEquals("skin frost, theme " + id, UiKit.FROST, s.frost);
        assertEquals("skin deep, theme " + id, UiKit.DEEP, s.deep);
        assertEquals("skin hdr, theme " + id, UiKit.HDR, s.hdr);
        assertEquals("skin green, theme " + id, UiKit.GREEN, s.green);
        assertEquals("skin amber, theme " + id, UiKit.AMBER, s.amber);
        assertEquals("skin amberTxt, theme " + id, UiKit.AMBER_TXT, s.amberTxt);
        assertEquals("skin greenTxt, theme " + id, UiKit.GREEN_TXT, s.greenTxt);
        assertEquals("skin accTxt, theme " + id, UiKit.ACC_TXT, s.accTxt);
        assertEquals("skin acc, theme " + id, UiKit.ACC, s.acc);
        assertEquals("skin accSoft, theme " + id, UiKit.ACC_SOFT, s.accSoft);
        assertEquals("skin accInk, theme " + id, UiKit.ACC_INK, s.accInk);
        assertEquals("skin onAcc, theme " + id, UiKit.ON_ACC, s.onAcc);
        assertEquals("skin s2, theme " + id, UiKit.S2, s.s2);
        assertEquals("skin ink2, theme " + id, UiKit.INK2, s.ink2);
        assertEquals("skin light, theme " + id, UiKit.LIGHT, s.light);
        assertEquals("skin amoled, theme " + id, UiKit.AMOLED, s.amoled);
        assertEquals("skin rtl, theme " + id, UiKit.RTL, s.rtl);
        assertEquals("skin metrics, theme " + id, UiKit.M, s.m);
        assertEquals("skin status colours, theme " + id, UiKit.ST_COL.length, s.stCol.length);
        for (int i = 0; i < UiKit.ST_COL.length; i++)
            assertEquals("skin status " + i + ", theme " + id, UiKit.ST_COL[i], s.stCol[i]);
        assertEquals("skin theme id", id, s.theme);
    }

    static File goldenFile() {
        // the test worker's working directory is the module directory, so this is app/src/test/resources
        return new File("src/test/resources/theme-golden.txt");
    }

    @Test public void everyTokenOfEveryChoiceIsWhatItWas() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        assertEquals("the picker offers sixteen choices, a family's day and its night",
                16, UiKit.CHOICES.length);
        StringBuilder all = new StringBuilder();
        all.append("# every token of the app's sixteen choices. Generated by ThemeGoldenTest, compared on every run.\n");
        all.append("# delete this file to regenerate it, then review the diff before committing.\n");
        for (int id : UiKit.CHOICES) {
            assertEquals("a choice is applied as itself, not mapped somewhere else", id, UiKit.resolve(ctx, id));
            String line = dump(ctx, id);
            assertSkinMatchesStatics(id);
            all.append(line).append('\n');
        }
        File f = goldenFile();
        String want = all.toString();
        if (!f.isFile()) {
            f.getParentFile().mkdirs();
            PrintWriter w = new PrintWriter(f, "UTF-8");
            w.print(want);
            w.close();
            fail("no golden file: wrote " + f.getAbsolutePath()
                    + ". Review it, commit it, and run again.");
        }
        List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
        StringBuilder had = new StringBuilder();
        for (String l : lines) had.append(l).append('\n');
        if (!had.toString().equals(want)) {
            // say which theme moved and how, not only that the file differs
            String[] was = had.toString().split("\n"), now = want.split("\n");
            StringBuilder why = new StringBuilder();
            for (int i = 0; i < Math.max(was.length, now.length); i++) {
                String a = i < was.length ? was[i] : "(missing)";
                String b = i < now.length ? now[i] : "(missing)";
                if (!a.equals(b)) {
                    why.append("\nline ").append(i + 1).append("\n  was: ").append(a).append("\n  now: ").append(b);
                    String[] fa = a.split(" "), fb = b.split(" ");
                    for (int k = 0; k < Math.max(fa.length, fb.length); k++) {
                        String x = k < fa.length ? fa[k] : "(none)", y = k < fb.length ? fb[k] : "(none)";
                        if (!x.equals(y)) why.append("\n    ").append(x).append(" -> ").append(y);
                    }
                }
            }
            assertTrue("a theme token moved:" + why, false);
        }
    }

    /** The four Matte/AMOLED rows are not choices any more but are still stored on phones: they must resolve, not crash. */
    @Test public void everyStoredIdStillResolves() {
        Context ctx = RuntimeEnvironment.getApplication();
        for (int t = 0; t <= 33; t++) {
            UiKit.applyTheme(ctx, t);
            assertTrue("theme " + t + " has no palette", UiKit.skin() != null);
            assertTrue("theme " + t + " has no metrics", UiKit.M != null);
            assertTrue("theme " + t + " left the theme id unset", UiKit.CUR >= 0);
        }
    }
}
