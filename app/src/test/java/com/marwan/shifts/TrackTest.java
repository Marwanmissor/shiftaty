package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Beta 1, item 7a: one hospital can hold a second work track. The track shares the hospital's unit and colour,
 * has its own record, and a move between records never merges two shifts silently. Synthetic data only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class TrackTest {

    private MainActivity start() {
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        return ctl.get();
    }

    /**
     * One hospital in the roster, the way the app makes one: a fresh install has no hospital at all now, so writing
     * a name on its own left record 0 outside the list and every track below it was added to nothing.
     */
    private MainActivity withHospital(String name) {
        MainActivity a = start();
        a.sp.edit().putString("hids", "0").putString("h0", name).apply();
        a.hidsC = null;
        return a;
    }

    @Test
    public void trackAddedAfterItsHospitalAndCountsAsItsOwnRecord() {
        MainActivity a = withHospital("مستشفى أ");
        a.sp.edit().putInt("htu_0", 18).apply();
        int t = a.addTrack(0);
        assertTrue(t > 0);
        assertTrue(a.isTrack(t));
        assertEquals(0, a.parentOf(t));
        assertEquals(t, a.trackOf(0));
        assertEquals(18, a.unitOf(t));
    }

    @Test
    public void secondTrackIsRefused() {
        MainActivity a = withHospital("مستشفى أ");
        assertTrue(a.addTrack(0) > 0);
        assertEquals(-1, a.addTrack(0));
    }

    @Test
    public void moveRefusesAClashAndChangesNothing() {
        MainActivity a = withHospital("مستشفى أ");
        int t = a.addTrack(0);
        a.db().setNote("2026-12-15", 1, 0, "one");
        a.db().setNote("2026-12-15", 1, t, "two");
        String clash = a.db().moveHospital(t, 0);
        assertEquals("2026-12-15", clash);
        assertEquals("one", a.db().getNote("2026-12-15", 1, 0));
        assertEquals("two", a.db().getNote("2026-12-15", 1, t));
    }

    /**
     * R-1: a work track is not a place. Four hospitals with a second track each hold eight records and still four
     * places, and the fifth hospital is the one that is refused.
     */
    @Test public void fourHospitalsWithTwoTracksEachStillFitTheRoster() {
        MainActivity a = start();
        for (int h : a.hospitals()) if (a.trackOf(h) < 0) a.addTrack(h);
        int n = 0;
        while (a.hospitals().size() < DataLayer.MAX_PER_ROSTER) {
            int h = SettingsScreen.canAddHospital(a);
            assertTrue("hospital " + (++n) + " was refused with " + a.hospitals().size() + " in the roster", h >= 0);
            java.util.List<Integer> all = new java.util.ArrayList<>(a.allHids());
            all.add(h);
            android.content.SharedPreferences.Editor e = a.sp.edit();
            a.putHids(e, all);
            e.putString("h" + h, "مستشفى " + n).putInt("hr" + h, a.activeRoster()).apply();
            a.hidsC = null;
            a.addTrack(h);
        }
        assertEquals(DataLayer.MAX_PER_ROSTER, a.hospitals().size());
        assertEquals("eight records, four places", DataLayer.MAX_PER_ROSTER * 2, a.hids().size());
        assertEquals("the fifth hospital is refused", -1, SettingsScreen.canAddHospital(a));
    }

    /** R-2 and R-3: the two tracks of one hospital read differently, and the hospital's name is said once. */
    @Test public void twoTracksOfOneHospitalReadDifferentlyAndNameTheHospitalOnce() {
        MainActivity a = withHospital("مستشفى النور");
        int t = a.addTrack(0);
        assertNotEquals(a.hospNameShort(0), a.hospNameShort(t));
        assertTrue(a.hospNameShort(0).contains("النور"));
        assertTrue(a.hospNameShort(t).contains("النور"));
        assertEquals("مستشفى النور · تكليف", a.hospName(0));
        assertEquals("مستشفى النور · تعاقد", a.hospName(t));
        assertEquals("the hospital is named once", 1, a.hospName(t).split("\u00B7").length - 1);
    }

    /** R-18: a reminder and the widget read the same name the screens do, never «مستشفى ٦». */
    @Test public void aReminderNamesATrackByItsHospital() {
        MainActivity a = withHospital("مستشفى النور");
        int t = a.addTrack(0);
        assertEquals(a.hospName(t), Reminder.hname(a, a.sp, t));
        assertTrue(Reminder.hname(a, a.sp, t).startsWith("مستشفى النور"));
    }

    /**
     * R-25: the work type names a track by default and shows as a tag, and the word is never printed twice: a track
     * he never named stops at its hospital and lets the tag say the type.
     */
    @Test public void theWorkTypeNamesTheTrackAndTagsItWithoutSayingTheWordTwice() {
        MainActivity a = withHospital("مستشفى النور");
        assertEquals("a single assigned hospital carries no tag", null, a.typeTag(0));
        a.sp.edit().putInt("hk0", 1).apply();
        assertEquals(Loc.s(R.string.track_special), a.typeTag(0));
        int t = a.addTrack(0);
        assertEquals("the second track carries the other type", 0, a.workType(t));
        assertEquals(Loc.s(R.string.track_special), a.trackName(0));
        assertEquals(Loc.s(R.string.track_assigned), a.trackName(t));
        assertEquals("the tag carries the word, the name stops at the hospital", "مستشفى النور", a.nameBesideTag(t));
        assertEquals("النور", a.shortBesideTag(t));
        a.sp.edit().putString("tn" + t, "الخاص بيا").apply();
        assertEquals("his own name wins and is shown in full", "مستشفى النور · الخاص بيا", a.nameBesideTag(t));
    }

    /** A record that is not in the roster has no place to be added after. */
    @Test
    public void aTrackUnderAHospitalThatIsNotInTheRosterIsRefused() {
        MainActivity a = withHospital("مستشفى أ");
        java.util.List<Integer> before = new java.util.ArrayList<>(a.allHids());
        int t = a.addTrack(9);
        assertEquals("no record is made", -1, t);
        assertEquals("and the roster is untouched", before, a.allHids());
    }
}
