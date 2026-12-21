package com.marwan.shifts;

import android.text.InputType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A target can be a half shift: TargetCount.parse reads the Arabic decimal mark, a point and a comma. The field it is
 * typed into was a whole-number field, so it refused all three and 8.5 could not be entered.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DecimalFieldTest {

    /**
     * The keyboard follows what the field accepts: a whole-number field offers no decimal key (a day or an hour is
     * not 8.5), and the field that takes a fraction offers one, because 8.5 is a real half shift.
     */
    @Test public void theDecimalKeyMatchesWhatTheFieldTakes() {
        MainActivity a = Beta1CountingTest.install("0");
        int whole = a.field("", true).getInputType();
        assertEquals("still a number field", InputType.TYPE_CLASS_NUMBER, whole & InputType.TYPE_MASK_CLASS);
        assertFalse("a whole-number field offers no decimal key", (whole & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0);
        int frac = a.fieldFrac("").getInputType();
        assertEquals("also a number field", InputType.TYPE_CLASS_NUMBER, frac & InputType.TYPE_MASK_CLASS);
        assertTrue("and it takes a decimal point", (frac & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0);
    }
}
