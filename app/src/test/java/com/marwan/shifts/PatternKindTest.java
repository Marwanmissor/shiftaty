package com.marwan.shifts;

import java.util.LinkedHashMap;
import java.util.Calendar;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The three things the 4.4.6 review found still taking the app down or losing data: a week pattern led by a half
 * shift, a share tap on a phone with nothing to share to, and a day that holds two shifts and a nap.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class PatternKindTest {

    static MainActivity open() {
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    /** Every kind the app can store, including A, B, AC and BC, has a name and none of them throws. */
    @Test public void everyShiftKindHasAName() {
        MainActivity a = open();
        CalendarScreen cs = new CalendarScreen(a);
        for (int k = 0; k < 10; k++) {
            String n = cs.patternKind(k);
            assertNotNull("kind " + k, n);
            assertTrue("kind " + k + " has a name", n.length() > 0);
        }
        assertEquals("A", cs.patternKind(5));
        assertEquals("B", cs.patternKind(6));
        assertEquals("AC", cs.patternKind(8));
        assertEquals("BC", cs.patternKind(9));
        // an index outside the table is answered, not thrown
        assertTrue(cs.patternKind(11).length() > 0);
        assertTrue(cs.patternKind(-1).length() > 0);
    }

    /** The line the sheet prints for a week led by half shifts, which is what took the month screen down. */
    @Test public void aWeekPatternLedByHalfShiftsMakesItsLine() {
        MainActivity a = open();
        CalendarScreen cs = new CalendarScreen(a);
        PatternLearn.Result r = new PatternLearn.Result();
        r.ok = true;
        r.cycle = 7;
        Calendar c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.set(2026, Calendar.DECEMBER, 5, 12, 0, 0);
        for (int i = 0; i < 5; i++) {
            r.fills.put(MainActivity.key(c), new int[]{5, 0});   // A, the half shift
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        for (int k = 5; k < 10; k++) {
            if (MainActivity.KIND_NAME[k] == null || MainActivity.KIND_NAME[k].length() == 0) continue;
            r.fills.put(MainActivity.key(c), new int[]{k, 0});
            String line = cs.patternLine(r);
            assertNotNull(line);
            assertTrue(line.length() > 0);
        }
        // and the pattern kind itself never throws for a week that is all half shifts
        assertEquals("A", cs.patternKind(5));
    }

    /** A share tap on a phone that can take nothing says so instead of throwing. */
    @Test public void aShareWithNoAppDoesNotCrash() {
        MainActivity a = open();
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true);
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType("image/png");
        a.chooser(i, R.string.s85);            // must not throw
        a.chooser(new android.content.Intent(android.content.Intent.ACTION_SEND), R.string.s91);
        // reaching here without an exception is the whole test: the old code threw ActivityNotFoundException
    }

    /** A day carrying two shifts and a nap survives the restore check instead of being dropped. */
    @Test public void aDayWithTwoShiftsAndANapSurvivesTheBackup() throws Exception {
        JSONObject d = new JSONObject();
        d.put("d_2026-12-07", new JSONObject().put("t", "s").put("v", "10n1,00"));
        d.put("d_2026-12-08", new JSONObject().put("t", "s").put("v", "10"));
        d.put("d_2026-12-09", new JSONObject().put("t", "s").put("v", "!!"));
        LinkedHashMap<String, Object> prefs = new LinkedHashMap<>();
        LinkedHashMap<String, String> roster = new LinkedHashMap<>();
        ExportLayer.readBackup(d, prefs, roster);
        assertEquals("10n1,00", roster.get("d_2026-12-07"));
        assertEquals("10", roster.get("d_2026-12-08"));
        assertNull("a day value that is not shifts is still refused", roster.get("d_2026-12-09"));
        // and the app reads it back as the two shifts it is
        assertEquals(2, ShiftStore.parseAll("10n1,00").size());
    }
}
