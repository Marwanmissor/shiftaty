package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The README does not say the targets are added together (reviewer low list).
 *
 * Each hospital's target is its own and is never summed with another's; the line still promised a sum, which is the
 * one thing a reader of the README would take away and the one thing the app does not do.
 */
public class ReadmeTargetsTest {

    /** The module directory, found the way the string test finds it: the tests run from the module's own folder. */
    private static File app() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile())
            if (new File(d, "src/main/java").isDirectory()) return d;
        return new File("app").getAbsoluteFile();
    }

    @Test public void theReadmeDoesNotPromiseASumOfTargets() throws Exception {
        File readme = new File(app().getCanonicalFile().getParentFile(), "README.md");
        assertTrue("the README is there: " + readme, readme.isFile());
        String text = new String(Files.readAllBytes(readme.toPath()), StandardCharsets.UTF_8);
        assertFalse("no line says the targets are added together: " + lineWith(text, "بيتجمعوا"),
                text.contains("وبعدين بيتجمعوا"));
        assertTrue("and the line that replaced it says each hospital is counted alone",
                text.contains("المستهدفات مش بتتجمع"));
    }

    private static String lineWith(String text, String needle) {
        for (String line : text.split("\n")) if (line.contains(needle)) return line;
        return "";
    }
}
