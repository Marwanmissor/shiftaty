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

    @Test public void aNumberFieldAcceptsADecimal() {
        MainActivity a = Beta1CountingTest.install("0");
        int t = a.field("", true).getInputType();
        assertEquals("still a number field", InputType.TYPE_CLASS_NUMBER, t & InputType.TYPE_MASK_CLASS);
        assertTrue("and it takes a decimal point", (t & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0);
    }
}
