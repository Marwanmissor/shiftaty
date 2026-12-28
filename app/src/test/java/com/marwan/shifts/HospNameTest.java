package com.marwan.shifts;

import android.content.res.Resources;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** The English name he expects, from his own two examples, plus a name he invents. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HospNameTest {
    static Resources res() { return RuntimeEnvironment.getApplication().getResources(); }

    @Test public void hisTwoHospitals() {
        assertEquals("Air Force Specialized Hospital", HospName.en(res(), "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0648\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a"));
        assertEquals("Sednawy Hospital", HospName.en(res(), "\u0645\u0633\u062a\u0634\u0641\u0649 \u0635\u064a\u062f\u0646\u0627\u0648\u064a"));
    }

    @Test public void inventedNameFallsBackToSpelling() {
        String s = HospName.en(res(), "\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u0631\u062d\u0645\u0629");
        System.out.println("INVENTED " + s);
        assertTrue(s.endsWith(" Hospital"));
        assertFalse(s.contains("\u0645"));
    }

    @Test public void wordsTranslateAndFacilityWordGoesLast() {
        System.out.println("CENTER " + HospName.en(res(), "\u0645\u0631\u0643\u0632 \u0627\u0644\u0646\u064a\u0644 \u0644\u0644\u0623\u0648\u0631\u0627\u0645"));
        assertEquals("El Nil Oncology Center", HospName.en(res(), "\u0645\u0631\u0643\u0632 \u0627\u0644\u0646\u064a\u0644 \u0644\u0644\u0623\u0648\u0631\u0627\u0645"));
    }

    @Test public void latinIsLeftAlone() {
        assertEquals("Sednaoui Hospital", HospName.en(res(), "Sednaoui Hospital"));
        assertEquals("", HospName.en(res(), ""));
        assertEquals("", HospName.en(res(), null));
    }

    /** Two spellings that read the same are one name: the hamza forms of alef, the alef maqsura and the ta marbuta. */
    @Test public void theLetterFormsThatReadTheSameAreOneName() {
        assertEquals(HospName.clean("\u0627\u062d\u0645\u062f"), HospName.clean("\u0623\u062d\u0645\u062f"));
        assertEquals(HospName.clean("\u0627\u062d\u0645\u062f"), HospName.clean("\u0625\u062d\u0645\u062f"));
        assertEquals(HospName.clean("\u0627\u062d\u0645\u062f"), HospName.clean("\u0622\u062d\u0645\u062f"));
        assertEquals(HospName.clean("\u0645\u0635\u0637\u0641\u064a"), HospName.clean("\u0645\u0635\u0637\u0641\u0649"));
        assertEquals(HospName.clean("\u062d\u0645\u062f\u0647"), HospName.clean("\u062d\u0645\u062f\u0629"));
    }

    /** «مستشفى 6 أكتوبر» is a district, not a hospital called Oktober. The digit is part of the name. */
    @Test public void aDigitInsideANameSurvives() {
        String s = HospName.en(res(), "\u0645\u0633\u062a\u0634\u0641\u0649 6 \u0623\u0643\u062a\u0648\u0628\u0631");
        System.out.println("DIGIT " + s);
        assertTrue(s.contains("6"));
        assertTrue(Translit.toLatin("6 \u0623\u0643\u062a\u0648\u0628\u0631").contains("6"));
    }
}
