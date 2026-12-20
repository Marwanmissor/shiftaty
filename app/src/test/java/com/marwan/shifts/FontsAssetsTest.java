package com.marwan.shifts;

import java.util.Arrays;
import java.util.TreeSet;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Every font in assets is a font the app asks for by name. The Bold face was shipped and loaded but nothing
 * ever asked for it, which is a quarter of a megabyte in his download for nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class FontsAssetsTest {

    @Test public void everyShippedFontIsOneTheAppLoads() throws Exception {
        String[] files = RuntimeEnvironment.getApplication().getAssets().list("fonts");
        assertNotNull(files);
        TreeSet<String> shipped = new TreeSet<>(Arrays.asList(files));
        TreeSet<String> wanted = new TreeSet<>(Arrays.asList(
                "IBMPlexSansArabic-Regular.ttf", "IBMPlexSansArabic-Medium.ttf",
                "IBMPlexSansArabic-SemiBold.ttf", "ScheherazadeNew-Regular.ttf"));
        assertEquals("a font in assets that nothing loads is dead weight", wanted, shipped);
    }

    @Test public void theThreeFacesLoadAndFallBack() {
        Fonts.load(RuntimeEnvironment.getApplication());
        assertNotNull(Fonts.ui(false));
        assertNotNull(Fonts.ui(true));
        assertNotNull(Fonts.title());
        assertNotNull(Fonts.basmala());
    }
}
