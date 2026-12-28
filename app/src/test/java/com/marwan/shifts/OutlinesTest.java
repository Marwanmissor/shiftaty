package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * One answer decides whether a surface draws a hairline, and it is the look's own (his decision of 24 December by
 * voice note, then the looks table of 26 December, which gave three of the twenty looks a border of their own).
 *
 * Replaced rule: this test used to assert one flag, {@code UiKit.OUTLINES}, was off for the whole app. That flag is
 * gone. The rule he actually gave - no border he did not ask for - is now held per look: a look draws the border its
 * row asks for and nothing else, and every surface reads that number instead of calling setStroke itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class OutlinesTest {

    @Test public void aLookDrawsTheBorderItsRowAsksForAndNothingElse() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        for (int i = 0; i < LayoutSpec.ALL.length; i++) {
            UiKit.LAYOUT = i;
            UiKit.Skin s = UiKit.skinFor(a, UiKit.THEME_LIGHT);
            assertEquals("look " + i + " draws the border in its row", LayoutSpec.ALL[i].borderDp, s.cardBorderDp);
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void theHelperDrawsNothingWhileNoGuardAsksForABorder() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // look 0 asks for no border in its row, and no guard raises one in this palette
        UiKit.LAYOUT = 0;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        assertEquals("this look asks for no border", 0, UiKit.cardBorderDp());
        assertEquals("and no guard added one", 0, UiKit.guardBorderDp());
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF123456);
        a.edge(g, 1, 0xFFFF0000);
        assertEquals("no hairline is drawn", 0,
                org.robolectric.Shadows.shadowOf(g).getStrokeWidth());
    }

    @Test public void aLookThatAsksForABorderWearsItOnItsControls() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        // look 5 is high contrast: two dp in its row, and the guard keeps it there
        UiKit.LAYOUT = 5;
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        assertEquals("the look's own two dp", 2, UiKit.cardBorderDp());
        assertTrue("its controls draw that border", Ctrl.bordered());
        assertEquals("at the look's own width", 2, Ctrl.borderDp());
        // a surface still draws nothing: the look's row is worn by the controls that already wore it, and his rule
        // of 24 December keeps a card clean until a guard decides one is needed
        assertEquals("no guard added one", 0, UiKit.guardBorderDp());
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF123456);
        a.edge(g, 1, 0xFFFF0000);
        assertEquals("a card draws no hairline of its own", 0,
                org.robolectric.Shadows.shadowOf(g).getStrokeWidth());
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void noScreenCallsSetStrokeForItsOwnHairline() {
        // the three that own the border: the helper itself, the theme's box() and the switch/ring code
        String[] owners = {"UiKit.java", "Glass.java", "Ctrl.java"};
        String[] screens = {"SettingsScreen.java", "Dlg.java", "ExportLayer.java", "DialogLayer.java",
                "CopyPrev.java", "ToolsScreen.java"};
        File dir = new File("src/main/java/com/marwan/shifts");
        assertTrue("the sources are where the test expects them: " + dir.getAbsolutePath(), dir.isDirectory());
        for (String f : screens) {
            File file = new File(dir, f);
            assertTrue(f + " is there", file.isFile());
            for (String line : read(file).split("\n")) {
                // a selection ring is not a hairline: it says which swatch or row is chosen, and it keeps its own
                // stroke. Everything else is furniture and goes through edge().
                if (!line.contains("setStroke(") || !line.contains("sk().line")) continue;
                assertTrue(f + " still draws a hairline of its own: " + line.trim(), false);
            }
        }
        for (String f : owners) {
            assertTrue(f + " keeps the border's own strokes", read(new File(dir, f)).contains("setStroke("));
        }
    }

    private static String read(File f) {
        try {
            byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
            return new String(b, java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("cannot read " + f, e);
        }
    }
}
