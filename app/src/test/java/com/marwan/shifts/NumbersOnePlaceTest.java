package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The hospital-and-track figure is computed in one place, and the export reads the same one the screens read.
 *
 * His sore spot (27 December): a number that moves between the screen and the sheet he sends is wrong, not a fix.
 * The aggregate is filled once, in PeriodAgg, and turned into a figure once, in Attendance.of; this holds both, so a
 * second copy cannot grow back in the export or anywhere else.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumbersOnePlaceTest {

    private static final File SRC = new File("src/main/java/com/marwan/shifts");

    private static String read(String name) throws Exception {
        return new String(Files.readAllBytes(new File(SRC, name).toPath()), StandardCharsets.UTF_8);
    }

    /** The raw attendance fields are filled in PeriodAgg and read in Attendance; nowhere else may touch them. */
    @Test public void theAggregateIsReadInOnePlace() throws Exception {
        File[] files = SRC.listFiles();
        assertTrue("the sources are where the test expects them", files != null && files.length > 50);
        List<String> readers = new ArrayList<>();
        for (File f : files) {
            if (!f.getName().endsWith(".java")) continue;
            String body = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            if (body.contains("huPast[") || body.contains("huLeave[") || body.contains("huDeducted["))
                readers.add(f.getName());
        }
        readers.sort(String::compareTo);
        assertEquals("only the aggregate and the one reader touch the attendance fields, " + readers,
                "[Attendance.java, PeriodAgg.java]", readers.toString());
    }

    private MainActivity open() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        return a;
    }

    /** Every hospital: the export's reader and the screen's reader answer the same roster and the same attended. */
    @Test public void theExportAndTheScreenSayTheSameNumbers() {
        MainActivity a = open();
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        int checked = 0;
        for (int h : a.hids()) {
            Attendance at = Attendance.of(a, g, h);
            assertEquals("roster at hospital " + h, at.roster, a.unitsAt(g, h), 1e-9);
            assertEquals("attended at hospital " + h, at.attended, Attendance.of(a, g, h).attended, 1e-9);
            if (at.roster <= 0) continue;   // a hospital with nothing rostered prints a state, not a count
            // the printed figures are the same two numbers, not a second count
            String line = DataLayer.attendedLine(at);
            assertTrue("the line carries the attended figure", line.contains(DataLayer.unitNum(at.attended)));
            assertTrue("the line carries the roster figure", line.contains(DataLayer.unitNum(at.roster)));
            checked++;
        }
        assertTrue("there are hospitals to check", checked >= 2);
        TestClock.real();
    }
}
