package com.marwan.shifts;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.Calendar;
import java.util.List;

/**
 * The two adhkar reminders, morning and evening.
 *
 * His decision of 27 December: fixed clock times that are the same every day, anchored to Fajr and Asr where the app
 * already holds that day's prayer times, nothing at night, its own notification channel so he can silence the adhkar
 * without silencing the prayer alerts, and one cursor shared with the reader so the reminder and the reader cannot
 * drift apart. The dhikr text is the book's own, out of the bundled asset, and is not touched here.
 */
final class AzkarNotif {
    private AzkarNotif() {}

    /** Its own channel: the adhkar can be silenced on their own, without losing the prayer alerts. */
    static final String CH = "azkar";
    /** The switch in Settings, off until he turns it on. */
    static final String ON = "azOn";
    /** The codes of the alarms booked, so the next pass can take away the ones it did not book. */
    static final String CODES = "AZK_CODES";
    /** The chapter the reminder sends from: the morning and evening adhkar. */
    static final int EVENING_CHAPTER = 27;
    /** Its own index into that chapter, so the reader's place and the reminder's place are not the same cursor. */
    static final String IDX = "az_notif_idx";
    static final String ACT = BuildConfig.APPLICATION_ID + ".AZKAR";

    static boolean on(SharedPreferences sp) { return sp != null && sp.getBoolean(ON, false); }

    /**
     * Books the next three days of both slots, or takes every booking away when the switch is off. Three days, the
     * same window the prayer alerts use: a phone that has not been opened for a day still gets tomorrow's.
     */
    static synchronized void schedule(Context ctx, SharedPreferences sp) {
        try {
            if (sp == null) return;
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            StringBuilder codes = new StringBuilder();
            java.util.Set<Integer> booked = new java.util.HashSet<>();
            if (!on(sp)) {
                Reminder.cancelBooked(ctx, am, sp.getString(CODES, ""), ACT, booked);
                sp.edit().putString(CODES, "").apply();
                return;
            }
            java.util.Map<String, String[]> cache = PrayerCache.days(sp);
            long now = PeriodAgg.now();
            Calendar day = (Calendar) Calendar.getInstance().clone();
            for (int d = 0; d < 3; d++, day.add(Calendar.DAY_OF_MONTH, 1)) {
                String key = PrayerCache.key(day);
                String[] t = cache.get(key);
                int[] slots = AzkarTimes.slots(t == null ? null : t[0], t == null ? null : t[2]);
                for (int s = 0; s < slots.length; s++) {
                    long at = Reminder.prayerAt(day, slots[s]).getTimeInMillis();
                    if (at <= now) continue;
                    int code = 4100 + d * 2 + s;
                    Intent in = new Intent(ctx, Reminder.class).setAction(ACT).putExtra("slot", s);
                    try {
                        Reminder.setAt(ctx, at, Reminder.pi(ctx, code, in, PendingIntent.FLAG_UPDATE_CURRENT));
                        booked.add(code);
                        if (codes.length() > 0) codes.append(',');
                        codes.append(code);
                    } catch (Throwable ignored) {}
                }
            }
            // the old bookings go only after the new ones are in place
            Reminder.cancelBooked(ctx, am, sp.getString(CODES, ""), ACT, booked);
            sp.edit().putString(CODES, codes.toString()).apply();
        } catch (Throwable ignored) {}
    }

    /**
     * Shows the dhikr that is due and moves the one cursor on, so the same dhikr is not sent twice running. The
     * cursor is the reader's own saved place, so a tap opens the reader exactly where the reminder left him.
     */
    static boolean post(Context ctx, SharedPreferences sp, int slot) {
        // The reminder sends the morning and evening adhkar and nothing else. It walked the whole book from the
        // reader's own cursor, so a morning reminder could arrive with a dhikr from any chapter - and it moved the
        // reader's place while doing it. Chapter 27 is the morning and evening chapter, and it has its own index.
        List<Azkar.Chapter> chapters = AzkarReader.chaptersNow(ctx);
        Azkar.Chapter ch27 = null;
        for (Azkar.Chapter c : chapters) if (c.n == EVENING_CHAPTER) { ch27 = c; break; }
        if (ch27 == null || ch27.items.isEmpty()) return false;
        // AzkarTimes.next, not a bare modulo: a stored cursor that has gone negative gave a negative index
        int idx = sp == null ? 0 : AzkarTimes.next(sp.getInt(IDX, 0), ch27.items.size());
        Azkar.Entry entry = ch27.items.get(idx);
        // the index moves to the dhikr after this one, so the next reminder cannot send the same words again
        if (sp != null) sp.edit().putInt(IDX, AzkarTimes.next(idx + 1, ch27.items.size())).apply();
        String title = Loc.s(slot == AzkarTimes.MORNING ? R.string.az_morning : R.string.az_evening);
        String line = Loc.s(R.string.az_from);
        // the tap opens the reader on the dhikr that was shown, which the cursor has already moved past
        Intent open = new Intent(ctx, MainActivity.class)
                .putExtra("azkar", true)
                .putExtra("azkar_pos", Azkar.store(EVENING_CHAPTER, idx));
        boolean shown = Reminder.notifyOpen(ctx, CH, Loc.s(R.string.ch_azkar), 1200 + slot, title,
                line + "\n\n" + entry.text, open);
        // booked again here: the alarm that fired is spent, and the next three days are booked from now
        schedule(ctx, sp);
        return shown;
    }
}
