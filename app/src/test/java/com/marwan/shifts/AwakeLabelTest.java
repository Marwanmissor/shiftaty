package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The label beside the moon on Today (his voice note, 24 December).
 *
 * It read «سهران؟» and came out on his screen as «سهوان ؟»: the word alone, hard against the moon, is not what he
 * says. It says «لسه سهران؟» now, in his own words, and the English keeps its own.
 */
public class AwakeLabelTest {

    private static File root() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile())
            if (new File(d, "src/main/java").isDirectory()) return d;
        return new File("app").getAbsoluteFile();
    }

    @Test public void theArabicLabelIsHisWords() throws Exception {
        File root = root().getCanonicalFile();
        String ar = new String(Files.readAllBytes(new File(root, "src/main/res/values-ar/strings.xml").toPath()),
                StandardCharsets.UTF_8);
        assertTrue("the label says «لسه سهران؟»", ar.contains("<string name=\"awake_hint\">\"لسه سهران؟\"</string>"));
        String en = new String(Files.readAllBytes(new File(root, "src/main/res/values/strings.xml").toPath()),
                StandardCharsets.UTF_8);
        assertTrue("and English keeps its own", en.contains("<string name=\"awake_hint\">\"Still up?\"</string>"));
    }
}
