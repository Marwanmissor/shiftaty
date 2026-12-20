package com.marwan.shifts;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * The app runs on Android 5 (minSdk 21). A handful of Java 8 methods only exist from Android 7 or 8, and they
 * compile cleanly and then crash on a phone that has them missing: String.join (26), Comparator.comparing (24),
 * Collection.removeIf (24), Map.getOrDefault (24), List.sort (24). This test reads the source and fails if one
 * of them comes back.
 */
public class ApiLevelTest {

    /** The calls that are not on API 21, with the API level that added them. */
    static final String[][] BANNED = {
            {"String.join(", "26"}, {"Comparator.comparing(", "24"}, {".removeIf(", "24"},
            {"getOrDefault(", "24"}, {"computeIfAbsent(", "24"}, {"putIfAbsent(", "24"},
    };

    @Test public void nothingNewerThanApi21IsCalled() {
        File dir = new File("src/main/java/com/marwan/shifts");
        if (!dir.isDirectory()) dir = new File("app/src/main/java/com/marwan/shifts");
        assertTrue("the source folder is where the test expects it: " + dir.getAbsolutePath(), dir.isDirectory());
        List<String> bad = new ArrayList<>();
        File[] files = dir.listFiles((d, n) -> n.endsWith(".java"));
        assertNotNull(files);
        for (File f : files) {
            String src = read(f);
            String code = stripComments(src);
            for (String[] b : BANNED) if (code.contains(b[0])) bad.add(f.getName() + " calls " + b[0] + " (API " + b[1] + ")");
            // List.sort is a default method on List, API 24: "x.sort(" where x is a list
            if (code.matches("(?s).*\\b\\w+\\.sort\\(.*")) {
                for (String line : code.split("\n"))
                    if (line.matches(".*\\b\\w+\\.sort\\(.*") && !line.contains("Collections.sort(") && !line.contains("Arrays.sort("))
                        bad.add(f.getName() + " calls List.sort (API 24): " + line.trim());
            }
        }
        assertTrue("these calls crash on Android 5 to 7:\n" + String.join("\n", bad), bad.isEmpty());
    }

    static String read(File f) {
        try { return new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"); }
        catch (Exception e) { return ""; }
    }

    /** Comments talk about these calls; only real code counts. */
    static String stripComments(String s) {
        s = s.replaceAll("(?s)/\\*.*?\\*/", "");
        return s.replaceAll("(?m)//.*$", "");
    }
}
