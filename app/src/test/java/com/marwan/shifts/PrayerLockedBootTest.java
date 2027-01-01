package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.UserManager;

import java.util.LinkedHashMap;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowUserManager;

/**
 * A restart that is not followed by an unlock must not cost him Fajr. The app's own preferences are unreadable until
 * the first unlock, so the prayer settings and the prayer times are kept a second time where a locked phone can read
 * them, and the receiver books the coming prayers from that copy before the phone is unlocked.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PrayerLockedBootTest {

    /**
     * Nothing the receiver started may outlive the test that started it: the work is on its own thread, and a write
     * that lands after this class's own wipe is a row the next class reads and did not put there.
     */
    @org.junit.After public void drainTheReceiver() { Reminder.awaitLast(); }


    Context app;

    @Before public void fresh() {
        RosterDb.reset();
        app = RuntimeEnvironment.getApplication();
        sp(app).edit().clear().commit();
        SharedPreferences dp = PrayerMirror.dp(app);
        assertNotNull("the platform keeps a device-protected store", dp);
        dp.edit().clear().commit();
    }

    static SharedPreferences sp(Context app) { return app.getSharedPreferences("shifts", Context.MODE_PRIVATE); }

    static ShadowUserManager users(Context app) {
        return Shadows.shadowOf((UserManager) app.getSystemService(Context.USER_SERVICE));
    }

    /** Nothing left booked, so the next count is what this pass booked and not what an earlier one left behind. */
    static void clearBookings(Context app) {
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        am.cancelAll();
        assertEquals("the alarm manager starts empty", 0, booked(app));
    }

    static int booked(Context app) {
        AlarmManager am = (AlarmManager) app.getSystemService(Context.ALARM_SERVICE);
        ShadowAlarmManager s = Shadows.shadowOf(am);
        return s.getScheduledAlarms().size();
    }

    /** Tomorrow's five times, all after midnight, so they are ahead of the clock whatever hour the test runs at. */
    static String day() { return PrayerCache.key(Reminder.cairoDay(1)); }

    static void cache(Context app) {
        String key = day();
        LinkedHashMap<String, String[]> one = new LinkedHashMap<>();
        one.put(key, new String[]{"00:10", "00:20", "00:30", "00:40", "00:50"});
        PrayerCache.save(sp(app), key.substring(0, 7), one);
    }

    /** Books, then waits for the booking to land: the receiver does its work off its own thread. */
    /**
     * The count once the receiver has finished its work, not the first moment it has booked anything: the poll this
     * replaces stopped at the first booking and read three of the five prayers on a machine that was still working -
     * "expected 5 but was 3", seen here on 1 January.
     */
    static int bookedAfter(Reminder r, Context app, Intent in) {
        r.onReceive(app, in);
        Reminder.awaitLast();
        return booked(app);
    }

    @Test public void bookingKeepsACopyALockedPhoneCanRead() {
        cache(app);
        Reminder.schedulePrayers(app);
        SharedPreferences dp = PrayerMirror.dp(app);
        assertTrue("the times are copied out of the app's own store",
                dp.getString(PrayerCache.K_CACHE, "").contains(day()));
        assertTrue("and so is the prayer switch", dp.getBoolean("prayOn", false));
        assertEquals("the copy is exactly what the open app booked", booked(app), 5);
    }

    @Test public void aLockedPhoneBooksTheComingPrayersFromThatCopy() {
        cache(app);
        Reminder.schedulePrayers(app);            // fills the copy, as any open of the app does
        SharedPreferences dp = PrayerMirror.dp(app);
        // the phone restarts: the app's own store is out of reach until he unlocks, so only the copy is read
        sp(app).edit().remove(PrayerCache.K_CACHE).remove(PrayerCache.K_MONTH).commit();
        users(app).setUserUnlocked(false);
        assertTrue("the phone counts as locked", PrayerMirror.locked(app));
        // the five booked while the app was open are taken away first: with them still there the count would be five
        // whether the locked boot booked anything or not, which is a test that cannot fail
        clearBookings(app);

        int n = bookedAfter(new Reminder(), app, new Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED));
        assertEquals("the five prayers are booked from the copy alone", 5, n);
    }

    @Test public void aLockedPhoneDoesNotPretendToBookTheRest() {
        cache(app);
        Reminder.schedulePrayers(app);
        int before = booked(app);
        users(app).setUserUnlocked(false);
        // a time change on a locked phone would need the roster to re-book, and the roster is unreadable: it books
        // nothing rather than throwing, and the unlock books the whole set afterwards
        new Reminder().onReceive(app, new Intent(Intent.ACTION_TIME_CHANGED));
        assertEquals("nothing is booked while the phone is locked", before, booked(app));
        assertTrue("the pass did not silently believe the phone was open", PrayerMirror.locked(app));
    }

    @Test public void afterTheUnlockTheFullSetIsBookedAgain() {
        cache(app);
        Reminder.schedulePrayers(app);
        users(app).setUserUnlocked(false);
        new Reminder().onReceive(app, new Intent(Intent.ACTION_TIME_CHANGED));
        users(app).setUserUnlocked(true);
        assertFalse("the phone is open again", PrayerMirror.locked(app));
        clearBookings(app);
        Reminder.schedulePrayers(app);
        assertEquals("the five prayers are booked from the app's own store", 5, booked(app));
    }

    @Test public void aPrayerThatFiresOnALockedPhoneStillRings() {
        cache(app);
        Reminder.schedulePrayers(app);
        users(app).setUserUnlocked(false);
        String key = day();
        String[] t = PrayerCache.day(PrayerMirror.dp(app), key);
        assertNotNull("the copy has the times", t);
        Intent in = new Intent(app, Reminder.class).setAction(Reminder.ACT_PRAYER)
                .putExtra("idx", 0).putExtra("day", key)
                .putExtra("pre", false).putExtra("at", System.currentTimeMillis() - 60_000L);
        // the alert is a minute old, inside the twenty-minute guard, so it is shown rather than dropped
        assertFalse("an alert inside the guard is not treated as late",
                Reminder.pray(app, PrayerMirror.dp(app), in));
    }
}
