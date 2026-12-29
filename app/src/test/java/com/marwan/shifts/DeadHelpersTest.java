package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The helpers the reviewer named as dead, each held by the line that removes it. A helper reached from a test is not
 * dead, so Prayer.insideShift stays and is held here too.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DeadHelpersTest {

    private static String src(String name) throws Exception {
        return new String(java.nio.file.Files.readAllBytes(
                new java.io.File("src/main/java/com/marwan/shifts/" + name).toPath()), "UTF-8");
    }

    @Test public void presetPickerHasNoUnusedBarLp() throws Exception {
        assertFalse("PresetPicker.barLp was never called; the preview builds its own row params",
                src("PresetPicker.java").contains("barLp"));
    }

    @Test public void quickHasNoUnusedAttOpen() throws Exception {
        assertFalse("Quick.attOpen was never read",
                src("Quick.java").contains("attOpen"));
    }

    @Test public void quickHasNoUnusedStatePill() throws Exception {
        assertFalse("Quick.statePill was never called",
                src("Quick.java").contains("statePill"));
    }

    @Test public void rosterPaintHasNoUnusedTag() throws Exception {
        String s = src("RosterPaint.java");
        assertFalse("RosterPaint.tag was never called", s.contains("static String tag(String"));
        assertTrue("shortTag is the one that is used", s.contains("static String shortTag(String"));
    }

    @Test public void rosterPaintHasNoUnusedTextBidi() throws Exception {
        assertFalse("RosterPaint.textBidi was never called",
                src("RosterPaint.java").contains("textBidi"));
    }

    @Test public void rosterPaintHasNoUnusedMark() throws Exception {
        assertFalse("RosterPaint.mark was never called",
                src("RosterPaint.java").contains("static String mark("));
    }

    @Test public void rosterDbHasNoUnusedLastCtx() throws Exception {
        assertFalse("RosterDb.lastCtx was written and never read",
                src("RosterDb.java").contains("lastCtx"));
    }

    @Test public void rosterDbHasNoUnusedUnderTest() throws Exception {
        assertFalse("RosterDb.underTest was never called",
                src("RosterDb.java").contains("underTest"));
    }

    /** Kept, not removed: it is reached from PrayerTest, and a helper reached only from a test is not dead. */
    @Test public void insideShiftStaysForItsTest() throws Exception {
        assertTrue("Prayer.insideShift is exercised by PrayerTest",
                src("Prayer.java").contains("static boolean insideShift("));
    }
}
