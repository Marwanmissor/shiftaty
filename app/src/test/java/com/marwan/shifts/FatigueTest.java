package com.marwan.shifts;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class FatigueTest {
    private static List<int[]> d(int... kinds) {
        List<int[]> l = new ArrayList<>();
        for (int k : kinds) l.add(new int[]{k, 0, 0});
        return l;
    }
    private static List<List<int[]>> days(List<int[]>... l) {
        List<List<int[]>> r = new ArrayList<>();
        for (List<int[]> x : l) r.add(x);
        return r;
    }

    @Test public void nightThenDayIsShortRest() {
        // night ends 08:00, next day starts 08:00 -> 0h rest
        List<Fatigue.Warn> w = Fatigue.analyze(days(d(1), d(0)));
        assertEquals(1, w.size());
        assertEquals(Fatigue.REST, w.get(0).type);
        assertEquals(0, w.get(0).value);
        assertEquals(0, w.get(0).from);
        assertEquals(1, w.get(0).to);
    }
    @Test public void dayThenDayHasEnoughRest() {
        assertTrue(Fatigue.analyze(days(d(0), d(0))).isEmpty()); // 24 + 8 - 20 = 12h
    }
    @Test public void acThenBIsSixHours() {
        List<Fatigue.Warn> w = Fatigue.analyze(days(d(8), d(6)));
        assertEquals(1, w.size());
        assertEquals(6, w.get(0).value);
    }
    @Test public void offDaysBreakRestCheck() {
        assertTrue(Fatigue.analyze(days(d(1), d(), d(0))).isEmpty());
    }
    @Test public void fourNightsInTheMiddle() {
        // night, night, night, night, off, day  (nights separated by 12h rest are fine)
        List<Fatigue.Warn> w = Fatigue.analyze(days(d(1), d(1), d(1), d(1), d(), d(0)));
        boolean found = false;
        for (Fatigue.Warn x : w) if (x.type == Fatigue.NIGHTS) { found = true; assertEquals(4, x.value); assertEquals(0, x.from); assertEquals(3, x.to); }
        assertTrue(found);
    }
    @Test public void nightRunAtTheEndIsStillReported() {
        List<Fatigue.Warn> w = Fatigue.analyze(days(d(), d(7), d(7), d(7), d(7)));
        assertEquals(1, w.size());
        assertEquals(Fatigue.NIGHTS, w.get(0).type);
        assertEquals(1, w.get(0).from);
        assertEquals(4, w.get(0).to);
    }
    @Test public void threeNightsAreFine() {
        for (Fatigue.Warn x : Fatigue.analyze(days(d(1), d(1), d(1), d()))) assertNotEquals(Fatigue.NIGHTS, x.type);
    }
}
