package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The Egyptian ending «ـيه» reads "eya". It used to come out as "ih" or "ia" — «العليميه» printed "El Aalmih", which
 * nobody can read aloud (his recording, item 6). The English field in Settings still wins over anything here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TranslitEndingTest {

    @Test public void theEgyptianEndingReadsEya() {
        assertEquals("El Alemeya", Translit.toLatin("العليميه"));
        assertEquals("El Shabeya", Translit.toLatin("الشعبية"));
    }

    @Test public void theEndingIsNotForcedOnAWordThatDoesNotEndInIt() {
        assertFalse("a plain name keeps its own rendering", Translit.toLatin("صيدناوي").contains("eya"));
        assertEquals("and the family-name ending stays a y", "Sednawy", Translit.toLatin("صيدناوي"));
    }
}
