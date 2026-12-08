package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

public class TranslitTest {
    @Test public void inventedNameGetsLatinLetters() {
        String s = Translit.toLatin("\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u0646\u0648\u0631 \u0627\u0644\u062c\u062f\u064a\u062f");
        System.out.println("TRANSLIT " + s);
        assertTrue(s.startsWith("Mesteshfa"));
        assertFalse(s.contains("\u0645"));
        for (char c : s.toCharArray()) assertTrue("unexpected char " + c, Character.isLetter(c) || c == ' ');
    }

    @Test public void latinIsLeftAlone() {
        assertEquals("Sednaoui Hospital", Translit.toLatin("Sednaoui Hospital"));
    }

    @Test public void nothingUsable() {
        assertEquals("", Translit.toLatin(""));
        assertEquals("", Translit.toLatin(null));
        assertEquals("", Translit.toLatin("123 - 456"));
    }

    @Test public void twoConsonantsAtTheStart() {
        assertEquals("Gedid", Translit.toLatin("\u062c\u062f\u064a\u062f"));
        assertEquals("Seghir", Translit.toLatin("\u0635\u063a\u064a\u0631"));
    }

    @Test public void articleAndClusters() {
        assertEquals("El Mesteshfa", Translit.toLatin("\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649"));
        assertEquals("Sednawy", Translit.toLatin("\u0635\u064a\u062f\u0646\u0627\u0648\u064a"));
    }
}
