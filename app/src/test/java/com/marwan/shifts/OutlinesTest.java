package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * One flag decides whether a surface draws a hairline (the beta4 work order, item 10).
 *
 * With it off, the screens still called setStroke themselves, so cards, buttons and sheets drew rings the theme never
 * asked for. Every one of them now goes through UiKit.edge(), which reads the flag.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class OutlinesTest {

    @Test public void theHelperDrawsNothingWhileTheFlagIsOff() {
        assertFalse("the app is built with the outline flag off", UiKit.OUTLINES);
        MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF123456);
        a.edge(g, 1, 0xFFFF0000);
        assertEquals("no hairline is drawn", 0,
                org.robolectric.Shadows.shadowOf(g).getStrokeWidth());
    }

    @Test public void noScreenCallsSetStrokeForItsOwnHairline() {
        // the three that own the flag: the helper itself, the theme's box() and the switch/ring code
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
            assertTrue(f + " keeps the flag's own strokes", read(new File(dir, f)).contains("setStroke("));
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
