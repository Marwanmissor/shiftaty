package com.marwan.shifts;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;

/**
 * Counting a thing in English: one is singular and everything else is plural. The Arabic agreement (dual, few, many)
 * is not English grammar, and applying it there says "0 day".
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp")
public class LocPluralTest {

    @Before public void attach() { Loc.res = RuntimeEnvironment.getApplication().getResources(); Loc.en = false; }

    @After public void backToArabic() { Loc.en = false; }

    private static String days(int n) {
        return Loc.plural(n, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many);
    }

    @Test @Config(qualifiers = "en-rUS-w411dp")
    public void englishCountsOneAsSingularAndEverythingElseAsPlural() {
        Loc.en = true;
        Loc.res = RuntimeEnvironment.getApplication().getResources();
        assertEquals("one day", "day", days(1));
        assertEquals("no days", "days", days(0));
        assertEquals("two days", "days", days(2));
        assertEquals("five days", "days", days(5));
        assertEquals("eleven days", "days", days(11));
    }

    @Test public void arabicKeepsItsOwnAgreement() {
        Loc.en = false;
        assertEquals("يوم", days(1));
        assertEquals("يومين", days(2));
        assertEquals("أيام", days(5));
    }
}
