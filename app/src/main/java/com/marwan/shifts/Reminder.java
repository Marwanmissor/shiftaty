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
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class Reminder extends BroadcastReceiver {
    static final String ACT_REMIND = "com.marwan.shifts.REMIND", ACT_PRE = "com.marwan.shifts.PRE", ACT_DAILY = "com.marwan.shifts.DAILY", ACT_MIDNIGHT = "com.marwan.shifts.MIDNIGHT";
    static final String ACT_PRAYER = "com.marwan.shifts.PRAYER", ACT_SYNC = "com.marwan.shifts.SYNC";
    /** The codes of the prayer alarms currently booked, so the next pass can clear the old ones. */
    static final String PRAY_CODES = "pray_codes";
    /** Half an hour before the prayer, which is the pre-adhan reminder. */
    static final long PRAY_PRE_MS = 30 * 60 * 1000L;

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("shifts", Context.MODE_PRIVATE); }

    static String hname(SharedPreferences sp, int h) {
        String n = sp.getString("h" + h, "");
        return n.trim().length() > 0 ? n : Loc.s(R.string.s18) + MainActivity.ar(h + 1);
    }

    static List<int[]> shifts(Context ctx, SharedPreferences sp, String key) {
        try { return ShiftStore.parse(RosterDb.get(ctx).getDay("d", key), ShiftStore.activeOf(sp.getString("hids", "0"))); }
        catch (Exception e) { return new ArrayList<>(); }
    }

    /** Shifts for `days` days starting at `from` with a single query. Never throws. */
    static java.util.Map<String, List<int[]>> shiftsMap(Context ctx, SharedPreferences sp, Calendar from, int days) {
        java.util.Map<String, List<int[]>> r = new java.util.HashMap<>();
        try {
            Calendar to = (Calendar) from.clone(); to.add(Calendar.DAY_OF_MONTH, days - 1);
            boolean[] act = ShiftStore.activeOf(sp.getString("hids", "0"));
            for (java.util.Map.Entry<String, String> e : RosterDb.get(ctx).getDays("d", MainActivity.key(from), MainActivity.key(to)).entrySet()) r.put(e.getKey(), ShiftStore.parse(e.getValue(), act));
        } catch (Exception ignored) {}
        return r;
    }

    static PendingIntent pi(Context ctx, int code, Intent in, int flags) {
        return PendingIntent.getBroadcast(ctx, code, in, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context ctx, boolean on) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pi(ctx, 7, new Intent(ctx, Reminder.class).setAction(ACT_REMIND), PendingIntent.FLAG_UPDATE_CURRENT);
        am.cancel(pi);
        if (!on) return;
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 20); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
        if (c.getTimeInMillis() < System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
    }

    static void scheduleDaily(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pi(ctx, 9, new Intent(ctx, Reminder.class).setAction(ACT_DAILY), PendingIntent.FLAG_UPDATE_CURRENT);
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 10); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
        if (c.getTimeInMillis() < System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
    }

    // refresh the widget a few minutes after midnight so "today" rolls over
    static void scheduleMidnight(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pi(ctx, 11, new Intent(ctx, Reminder.class).setAction(ACT_MIDNIGHT), PendingIntent.FLAG_UPDATE_CURRENT);
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 5); c.set(Calendar.SECOND, 0);
        if (c.getTimeInMillis() < System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1);
        am.setInexactRepeating(AlarmManager.RTC, c.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
    }

    // reminders 12h before each upcoming shift (next 9 days)
    static synchronized void rescheduleAll(Context ctx) {
        try {
            SharedPreferences sp = sp(ctx);
            MainActivity.applyTimes(sp);   // start times he edited in Settings
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            for (String s : sp.getString("pre_codes", "").split(",")) {
                if (s.length() == 0) continue;
                try {
                    PendingIntent old = pi(ctx, Integer.parseInt(s), new Intent(ctx, Reminder.class).setAction(ACT_PRE), PendingIntent.FLAG_NO_CREATE);
                    if (old != null) { am.cancel(old); old.cancel(); }
                } catch (Exception ignored) {}
            }
            StringBuilder codes = new StringBuilder();
            if (sp.getBoolean("remindPre", false)) {
                long now = System.currentTimeMillis();
                Calendar c = Calendar.getInstance();
                c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
                int count = 0;
                java.util.Map<String, List<int[]>> map = shiftsMap(ctx, sp, c, 9);
                for (int day = 0; day < 9 && count < 90; day++, c.add(Calendar.DAY_OF_MONTH, 1)) {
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
                        int dayIdx = (int) (c.getTimeInMillis() / 86400000L % 100000);
                        for (int off : new int[]{12, 1}) {
                            if (off == 1 && !sp.getBoolean("remind1h", true)) continue;
                            long t = start - off * 3600000L;
                            if (t <= now) continue;
                            int code = dayIdx * 1000 + x[0] * 100 + x[1] * 10 + (off == 12 ? 1 : 2);
                            Intent in = new Intent(ctx, Reminder.class).setAction(ACT_PRE)
                                .putExtra("k", key).putExtra("kind", x[0]).putExtra("h", x[1]).putExtra("off", off).putExtra("start", start);
                            PendingIntent p = pi(ctx, code, in, PendingIntent.FLAG_UPDATE_CURRENT);
                            if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
                            else am.set(AlarmManager.RTC_WAKEUP, t, p);
                            if (codes.length() > 0) codes.append(',');
                            codes.append(code);
                            count++;
                        }
                    }
                }
            }
            sp.edit().putString("pre_codes", codes.toString()).apply();
        } catch (Exception ignored) {}
    }

    // ---- prayer alerts: five a day, each one its own switch, fired at the time the source gave ----
    static boolean prayOn(SharedPreferences sp, int i) { return sp.getBoolean("prayOn" + i, true); }
    static boolean prayPre(SharedPreferences sp, int i) { return sp.getBoolean("prayPre" + i, false); }

    /**
     * Books the next two days of prayer alerts from the stored times. A prayer whose time has already gone today is
     * skipped, so this is safe to call as often as anything changes.
     */
    static synchronized void schedulePrayers(Context ctx) {
        try {
            SharedPreferences sp = sp(ctx);
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            for (String c : sp.getString(PRAY_CODES, "").split(",")) {
                if (c.length() == 0) continue;
                try {
                    PendingIntent old = pi(ctx, Integer.parseInt(c), new Intent(ctx, Reminder.class).setAction(ACT_PRAYER), PendingIntent.FLAG_NO_CREATE);
                    if (old != null) { am.cancel(old); old.cancel(); }
                } catch (Exception ignored) {}
            }
            StringBuilder codes = new StringBuilder();
            if (!sp.getBoolean("prayOn", true)) { sp.edit().putString(PRAY_CODES, "").apply(); return; }
            java.util.Map<String, String[]> cache = PrayerCache.days(sp);
            long now = System.currentTimeMillis();
            Calendar day = Calendar.getInstance();
            day.set(Calendar.HOUR_OF_DAY, 0); day.set(Calendar.MINUTE, 0); day.set(Calendar.SECOND, 0); day.set(Calendar.MILLISECOND, 0);
            for (int d = 0; d < 2; d++, day.add(Calendar.DAY_OF_MONTH, 1)) {
                String key = PrayerCache.key(day);
                String[] t = cache.get(key);
                if (t == null) continue;
                for (int i = 0; i < t.length; i++) {
                    if (!prayOn(sp, i)) continue;
                    int m = Prayer.min(t[i]);
                    if (m < 0) continue;
                    long at = day.getTimeInMillis() + m * 60000L;
                    Intent in = new Intent(ctx, Reminder.class).setAction(ACT_PRAYER).putExtra("idx", i).putExtra("day", key);
                    if (at > now) {
                        int code = 3000 + d * 20 + i * 2;
                        PendingIntent p = pi(ctx, code, new Intent(in).putExtra("pre", false), PendingIntent.FLAG_UPDATE_CURRENT);
                        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                        else am.set(AlarmManager.RTC_WAKEUP, at, p);
                        if (codes.length() > 0) codes.append(',');
                        codes.append(code);
                    }
                    if (prayPre(sp, i) && at - PRAY_PRE_MS > now) {
                        int code = 3001 + d * 20 + i * 2;
                        PendingIntent p = pi(ctx, code, new Intent(in).putExtra("pre", true), PendingIntent.FLAG_UPDATE_CURRENT);
                        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at - PRAY_PRE_MS, p);
                        else am.set(AlarmManager.RTC_WAKEUP, at - PRAY_PRE_MS, p);
                        if (codes.length() > 0) codes.append(',');
                        codes.append(code);
                    }
                }
            }
            sp.edit().putString(PRAY_CODES, codes.toString()).apply();
        } catch (Exception ignored) {}
    }

    /** The twice a day trip to the network, morning and evening. */
    static void scheduleSync(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        for (int k = 0; k < Sync.HOURS.length; k++) {
            PendingIntent pi = pi(ctx, 12 + k, new Intent(ctx, Reminder.class).setAction(ACT_SYNC), PendingIntent.FLAG_UPDATE_CURRENT);
            am.cancel(pi);
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, Sync.HOURS[k]); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0);
            if (c.getTimeInMillis() <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1);
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pi);
        }
    }

    static void notifyPrayer(Context ctx, int idx, boolean pre, String time) {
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

    static void notifyMsg(Context ctx, String chan, String chanName, int id, String title, String text, boolean openReq) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(chan, chanName, NotificationManager.IMPORTANCE_HIGH));
            b = new Notification.Builder(ctx, chan);
        } else b = new Notification.Builder(ctx);
        Intent open = new Intent(ctx, MainActivity.class).putExtra("req", openReq);
        PendingIntent po = PendingIntent.getActivity(ctx, 100 + id % 1000, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(po);
        nm.notify(id, b.build());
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

    @Override
    public void onReceive(Context ctx, Intent in) {
        Loc.attach(ctx);   // reminders fire in their own process too
        SharedPreferences sp = sp(ctx);
        MainActivity.applyTimes(sp);
        String a = in.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a)) {
            schedule(ctx, sp.getBoolean("remind", false));
            scheduleDaily(ctx);
            scheduleMidnight(ctx);
            scheduleSync(ctx);
            schedulePrayers(ctx);
            rescheduleAll(ctx);
            ShiftWidget.refresh(ctx);
            return;
        }
        if (ACT_MIDNIGHT.equals(a)) { ShiftWidget.refresh(ctx); schedulePrayers(ctx); return; }
        if (ACT_SYNC.equals(a)) {
            new Thread(() -> { try { Sync.run(ctx); } catch (Throwable ignored) {} }, "sync").start();
            return;
        }
        if (ACT_PRAYER.equals(a)) {
            int idx = in.getIntExtra("idx", -1);
            boolean pre = in.getBooleanExtra("pre", false);
            if (idx < 0 || idx > 4 || !sp.getBoolean("prayOn", true) || !prayOn(sp, idx)) return;
            if (pre && !prayPre(sp, idx)) return;
            String[] t = PrayerCache.day(sp, in.getStringExtra("day"));
            if (t == null || idx >= t.length) return;
            notifyPrayer(ctx, idx, pre, t[idx]);
            return;
        }
        if (ACT_PRE.equals(a)) {
            String key = in.getStringExtra("k");
            int kind = in.getIntExtra("kind", 0), h = in.getIntExtra("h", 0), off = in.getIntExtra("off", 12);
            if (key == null || !sp.getBoolean("remindPre", false)) return;
            // re-read the day now: the shift may be gone, or marked إجازة / غياب since the alarm was set
            if (skipAlarm(shifts(ctx, sp, key), kind, h)) return;
            Calendar now = Calendar.getInstance();
            String shiftName = kind == 2 ? Loc.s(R.string.s248) : Loc.s(R.string.s249) + MainActivity.KIND_NAME[kind] + " (" + MainActivity.ar(MainActivity.KIND_HOURS[kind]) + Loc.s(R.string.s250);
            String title = off == 12 ? Loc.s(R.string.s251) : Loc.s(R.string.pre_1h);
            String text =Loc.f(R.string.k69, shiftName, hname(sp, h), whenWord(now, key), hourWord(ShiftStore.START_MIN[kind]));
            notifyMsg(ctx, "pre",Loc.s(R.string.k70), (int) (in.getLongExtra("start", 0L) / 3600000L % 200000L) * 100 + h * 10 + 1, title, text, false);
            return;
        }
        if (ACT_DAILY.equals(a)) {
            rescheduleAll(ctx);
            if (ExportLayer.autoBackupDue(sp) && !ExportLayer.writeAutoBackup(ctx, sp))
                notifyMsg(ctx, "pre",Loc.s(R.string.k70), 91,Loc.s(R.string.auto_fail),Loc.s(R.string.auto_fail_hint), false);
            ShiftWidget.refresh(ctx);
            Calendar c = Calendar.getInstance();
            if (sp.getBoolean("remindReq", false) && c.get(Calendar.DAY_OF_MONTH) == sp.getInt("reqDay", 15))
                notifyMsg(ctx, "req",Loc.s(R.string.k71), 55,Loc.s(R.string.k72),Loc.s(R.string.k73), true);
            return;
        }
        if (!sp.getBoolean("remind", false)) return;
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 1);
        List<int[]> l = shifts(ctx, sp, MainActivity.key(t));
        StringBuilder sb = new StringBuilder();
        boolean work = false;
        for (int[] x : l) {
            if (sb.length() > 0) sb.append(" + ");
            if (MainActivity.off(x[0])) sb.append(MainActivity.KIND_NAME[x[0]]);
            else { work = true; sb.append(MainActivity.KIND_NAME[x[0]]).append(" - ").append(hname(sp, x[1])); }
        }
        if (!work) return;
        notifyMsg(ctx, "remind",Loc.s(R.string.k74), 77,Loc.s(R.string.k75), sb.toString(), false);
    }
}
