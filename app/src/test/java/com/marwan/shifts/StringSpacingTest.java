package com.marwan.shifts;

import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The spaces at the edges of these strings are part of them: the code joins them with a count, a day name or a
 * marker, and the space is what keeps the words apart. A pass that trims whitespace across the string files
 * printed «أضف علىيوم» once; this test is what stops it happening again.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class StringSpacingTest {

    static String s(Context c, String name) {
        int id = c.getResources().getIdentifier(name, "string", c.getPackageName());
        assertTrue("the string " + name + " exists", id != 0);
        return c.getString(id);
    }

    @Test public void theStringsThatAreJoinedKeepTheirEdgeSpaces() {
        Context c = RuntimeEnvironment.getApplication();
        assertTrue("s9 «أضف على » keeps its trailing space", s(c, "s9").endsWith(" "));
        assertTrue("s10 « يوم» keeps its leading space", s(c, "s10").startsWith(" "));
        assertTrue("s12 «اتمسح » keeps its trailing space", s(c, "s12").endsWith(" "));
        assertTrue("s17 «، » keeps its trailing space", s(c, "s17").endsWith(" "));
        assertTrue("s18 «مستشفى » keeps its trailing space", s(c, "s18").endsWith(" "));
    }

    @Test public void aLabelBuiltFromTwoStringsHasNoWordsPressedTogether() {
        Context c = RuntimeEnvironment.getApplication();
        // «أضف على » + 3 + « يوم» is the label the calendar builds
        String joined = s(c, "s9") + 3 + s(c, "s10");
        assertTrue("the count is not pressed against the words: " + joined,
                joined.contains(" 3 ") || joined.contains(" ٣ ") || !joined.matches(".*[\\u0600-\\u06FF]\\d.*"));
        // no Arabic letter may touch a digit anywhere in this label
        assertFalse("no letter touches a digit: " + joined, joined.matches(".*[\\u0600-\\u06FF]\\d.*"));
        assertFalse("no digit touches a letter: " + joined, joined.matches(".*\\d[\\u0600-\\u06FF].*"));
    }
}
