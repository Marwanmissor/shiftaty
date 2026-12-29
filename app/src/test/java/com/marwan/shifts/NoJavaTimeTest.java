package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/**
 * The app's smallest phones are Android 5 (minSdk 21) and the build has no desugaring, so java.time does not exist
 * there: a class that references it compiles and then throws NoClassDefFoundError the first time the screen that uses
 * it is opened. The custom day-by-day panel did exactly that with LocalDate.
 *
 * Robolectric runs on a desktop JVM where java.time is always present, so no behaviour test can catch this: the guard
 * is the source itself, and it is checked here.
 */
public class NoJavaTimeTest {

    static List<String> sources(File dir, List<String> out) {
        File[] fs = dir.listFiles();
        if (fs == null) return out;
        for (File f : fs) {
            if (f.isDirectory()) sources(f, out);
            else if (f.getName().endsWith(".java")) out.add(f.getPath());
        }
        return out;
    }

    @Test public void theAppNeverReachesForJavaTime() throws Exception {
        File root = new File("src/main/java");
        assertTrue("the source tree is where the test expects it: " + root.getAbsolutePath(), root.isDirectory());
        List<String> bad = new ArrayList<>();
        for (String p : sources(root, new ArrayList<String>())) {
            String s = new String(java.nio.file.Files.readAllBytes(new File(p).toPath()), "UTF-8");
            if (s.contains("java.time.") || s.contains("import java.time")) bad.add(p);
        }
        assertEquals("no source file may use java.time on minSdk 21 without desugaring: " + bad, 0, bad.size());
    }
}
