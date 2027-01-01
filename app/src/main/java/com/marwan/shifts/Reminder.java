package com.marwan.shifts;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Reminder extends BroadcastReceiver {
    // the action names carry this app's own id rather than a fixed string: two builds of the same code installed
    // side by side are two packages, and an action written by hand would have the second build answering the first
    // one's alarms, or both answering one alarm and each drawing the other's reminder
    private static final String ACT = BuildConfig.APPLICATION_ID + ".";
    static final String ACT_REMIND = ACT + "REMIND", ACT_PRE = ACT + "PRE", ACT_DAILY = ACT + "DAILY", ACT_MIDNIGHT = ACT + "MIDNIGHT";
    static final String ACT_ASK = ACT + "ASK", ACT_MARK = ACT + "MARK";
    /**
     * The answers the notification carries (his list of 24 December, item 4). The shift has five answers - on time,
     * late, deducted, leave, absent - and Android shows three on a notification, so these are the three he would give
     * from the lock screen: «في الميعاد», «اتأخرت», «غياب». Leave is planned days ahead and a deduction is decided
     * after the fact; both stay on the shift's own chips inside the app, where nothing is hidden.
     *
     * Bit 0 is «في الميعاد»: on time writes no status, only the answer flag, which is what markShift does for a zero.
     */
    static final int[] ASK_BITS = {0, ShiftStore.ST_LATE, ShiftStore.ST_ABSENT};

    /** The alarm's own channel: a sound on the alarm stream, which is the one stream a phone on silent plays. */
    static final String CH_ALARM = "pre_alarm";
    /**
     * The alarm's silent twin. A channel's sound cannot be changed once the channel exists, so the phone that rings
     * from the screen instead of the notification needs a channel of its own rather than an edit of this one.
     */
    static final String CH_ALARM_SILENT = "pre_alarm_v2";
    /** Stops the ringing screen from the notification's own «وقف». */
    static final String ACT_STOP = AlarmActivity.ACT_STOP;
    static final int[] ASK_LABELS = {R.string.ask_ontime, R.string.st_late, R.string.st_absent};
    /** The question goes out half an hour before the shift starts: at the start itself it is swiped away unread. */
    static final long ASK_LEAD_MS = 30 * 60000L;
    static final String ACT_PRAYER = ACT + "PRAYER", ACT_SYNC = ACT + "SYNC", ACT_TEST = ACT + "TEST";
    /** The codes of the prayer alarms currently booked, so the next pass can clear the old ones. */
    static final String PRAY_CODES = "pray_codes";
    /** The question's booked alarm codes, so a pass can cancel the ones it did not book. */
    static final String ASK_CODES = "ask_codes";
    /** Half an hour before the prayer, which is the pre-adhan reminder. */
    static final long PRAY_PRE_MS = 30 * 60 * 1000L;
    /** How long a receiver may hold the phone awake while it re-books: the work is reads and bookings, not network. */
    static final long WAKE_MS = 60000L;

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("shifts", Context.MODE_PRIVATE); }

    /**
     * The name of a record in a notification or on the widget, read through the same rule the screens use: a work
     * track is its hospital's name and then its own, and it used to fall through to «مستشفى ٦» here because a track
     * has no name key of its own.
     */
    static String hname(Context ctx, SharedPreferences sp, int h) {
        return DataLayer.recordName(ctx.getResources(), sp, h);
    }

    static List<int[]> shifts(Context ctx, SharedPreferences sp, String key) {
        try { return ShiftStore.parse(RosterDb.get(ctx).getDay("d", key), ShiftStore.activeOf(sp.getString("hids", "0"))); }
        catch (Exception e) { return new ArrayList<>(); }
    }

    /** Shifts for `days` days starting at `from` with a single query. Never throws. */
    /**
     * What the alarms would be booked from: the two switches, the start minutes, and every shift with its values
     * written out. map.toString() printed each int[] as its identity hash, so the signature never matched and every
     * save re-booked every alarm. Keys are walked in a fixed order so two equal maps always sign the same.
     */
    static String alarmSig(int[] leads, java.util.Map<String, List<int[]>> map) {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, List<int[]>> en : new java.util.TreeMap<>(map).entrySet()) {
            sb.append(en.getKey()).append('=');
            for (int[] row : en.getValue()) sb.append(java.util.Arrays.toString(row)).append(',');
            sb.append(';');
        }
        return java.util.Arrays.toString(leads) + "/" + java.util.Arrays.toString(ShiftStore.START_MIN) + "/" + sb;
    }

    static java.util.Map<String, List<int[]>> shiftsMap(Context ctx, SharedPreferences sp, Calendar from, int days) {
        return shiftsMap(ctx, sp, from, days, null);
    }

    /**
     * The same map for a caller that knows which hospitals it means. The home-screen widget passes the roster on
     * screen, so a shift in another roster is not drawn in it; the reminders pass null and keep reading every
     * hospital on the phone, because a shift rings wherever it is stored.
     */
    static java.util.Map<String, List<int[]>> shiftsMap(Context ctx, SharedPreferences sp, Calendar from, int days, boolean[] only) {
        java.util.Map<String, List<int[]>> r = new java.util.HashMap<>();
        try {
            Calendar to = (Calendar) from.clone(); to.add(Calendar.DAY_OF_MONTH, days - 1);
            boolean[] act = only != null ? only : ShiftStore.activeOf(sp.getString("hids", "0"));
            for (java.util.Map.Entry<String, String> e : RosterDb.get(ctx).getDays("d", MainActivity.key(from), MainActivity.key(to)).entrySet()) r.put(e.getKey(), ShiftStore.parse(e.getValue(), act));
        } catch (Exception ignored) {}
        return r;
    }

    /**
     * The code of one pre-shift alarm: day, kind and hospital record each own a digit group, so no two bookings can
     * share one. The lead is not part of it: it is only the fire time, and FLAG_UPDATE_CURRENT moves the alarm when
     * the lead changes instead of leaving an orphan for the cancellation pass to hunt. Written when there were ten records, the old formula gave the day shift at record 10
     * the same code as the night shift at record 0, and FLAG_UPDATE_CURRENT let one reminder replace the other.
     */
    /** The alerts from the prefs alone, longest first: a receiver has no Activity, and the setting must read the
     *  same everywhere. The first entry is what leadMin holds, so an older reader of that key still agrees. */
    static int[] a_leadList(android.content.SharedPreferences sp) { return DataLayer.leadsOf(sp); }

    /** The longest alert, or -1 when he has none: kept for the screens that show one line. */
    static int a_leadMin(android.content.SharedPreferences sp) {
        int[] l = a_leadList(sp);
        return l.length == 0 ? -1 : l[0];
    }

    /** «١٢ ساعة» or «٤٥ دقيقة»: how long before the shift, in the words the alert speaks. */
    static String leadWord(int minutes) {
        if (minutes > 0 && minutes % 60 == 0) {
            int hours = minutes / 60;
            // Arabic says two hours as «ساعتين» and three to ten as «ساعات»: one form for every count read as
            // «٢ ساعة» and «٥ ساعة», which is not how a count is said (the fourth review, item 8)
            // Arabic says «ساعة» and English writes the count: the bare word «hours» printed the chip as «hours» and
            // the notification as "Shift in hours" instead of "1 h" (the beta4 work order, item 2)
            if (hours == 1) return Loc.en ? Loc.f(R.string.lead_hours, MainActivity.ar(hours))
                    : Loc.s(R.string.lead_hours_unit);
            if (hours == 2) return Loc.s(R.string.lead_hours_2);
            if (hours >= 3 && hours <= 10) return Loc.f(R.string.lead_hours_many, MainActivity.ar(hours));
            return Loc.f(R.string.lead_hours, MainActivity.ar(hours));
        }
        return Loc.f(R.string.lead_minutes, MainActivity.ar(Math.max(1, minutes)));
    }

    /**
     * The code of one pre-shift alarm: day, kind, hospital, and the position in his list of alerts. The position and
     * not the lead, or adding a second alert would rename the first one's alarm and the cancellation pass would hunt
     * an orphan; the lead itself is only the fire time.
     */
    static int preCode(long start, int kind, int rec, int pos) {
        // the hour the shift starts, not the day: a day number ran the code past the range the notification ids use
        // and two alarms a month apart could land on the same number (the fifth review, item 2). Ten thousand hours
        // is over a year of shifts, and the whole code stays under two million.
        int hourSlot = (int) ((start / 3600000L) % 1000);
        int k = Math.max(0, Math.min(9, kind));
        int r = Math.max(0, Math.min(DataLayer.MAX_IDS - 1, rec));
        int p = Math.max(0, Math.min(DataLayer.MAX_LEADS - 1, pos));
        // the kind is part of the code: without it a day and a night at the same hospital record were one alarm,
        // and ReminderBookingTest caught it. A thousand hours is forty one days, well past the nine a booking
        // reaches, and the whole code still ends under two million.
        return 100000 + ((hourSlot * 10 + k) * DataLayer.MAX_IDS + r) * DataLayer.MAX_LEADS + p;
    }

    static PendingIntent pi(Context ctx, int code, Intent in, int flags) {
        return PendingIntent.getBroadcast(ctx, code, in, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * True when an alarm may be booked to fire at an exact minute. From API 31 the user can take that away in
     * Settings, and a booking made without it throws, so every alarm asks first.
     */
    static boolean exactOk(Context ctx) {
        try {
            if (Build.VERSION.SDK_INT < 31) return true;
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        } catch (Throwable t) { return false; }
    }

    /**
     * Books one alarm at a wall-clock minute. Exactly when the system allows it, because a prayer at 4am and a
     * shift reminder are only useful at their minute; otherwise as close as the system will come.
     *
     * Deliberately not setAlarmClock: it is the only call Doze never throttles, but it puts a permanent alarm icon
     * in his status bar, and the thing it would buy is a nine-minute slip between two alarms that are thirty
     * minutes apart and only when the app is already in Doze. Considered and refused, not overlooked.
     */
    /** The code the test alert is booked under: far from anything preCode can produce, so it never meets a real one. */
    static final int TEST_CODE = 987654321;

    /**
     * A real alert, one minute out, booked through the same path a shift alert takes: the same channel, the same
     * sound, the same layout, and the same full-screen behaviour the ring will use when it is built. Nothing is
     * written to the roster and nothing is recorded as a shift: the alarm carries the test flag and the receiver
     * skips the checks that read his days.
     */
    static void scheduleTest(Context ctx) {
        try {
            SharedPreferences sp = sp(ctx);
            int[] leads = a_leadList(sp);
            // the alert he actually has switched on: its own lead when he has one, otherwise the default hour
            int lead = leads.length > 0 ? leads[0] : 60;
            long at = PeriodAgg.now() + 60000L;
            Intent in = new Intent(ctx, Reminder.class).setAction(ACT_PRE)
                .putExtra("k", MainActivity.key(Calendar.getInstance()))
                .putExtra("kind", 0).putExtra("h", 0).putExtra("lead", lead)
                .putExtra("start", at).putExtra("test", true);
            setAt(ctx, at, pi(ctx, TEST_CODE, in, PendingIntent.FLAG_UPDATE_CURRENT));
        } catch (Throwable ignored) { }
    }

    /** The code of the pending intent the system's alarm icon opens the app with: never an alert's own code. */
    static final int SHOW_CODE = 987650000;

    /** How late a prayer alert may arrive before it is dropped rather than posted: the order's twenty minutes. */
    static final long PRAY_STALE_MS = 20 * 60 * 1000L;

    /**
     * The time a prayer alert was meant to be for, worked out from its day and the cached times. Used when the intent
     * carries no time of its own, so no booking escapes the staleness guard. Zero when the day or the time is unknown,
     * which is the one case the guard cannot judge.
     */
    static long expectedPrayer(SharedPreferences sp, String dayKey, int idx, boolean pre) {
        if (dayKey == null || idx < 0) return 0L;
        String[] parts = dayKey.split("-");
        if (parts.length != 3) return 0L;
        try {
            String[] t = PrayerCache.day(sp, dayKey);
            if (t == null || idx >= t.length) return 0L;
            int m = Prayer.min(t[idx]);
            if (m < 0) return 0L;
            Calendar day = Calendar.getInstance(CAIRO);
            day.clear();
            day.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
            long at = prayerAt(day, m).getTimeInMillis();
            return pre ? at - PRAY_PRE_MS : at;
        } catch (Throwable ignored) { return 0L; }
    }

    /** Whether an alert booked for this minute is too late to say anything useful. A booking of zero is not checked. */
    static boolean stalePrayer(long booked, long now) {
        return booked > 0 && now - booked > PRAY_STALE_MS;
    }

    static void setAt(Context ctx, long at, PendingIntent p) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        // a time already gone is never booked: AlarmManager fires a past AlarmClockInfo at once, which is how a
        // prayer could surface fifty minutes after its minute. A minute of slack keeps a booking made on the minute
        // itself, and nothing is lost that was worth telling him.
        if (at <= PeriodAgg.now() - 60_000L) return;
        if (exactOk(ctx)) {
            // setAlarmClock is the only booking Doze does not defer: an exact alarm that allows idle time can still be
            // held back to the next maintenance window, which is how a prayer arrived after the prayer. It costs a
            // small alarm icon in the status bar, and the app refused it once for that icon; an alert on its minute
            // is worth the icon, and the icon also tells him the alarm is armed.
            // the icon in the status bar and on the lock screen opens the app: an activity intent, not the broadcast
            // this used to build, which nothing answers, so tapping the alarm did nothing at all (Gemini, 25 December)
            PendingIntent show = PendingIntent.getActivity(ctx, SHOW_CODE, new Intent(ctx, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            try {
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), p);
            } catch (SecurityException refused) {
                // the grant can be taken back between the check and the booking, and a receiver that throws here
                // would post nothing at all: an inexact alert that arrives is better than an exception
                if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                else am.set(AlarmManager.RTC_WAKEUP, at, p);
            }
        } else if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        else am.set(AlarmManager.RTC_WAKEUP, at, p);
    }

    /** The next time the clock reads hour:minute, today if it is still ahead, tomorrow otherwise. */
    static long nextAt(int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        // a minute of slack, not zero: the system can wake the alarm a fraction of a second early, and an alarm
        // whose time has "not come" was booked again for tomorrow and fired twice (the fifth review, item 3)
        if (c.getTimeInMillis() <= PeriodAgg.now() + 60000L) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }

    /** Keeps the phone awake for a receiver that has work to do after onReceive returns. Null when it cannot. */
    static PowerManager.WakeLock wake(Context ctx, long ms) {
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            if (pm == null) return null;
            PowerManager.WakeLock wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Shiftaty:alarms");
            wl.acquire(ms);
            return wl;
        } catch (Throwable t) { return null; }
    }

    /**
     * The evening reminder. One alarm at the next 20:00, re-booked when it fires: a repeating alarm cannot be exact,
     * and an inexact one drifts by hours in Doze.
     */
    static void schedule(Context ctx, boolean on) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pi(ctx, 7, new Intent(ctx, Reminder.class).setAction(ACT_REMIND), PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        if (!on) return;
        setAt(ctx, nextAt(20, 0), pi);
    }

    /**
     * A booking for work the user does not see: the daily pass, the midnight tick and the sync. These stay on the
     * exact-allow-while-idle path, because they must not put an alarm icon in his status bar for a job he never
     * asked to see (the beta6 order).
     */
    static void setQuiet(Context ctx, long at, PendingIntent p) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        // the same fallback the alerts take: an exact booking throws where the exact-alarm answer is missing, and a
        // silent job that throws books nothing at all
        if (exactOk(ctx)) {
            try {
                if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                else am.setExact(AlarmManager.RTC_WAKEUP, at, p);
                return;
            } catch (Throwable t) {
                // the answer said exact was allowed and the system refused anyway: an alarm that throws here books
                // nothing at all, so it falls through to the inexact booking rather than to silence
            }
        }
        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        else am.set(AlarmManager.RTC_WAKEUP, at, p);
    }

    static void scheduleDaily(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pi(ctx, 9, new Intent(ctx, Reminder.class).setAction(ACT_DAILY), PendingIntent.FLAG_UPDATE_CURRENT);
        setQuiet(ctx, nextAt(10, 0), pi);
    }

    // refresh the widget a few minutes after midnight so "today" rolls over
    static void scheduleMidnight(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pi(ctx, 11, new Intent(ctx, Reminder.class).setAction(ACT_MIDNIGHT), PendingIntent.FLAG_UPDATE_CURRENT);
        setQuiet(ctx, nextAt(0, 5), pi);
    }

    // reminders 12h before each upcoming shift (next 9 days)
    static synchronized void rescheduleAll(Context ctx) { reschedule(ctx, true); }

    /** Books again only when something that decides an alarm has changed since the last booking. */
    static synchronized void rescheduleIfChanged(Context ctx) { reschedule(ctx, false); }

    static synchronized void reschedule(Context ctx, boolean force) {
        try {
            SharedPreferences sp = sp(ctx);
            // the adhkar reminders are booked on the same pass as everything else: a reboot, an update or a clock
            // change re-books them with it, and the switch being off takes the bookings away
            try { AzkarNotif.schedule(ctx, sp); } catch (Throwable ignored) {}
            MainActivity.applyTimes(sp);   // start times he edited in Settings
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            StringBuilder codes = new StringBuilder();
            Set<Integer> booked = new HashSet<>();
            org.json.JSONArray mirror = new org.json.JSONArray();
            String sig = null;   // the signature of this pass, written only once the pass has booked everything
            // each switch books its own reminder: the hour-before one used to sit inside the twelve-hour one, so a
            // switch he had turned on booked nothing at all unless the other one was on too
            final int[] leads = a_leadList(sp);
            if (leads.length > 0) {
                long now = PeriodAgg.now();
                Calendar c = Calendar.getInstance();
                c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
                int count = 0;
                java.util.Map<String, List<int[]>> map = shiftsMap(ctx, sp, c, 9);
                // the same nine days and the same switches as last time means every alarm that should exist already
                // does: re-booking them on every save woke the alarm manager for nothing
                // the signature is written after the booking loop, not before it: written here, one booking that
                // threw left the signature of a pass that never finished, and the next save read it as "already
                // booked" and skipped the nine days until the window rolled over (the security review, 24 Dec)
                if (!force) {
                    sig = alarmSig(leads, map);
                    if (sp.getString("alarmSig", "").equals(sig)) return;
                } else {
                    sig = null;
                    sp.edit().remove("alarmSig").apply();
                }
                for (int day = 0; day < 9 && count < 360; day++, c.add(Calendar.DAY_OF_MONTH, 1)) {
                    String key = MainActivity.key(c);
                    List<int[]> sl = map.get(key);
                    if (sl == null) continue;
                    for (int[] x : sl) {
                        if (MainActivity.off(x[0]) || (x.length > 2 && ShiftStore.noWork(x[2]))) continue;   // leave or absence: no alarm
                        Calendar st = (Calendar) c.clone();
                        // the exact start he set in Settings: hour and minute, never the minute the alarm happens to be set in
                        int sm = ShiftStore.START_MIN[x[0]];
                        st.set(Calendar.HOUR_OF_DAY, sm / 60);
                        st.set(Calendar.MINUTE, sm % 60);
                        st.set(Calendar.SECOND, 0);
                        st.set(Calendar.MILLISECOND, 0);
                        long start = st.getTimeInMillis();
                        // every alert in his list books its own alarm for this shift: twelve hours, then eight, then
                        // six, each one carrying its position so a new alert never takes an old one's place
                        for (int pos = 0; pos < leads.length; pos++) {
                            long t = start - leads[pos] * 60000L;
                            if (t <= now) continue;
                            int code = preCode(start, x[0], x[1], pos);
                            Intent in = new Intent(ctx, Reminder.class).setAction(ACT_PRE)
                                .putExtra("k", key).putExtra("kind", x[0]).putExtra("h", x[1])
                                .putExtra("lead", leads[pos]).putExtra("pos", pos).putExtra("start", start);
                            // one booking that throws must not stop the rest of the nine days
                            try {
                                setAt(ctx, t, pi(ctx, code, in, PendingIntent.FLAG_UPDATE_CURRENT));
                                booked.add(code);
                                RingMirror.add(mirror, t, code, Loc.f(R.string.pre_lead_title, leadWord(leads[pos])),
                                        Loc.s(R.string.s249) + MainActivity.KIND_NAME[x[0]] + " - " + hourWord(sm));
                                if (codes.length() > 0) codes.append(',');
                                codes.append(code);
                                count++;
                            } catch (Throwable ignored) {}
                        }
                    }
                }
            }
            // only now are the alarms from the last pass dropped, and only the ones this pass did not book again:
            // cancelling first and booking second loses every reminder when a booking fails
            for (String s : sp.getString("pre_codes", "").split(",")) {
                if (s.length() == 0) continue;
                try {
                    int code = Integer.parseInt(s);
                    if (booked.contains(code)) continue;
                    PendingIntent old = pi(ctx, code, new Intent(ctx, Reminder.class).setAction(ACT_PRE), PendingIntent.FLAG_NO_CREATE);
                    if (old != null) { am.cancel(old); old.cancel(); }
                } catch (Throwable ignored) {}
            }
            sp.edit().putString("pre_codes", codes.toString()).apply();
            RingMirror.save(ctx, RingMirror.PRE, mirror);
            // the pass finished: only now does its signature stand for the alarms that are actually booked. With no
            // alert switched on there is no pass to remember - a signature stored for an empty list made the next
            // save read "already booked" and skip the days that a switch he turned back on needed
            if (sig != null && leads.length > 0) sp.edit().putString("alarmSig", sig).apply();
            else if (leads.length == 0) sp.edit().remove("alarmSig").apply();
        } catch (Throwable ignored) {}
    }

    // ---- prayer alerts: five a day, each one its own switch, fired at the time the source gave ----
    static boolean prayOn(SharedPreferences sp, int i) { return sp.getBoolean("prayOn" + i, true); }
    static boolean prayPre(SharedPreferences sp, int i) { return sp.getBoolean("prayPre" + i, false); }

    /**
     * Books the next three days of prayer alerts from the stored times. A prayer whose time has already gone today
     * is skipped, so this is safe to call as often as anything changes. Three days, not two, so a night the phone
     * spent off or a midnight alarm the system deferred still leaves tomorrow and the day after booked.
     */
    /**
     * The prayer times come from Cairo, so the day they belong to is a Cairo day. Reading them against the phone's
     * own zone put every alert off by the difference: a traveller's alarms and the countdown moved with the phone.
     */
    static final java.util.TimeZone CAIRO = java.util.TimeZone.getTimeZone("Africa/Cairo");

    /** Cairo midnight for the day `d` days from today, whatever zone the phone is in. */
    static Calendar cairoDay(int d) {
        Calendar day = Calendar.getInstance(CAIRO);
        day.set(Calendar.HOUR_OF_DAY, 0); day.set(Calendar.MINUTE, 0); day.set(Calendar.SECOND, 0); day.set(Calendar.MILLISECOND, 0);
        day.add(Calendar.DAY_OF_MONTH, d);
        return day;
    }

    static void schedulePrayers(Context ctx) {
        SharedPreferences sp;
        try { sp = sp(ctx); } catch (Throwable locked) { return; }
        // the same slice, kept where a phone that has not been unlocked since it started can still read it
        PrayerMirror.save(ctx, sp);
        schedulePrayers(ctx, sp);
    }

    /**
     * Books from a given preference set: the app's own, or the device-protected copy the receiver reads before the
     * first unlock after a restart. One booking rule for both, so a locked phone books exactly what an open one does.
     */
    static synchronized void schedulePrayers(Context ctx, SharedPreferences sp) {
        try {
            if (sp == null) return;
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            StringBuilder codes = new StringBuilder();
            Set<Integer> booked = new HashSet<>();
            if (!sp.getBoolean("prayOn", true)) {
                // switched off: the prayer alarms already booked must go too, not only the record of them
                cancelBooked(ctx, am, sp.getString(PRAY_CODES, ""), ACT_PRAYER, booked);
                sp.edit().putString(PRAY_CODES, "").apply();
                PrayerMirror.save(ctx, sp);   // the copy the receiver reads before the first unlock
                return;
            }
            java.util.Map<String, String[]> cache = PrayerCache.days(sp);
            long now = PeriodAgg.now();
            Calendar day = cairoDay(0);
            for (int d = 0; d < 3; d++, day.add(Calendar.DAY_OF_MONTH, 1)) {
                String key = PrayerCache.key(day);
                String[] t = cache.get(key);
                if (t == null) continue;
                for (int i = 0; i < t.length; i++) {
                    if (!prayOn(sp, i)) continue;
                    int m = Prayer.min(t[i]);
                    if (m < 0) continue;
                    // the clock minute of that day, hour and minute set directly: setting the hour to 0 and the
                    // minute to the elapsed count rolled the day forward by whole hours and put the alarm an hour
                    // out on the two days a year Egypt moves its clocks
                    long at = prayerAt(day, m).getTimeInMillis();
                    Intent in = new Intent(ctx, Reminder.class).setAction(ACT_PRAYER).putExtra("idx", i).putExtra("day", key);
                    if (at > now) {
                        int code = 3000 + d * 20 + i * 2;
                        try {
                            setAt(ctx, at, pi(ctx, code, new Intent(in).putExtra("pre", false).putExtra("at", at), PendingIntent.FLAG_UPDATE_CURRENT));
                            booked.add(code);
                            if (codes.length() > 0) codes.append(',');
                            codes.append(code);
                        } catch (Throwable ignored) {}
                    }
                    if (prayPre(sp, i) && at - PRAY_PRE_MS > now) {
                        int code = 3001 + d * 20 + i * 2;
                        try {
                            setAt(ctx, at - PRAY_PRE_MS, pi(ctx, code, new Intent(in).putExtra("pre", true).putExtra("at", at - PRAY_PRE_MS), PendingIntent.FLAG_UPDATE_CURRENT));
                            booked.add(code);
                            if (codes.length() > 0) codes.append(',');
                            codes.append(code);
                        } catch (Throwable ignored) {}
                    }
                }
            }
            // the old bookings go only after the new ones are in place
            cancelBooked(ctx, am, sp.getString(PRAY_CODES, ""), ACT_PRAYER, booked);
            sp.edit().putString(PRAY_CODES, codes.toString()).apply();
            // and the device-protected copy carries the same codes: it is what the receiver reads after a restart
            // before anything else runs, and it was holding the previous pass's list
            PrayerMirror.save(ctx, sp);
        } catch (Throwable ignored) {}
    }

    /** Cancels the alarms named by a stored comma list of codes, except the ones in {@code keep}. */
    static void cancelBooked(Context ctx, AlarmManager am, String csv, String action, Set<Integer> keep) {
        for (String c : csv.split(",")) {
            if (c.length() == 0) continue;
            try {
                int code = Integer.parseInt(c);
                if (keep.contains(code)) continue;
                PendingIntent old = pi(ctx, code, new Intent(ctx, Reminder.class).setAction(action), PendingIntent.FLAG_NO_CREATE);
                if (old != null) { am.cancel(old); old.cancel(); }
            } catch (Throwable ignored) {}
        }
    }

    /** The twice a day trip to the network, morning and evening. One alarm each, re-booked when it fires. */
    static void scheduleSync(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int k = 0; k < Sync.HOURS.length; k++) {
            PendingIntent pi = pi(ctx, 12 + k, new Intent(ctx, Reminder.class).setAction(ACT_SYNC), PendingIntent.FLAG_UPDATE_CURRENT);
            setQuiet(ctx, nextAt(Sync.HOURS[k], 0), pi);
        }
    }

    /** True when a notification will actually be shown: the permission on API 33, and his own switch on top. */
    /**
     * Why a prayer alert may not arrive on its minute, or 0 when nothing is in the way: the prayer channel switched
     * off in the phone's own settings, or the exact-alarm permission missing, which drops every booking onto the
     * inexact path that Doze may hold for twenty minutes. The settings row says which one it is.
     */
    static int prayerWarning(Context ctx) {
        try {
            if (!canNotify(ctx)) return R.string.pray_chan_off;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = nm == null ? null : nm.getNotificationChannel("prayer");
                if (ch != null && ch.getImportance() == NotificationManager.IMPORTANCE_NONE) return R.string.pray_chan_off;
            }
            if (!exactOk(ctx)) return R.string.pray_exact_off;
        } catch (Throwable ignored) {}
        return 0;
    }

    /**
     * A test alert a minute out, booked through the same alarm path a prayer takes - the same exactness, the same
     * receiver, the same channel - so what he sees tonight is the real thing and not a notification posted by hand.
     */
    static void testAlertIn(Context ctx, int seconds) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = pi(ctx, 991, new Intent(ctx, Reminder.class).setAction(ACT_TEST), PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        setAt(ctx, PeriodAgg.now() + seconds * 1000L, pi);
    }

    static boolean canNotify(Context ctx) {
        try {
            if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) return false;
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) return false;
            return true;
        } catch (Throwable t) { return false; }
    }

    // ---- the shift-start question: the notification asks, one tap records it through the app's own attendance path ----

    // the hospital's whole id, not its last digit: records run past ten, so hospitals 3 and 13 produced the same
    // notification id and the same alarm code and one shift's question replaced the other's
    static int askCode(int dayIdx, int kind, int h) { return 600000 + (dayIdx % 1000) * 10000 + kind * 100 + (h % 100); }

    /**
     * The question's own slot, one per day. It carried no date, so the same shift asked tomorrow took today's slot
     * and today's question disappeared unanswered. The day number repeats once a year, which is longer than a
     * question outlives its shift.
     */
    static int askId(String day, int kind, int h) {
        int d = 0;
        if (day != null && day.length() == 10) {
            try {
                int m = Integer.parseInt(day.substring(5, 7)), dd = Integer.parseInt(day.substring(8, 10));
                d = (m * 31 + dd) % 366;
            } catch (NumberFormatException ignored) { }
        }
        return 2000000 + d * 1000 + kind * 100 + (h % 100);
    }

    /** The day index of the local date, the same one the pre-shift alarms use. */
    static int dayIdx(Calendar c) {
        // the day number comes from the calendar's own year, month and day, not from its instant: subtracting the
        // zone offset moved a local midnight to the day before, and the two sides of the booking disagreed about
        // which day an alarm belonged to (the fifth review, item 1). One reader, shared with the screens.
        int n = TodayScreen.dayIndex(c) % 100000;
        return n < 0 ? n + 100000 : n;
    }

    /** The exact start of one kind on one day, in minutes past midnight as he set them in Settings. */
    static Calendar startOf(Calendar day, int kind) {
        Calendar st = (Calendar) day.clone();
        int sm = ShiftStore.START_MIN[kind];
        st.set(Calendar.HOUR_OF_DAY, sm / 60);
        st.set(Calendar.MINUTE, sm % 60);
        st.set(Calendar.SECOND, 0);
        st.set(Calendar.MILLISECOND, 0);
        return st;
    }

    /** Books the question for every shift of the next nine days, at the minute the shift starts. */
    /**
     * The flags that keep a shift from being asked about twice are written per shift and were never removed, so a
     * long install collected one for every shift it ever asked about. A flag whose day is already behind him can
     * never be consulted again, so it goes.
     */
    static void pruneAskFlags(Context ctx) {
        try {
            SharedPreferences sp = sp(ctx);
            Calendar today = Calendar.getInstance();
            today.add(Calendar.DAY_OF_MONTH, -1);
            String cut = MainActivity.key(today);
            SharedPreferences.Editor e = null;
            for (java.util.Map.Entry<String, ?> en : sp.getAll().entrySet()) {
                String k = en.getKey();
                if (!k.startsWith("asked_") || k.length() < 17) continue;
                String day = k.substring(6, 16);
                if (day.compareTo(cut) >= 0) continue;
                if (e == null) e = sp.edit();
                e.remove(k);
            }
            if (e != null) e.apply();
        } catch (Throwable ignored) {}
    }

    static void scheduleAsk(Context ctx) {
        pruneAskFlags(ctx);
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            SharedPreferences sp = sp(ctx);
            if (!sp.getBoolean("askShift", true)) {
                // the switch is off: the alarms already booked are cancelled here, not left to ask about shifts for
                // days after he turned the question off
                cancelBooked(ctx, am, sp.getString(ASK_CODES, ""), ACT_ASK, new java.util.HashSet<Integer>());
                sp.edit().putString(ASK_CODES, "").apply();
                return;
            }
            boolean[] act = ShiftStore.activeOf(sp.getString("hids", "0"));
            java.util.Set<Integer> bookedAsk = new java.util.HashSet<>();
            StringBuilder askCodes = new StringBuilder();
            long now = PeriodAgg.now();
            // the nine days start at the clock's own today, not the wall clock's: with the two apart, a held date booked
            // nothing because the loop walked a different nine days from the ones the shift was written in
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(now);
            int count = 0;
            for (int day = 0; day < 9 && count < 60; day++, c.add(Calendar.DAY_OF_MONTH, 1)) {
                String key = MainActivity.key(c);
                List<int[]> sl = ShiftStore.parse(RosterDb.get(ctx).getDay("d", key), act);
                for (int[] x : sl) {
                    if (MainActivity.off(x[0])) continue;
                    // a shift he took as leave or absence, or one he already answered, is not a question to ask
                    if (x.length > 2 && ShiftStore.noWork(x[2])) continue;
                    if (ShiftStore.answered(x)) continue;
                    Calendar st = startOf(c, x[0]);
                    long when = st.getTimeInMillis() - ASK_LEAD_MS;
                    if (when <= now) continue;   // gone: the catch-up on open asks instead
                    Intent in = new Intent(ctx, Reminder.class).setAction(ACT_ASK)
                            .putExtra("k", key).putExtra("kind", x[0]).putExtra("h", x[1]).putExtra("start", st.getTimeInMillis());
                    try {
                        int code = askCode(dayIdx(c), x[0], x[1]);
                        setAt(ctx, when, pi(ctx, code, in, PendingIntent.FLAG_UPDATE_CURRENT));
                        bookedAsk.add(code);
                        if (askCodes.length() > 0) askCodes.append(',');
                        askCodes.append(code);
                        count++;
                    } catch (Throwable ignored) {}
                }
            }
            // the alarms that are no longer wanted go only after the new ones are in place: a shift that was removed
            // or answered since the last pass kept its alarm otherwise
            cancelBooked(ctx, am, sp.getString(ASK_CODES, ""), ACT_ASK, bookedAsk);
            sp.edit().putString(ASK_CODES, askCodes.toString()).apply();
        } catch (Throwable ignored) {}
    }

    /**
     * Posts the question once per shift. The flag is written before the notification goes out, so a second alarm or a
     * second open cannot ask the same shift twice.
     */
    static void notifyAsk(Context ctx, String key, int kind, int h) {
        try {
            SharedPreferences sp = sp(ctx);
            String flag = "asked_" + key + "_" + kind + "_" + h;
            if (sp.getBoolean(flag, false)) return;
            if (!canNotify(ctx)) return;
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel("ask", Loc.s(R.string.setup_shift_alerts), NotificationManager.IMPORTANCE_HIGH));
                b = new Notification.Builder(ctx, "ask");
            } else {
                b = new Notification.Builder(ctx);
                // before channels, a notification that sets neither is quiet: the shift question and the prayer
                // alert arrived without a sound on Android 5 to 7, where the channel does not exist yet
                b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
            }
            Intent open = new Intent(ctx, MainActivity.class);
            b.setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(Loc.s(R.string.ask_title))
                    .setContentText(MainActivity.KIND_NAME[kind] + " - " + hname(ctx, sp, h) + " · " + Loc.s(R.string.ask_text))
                    .setStyle(new Notification.BigTextStyle().bigText(MainActivity.KIND_NAME[kind] + " - " + hname(ctx, sp, h) + " · " + Loc.s(R.string.ask_text)))
                    .setAutoCancel(true)
                    .setContentIntent(PendingIntent.getActivity(ctx, askId(key, kind, h), open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            for (int i = 0; i < ASK_BITS.length; i++) {
                Intent mi = new Intent(ctx, Reminder.class).setAction(ACT_MARK)
                        .putExtra("k", key).putExtra("kind", kind).putExtra("h", h).putExtra("bit", ASK_BITS[i]);
                b.addAction(0, Loc.s(ASK_LABELS[i]),
                        // the day is in the code as well: without it last night's notification and tonight's carry
                        // the same code, FLAG_UPDATE_CURRENT reuses the older intent, and a tap marks the wrong day
                        PendingIntent.getBroadcast(ctx, actionCode(key, kind, h, i), mi,
                                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            }
            sp.edit().putBoolean(flag, true).apply();
            nm.notify(askId(key, kind, h), b.build());
        } catch (Throwable ignored) {}
    }

    /**
     * The request code one answer button carries: the day, the kind, the hospital and the bit, all in one number.
     * Kind and hospital alone were not enough - D at hospital 1 and N at hospital 0 collided - and leaving the day
     * out meant last night's buttons and tonight's were the same code, so FLAG_UPDATE_CURRENT handed a tap the older
     * intent and the answer landed on yesterday.
     */
    static int actionCode(String key, int kind, int h, int bit) {
        return dayCode(key) * 10000 + Math.max(0, Math.min(9, kind)) * 1000 + (Math.max(0, h) % 100) * 10
                + Math.max(0, Math.min(9, bit));
    }

    /** The day key as a number: whole days since 2000-01-01, so the code can carry it and stay an int. */
    static int dayCode(String key) {
        try {
            int y = Integer.parseInt(key.substring(0, 4));
            int m = Integer.parseInt(key.substring(5, 7));
            int d = Integer.parseInt(key.substring(8, 10));
            java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US);
            c.clear();
            c.set(y, m - 1, d);
            java.util.Calendar base = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US);
            base.clear();
            base.set(2000, 0, 1);
            return (int) ((c.getTimeInMillis() - base.getTimeInMillis()) / 86400000L);
        } catch (Exception bad) { return 0; }
    }

    /**
     * That day at that clock minute, hour and minute set as the clock reads them. The minute count is not added to
     * midnight: on the day the clocks go forward, midnight plus 1145 minutes is 20:05 on the wall, not 19:05, and the
     * prayer alarm rang an hour late.
     */
    static Calendar prayerAt(Calendar day, int minutes) {
        Calendar when = (Calendar) day.clone();
        when.set(Calendar.HOUR_OF_DAY, Math.max(0, minutes) / 60);
        when.set(Calendar.MINUTE, Math.max(0, minutes) % 60);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        return when;
    }

    /** The status one row carries now, or -1 when that row is not on the day. */
    static int statusOf(Context ctx, String key, int kind, int h) {
        for (int[] x : shifts(ctx, sp(ctx), key)) if (x[0] == kind && x[1] == h) return x.length > 2 ? x[2] : 0;
        return -1;
    }

    /**
     * One row's status, written the way the screen writes it: the same day edit the status buttons use, so a tap from
     * the notification and a tap in the app leave the identical row.
     */
    static void writeStatus(Context ctx, String key, int kind, int h, int status) {
        try {
            RosterDb.get(ctx).editDay("d", key, raw -> {
                List<int[]> l = ShiftStore.parseAll(raw);
                for (int i = 0; i < l.size(); i++) {
                    int[] x = l.get(i);
                    if (x[0] != kind || x[1] != h) continue;
                    // the tap is the answer: «في الميعاد» writes no status, so the row carries the answer flag
                    int[] e = new int[]{kind, h, status, x.length > 3 ? x[3] : -1, ShiftStore.leaveFlagOf(x)};
                    l.set(i, ShiftStore.withAnswer(e, true));
                }
                return ShiftStore.encode(l);
            });
            // the screen that is open behind the notification keeps the day it read in memory (reviewer H8): the
            // tap wrote the database and left that copy alone, so the next edit of the same day saved the old state
            // back over the answer. Clearing the caches bumps the data version and drops the parsed days, so the
            // screen reads the day again instead of overwriting it.
            DataLayer.clearCaches();
            try { ShiftWidget.refresh(ctx); } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
    }

    /**
     * The answer. Three actions and no undo: a tap that landed wrong is fixed from the day sheet like any other
     * attendance, which is what he asked for.
     */
    static void markShift(Context ctx, String key, int kind, int h, int bit) {
        int cur = statusOf(ctx, key, kind, h);
        if (cur < 0) return;
        // a leave or an absence he recorded in the app is not the notification's to overturn. The three answers are
        // for a shift he has not answered, and each of them took that mark off the shift: «في الميعاد» wrote no status
        // at all, and the others went through a toggle that clears leave and absence (the review of 54006797).
        int next = ShiftStore.noWork(cur) ? cur : bit == 0 ? 0 : ShiftStore.toggle(cur, bit);
        writeStatus(ctx, key, kind, h, next);
    }

    /**
     * The phone was off at the shift's start, or the alarm was never booked: when he opens the app after a shift has
     * started and nothing is marked on it yet, the question is still offered. Once per shift, by the same flag.
     */
    static void askMissed(Context ctx) {
        try {
            SharedPreferences sp = sp(ctx);
            if (!sp.getBoolean("askShift", true)) return;
            // the clock the rest of the app reads (PeriodAgg.now), so the question can be checked at a fixed hour
            Calendar now = Calendar.getInstance();
            now.setTimeInMillis(PeriodAgg.now());
            String key = MainActivity.key(now);
            boolean[] act = ShiftStore.activeOf(sp.getString("hids", "0"));
            for (int[] x : ShiftStore.parse(RosterDb.get(ctx).getDay("d", key), act)) {
                // «في الميعاد» leaves no status, only the answer flag (reviewer M11): checking the status alone asked
                // again about a shift he had already answered
                if (MainActivity.off(x[0]) || (x.length > 2 && x[2] != 0) || ShiftStore.answered(x)) continue;
                if (startOf(now, x[0]).getTimeInMillis() - ASK_LEAD_MS > now.getTimeInMillis()) continue;   // not yet due
                notifyAsk(ctx, key, x[0], x[1]);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * One prayer alarm, read through whichever preference set can be read: the app's own, or the device-protected
     * copy when the phone is locked. Both paths judge lateness and drop a stale alert the same way.
     */
    static boolean pray(Context ctx, SharedPreferences sp, Intent in) {
        if (sp == null || in == null) return false;
        int idx = in.getIntExtra("idx", -1);
        boolean pre = in.getBooleanExtra("pre", false);
        if (idx < 0 || idx > 4 || !sp.getBoolean("prayOn", true) || !prayOn(sp, idx)) return false;
        if (pre && !prayPre(sp, idx)) return false;
        // a phone that was off, or an alarm the system held, must not tell him to pray after the prayer: more than
        // twenty minutes late and the alert is dropped, and the coming prayers are booked instead
        long booked = in.getLongExtra("at", 0L);
        // a booking from a build that did not put the time on the intent has no time to judge, and the guard below
        // let it through: the time it was meant for is worked out again from the day and the cache
        if (booked <= 0L) booked = expectedPrayer(sp, in.getStringExtra("day"), idx, pre);
        // a late alert is posted, not dropped: silence reads as "the app forgot", and the twenty-minute guard threw
        // away an alert the system had held (his Isha alert, 26 December: 18:25 posted at 18:43)
        long late = PeriodAgg.now() - booked;
        // three hours is my call: past that the day has moved on and this morning's prayer is noise, not news
        if (booked > 0L && late > 3 * 60 * 60 * 1000L) return true;   // the caller books the coming prayers
        String[] t = PrayerCache.day(sp, in.getStringExtra("day"));
        if (t == null || idx >= t.length) return false;
        notifyPrayer(ctx, idx, pre, t[idx], stalePrayer(booked, PeriodAgg.now()));
        return false;
    }

    static void notifyPrayer(Context ctx, int idx, boolean pre, String time) {
        notifyPrayer(ctx, idx, pre, time, false);
    }

    /**
     * The same alert, with the flag that says whether it arrived late. It no longer says so in words: his word, 29
     * December, was that the alert still comes and comes without the word «متأخرة», so it reads like any other prayer
     * notification. The flag stays because the caller is the one that decides an alert is late, and nothing else in
     * the notification changes with it.
     */
    static void notifyPrayer(Context ctx, int idx, boolean pre, String time, boolean late) {
        String name = Loc.s(prayerName(idx));
        String when = Prayer.fmt12(time, !Loc.en);
        if (!Loc.en) when = Extras.arDigits(when);
        String title = pre ? Loc.s(R.string.pray_pre_title) : Loc.s(R.string.pray_title);
        String text = pre ? Loc.f(R.string.pray_pre_line, name, when) : Loc.f(R.string.pray_now_line, name, when);
        notifyMsg(ctx, "prayer", Loc.s(R.string.ch_prayer), 700 + idx, title, text, false);
    }

    static int prayerName(int idx) {
        switch (idx) {
            case 0: return R.string.pray_fajr;
            case 1: return R.string.pray_dhuhr;
            case 2: return R.string.pray_asr;
            case 3: return R.string.pray_maghrib;
            default: return R.string.pray_isha;
        }
    }

    /** Shows a notification, and says whether it was shown: a refused permission is not a sent reminder. */
    static boolean notifyMsg(Context ctx, String chan, String chanName, int id, String title, String text, boolean openReq) {
        return notifyOpen(ctx, chan, chanName, id, title, text,
                new Intent(ctx, MainActivity.class).putExtra("req", openReq));
    }

    /** The same notification, opening what the caller names instead of a tab: the adhkar reminder opens the reader. */
    static boolean notifyOpen(Context ctx, String chan, String chanName, int id, String title, String text, Intent open) {
        if (!canNotify(ctx)) {
            // the alarm fired and nothing will be shown: both call sites used to drop this answer on the floor, so a
            // refused notification permission left no trace anywhere that a reminder had been lost
            android.util.Log.w("shiftaty", "notification dropped on " + chan + ": notifications are refused");
            return false;
        }
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(chan, chanName, NotificationManager.IMPORTANCE_HIGH));
                b = new Notification.Builder(ctx, chan);
            } else {
                b = new Notification.Builder(ctx);
                // the same on the shared path: a prayer alert on Android 5 to 7 is silent without these two
                b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
            }
            PendingIntent po = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(po);
            nm.notify(id, b.build());
            return true;
        } catch (Throwable t) { return false; }
    }

    /**
     * The shift alert as an alarm: his decision of 1 January, a real ringing alarm over the lock screen.
     *
     * A notification channel's sound and stream cannot be changed once it exists, so the alarm has a channel of its
     * own and the old one keeps the cards that are not alarms. Category ALARM, a full-screen intent that starts the
     * ringing screen, ongoing, and a «وقف» action - and the card stays after the sound stops, so the question can
     * still be answered from it.
     */
    /**
     * Whether the ring screen can actually come up over the lock screen. On API 34 that answer is his to give, and it
     * is the one thing that decides which channel rings: the screen and the notification both playing the phone's
     * alarm tone is an echo, and a silent notification on a phone that will not show the screen is no alarm at all.
     */
    static boolean screenCanRing(NotificationManager nm) {
        if (Build.VERSION.SDK_INT < 34) return true;   // nothing to ask, and the screen opens
        try { return nm != null && nm.canUseFullScreenIntent(); } catch (Throwable t) { return true; }
    }

    /**
     * Whether the ring screen will really come up now. Being allowed to is half of it: Android opens a full-screen
     * intent only over a dark or locked screen, and on a phone he is holding unlocked it shows a heads-up card
     * instead. The silent channel on that phone was an alarm that only vibrated in his hand, so the card is the one
     * that rings there.
     */
    static boolean screenWillRing(Context ctx, NotificationManager nm) {
        if (!screenCanRing(nm)) return false;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            android.app.KeyguardManager km =
                    (android.app.KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE);
            boolean lit = pm != null && pm.isInteractive();
            boolean locked = km != null && km.isKeyguardLocked();
            return !lit || locked;
        } catch (Throwable t) { return false; }   // not knowing is answered with a sound, never with silence
    }

    /** The channel the alarm posts on: silent when the screen will ring, sounding when it will not. */
    static String alarmChannel(boolean screenCanRing) { return screenCanRing ? CH_ALARM_SILENT : CH_ALARM; }

    /** The channel itself, built either way, so both paths are the same code and both can be read in one place. */
    static NotificationChannel alarmChannelObject(boolean screenCanRing, String chanName) {
        NotificationChannel ch = new NotificationChannel(alarmChannel(screenCanRing), chanName,
                NotificationManager.IMPORTANCE_HIGH);
        // one source of sound, never two: the silent channel leaves the ring to the screen
        ch.setSound(screenCanRing ? null : android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI, alarmAudio());
        ch.enableVibration(true);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        return ch;
    }

    /** How long the ring screen has to come up before the card takes the ringing over. Under zero, in a test, never. */
    static volatile long ringWaitMs = 4000L;
    /** The cards that took the ringing over, so a screen that arrives late does not ring on top of them. */
    private static final Set<Integer> LOUD = java.util.Collections.synchronizedSet(new HashSet<>());

    /**
     * The alarm, and a look at whether it was heard. Some phones keep a switch of their own for opening over the lock
     * screen and do not tell the app it is off: the card was silent because the screen was going to ring, the screen
     * never came, and the phone only vibrated. Runs off the main thread, inside the receiver's wake lock.
     */
    static void ringAlarm(Context ctx, int id, String title, String text) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        AlarmActivity.forget(id);
        LOUD.remove(id);
        // decided at fire time, not when the alarm was booked: he can grant or take away the full-screen answer
        // between the two, and the channel is what carries the sound
        final boolean screen = screenWillRing(ctx, nm);
        Intent ring = AlarmActivity.ring(ctx, id, title, text);
        if (!postAlarm(ctx, id, title, text, ring, screen, !screenCanRing(nm)) || !screen) return;
        if (ringWaitMs < 0) return;
        android.os.SystemClock.sleep(ringWaitMs);
        if (AlarmActivity.rang(id) || AlarmActivity.soundingNow() || !isUp(nm, id)) return;
        LOUD.add(id);
        nm.cancel(id);
        postAlarm(ctx, id, title, text, null, false, true);
    }

    private static boolean isUp(NotificationManager nm, int id) {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            for (android.service.notification.StatusBarNotification n : nm.getActiveNotifications()) if (n.getId() == id) return true;
            return false;
        } catch (Throwable t) { return true; }
    }

    /** The ring screen came up after all: one source of sound, so the card goes quiet. */
    static void screenTookOver(Context ctx, int id, String title, String text) {
        if (!LOUD.remove(id)) return;
        try { ((NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(id); } catch (Throwable ignored) {}
        letTheCardGo(ctx, id, title, text);
    }

    /**
     * The card. {@code screen}: the ring screen makes the sound, so the card is silent. {@code insist}: no screen is
     * coming, so the card repeats its tone until he stops it or five minutes are up. A null {@code ring} asks for no
     * screen at all.
     */
    static boolean postAlarm(Context ctx, int id, String title, String text, Intent ring, boolean screen, boolean insist) {
        if (!canNotify(ctx)) {
            android.util.Log.w("shiftaty", "alarm dropped: notifications are refused");
            return false;
        }
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            PendingIntent full = ring == null ? null : PendingIntent.getActivity(ctx, id, ring,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent stop = PendingIntent.getBroadcast(ctx, id,
                    new Intent(ctx, Reminder.class).setAction(ACT_STOP).putExtra("id", id),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = alarmChannelObject(screen, Loc.s(R.string.k70));
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(ctx, ch.getId());
            } else {
                b = new Notification.Builder(ctx);
                // before channels: the alarm stream, the highest priority, and the sound in the same call - only when
                // the screen will not be the one ringing
                b.setPriority(Notification.PRIORITY_MAX).setDefaults(Notification.DEFAULT_VIBRATE);
                if (!screen) b.setSound(android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI, alarmAudio());
            }
            b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title).setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setOngoing(true).setAutoCancel(false)
                    .setContentIntent(PendingIntent.getActivity(ctx, id,
                            new Intent(ctx, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                    .addAction(0, Loc.s(R.string.alarm_stop), stop);
            if (full != null) b.setFullScreenIntent(full, true);
            // before API 26 a card cannot take itself down, and a tone that never ends is worse than one that plays once
            boolean loop = insist && Build.VERSION.SDK_INT >= 26;
            if (loop) b.setTimeoutAfter(AlarmActivity.RING_MAX_MS);
            Notification n = b.build();
            if (loop) n.flags |= Notification.FLAG_INSISTENT;
            nm.notify(id, n);
            return true;
        } catch (Throwable t) { return false; }
    }

    /**
     * The alarm arriving: the day is read again, the words are made, and the card is posted. This runs off the
     * receiver's main thread, because this is the path that reads the roster and a slow read there is an ANR - which
     * is an alarm that never rang.
     */
    static void fireAlarm(Context ctx, SharedPreferences sp, String key, int kind, int h, int lead, boolean test,
                          long startAt, int posIn) {
        try {
            // re-read the day now: the shift may be gone, or marked إجازة / غياب since the alarm was set
            if (!test && skipAlarm(shifts(ctx, sp, key), kind, h)) return;
            Calendar now = Calendar.getInstance();
            // the shift by its name; the line already carries its start on the clock, and no length is shown (C-7, rule 1)
            String shiftName = Loc.s(R.string.s249) + MainActivity.KIND_NAME[kind];
            String title = Loc.f(R.string.pre_lead_title, leadWord(lead));
            String text = Loc.f(R.string.k69, shiftName, hname(ctx, sp, h), whenWord(now, key),
                    hourWord(ShiftStore.START_MIN[kind]));
            // each alert in the list has its own notification id, or the second one replaces the first one's card
            int pos = Math.max(0, Math.min(posIn, DataLayer.MAX_LEADS - 1));
            if (test) pos = DataLayer.MAX_LEADS - 1;   // the test's own notification id, apart from any real alert's
            // the card's id is the code its alarm was booked with, from the same function: the old formula here was a
            // second copy of the booking rule, and the two drifted apart the day the code changed (item 5)
            // the same id goes to the screen: a zero here left the card of every real alert stuck in the shade after
            // «وقف», because the screen had no card to let go
            int id = test ? TEST_CODE : preCode(startAt, kind, h, pos);
            ringAlarm(ctx, id, title, text);
        } catch (Throwable ignored) {}
    }

    /**
     * The card once the sound has stopped: the same card, on the same id and channel, no longer holding the shade and
     * no longer asking for the screen. Only-alert-once is what keeps it from ringing a second time as it is posted.
     */
    static void letTheCardGo(Context ctx, int id, String title, String text) {
        if (id == 0) return;
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            PendingIntent stop = PendingIntent.getBroadcast(ctx, id,
                    new Intent(ctx, Reminder.class).setAction(ACT_STOP).putExtra("id", id),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            // only the ring screen calls this, and the screen was the sound: the card goes back on the silent channel
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = alarmChannelObject(true, Loc.s(R.string.k70));
                nm.createNotificationChannel(ch);
                b = new Notification.Builder(ctx, ch.getId());
            } else b = new Notification.Builder(ctx);
            b.setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(title).setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setOngoing(false).setAutoCancel(true).setOnlyAlertOnce(true)
                    .setContentIntent(PendingIntent.getActivity(ctx, id,
                            new Intent(ctx, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                    .addAction(0, Loc.s(R.string.alarm_stop), stop);
            nm.notify(id, b.build());
        } catch (Throwable ignored) {}
    }

    /** The alarm stream, at the sonification volume the phone keeps for alarms. */
    static android.media.AudioAttributes alarmAudio() {
        return new android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    }

    static String whenWord(Calendar now, String key) {
        if (key.equals(MainActivity.key(now))) return Loc.s(R.string.s243);
        Calendar t = (Calendar) now.clone(); t.add(Calendar.DAY_OF_MONTH, 1);
        if (key.equals(MainActivity.key(t))) return Loc.s(R.string.s244);
        return key;
    }

    /** "8 صباحا" / "8:30 مساء" for a shift start in minutes past midnight. */
    static String hourWord(int startMin) {
        if (startMin == 8 * 60) return Loc.s(R.string.s245);
        if (startMin == 14 * 60) return Loc.s(R.string.s246);
        if (startMin == 20 * 60) return Loc.s(R.string.s247);
        return ShiftWidget.clockMin(startMin);   // a start time he changed in Settings
    }

    /**
     * True when an alarm must stay silent: the shift is gone from that day, or it was marked إجازة / غياب
     * after the alarm was set. The alarm is booked up to 12 hours ahead, so the day can change in between.
     */
    static boolean skipAlarm(List<int[]> day, int kind, int h) {
        int[] found = null;
        for (int[] x : day) if (x[0] == kind && x[1] == h) found = x;
        if (found == null) return true;
        return found.length > 2 && ShiftStore.noWork(found[2]);
    }

    /** Everything a fresh install, a reboot, an update or a clock change needs re-booked. Each step stands alone. */
    /**
     * Exact alarms can be granted or taken away while the app is closed, and every alarm booked before that stays
     * inexact. This remembers what the phone last said and re-books the lot when the answer changes.
     */
    static boolean rebookIfExactChanged(Context ctx, SharedPreferences sp) {
        boolean now = exactOk(ctx);
        if (!sp.contains("exactWas")) { sp.edit().putBoolean("exactWas", now).apply(); return false; }
        if (sp.getBoolean("exactWas", now) == now) return false;
        // the answer is only remembered once the alarms were actually booked again: a pass that threw must be
        // retried on the next open instead of leaving the app believing the whole set is already exact
        boolean booked = true;
        try { refreshAll(ctx); } catch (Throwable t) { booked = false; }
        if (booked) sp.edit().putBoolean("exactWas", now).apply();
        return true;
    }

    static void refreshAll(Context ctx) {
        SharedPreferences sp = sp(ctx);
        try { MainActivity.applyTimes(sp); } catch (Throwable ignored) {}
        try { schedule(ctx, sp.getBoolean("remind", false)); } catch (Throwable ignored) {}
        try { scheduleDaily(ctx); } catch (Throwable ignored) {}
        try { scheduleMidnight(ctx); } catch (Throwable ignored) {}
        try { scheduleSync(ctx); } catch (Throwable ignored) {}
        try { schedulePrayers(ctx); } catch (Throwable ignored) {}
        try { rescheduleAll(ctx); } catch (Throwable ignored) {}
        try { scheduleAsk(ctx); } catch (Throwable ignored) {}
        NapAlarm.schedule(ctx);
        try { ShiftWidget.refresh(ctx); } catch (Throwable ignored) {}
    }

    /**
     * Runs the work of a receiver off its thread, with the phone held awake and the broadcast held open until it is
     * done. A receiver that returns while a thread is still working loses both: the process may sleep or be killed.
     */
    /**
     * The thread the last background job was started on. A test waits on it with awaitLast() instead of sleeping for
     * a while and hoping: the receiver's work is off the main thread, and a test that asserts what it wrote has to
     * wait for the same thing the app does. Nothing in the app reads this, and the app never waits on anything here.
     */
    static volatile Thread lastWorker;

    /** Waits for the last background job to finish. For tests: the app has no reason to block on its own work. */
    static void awaitLast() {
        Thread t = lastWorker;
        if (t == null || t == Thread.currentThread()) return;
        try { t.join(10000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }

    static void inBackground(final BroadcastReceiver r, final Context ctx, final Runnable work, long ms, String name) {
        final PendingResult pr = r.goAsync();
        final Context app = ctx.getApplicationContext();
        final PowerManager.WakeLock wl = wake(app, ms);
        Thread worker = new Thread(() -> {
            try { work.run(); } catch (Throwable ignored) {}
            finally {
                if (wl != null) try { wl.release(); } catch (Throwable ignored) {}
                try { pr.finish(); } catch (Throwable ignored) {}
            }
        }, name);
        lastWorker = worker;
        worker.start();
    }

    @Override
    public void onReceive(final Context ctx, Intent in) {
        CrashLog.install(ctx);
        Loc.attach(ctx);   // reminders fire in their own process too
        String a = in.getAction();
        // the test alert is booked and delivered like a prayer alert, and says nothing about the roster
        if (ACT_STOP.equals(a)) {
            // the ring's own stop: silence the screen if it is up, and take the card down with it
            AlarmActivity.stopIfRinging(in.getIntExtra("id", 0));
            try {
                NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                if (nm != null) nm.cancel(in.getIntExtra("id", 0));
            } catch (Throwable ignored) {}
            return;
        }
        if (ACT_TEST.equals(a)) {
            notifyMsg(ctx, "prayer", Loc.s(R.string.ch_prayer), 991, Loc.s(R.string.pray_test_title),
                    Loc.s(R.string.pray_test_body), false);
            return;
        }
        // booked by a start that no unlock had followed yet. It rings whether or not he has unlocked since: the full
        // set is booked over the same ids, so one card is all he can get
        if (RingMirror.ACT.equals(a)) {
            final Intent ring = new Intent(in);
            inBackground(this, ctx, () -> RingMirror.arrive(ctx, ring), WAKE_MS, "ring-locked");
            return;
        }
        // Before the first unlock after a restart, only the device-protected copy can be read: the app's own
        // preferences throw. The prayer alerts are the ones that must still work then, so they are booked from that
        // copy and a prayer alarm that fires on a locked phone still rings. Everything else waits for the unlock,
        // which delivers BOOT_COMPLETED and books the whole set from the full store.
        if (PrayerMirror.locked(ctx)) {
            final SharedPreferences dp = PrayerMirror.dp(ctx);
            if (dp == null) return;
            if (Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(a) || Intent.ACTION_BOOT_COMPLETED.equals(a)) {
                inBackground(this, ctx, () -> { schedulePrayers(ctx, dp); RingMirror.book(ctx); }, 2 * WAKE_MS, "locked-boot");
                return;
            }
            if (ACT_PRAYER.equals(a)) {
                if (pray(ctx, dp, in)) {
                    inBackground(this, ctx, () -> { try { schedulePrayers(ctx, dp); } catch (Throwable ignored) {} },
                            WAKE_MS, "prayer-late");
                }
            }
            return;
        }
        final SharedPreferences sp = sp(ctx);
        MainActivity.applyTimes(sp);
        // Android 13 tells the app the moment the exact-alarm answer changes, and every alarm booked under the
        // old answer is still inexact. This goes through the same compare-and-rebook the app uses on open, so
        // the remembered answer is updated here instead of going stale until the next time he opens the app.
        if (android.app.AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(a)) {
            inBackground(this, ctx, () -> rebookIfExactChanged(ctx, sp(ctx)), 2 * WAKE_MS, "exact");
            return;
        }
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)
                || Intent.ACTION_TIME_CHANGED.equals(a) || Intent.ACTION_TIMEZONE_CHANGED.equals(a)
                || Intent.ACTION_LOCALE_CHANGED.equals(a)) {
            inBackground(this, ctx, () -> refreshAll(ctx), 2 * WAKE_MS, "reschedule");
            return;
        }
        if (ACT_MIDNIGHT.equals(a)) {
            inBackground(this, ctx, () -> {
                try { ShiftWidget.refresh(ctx); } catch (Throwable ignored) {}
                try { schedulePrayers(ctx); } catch (Throwable ignored) {}
                try { scheduleMidnight(ctx); } catch (Throwable ignored) {}
            }, WAKE_MS, "midnight");
            return;
        }
        if (AzkarNotif.ACT.equals(a)) {
            // the adhkar reminder: show the dhikr that is due, move the one cursor on, and book the next days again
            final int slot = in.getIntExtra("slot", AzkarTimes.MORNING);
            inBackground(this, ctx, () -> {
                try { AzkarNotif.post(ctx, sp(ctx), slot); } catch (Throwable ignored) {}
            }, WAKE_MS, "azkar");
            return;
        }
        if (ACT_SYNC.equals(a)) {
            inBackground(this, ctx, () -> {
                try { Sync.run(ctx); } catch (Throwable ignored) {}
                try { scheduleSync(ctx); } catch (Throwable ignored) {}
            }, 3 * WAKE_MS, "sync");
            return;
        }
        if (ACT_PRAYER.equals(a)) {
            if (pray(ctx, sp, in)) {
                inBackground(this, ctx, () -> { try { schedulePrayers(ctx, sp); } catch (Throwable ignored) {} },
                        WAKE_MS, "prayer-late");
            }
            return;
        }
        if (ACT_ASK.equals(a)) {
            final String key = in.getStringExtra("k");
            if (key == null) return;
            // the switch is read when the alarm fires, not only when it was booked: an alarm booked while the
            // question was on used to ask anyway after he turned it off (Claude's finding 10)
            if (!sp.getBoolean("askShift", true)) return;
            final int kind = in.getIntExtra("kind", 0), h = in.getIntExtra("h", 0);
            // the day is read and the card posted off the receiver's main thread, like every other action here: a
            // cold start or a locked database on the main thread is an ANR, and an ANR here is an alert that never
            // arrived
            inBackground(this, ctx, () -> {
                // re-read the day: the shift may be gone, or already answered since the alarm was booked
                int mark = -1;
                boolean answered = false;
                for (int[] x : shifts(ctx, sp, key)) if (x[0] == kind && x[1] == h) {
                    mark = x.length > 2 ? x[2] : 0;
                    answered = ShiftStore.answered(x);
                }
                // an answer with no mark on it is still an answer (reviewer M11)
                if (mark != 0 || answered) return;
                notifyAsk(ctx, key, kind, h);
            }, WAKE_MS, "ask");
            return;
        }
        if (NapAlarm.ACT_ASK.equals(a) || NapAlarm.ACT_SET.equals(a) || NapAlarm.ACT_WAKE.equals(a)) {
            final Intent nap = new Intent(in);
            inBackground(this, ctx, () -> NapAlarm.arrive(ctx, nap), WAKE_MS, "nap");
            return;
        }
        if (ACT_MARK.equals(a)) {
            final String key = in.getStringExtra("k");
            if (key == null) return;
            final int kind = in.getIntExtra("kind", 0), h = in.getIntExtra("h", 0), bit = in.getIntExtra("bit", 0);
            // the answer is written off the receiver's main thread: this is a write, and a write cut short by an ANR
            // is an answer he gave that the roster never heard
            inBackground(this, ctx, () -> {
                markShift(ctx, key, kind, h, bit);
                try {
                    NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) nm.cancel(askId(key, kind, h));
                } catch (Throwable ignored) {}
            }, WAKE_MS, "mark");
            return;
        }
        if (ACT_PRE.equals(a)) {
            final String key = in.getStringExtra("k");
            final int kind = in.getIntExtra("kind", 0), h = in.getIntExtra("h", 0), lead = in.getIntExtra("lead", 0);
            // the test alert is the real thing arriving: it skips the two checks that read his days, because there is
            // no shift behind it, and it says nothing about the roster he keeps
            final boolean test = in.getBooleanExtra("test", false);
            if (key == null) return;
            // the alarm carries the lead it was booked with, and it fires only while an alert is still set: the one
            // setting replaced the two switches, so there is nothing else to answer to
            if (!test && a_leadList(sp).length == 0) return;
            // the day is read and the card posted off the receiver's main thread: this is the path that reads the
            // roster, and an ANR on the main thread is the alarm that never rang
            final long startAt = in.getLongExtra("start", 0L);
            final int posIn = in.getIntExtra("pos", 0);
            inBackground(this, ctx, () -> fireAlarm(ctx, sp, key, kind, h, lead, test, startAt, posIn), WAKE_MS, "alarm");
            return;
        }
        if (ACT_DAILY.equals(a)) {
            inBackground(this, ctx, () -> {
                try { rescheduleAll(ctx); } catch (Throwable ignored) {}
        try { scheduleAsk(ctx); } catch (Throwable ignored) {}
                NapAlarm.schedule(ctx);
                try {
                    if (ExportLayer.autoBackupDue(sp) && !ExportLayer.writeAutoBackup(ctx, sp))
                        notifyMsg(ctx, "pre", Loc.s(R.string.k70), 91, Loc.s(R.string.auto_fail), Loc.s(R.string.auto_fail_hint), false);
                } catch (Throwable ignored) {}
                try { ShiftWidget.refresh(ctx); } catch (Throwable ignored) {}
                // the wishes-submission reminder is gone (his words, 23 Dec): the app no longer posts it on the day
                // he used to pick. The wishes roster itself is untouched - only this notification went
                // the daily pass tops the prayer alarms up as well: a night the midnight alarm missed is not a day
                // without a Fajr
                try { schedulePrayers(ctx); } catch (Throwable ignored) {}
                try { scheduleDaily(ctx); } catch (Throwable ignored) {}
            }, WAKE_MS, "daily");
            return;
        }
        // Everything below is the evening reminder: tomorrow's shifts, then tomorrow's alarm. It used to run for
        // any action that reached it, so an action that is not ours booked the reminder and could post it.
        if (!ACT_REMIND.equals(a)) return;
        if (!sp.getBoolean("remind", false)) return;
        // this alarm is a one-shot: book tomorrow's before doing anything that could return early
        schedule(ctx, true);
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 1);
        List<int[]> l = shifts(ctx, sp, MainActivity.key(t));
        StringBuilder sb = new StringBuilder();
        boolean work = false;
        for (int[] x : l) {
            // a shift he took as leave or was absent for is not a shift he is going to, and this reminder rang for
            // it: the pre-shift alert has always skipped those, and this one now matches it
            if (!MainActivity.off(x[0]) && x.length > 2 && ShiftStore.noWork(x[2])) continue;
            if (sb.length() > 0) sb.append(" + ");
            if (MainActivity.off(x[0])) sb.append(MainActivity.KIND_NAME[x[0]]);
            else { work = true; sb.append(MainActivity.KIND_NAME[x[0]]).append(" - ").append(hname(ctx, sp, x[1])); }
        }
        if (!work) return;
        notifyMsg(ctx, "remind", Loc.s(R.string.k74), 77, Loc.s(R.string.k75), sb.toString(), false);
    }
}
