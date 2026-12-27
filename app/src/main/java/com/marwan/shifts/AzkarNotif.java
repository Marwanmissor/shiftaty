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
        List<Azkar.Chapter> chapters = AzkarReader.chaptersNow(ctx);
        if (chapters.isEmpty()) return false;
        int[] pos = Azkar.position(sp == null ? null : sp.getString(Azkar.POS_KEY, ""));
        int ch = Math.max(0, Math.min(chapters.size() - 1, pos[0] - 1));
        Azkar.Chapter c = chapters.get(ch);
        if (c.items.isEmpty()) return false;
        int e = Math.max(0, Math.min(c.items.size() - 1, pos[1]));
        Azkar.Entry entry = c.items.get(e);
        // the one cursor moves to the dhikr after this one, so the next reminder cannot send the same words again
        int nextCh = ch, nextE = e + 1;
        if (nextE >= c.items.size()) { nextCh = (ch + 1) % chapters.size(); nextE = 0; }
        if (sp != null) sp.edit().putString(Azkar.POS_KEY, Azkar.store(nextCh + 1, nextE)).apply();
        String title = Loc.s(slot == AzkarTimes.MORNING ? R.string.az_morning : R.string.az_evening);
        String line = Loc.s(R.string.az_from);
        // the tap opens the reader on the dhikr that was shown, which the cursor has already moved past
        Intent open = new Intent(ctx, MainActivity.class)
                .putExtra("azkar", true)
                .putExtra("azkar_pos", Azkar.store(ch + 1, e));
        boolean shown = Reminder.notifyOpen(ctx, CH, Loc.s(R.string.ch_azkar), 1200 + slot, title,
                line + "\n\n" + entry.text, open);
        // booked again here: the alarm that fired is spent, and the next three days are booked from now
        schedule(ctx, sp);
        return shown;
    }
}
