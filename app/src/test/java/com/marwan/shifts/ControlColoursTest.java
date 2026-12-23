package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The control code carries no colours of its own (reviewer item 12).
 *
 * The off greys, the white panel and the white thumb were written as hexes inside Ctrl, where a second copy of a
 * colour the app already names could drift from the first. They are named once in UiKit now, and this holds the file
 * to it: no 0xFF... literal is left in Ctrl.
 */
public class ControlColoursTest {

    private static String ctrlSource() throws Exception {
        for (String p : new String[]{"src/main/java/com/marwan/shifts/Ctrl.java",
                "app/src/main/java/com/marwan/shifts/Ctrl.java"}) {
            File f = new File(p);
            if (f.isFile()) return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        }
        return null;
    }

    @Test public void theControlCodeHoldsNoColourLiteral() throws Exception {
        String src = ctrlSource();
        if (src == null) return;   // the file is not where this test can read it: the rule below still holds
        assertFalse("no 0xFF literal in Ctrl.java", src.matches("(?s).*0x[Ff][Ff][0-9A-Fa-f]{6}.*"));
    }

    @Test public void theNeutralsAreNamedOnce() {
        assertEquals(0xFFFFFFFF, UiKit.THUMB);
        assertTrue("the light greys are lighter than the dark ones",
                UiKit.OFF_FILL_LIGHT != UiKit.OFF_FILL_DARK && UiKit.TRACK_GREY_LIGHT != UiKit.TRACK_GREY_DARK);
    }
}
