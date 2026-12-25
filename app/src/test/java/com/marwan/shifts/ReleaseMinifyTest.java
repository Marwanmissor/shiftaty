package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The release build shrinks and keeps its entry points (the fifth review, item 10).
 *
 * The release was assembled unminified: the whole app, its resources and its names shipped as they were written.
 * R8 with resource shrinking is on now, and the rules file names what must survive it. A unit test cannot run R8,
 * so this reads the two files that decide it, and the build itself is the other half of the proof.
 */
public class ReleaseMinifyTest {

    /** Unit tests run with the module directory as their working directory. */
    private static File moduleFile(String name) {
        File f = new File(name);
        if (!f.exists()) f = new File("app/" + name);
        return f;
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void theReleaseIsMinifiedAndShrunk() throws Exception {
        File g = moduleFile("build.gradle");
        assertTrue("the build file is where the test expects it: " + g.getAbsolutePath(), g.isFile());
        String s = read(g);
        int types = s.indexOf("buildTypes");
        assertTrue("there is a buildTypes block", types >= 0);
        int at = s.indexOf("release {", types);
        assertTrue("there is a release build type", at > types);
        // the block runs to the closing brace at the same indent, so a nested block cannot end it early
        int end = s.indexOf("\n        }", at);
        assertTrue("the release block is closed", end > at);
        String block = s.substring(at, end);
        assertTrue("minify is on: " + block, block.contains("minifyEnabled true"));
        assertTrue("resources are shrunk: " + block, block.contains("shrinkResources true"));
        assertTrue("and the rules file is handed to R8: " + block, block.contains("proguard-rules.pro"));
    }

    @Test public void theEntryPointsAreKept() throws Exception {
        File r = moduleFile("proguard-rules.pro");
        assertTrue("the rules file exists: " + r.getAbsolutePath(), r.isFile());
        String s = read(r);
        for (String c : new String[]{"MainActivity", "FileProv", "ShiftWidget", "Reminder", "SheetFragment"})
            assertTrue("the rules keep " + c, s.contains("class com.marwan.shifts." + c + " {"));
        assertTrue("and the test probe is not a warning", s.contains("-dontwarn org.robolectric.**"));
        assertTrue("the sheet the platform re-creates by name keeps its constructor",
                s.contains("-keep public class com.marwan.shifts.SheetFragment { public <init>(); }"));
    }

    @Test public void theVersionIsTheOneHeNamed() throws Exception {
        String s = read(moduleFile("build.gradle"));
        // 87 is beta9: the update cold start, the alarm icon, the connectivity job, the awaker's brand table and the
        // viewer's rotation. 86 was beta8, the update card's dead end and the stale offer it kept after an install.
        assertTrue("versionCode 87", s.contains("versionCode 87"));
        assertTrue("versionName 5.0.0-beta9", s.contains("versionName '5.0.0-beta9'"));
    }
}
