package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * A key that could not be read answered "" in a release build, so a label the app asked for and did not find was a
 * blank space on the screen and nothing else: the log said so, and he could not see the log. The answer is the
 * key's own name in brackets, in every build, so the gap is visible where it happens and searchable in the source.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class LocMissingTest {

    @Test public void aMissingKeyShowsItsNameInsteadOfNothing() {
        Loc.attach(RuntimeEnvironment.getApplication());
        String one = Loc.s(0);            // no such string resource
        assertFalse("a missing key never comes back empty", one.isEmpty());
        assertTrue("and it says which one is missing: " + one, one.startsWith("[") && one.endsWith("]"));
        String two = Loc.f(0, "x");
        assertFalse("the formatted lookup answers the same way", two.isEmpty());
        assertTrue("and names the key too: " + two, two.startsWith("[") && two.endsWith("]"));
    }
}
