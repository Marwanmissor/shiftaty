package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A pay type worked out from a price is not an answer he gave. When the price it was read from is cleared, the
 * hospital goes back to the salary the old code would have given it rather than staying on a per-shift arrangement
 * remembered from a number that is no longer there.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PayTypeInferTest {

    @Test public void aPriceTypesTheHospitalAndClearingItPutsItBack() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().remove("htype_0").remove("htypeAuto_0").remove("rate_0").remove("rate").commit();
        assertEquals("no price and no answer: a salary", DataLayer.PAY_SALARY, a.payType(0));
        a.sp.edit().putString("rate_0", "500").commit();
        assertEquals("a price typed in is evidence of a per-shift arrangement", DataLayer.PAY_SHIFT, a.payType(0));
        a.sp.edit().remove("rate_0").commit();
        a.forgetInferredPay();
        assertEquals("the evidence is gone, so the guess goes with it", DataLayer.PAY_SALARY, a.payType(0));
    }

    /** An answer he gave stays an answer: clearing a price must not overrule it. */
    @Test public void anAnswerHeGaveSurvivesAClearedPrice() {
        MainActivity a = Beta1CountingTest.install("0");
        a.setPayType(0, DataLayer.PAY_SHIFT);
        a.sp.edit().remove("rate_0").commit();
        a.forgetInferredPay();
        assertEquals("he said per shift, and nothing about a price changes that", DataLayer.PAY_SHIFT, a.payType(0));
    }
}
