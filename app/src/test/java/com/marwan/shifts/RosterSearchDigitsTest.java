package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * He writes Arabic-Indic digits. The search compared the day against "15" and only "15", so typing ١٥ found nothing
 * on the one screen where typing a number is the obvious way to find a day.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterSearchDigitsTest {

    @Test public void arabicIndicDigitsFoldOntoAscii() {
        assertEquals("15", RosterSearch.digits("١٥"));
        assertEquals("2026-12-15", RosterSearch.digits("٢٠٢٦-١٢-١٥"));
        assertEquals("15", RosterSearch.digits("۱۵"));
        assertEquals("صيدناوي", RosterSearch.digits("صيدناوي"));
    }

    @Test public void aDayIsFoundByItsArabicDigits() {
        MainActivity a = Beta1CountingTest.install("0");
        String k = a.key(a.today());
        a.saveShifts(k, new java.util.ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0, -1})), false);
        String dom = MainActivity.ar(a.today().get(Calendar.DAY_OF_MONTH));
        List<RosterSearch.Hit> hits = new RosterSearch(a).find(dom);
        assertTrue("typing the day in his own digits finds it", hits.size() > 0);
    }
}
