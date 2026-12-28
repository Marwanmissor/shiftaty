package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * The bars are flat and drawn in the app's own face (the sealed plan's Bars item): a bar that fills with a gradient
 * builds a shader on every frame, and a bar that grows on a spring overshoots its own value.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class BarsTest {

    private static String bars() {
        File f = new File("src/main/java/com/marwan/shifts/Glass.java");
        assertTrue("the source is where the test expects it: " + f.getAbsolutePath(), f.isFile());
        String src;
        try {
            src = new String(java.nio.file.Files.readAllBytes(f.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new AssertionError("cannot read " + f, e);
        }
        int i = src.indexOf("class Bars");
        assertTrue("the bars are still in Glass", i > 0);
        return src.substring(i);
    }

    @Test public void theBarsBuildNoShaderWhileTheyDraw() {
        String b = bars();
        assertFalse("no gradient is built inside the bars' drawing", b.contains("LinearGradient"));
        // clearing the shader is fine and is how a bar keeps the previous one from leaking; setting one is not
        assertFalse("no shader is ever set on a bar", b.replace("setShader(null)", "").contains("setShader("));
    }

    @Test public void theBarsUseTheAppsOwnFaceAndEase() {
        String b = bars();
        assertTrue("the figures are in the app's face", b.contains("Fonts.ui(true)"));
        assertTrue("and the labels too", b.contains("Fonts.ui(false)"));
        assertFalse("nothing falls back to the platform's own typeface", b.contains("Typeface.DEFAULT"));
        assertTrue("the grow is the app's ease-out, not a spring", b.contains("MotionFx.EASE_OUT"));
        assertFalse("and the spring is gone from the bars", b.contains("SPRING"));
    }
}
