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
        assertTrue("s109 « أيام» keeps its leading space", s(c, "s109").startsWith(" "));
        assertTrue("s12 «اتمسح » keeps its trailing space", s(c, "s12").endsWith(" "));
        assertTrue("s17 «، » keeps its trailing space", s(c, "s17").endsWith(" "));
        assertTrue("s18 «مستشفى » keeps its trailing space", s(c, "s18").endsWith(" "));
    }

    /** \d in Java does not match Arabic-Indic digits, and those are the digits this app prints. */
    static final String DIGIT = "[0-9\\u0660-\\u0669\\u06F0-\\u06F9]";
    static final String LETTER = "[\\u0600-\\u06FF]";

    @Test public void aLabelBuiltFromTwoStringsHasNoWordsPressedTogether() {
        Context c = RuntimeEnvironment.getApplication();
        // «أضف على » + 3 + « أيام» is the count the quick sheet builds, in both digit styles
        for (String n : new String[]{"3", "\u0663"}) {
            String joined = s(c, "s9") + n + s(c, "s109");
            assertFalse("no letter touches a digit: " + joined, joined.matches(".*" + LETTER + DIGIT + ".*"));
            assertFalse("no digit touches a letter: " + joined, joined.matches(".*" + DIGIT + LETTER + ".*"));
        }
    }
}
