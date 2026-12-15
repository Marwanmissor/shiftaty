package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** A hand-written month: lead, counts, absence in the roster but never attended, future days, and no crash. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterPaintTest {

    /** Month starts on a Monday (lead 2); today is the 15th, so days 16 onward are ahead. */
    static RosterPaint.Model month() {
        RosterPaint.Model m = new RosterPaint.Model();
        m.title = "t"; m.sub = "s"; m.date = "d"; m.legend = "l";
        m.lead = 2;
        for (int i = 0; i < m.lead; i++) m.days.add(new RosterPaint.Day());
        for (int dom = 1; dom <= 30; dom++) {
            RosterPaint.Day d = new RosterPaint.Day();
            d.dom = dom; d.inPeriod = true; d.future = dom > 15;
            m.days.add(d);
        }
        while (m.days.size() < 35 || m.days.size() % 7 != 0) m.days.add(new RosterPaint.Day());
        m.days.get(2 + 2).shifts.add(new int[]{0, 0, 0, 0});                       // day 3: worked D at hospital 0
        m.days.get(2 + 3).shifts.add(new int[]{1, 1, ShiftStore.ST_ABSENT, 0});    // day 4: absent N at hospital 1
        m.days.get(2 + 4).shifts.add(new int[]{2, 0, ShiftStore.ST_LEAVE, 0});     // day 5: leave on an X at hospital 0
        m.days.get(2 + 16).shifts.add(new int[]{0, 0, 0, 0});                      // day 17: future D
        m.days.get(2 + 17).shifts.add(new int[]{3, 0, 0, 0});                      // day 18: plain off, no hospital
        m.hospName[0] = "مستشفى أ"; m.hospColor[0] = 0xFF3366AA;
        m.hospName[1] = "مستشفى ب"; m.hospColor[1] = 0xFFAA6633;
        return m;
    }

    /** Roster count: every shift at that hospital that is not an off day, absence and leave included. */
    static int roster(RosterPaint.Model m, int h) {
        int n = 0;
        for (RosterPaint.Day d : m.days)
            for (int[] s : d.shifts) if (s[1] == h && !ShiftStore.off(s[0])) n++;
        return n;
    }

    /** Attended count: rostered shifts on days that have come, not leave or absence. */
    static int attended(RosterPaint.Model m, int h) {
        int n = 0;
        for (RosterPaint.Day d : m.days)
            for (int[] s : d.shifts)
                if (s[1] == h && !ShiftStore.off(s[0]) && !d.future && !ShiftStore.noWork(s[2])) n++;
        return n;
    }

    @Test public void leadCountsAndFutureFlags() {
        RosterPaint.Model m = month();
        assertEquals(2, m.lead);
        assertEquals(0, m.days.size() % 7);
        assertTrue(m.days.size() >= 35);
        int inPeriod = 0;
        for (RosterPaint.Day d : m.days) if (d.inPeriod) inPeriod++;
        assertEquals(30, inPeriod);
        assertFalse(m.days.get(2 + 14).future);   // the 15th is today
        assertTrue(m.days.get(2 + 15).future);    // the 16th is ahead
    }

    @Test public void absentIsInTheRosterButNeverAttended() {
        RosterPaint.Model m = month();
        assertEquals(1, roster(m, 1));
        assertEquals(0, attended(m, 1));
        // hospital 0: D on day 3 attended; X on leave not attended; D on day 17 is roster only
        assertEquals(3, roster(m, 0));
        assertEquals(1, attended(m, 0));
    }

    private static RosterPaint.Model withCards(int n) {
        RosterPaint.Model m = month();
        m.cards.clear();
        for (int i = 0; i < n; i++) {
            RosterPaint.Card c = new RosterPaint.Card();
            c.name = "مستشفى طويل جدا جدا جدا جدا جدا جدا رقم " + (i + 1);
            c.color = 0xFF3366AA + i * 0x101010;
            c.at = i % 2 == 0 ? new Attendance(7, 21, TargetCount.of(17, 1)) : new Attendance(0, 0, TargetCount.NONE);
            m.cards.add(c);
        }
        return m;
    }

    @Test public void pageDrawsAtOneFourAndEightCards() {
        int[] counts = {1, 4, 8};
        for (int n : counts) {
            for (boolean cards : new boolean[]{true, false}) {
                RosterPaint.Model m = withCards(n);
                m.wishes = !cards;
                Bitmap b = Bitmap.createBitmap(1754, 1240, Bitmap.Config.ARGB_8888);
                RosterPaint.page(new Canvas(b), 1754, 1240, m, cards);
                assertEquals(1754, b.getWidth());
            }
        }
    }

    @Test public void storyDrawsAtOneFourAndEightCards() {
        int[] counts = {1, 4, 8};
        int[] pal = {0xFFFFFFFF, 0xFF101828, 0xFF2F6B47};
        for (int n : counts) {
            RosterPaint.Model m = withCards(n);
            Bitmap b = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888);
            RosterPaint.story(new Canvas(b), m, pal);
            assertEquals(1920, b.getHeight());
        }
    }
}
