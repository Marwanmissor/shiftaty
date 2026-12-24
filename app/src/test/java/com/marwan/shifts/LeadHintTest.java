package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The rule stands on the picker (his voice note, 24 December): he can pick one alert or more, up to three, and the
 * line says so every time the picker opens rather than only once he has hit the cap.
 *
 * The picker is the same one from Settings and from the setup steps, so the line is written once and reaches both.
 */
public class LeadHintTest {

    private static File root() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile())
            if (new File(d, "src/main/java").isDirectory()) return d;
        return new File("app").getAbsoluteFile();
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void theLineIsWrittenOnceAndShownEveryTime() throws Exception {
        File root = root().getCanonicalFile();
        String ar = read(new File(root, "src/main/res/values-ar/strings.xml"));
        String en = read(new File(root, "src/main/res/values/strings.xml"));
        assertTrue("the line is his: one alert or more, up to three",
                ar.contains("<string name=\"lead_hint\">\"تقدر تختار تنبيه واحد أو أكتر، لحد ٣ تنبيهات.\"</string>"));
        assertTrue("and it is in English too", en.contains("name=\"lead_hint\""));
        String settings = read(new File(root, "src/main/java/com/marwan/shifts/SettingsScreen.java"));
        int hint = settings.indexOf("box.addView(hint)");
        int cap = settings.indexOf("if (full) box.addView(pickerWarn(Loc.s(R.string.lead_cap)))");
        assertTrue("the line is added before the cap's own warning", hint > 0 && cap > hint);
        String setup = read(new File(root, "src/main/java/com/marwan/shifts/SetupScreen.java"));
        assertTrue("the setup steps open the same picker, so the line reaches them too",
                setup.contains("a.leadPicker()"));
    }
}
