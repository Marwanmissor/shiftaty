package com.marwan.shifts;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Beta 1, item 6 groundwork: hospital records go from 10 to 36. One character names one record: 0-9 as before,
 * then a-z. Day strings written before this change must read and write back byte for byte.
 */
public class HospitalIdTest {

    @Test
    public void idsZeroToNineAreUnchanged() {
        for (int h = 0; h < 10; h++) {
            assertEquals(h, ShiftStore.idOf((char) ('0' + h)));
            assertEquals((char) ('0' + h), ShiftStore.idChar(h));
        }
    }

    @Test
    public void lettersStartAtTen() {
        assertEquals(10, ShiftStore.idOf('a'));
        assertEquals(12, ShiftStore.idOf('c'));
        assertEquals(35, ShiftStore.idOf('z'));
        assertEquals(-1, ShiftStore.idOf('A'));
        assertEquals('c', ShiftStore.idChar(12));
        assertEquals(36, ShiftStore.MAX_IDS);
    }

    @Test
    public void oldDayStringsSurviveParseAndEncode() {
        assertEquals("00,1116", ShiftStore.canon("00,1116"));
        assertEquals("10n1", ShiftStore.canon("10n1"));
    }

    @Test
    public void hospitalTwelveIsWrittenAsC() {
        List<int[]> l = ShiftStore.parseAll("0c");
        assertEquals(1, l.size());
        assertEquals(12, l.get(0)[1]);
        assertEquals("0c", ShiftStore.encode(l));
    }

    @Test
    public void noteOnTwelveSurvivesParseAndEncode() {
        assertEquals("1c16", ShiftStore.canon("1c16"));
    }

    @Test
    public void activeArrayCoversEveryId() {
        boolean[] a = ShiftStore.activeOf("0,c,z");
        assertEquals(ShiftStore.MAX_IDS, a.length);
        assertTrue(a[0]);
        assertTrue(a[12]);
        assertTrue(a[35]);
        assertFalse(a[1]);
    }

    @Test
    public void parseSkipsEntriesThatAreNotIds() {
        boolean[] all = new boolean[ShiftStore.MAX_IDS];
        Arrays.fill(all, true);
        List<int[]> l = ShiftStore.parse("0!,01", all);
        assertEquals(1, l.size());
        assertEquals(1, l.get(0)[1]);
    }
}
