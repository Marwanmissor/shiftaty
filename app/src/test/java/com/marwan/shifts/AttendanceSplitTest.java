package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * The Today card spells the roster out (his words, 24 Dec): «حضرت ٩ · إجازة ١ · باقي ٥ من ١٥».
 *
 * He had one rostered shift at Sednaoui marked إجازة and the card read «حضرت ٩ من ١٥», which looked like a shift he
 * was short. No number changes here: the same four figures are said out loud - attended, leave, absence, and what is
 * left of the roster - and leave or absence appears only when there is one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AttendanceSplitTest {
    // The exception to the suite's still date: this class splits attendance against the real clock on purpose, so it clears the pin the suite starts
    // with and holds that it is really clear.
    @org.junit.Before public void realClockPlease() { TestClock.real(); TestClock.assertRealClock(); }

    /** The line keeps each word and its figure on one line with a non-breaking space; the words are what is checked. */
    static String plain(String line) { return line.replace('\u00A0', ' '); }

    static Attendance at(double attended, double roster, double leave, double absent) {
        return new Attendance(attended, roster, TargetCount.NONE, 0, leave, absent);
    }

    /** One hospital, one day of the period carrying one status, for the per-record figures. */
    static MainActivity one(int status) {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12).putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        d.add(Calendar.DAY_OF_MONTH, 1);
        a.saveShifts(a.key(d), new ArrayList<>(Arrays.asList(new int[]{0, 0, status, -1})));
        return a;
    }

    @Test public void theArabicLineNamesTheLeaveAndWhatIsLeft() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        String line = plain(DataLayer.attendedSplitLine(at(9, 15, 1, 0)));
        assertTrue("the attended figure: " + line,
                line.contains(Loc.s(R.string.k44) + " " + Loc.num("9")));
        assertTrue("the leave day is named: " + line,
                line.contains(Loc.s(R.string.tod_leave) + " " + Loc.num("1")));
        assertTrue("and what is left of the roster: " + line,
                line.contains(Loc.f(R.string.att_rest, Loc.num("5"), Loc.num("15"))));
        assertFalse("no absence is claimed when there is none: " + line, line.contains(Loc.s(R.string.tod_absent)));
    }

    @Test public void anAbsenceIsNamedTheSameWayAndComesOffWhatIsLeft() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        String line = plain(DataLayer.attendedSplitLine(at(9, 15, 1, 1)));
        assertTrue("the absence is named: " + line,
                line.contains(Loc.s(R.string.tod_absent) + " " + Loc.num("1")));
        assertTrue("and it is not counted as left: " + line,
                line.contains(Loc.f(R.string.att_rest, Loc.num("4"), Loc.num("15"))));
    }

    @Test public void aPlainRosterKeepsTheLineShort() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        String line = plain(DataLayer.attendedSplitLine(at(9, 15, 0, 0)));
        assertFalse("no leave word on a roster with no leave: " + line, line.contains(Loc.s(R.string.tod_leave)));
        assertFalse("no absence word either: " + line, line.contains(Loc.s(R.string.tod_absent)));
        assertTrue("and the remainder is the whole gap: " + line,
                line.contains(Loc.f(R.string.att_rest, Loc.num("6"), Loc.num("15"))));
    }

    @Test public void theEnglishLineReadsAsEnglish() {
        ShotTest.open("en", UiKit.THEME_LIGHT, false);
        String line = plain(DataLayer.attendedSplitLine(at(9, 15, 1, 0)));
        assertTrue("the attended figure: " + line, line.contains("Attended 9"));
        assertTrue("the leave day is named: " + line, line.contains("Leave 1"));
        assertTrue("and the remainder in English word order: " + line, line.contains("5 left of 15"));
    }

    @Test public void noRosterIsStillItsOwnState() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals(Loc.s(R.string.att_no_roster), DataLayer.attendedSplitLine(at(0, 0, 0, 0)));
    }

    @Test public void aLeaveMarkLandsInThatRecordsOwnLeaveUnits() {
        MainActivity a = one(ShiftStore.ST_LEAVE);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("the leave day is in that hospital's leave units", 1, g.huLeave[0], 1e-9);
        assertEquals("and not in the other record's", 0, g.huLeave[1], 1e-9);
        assertEquals("it is in the roster all the same", 1, g.hu[0], 1e-9);
        assertEquals("and never in the attended", 0, g.huPast[0], 1e-9);
        Attendance at = Attendance.of(a, g, 0);
        assertEquals("so the card says so instead of leaving him a shift short", 0, at.rest(), 1e-9);
    }

    @Test public void anAbsenceMarkLandsInThatRecordsOwnAbsentUnits() {
        MainActivity a = one(ShiftStore.ST_ABSENT);
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        assertEquals("the absence is in that hospital's absent units", 1, g.huAbsent[0], 1e-9);
        assertEquals("and not in the other record's", 0, g.huAbsent[1], 1e-9);
        assertEquals("it stays in the roster", 1, g.hu[0], 1e-9);
        assertEquals("and is never attended", 0, g.huPast[0], 1e-9);
    }
}
