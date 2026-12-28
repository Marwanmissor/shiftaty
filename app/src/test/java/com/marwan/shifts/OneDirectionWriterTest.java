package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * One place writes a direction: Loc. Everything else inherits it from the window, or asks Loc for the exception it
 * needs.
 *
 * The fourteen ternaries that this replaced were today's symptom, not the rule. The next one will be written
 * differently - a constant instead of a ternary, a text direction instead of a layout one - so this test looks for the
 * writing itself: any of the direction setters and any of the direction constants, in the app's own sources, outside
 * Loc. A comment may name them; the code may not.
 *
 * Two files are declared exceptions, with the reason:
 *   RosterPaint  states a text direction on a TextPaint for the exported PDF and the widget. Its direction is part of
 *                what those files look like, and it is not changed without a frame of both.
 *   FlowRow      reads the direction it was given, to place children; it never writes one.
 */
public class OneDirectionWriterTest {

    private static final String[] BANNED = {
            "setLayoutDirection(", "setTextDirection(", "LAYOUT_DIRECTION_", "TEXT_DIRECTION_", "TextDirectionHeuristics"
    };

    private static File sources() {
        // gradle runs the tests from the module directory, a plain junit run from the repository root
        for (String p : new String[]{"src/main/java/com/marwan/shifts", "../app/src/main/java/com/marwan/shifts",
                "app/src/main/java/com/marwan/shifts"}) {
            File f = new File(p);
            if (f.isDirectory()) return f;
        }
        return new File("src/main/java/com/marwan/shifts");
    }

    @Test public void onlyLocWritesADirection() throws Exception {
        File dir = sources();
        File[] files = dir.listFiles();
        List<String> hits = new ArrayList<>();
        int scanned = 0;
        for (File f : (files == null ? new File[0] : files)) {
            if (!f.getName().endsWith(".java") || f.getName().equals("Loc.java")) continue;
            scanned++;
            String[] lines = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).split("\n");
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                int c = line.indexOf("//");
                String code = c >= 0 ? line.substring(0, c) : line;
                for (String b : BANNED)
                    if (code.contains(b)) hits.add(f.getName() + ":" + (i + 1) + " " + code.trim());
            }
        }
        assertTrue("no source was read: " + dir.getAbsolutePath() + " scanned=" + scanned, scanned > 50);
        hits.removeIf(h -> h.startsWith("RosterPaint.java:"));
        hits.removeIf(h -> h.startsWith("FlowRow.java:"));
        assertEquals("a direction is written outside Loc: " + hits, 0, hits.size());
    }
}
