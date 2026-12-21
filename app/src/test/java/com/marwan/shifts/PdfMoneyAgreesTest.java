package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * DeepSeek's finding 1: the document priced the roster hours, absences included, while the card and the dialog
 * priced only what is earnable. A month with one absence therefore printed two different money figures for the
 * same month, and the document is the one he sends to other people.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PdfMoneyAgreesTest {

    /** Three shifts on the roster, the third marked absent: two are earnable. */
    private MainActivity threeShiftsOneAbsent() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        // day() empties the month it lands in, so the three days are worked out from one call, then written
        Calendar d1 = AbsentPayTest.day(a, 1);
        Calendar d2 = (Calendar) d1.clone();
        d2.add(Calendar.DAY_OF_MONTH, 1);
        Calendar d3 = (Calendar) d1.clone();
        d3.add(Calendar.DAY_OF_MONTH, 2);
        AbsentPayTest.put(a, d1, 0, 0);
        AbsentPayTest.put(a, d2, 0, 0);
        AbsentPayTest.put(a, d3, 0, ShiftStore.ST_ABSENT);
        return a;
    }

    @Test public void theDocumentPaysWhatTheScreenPays() {
        MainActivity a = threeShiftsOneAbsent();
        Extras ex = new Extras(a);
        Extras.St s = ex.stats();
        assertEquals("three shifts of twelve hours on the roster", 36.0, s.hh[0], 0.0001);
        assertEquals("two of them earnable", 24.0, ex.earnableAt(s, 0), 0.0001);
        double card = ex.earn(s)[0];
        // the figure the document's money column prints for that hospital, and the figure it totals
        double document = ex.pay(ex.earnableAt(s, 0), 0);
        assertEquals("the card and the document price the same hours", card, document, 0.0001);
        assertEquals("two shifts at 400", 800.0, document, 0.01);
        assertTrue("the document no longer pays for the absent shift", document < ex.pay(s.hh[0], 0));
    }
}
