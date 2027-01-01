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
 * The golden dump: every token the app draws with, for all twelve looks, written down once and compared on every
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
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemeGoldenTest {

    /** Every token of one theme, in one line, in a fixed order: the dump is compared as text, so order is the format. */
    static String dump(Context ctx, int id) {
        // the language is set here, by the test, so the golden asserts a state it chose: the qualifiers above make
        // the app Arabic and attach() reads the direction from it, instead of the dump inheriting whatever default
        // the language plumbing happened to have.
        Loc.attach(ctx);
        // the theme's own shape before anything is read: skinFor() takes the layout from a static that other classes
        // in the same JVM leave where they put it, so a dump taken without this line measured the class that ran
        // before this one instead of the theme (CI: T=10,12,15,17,26,17 against the golden's 10,12,14,16,24,16)
        UiKit.LAYOUT = Presets.ALL[Selection.familyOf(id)].layout;
        UiKit.applyTheme(ctx, id);
        UiKit.Skin s = UiKit.skin();
        StringBuilder b = new StringBuilder();
        b.append("theme=").append(id).append(" resolved=").append(UiKit.CUR);
        // the palette, in the order every theme row is written in
        hex(b, "bg", s.bg); hex(b, "card", s.card); hex(b, "cyan", s.cyan);
        hex(b, "mag", s.mag); hex(b, "aur3", s.aur3); hex(b, "txt", s.txt);
        hex(b, "muted", s.muted); hex(b, "line", s.line); hex(b, "frost", s.frost);
        hex(b, "deep", s.deep); hex(b, "hdr", s.hdr); hex(b, "green", s.green);
        hex(b, "amber", s.amber);
        // the inks that are derived from it, and the accent set the settings board draws with
        hex(b, "amberTxt", s.amberTxt); hex(b, "greenTxt", s.greenTxt);
        hex(b, "accTxt", s.accTxt); hex(b, "acc", s.acc); hex(b, "accSoft", s.accSoft);
        hex(b, "accInk", s.accInk); hex(b, "onAcc", s.onAcc);
        hex(b, "s2", s.s2); hex(b, "ink2", s.ink2);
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

    /** The skin is the only source now: the dump is taken from it, so a token that moves shows here first. */
    static void assertSkinIsWhole(int id) {
        UiKit.Skin s = UiKit.skin();
        assertEquals("the skin was built for this theme", id, s.theme);
        assertEquals("its palette is the theme's", UiKit.palette(org.robolectric.RuntimeEnvironment.getApplication(), id)[0], s.bg);
    }

    static File goldenFile() {
        // the test worker's working directory is the module directory, so this is app/src/test/resources
        return new File("src/test/resources/theme-golden.txt");
    }

    @Test public void everyTokenOfEveryChoiceIsWhatItWas() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        assertEquals("the picker offers a day and a night for every family",
                2 * UiKit.FAMILIES.length, UiKit.CHOICES.length);
        StringBuilder all = new StringBuilder();
        all.append("# every token of every choice the picker offers. Generated by ThemeGoldenTest, compared on every run.\n");
        all.append("# delete this file to regenerate it, then review the diff before committing.\n");
        for (int id : UiKit.CHOICES) {
            assertEquals("a choice is applied as itself, not mapped somewhere else", id, UiKit.resolve(ctx, id));
            String line = dump(ctx, id);
            assertSkinIsWhole(id);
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
