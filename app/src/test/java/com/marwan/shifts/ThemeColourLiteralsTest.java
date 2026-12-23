package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The screens take their warning red and their accent from the theme (reviewer item 13).
 *
 * The widget painted a fixed neon red on whatever card the theme had, and Today's ring fell back to a hardcoded blue
 * in every language but the squircle one. Both now read the app's own colour and the theme's accent, made legible on
 * the surface they sit on.
 */
public class ThemeColourLiteralsTest {

    private static String source(String name) throws Exception {
        for (String p : new String[]{"src/main/java/com/marwan/shifts/" + name,
                "app/src/main/java/com/marwan/shifts/" + name}) {
            File f = new File(p);
            if (f.isFile()) return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        }
        return null;
    }

    @Test public void theWidgetDoesNotPaintTheWarningRedItself() throws Exception {
        String src = source("ShiftWidget.java");
        if (src == null) return;
        assertFalse("the widget names no red of its own", src.contains("0xFFFF5470"));
        assertTrue("it asks for the app's red made legible on its card", src.contains("UiKit.readable(Extras.RED"));
    }

    @Test public void theRingTakesTheAccentInEveryLanguage() throws Exception {
        String src = source("TodayScreen.java");
        if (src == null) return;
        assertFalse("the hardcoded blue is gone", src.contains("0xFF3B6FD4"));
        assertTrue("the arc reads the skin's accent", src.contains("ring.arcColor = sk().acc;"));
    }
}
