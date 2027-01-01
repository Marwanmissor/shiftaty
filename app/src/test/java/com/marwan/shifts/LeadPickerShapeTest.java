package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The picker after his voice note of 24 December: the chips toggle, «إضافة تنبيه آخر» is gone, «تمام» is the one
 * action that takes a number typed in «مخصص», and a field is drawn as a field even with no outline.
 */
public class LeadPickerShapeTest {

    private static File root() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile())
            if (new File(d, "src/main/java").isDirectory()) return d;
        return new File("app").getAbsoluteFile();
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void thePickerTogglesAndHasNoAddButton() throws Exception {
        File root = root().getCanonicalFile();
        String settings = read(new File(root, "src/main/java/com/marwan/shifts/SettingsScreen.java"));
        assertTrue("a chosen chip toggles", settings.contains("if (hasIt) toggleLead(m, save, fill[0]);"));
        assertTrue("and the × reads the same rule", settings.contains("toggleLead(m, save, fill[0])"));
        assertTrue("the add button is gone", !settings.contains("R.string.lead_add_another"));
        // the shape changed with the fix that keeps a refused number's warning on screen: «تمام» still takes the
        // number, and it now decides before it closes
        assertTrue("«تمام» takes the custom number", settings.contains("if (custom[0]) {")
                && settings.contains("if (total > 0) {")
                && settings.contains("tryAdd(total, save, fill[0], note);"));
    }
}
