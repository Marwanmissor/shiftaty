package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * How a hospital is paid when he never answered the question. A price he typed is the only evidence there is, and the
 * general price is a price: a man who set «سعر الشيفت» once and never opened a hospital's own field had every hospital
 * read as a monthly salary on the upgrade, which emptied the whole estimate. A hospital he did answer keeps his answer.
 * Synthetic hospitals only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PayDefaultTest {

    @Test public void theGeneralPriceMeansPaidPerShift() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putString("rate", "400").commit();
        assertEquals("a general price is evidence of pay per shift", DataLayer.PAY_SHIFT, a.payType(0));
        assertTrue("so the sheet still has something to estimate", a.ex.hasRates());
    }

    @Test public void withNoPriceAnywhereTheDefaultIsASalary() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().remove("rate").commit();
        assertEquals("nothing says he is paid per shift", DataLayer.PAY_SALARY, a.payType(0));
        assertFalse("and there is nothing to estimate", a.ex.hasRates());
    }

    /** The one path: a hospital he answered as a salary stays out even when a price is stored beside it. */
    @Test public void aSalaryHospitalIsNotPricedEvenWithAStoredPrice() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putString("rate", "400").putString("rate_0", "500").commit();
        a.setPayType(0, DataLayer.PAY_SALARY);
        assertFalse(a.paidPerShift(0));
        assertFalse("a salary hospital is not a price to estimate", a.ex.hasRates());
    }

    /** A track is paid like its hospital, and the estimate's answer is the same one path as the lines it guards. */
    @Test public void aTrackDoesNotChangeTheAnswer() {
        MainActivity a = Beta1CountingTest.install("0");
        a.sp.edit().putString("rate_0", "500").commit();
        a.setPayType(0, DataLayer.PAY_SHIFT);
        assertTrue(a.ex.hasRates());
        int t = a.addTrack(0);
        assertTrue(t > 0);
        assertTrue("a second record under the same price changes nothing", a.ex.hasRates());
        assertEquals("and the track is priced like its hospital", a.ex.perShift(0), a.ex.perShift(t), 0.0001);
    }
}
