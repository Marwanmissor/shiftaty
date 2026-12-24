package com.marwan.shifts;

import static org.junit.Assert.*;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;

import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

/**
 * The prayer alarms are the part of the app that has to work while he is asleep, so what is booked is checked
 * against what the app remembers it booked: a code that was saved but never booked is a prayer that never rings,
 * and an alarm with no saved code is one the next pass cannot clear.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReminderBookingTest {

    static Context ctx() { return RuntimeEnvironment.getApplication(); }
    static SharedPreferences sp() { return ctx().getSharedPreferences("shifts", 0); }

    static LinkedHashMap<String, String[]> month(int year, int mon) {
        LinkedHashMap<String, String[]> out = new LinkedHashMap<>();
        java.util.GregorianCalendar g = new java.util.GregorianCalendar(year, mon - 1, 1);
        int n = g.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int d = 1; d <= n; d++) {
            String k = year + "-" + (mon < 10 ? "0" + mon : String.valueOf(mon)) + "-" + (d < 10 ? "0" + d : String.valueOf(d));
            String[] v = new String[Prayer.KEY.length];
            for (int i = 0; i < v.length; i++) v[i] = "0" + (5 + i) + ":07";
            out.put(k, v);
        }
        return out;
    }

    /** This month and the next, the way the sync leaves them. */
    static void fillTwoMonths() {
        sp().edit().clear().commit();
        Calendar c = Calendar.getInstance();
        PrayerCache.save(sp(), Sync.monthKey(c), month(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1));
        c.add(Calendar.MONTH, 1);
        PrayerCache.save(sp(), Sync.monthKey(c), month(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1));
    }

    static Set<Integer> bookedCodes() {
        Set<Integer> out = new HashSet<>();
        AlarmManager am = (AlarmManager) ctx().getSystemService(Context.ALARM_SERVICE);
        for (ShadowAlarmManager.ScheduledAlarm s : Shadows.shadowOf(am).getScheduledAlarms()) {
            PendingIntent p = s.operation;
            if (p != null) out.add(Shadows.shadowOf(p).getRequestCode());
        }
        return out;
    }

    static Set<Integer> storedCodes() {
        Set<Integer> out = new HashSet<>();
        for (String s : sp().getString(Reminder.PRAY_CODES, "").split(",")) {
            if (s.length() == 0) continue;
            try { out.add(Integer.parseInt(s)); } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    /** Tomorrow and the day after are booked even when every one of today's times has gone. */
    @Test public void everyPrayerOfTheNextDaysIsBooked() {
        fillTwoMonths();
        Reminder.schedulePrayers(ctx());
        Set<Integer> booked = bookedCodes();
        assertTrue("two days of five prayers are booked, not two alarms", booked.size() >= 10);
        assertEquals("every code it remembers is an alarm it really booked", booked, storedCodes());
    }

    /**
     * The pass used to clear every alarm first and book afterwards, so a single failed booking left nothing behind.
     * Running it again must therefore neither lose an alarm nor double one.
     */
    @Test public void aSecondPassKeepsEveryAlarmAndBooksNoTwice() {
        fillTwoMonths();
        Reminder.schedulePrayers(ctx());
        Set<Integer> first = bookedCodes();
        Reminder.schedulePrayers(ctx());
        assertEquals("nothing was lost and nothing was booked twice", first, bookedCodes());
        assertEquals(first, storedCodes());
        assertTrue(first.size() >= 10);
    }

    static Set<Integer> preStoredCodes() {
        Set<Integer> out = new HashSet<>();
        for (String s : sp().getString("pre_codes", "").split(",")) {
            if (s.length() == 0) continue;
            try { out.add(Integer.parseInt(s)); } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    /** A roster with a day shift tomorrow, which is the day the pre-shift alarms are booked from. */
    static void shiftTomorrow() {
        sp().edit().clear().commit();
        RosterDb.reset();
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 1);
        RosterDb.get(ctx()).putDay("d", MainActivity.key(t), "11");   // a day shift at hospital 1, the one hids turns on
        sp().edit().putString("hids", "1").commit();
    }

    /** The shift reminders keep the same rule as the prayer ones: what is stored is what is booked. */
    @Test public void shiftRemindersAreBookedAndRemembered() {
        shiftTomorrow();
        sp().edit().putBoolean("remindPre", true).putBoolean("remind1h", true).commit();
        Reminder.rescheduleAll(ctx());
        Set<Integer> booked = bookedCodes();
        assertFalse("a shift tomorrow books an alarm", booked.isEmpty());
        assertEquals("what it remembers is what it booked", booked, preStoredCodes());
    }

    /**
     * The hour-before switch used to book only inside the twelve-hour one, so turning it on with the other off
     * booked nothing at all. It books on its own now, and what it books is what the app remembers booking.
     */
    @Test public void theHourBeforeSwitchBooksWithoutTheTwelveHourOne() {
        shiftTomorrow();
        sp().edit().putBoolean("remindPre", false).putBoolean("remind1h", true).commit();
        Reminder.rescheduleAll(ctx());
        assertFalse("the hour before is booked on its own", bookedCodes().isEmpty());
        assertEquals(bookedCodes(), preStoredCodes());
    }

    /**
     * R-46: every pre-shift booking owns a code of its own. The old formula gave the day shift at hospital record 10
     * the same code as the night shift at record 0, and the second booking replaced the first.
     */
    @Test public void everyPreShiftAlarmOwnsItsCode() {
        Set<Integer> seen = new HashSet<>();
        int n = 0;
        // the argument is the shift's start in milliseconds, so a day here is a day: the test used to pass 0, 1 and
        // 2, which are the same hour three times over, and the code it asked about is an hour and a shift, not a
        // counter. Real starts are what the rule is about.
        for (int day = 0; day < 3; day++)
            for (int kind = 0; kind < 10; kind++)
                for (int rec = 0; rec < ShiftStore.MAX_IDS; rec++) {
                    assertTrue("a code used twice: day " + day + " kind " + kind + " record " + rec,
                            seen.add(Reminder.preCode(day * 86400000L, kind, rec, 0)));
                    n++;
                }
        assertEquals(3 * 10 * ShiftStore.MAX_IDS, n);
        // the pair that collided under the old formula, on one day
        assertNotEquals(Reminder.preCode(2 * 86400000L, 1, 0, 0), Reminder.preCode(2 * 86400000L, 0, 10, 0));
    }
}
