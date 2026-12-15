package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;

/** The counter's pure rules: a tap, undo, goal changes, and the stored text. No Android objects are needed. */
public class TasbihTest {

    private static Tasbih.State st(int count, int goal, int rounds) {
        return new Tasbih.State(count, goal, rounds, false);
    }

    @Test public void tapAddsOneInFreeMode() {
        Tasbih.State s = Tasbih.next(st(5, 0, 0));
        assertEquals(6, s.count);
        assertEquals(0, s.rounds);
        assertFalse(s.roundDone);
    }

    @Test public void roundClosesAtGoalAndCountRestarts() {
        Tasbih.State s = st(32, 33, 2);
        Tasbih.State t = Tasbih.next(s);
        assertEquals(0, t.count);
        assertEquals(3, t.rounds);
        assertTrue(t.roundDone);
        assertFalse(Tasbih.next(st(10, 33, 0)).roundDone);
    }

    @Test public void undoStepsBackInsideARound() {
        Tasbih.State s = Tasbih.undo(st(7, 33, 1));
        assertEquals(6, s.count);
        assertEquals(1, s.rounds);
    }

    @Test public void undoReopensTheLastRoundAfterItClosed() {
        Tasbih.State s = Tasbih.undo(st(0, 100, 2));
        assertEquals(99, s.count);
        assertEquals(1, s.rounds);
    }

    @Test public void undoAtZeroDoesNothing() {
        Tasbih.State s = Tasbih.undo(st(0, 33, 0));
        assertEquals(0, s.count);
        assertEquals(0, s.rounds);
        assertEquals(0, Tasbih.undo(st(0, 0, 0)).count);
    }

    @Test public void changingGoalStartsFresh() {
        Tasbih.State s = Tasbih.withGoal(st(12, 33, 4), 100);
        assertEquals(100, s.goal);
        assertEquals(0, s.count);
        assertEquals(0, s.rounds);
    }

    @Test public void sameGoalIsNoOpAndUnknownGoalIsRejected() {
        Tasbih.State s = st(12, 33, 4);
        assertSame(s, Tasbih.withGoal(s, 33));
        assertSame(s, Tasbih.withGoal(s, 50));
    }

    @Test public void resetKeepsGoalAndClearsCount() {
        Tasbih.State s = Tasbih.reset(st(20, 100, 3));
        assertEquals(0, s.count);
        assertEquals(0, s.rounds);
        assertEquals(100, s.goal);
    }

    @Test public void storeAndParseRoundTrip() {
        Tasbih.State s = st(21, 100, 4);
        assertEquals("21|100|4", Tasbih.store(s));
        Tasbih.State back = Tasbih.parse(Tasbih.store(s));
        assertEquals(21, back.count);
        assertEquals(100, back.goal);
        assertEquals(4, back.rounds);
    }

    @Test public void corruptStoredValueReadsAsZero() {
        String[] bad = {null, "", "abc", "1|2", "1|2|3|4", "x|33|0", "-1|33|0", "40|33|0",
                "5|50|0", "5|0|2", "5|33|-1", " | | "};
        for (String raw : bad) {
            Tasbih.State s = Tasbih.parse(raw);
            assertEquals("count for " + raw, 0, s.count);
            assertEquals("rounds for " + raw, 0, s.rounds);
            assertEquals("goal for " + raw, 33, s.goal);
        }
    }

    @Test public void validValueParsesWithSpacesTolerated() {
        Tasbih.State s = Tasbih.parse(" 9 | 0 | 0 ");
        assertEquals(9, s.count);
        assertEquals(0, s.goal);
    }
}
