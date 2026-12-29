package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * The ring draws once. It used to keep an endless animator running - a pulse that nothing in its drawing read - so it
 * redrew itself sixty times a second for as long as it was on screen (the sealed plan's Ring item). This holds that
 * it stays gone, and that the figure inside it is the app's own title face on its centre line.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class RingTest {

    private static String glass() {
        File f = new File("src/main/java/com/marwan/shifts/Glass.java");
        assertTrue("the source is where the test expects it: " + f.getAbsolutePath(), f.isFile());
        try {
            return new String(java.nio.file.Files.readAllBytes(f.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("cannot read " + f, e);
        }
    }

    @Test public void theRingKeepsNoEndlessAnimator() {
        String src = glass();
        assertFalse("no animator repeats for ever in Glass: the ring's pulse was one",
                src.contains("ValueAnimator.INFINITE"));
        assertFalse("and the pulse field it fed is gone", src.contains("pulseAnim"));
    }

    @Test public void theFigureIsTheAppsOwnFaceAndTheArcHasAFlatEnd() {
        String src = glass();
        assertTrue("the figure uses the app's title face", src.contains("t.setTypeface(Fonts.title())"));
        assertTrue("and the arc ends flat, not round", src.contains("Paint.Cap.BUTT"));
    }
}
