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
        for (String c : new String[]{"MainActivity", "FileProv", "ShiftWidget", "Reminder", "SheetFragment", "NetJob"})
            assertTrue("the rules keep " + c, s.contains("class com.marwan.shifts." + c + " {"));
        // every fragment in the source, not a list somebody has to remember to add to: the platform builds a fragment
        // back from its saved state by name, so one that is renamed is a crash on the way back from a rotation
        File src = new File(moduleFile("proguard-rules.pro").getParentFile(), "src/main/java/com/marwan/shifts");
        File[] all = src.listFiles();
        int fragments = 0;
        for (File f : all == null ? new File[0] : all) {
            String body = read(f);
            if (!body.contains("extends Fragment") && !body.contains("extends android.app.Fragment")) continue;
            fragments++;
            String cls = f.getName().replace(".java", "");
            assertTrue("the rules keep the fragment " + cls, s.contains("com.marwan.shifts." + cls + " {"));
        }
        assertTrue("and there is at least one fragment to check", fragments > 0);
        assertTrue("and the test probe is not a warning", s.contains("-dontwarn org.robolectric.**"));
        assertTrue("the sheet the platform re-creates by name keeps its constructor",
                s.contains("-keep public class com.marwan.shifts.SheetFragment { public <init>(); }"));
    }

    @Test public void theVersionIsTheOneHeNamed() throws Exception {
        String s = read(moduleFile("build.gradle"));
        // 98 was beta20: the review's fourteen defects, the ring that makes the sound or the card that does, the card
        // let go once it has rung, and the test hygiene that came with them.
        // 97 was beta19: the figure's sheet that opens on the exceptions, the ringing alarm over the lock screen,
        // the four deletions that kept the wrong day, and the release materials.
        // 96 was beta18: the adhkar reminders (fixed hours, their own switch and channel, the book's own words, one
        // cursor), and the guard that the hospital's attended figure is read in one place. 95 was beta17: the day cell's lines measured by their own ink so the day number and the code under it fill
        // the cell at the largest font, a two-shift day drawn as two compact markers instead of a split capsule, and
        // the bottom bar floating with an edge on each side. 94 was beta16: the calendar card's names whole at the
        // largest font (the shared short name, two lines, and
        // the attended line under them), the ink check un-ignored, one writer for the app's direction with its two
        // declared exceptions, and the back arrow, the hospital list and the first-run thread fixed from his frames.
        // 93 was beta15: the empty-roster question instead of a skip, the day-by-day panel with its way back, and
        // the day cells' whole-dp fit so a larger font never gives smaller numbers. 92 was beta14: every look has its own shape, the look page is one list of six, a saved shape and a restored
        // backup keep their look, the ring counts leave as attended, the card names the day it is about, and the late
        // prayer alert posts instead of being dropped. 91 was beta13: the three-state update rule, the install from
        // the ready note, and the P2 list behind it.
        // the numbers are read from the build rather than written twice: a bump that forgets this file turned main red
        // on the beta23 version line, and the assertion is the same question - does the gradle file declare what the
        // build carries
        assertTrue("versionCode " + BuildConfig.VERSION_CODE,
                s.contains("versionCode " + BuildConfig.VERSION_CODE));
        assertTrue("versionName " + BuildConfig.VERSION_NAME,
                s.contains("versionName '" + BuildConfig.VERSION_NAME + "'"));
    }
}
