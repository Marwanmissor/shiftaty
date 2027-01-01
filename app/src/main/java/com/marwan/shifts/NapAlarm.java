package com.marwan.shifts;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * «التشفيت»: the three hours of rest inside a night, twelve to three or three to six. On a shift that runs through the
 * night and carries no answer yet, the phone asks which half is his, and the answer books the alarm that wakes him at
 * the end of it. The alarm is the shift alert's own ring: the alarm stream, over the lock screen, until he stops it.
 *
 * The half he picks is the nap the shift's own entry already carries, so the day sheet, the notification and Today all
 * write one value, and moving it in any of them moves the alarm.
 */
final class NapAlarm {
    private NapAlarm() {}

    static final String ACT_ASK = BuildConfig.APPLICATION_ID + ".NAPASK", ACT_SET = BuildConfig.APPLICATION_ID + ".NAPSET",
            ACT_WAKE = BuildConfig.APPLICATION_ID + ".NAPWAKE";
    /** The one switch, in the alerts page: the question and the alarm together. */
    static final String K_ON = "napAlarm";
    private static final String K_ASK = "nap_ask_codes", K_WAKE = "nap_wake_codes", K_ASKED = "nap_asked";
    /** Half past eight: the handover is over and the night has not been divided yet. */
    static final int ASK_MIN = 20 * 60 + 30;
    /** A wake-up held back longer than this is no longer a wake-up. */
    private static final long STALE_MS = 60 * 60000L;

    static boolean on(SharedPreferences sp) { return sp.getBoolean(K_ON, true); }

    /** A shift that has a rest to ask about: it runs through the night and he is working it. */
    static boolean has(int[] s) {
        return s != null && ShiftStore.napAllowed(s[0]) && fits(s[0], 0) && !ShiftStore.noWork(s.length > 2 ? s[2] : 0);
    }

    /** Whether this half is over before the shift is: a shift he moved to end at one has no rest in it. */
    static boolean fits(int kind, int nap) {
        return ShiftStore.END_MIN[kind] >= ShiftStore.napStartMin(nap) + ShiftStore.NAP_HOURS * 60;
    }

    /** The moment the rest ends, by the clock on the wall: three or six on the morning after the shift's own day. */
    static long wakeAt(Calendar day, int nap) {
        return wall(day, ShiftStore.napStartMin(nap) + ShiftStore.NAP_HOURS * 60);
    }

    static long askAt(Calendar day) { return wall(day, ASK_MIN); }

    /** Minutes past the day's midnight as the clock reads them, so the night the clocks change still wakes him at three. */
    private static long wall(Calendar day, int min) {
        Calendar c = (Calendar) day.clone();
        c.add(Calendar.DAY_OF_MONTH, min / 1440);
        c.set(Calendar.HOUR_OF_DAY, min % 1440 / 60);
        c.set(Calendar.MINUTE, min % 60);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static int askId(String key, int kind, int h) { return Reminder.askId(key, kind, h) + 1000000; }
    static int wakeId(String key, int kind, int h) { return Reminder.askId(key, kind, h) + 2000000; }

    /** True while the choice still means something tonight: from eight in the evening until the last rest is over. */
    static boolean openNow(Calendar day, int[] s, long now) {
        return has(s) && now >= askAt(day) - 30 * 60000L && now < wakeAt(day, 1);
    }

    /** Books the question and the wake-up for last night, tonight and the week ahead, and drops what no longer stands. */
    static synchronized void schedule(Context ctx) {
        try {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            SharedPreferences sp = Reminder.sp(ctx);
            Set<Integer> asks = new HashSet<>(), wakes = new HashSet<>();
            org.json.JSONArray mirror = new org.json.JSONArray();
            if (on(sp)) {
                long now = PeriodAgg.now();
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(now);
                c.add(Calendar.DAY_OF_MONTH, -1);   // at one in the morning the shift he is in belongs to yesterday
                for (int i = 0; i < 9; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
                    String key = MainActivity.key(c);
                    for (int[] s : Reminder.shifts(ctx, sp, key)) {
                        if (!has(s)) continue;
                        int nap = ShiftStore.napOf(s);
                        if (nap >= 0 && !fits(s[0], nap)) continue;
                        long at = nap >= 0 ? wakeAt(c, nap) : askAt(c);
                        if (at <= now) continue;
                        int id = nap >= 0 ? wakeId(key, s[0], s[1]) : askId(key, s[0], s[1]);
                        Intent in = new Intent(ctx, Reminder.class).setAction(nap >= 0 ? ACT_WAKE : ACT_ASK)
                                .putExtra("k", key).putExtra("kind", s[0]).putExtra("h", s[1]).putExtra("nap", nap)
                                .putExtra("at", at);
                        PendingIntent p = Reminder.pi(ctx, id, in, PendingIntent.FLAG_UPDATE_CURRENT);
                        try {
                            // only the wake-up is an alarm he should see armed in the status bar
                            if (nap >= 0) Reminder.setAt(ctx, at, p); else Reminder.setQuiet(ctx, at, p);
                            (nap >= 0 ? wakes : asks).add(id);
                            if (nap >= 0) RingMirror.add(mirror, at, id, Loc.s(R.string.nap_wake_title), Loc.s(R.string.nap_card_title));
                        } catch (Throwable ignored) {}
                    }
                }
            }
            Reminder.cancelBooked(ctx, am, sp.getString(K_ASK, ""), ACT_ASK, asks);
            Reminder.cancelBooked(ctx, am, sp.getString(K_WAKE, ""), ACT_WAKE, wakes);
            sp.edit().putString(K_ASK, csv(asks)).putString(K_WAKE, csv(wakes)).apply();
            RingMirror.save(ctx, RingMirror.NAP, mirror);
        } catch (Throwable t) { android.util.Log.w("shiftaty", "the nap alarm was not booked", t); }
    }

    private static String csv(Set<Integer> s) {
        StringBuilder b = new StringBuilder();
        for (int i : s) b.append(b.length() == 0 ? "" : ",").append(i);
        return b.toString();
    }

    private static int[] find(Context ctx, SharedPreferences sp, String key, int kind, int h) {
        for (int[] s : Reminder.shifts(ctx, sp, key)) if (s[0] == kind && s[1] == h) return s;
        return null;
    }

    /** One of this class's three alarms arriving, already off the receiver's main thread. */
    static void arrive(Context ctx, Intent in) {
        SharedPreferences sp = Reminder.sp(ctx);
        String key = in.getStringExtra("k");
        if (key == null) return;
        int kind = in.getIntExtra("kind", 0), h = in.getIntExtra("h", 0), nap = in.getIntExtra("nap", -1);
        if (ACT_SET.equals(in.getAction())) { answer(ctx, key, kind, h, nap); return; }
        if (!on(sp)) return;
        // the day is read again: the shift can be gone, taken as leave, or moved to the other half since the booking
        int[] s = find(ctx, sp, key, kind, h);
        if (!has(s)) return;
        if (ACT_ASK.equals(in.getAction())) { if (ShiftStore.napOf(s) < 0) ask(ctx, sp, key, kind, h); return; }
        if (ShiftStore.napOf(s) != nap || PeriodAgg.now() - in.getLongExtra("at", 0L) > STALE_MS) return;
        int id = wakeId(key, kind, h);
        String title = Loc.s(R.string.nap_wake_title), text = Loc.f(R.string.nap_wake_text, Reminder.hname(ctx, sp, h));
        Reminder.ringAlarm(ctx, id, title, text);
    }

    /** The question, once a night for a shift: the two halves and «ماليش النهارده». */
    static void ask(Context ctx, SharedPreferences sp, String key, int kind, int h) {
        String tag = key + "_" + kind + "_" + h;
        if (!Reminder.canNotify(ctx) || sp.getString(K_ASKED, "").contains(tag)) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder b = card(ctx, nm, askId(key, kind, h), Loc.s(R.string.nap_ask_title),
                Loc.s(R.string.nap_ask_text));
        int[] naps = {0, 1, -1}, words = {R.string.nap_window_1, R.string.nap_window_2, R.string.nap_not_tonight};
        for (int i = 0; i < 3; i++) {
            if (naps[i] >= 0 && !fits(kind, naps[i])) continue;
            Intent in = new Intent(ctx, Reminder.class).setAction(ACT_SET).putExtra("k", key).putExtra("kind", kind)
                    .putExtra("h", h).putExtra("nap", naps[i]);
            b.addAction(0, Loc.s(words[i]), PendingIntent.getBroadcast(ctx, Reminder.actionCode(key, kind, h, i), in,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        }
        // the last night asked about is the only one that can come again, so one short list is all there is to keep
        String was = sp.getString(K_ASKED, "");
        sp.edit().putString(K_ASKED, (was.contains(key) ? was + "," : "") + tag).apply();
        nm.notify(askId(key, kind, h), b.build());
    }

    private static Notification.Builder card(Context ctx, NotificationManager nm, int id, String title, String text) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("ask", Loc.s(R.string.setup_shift_alerts), NotificationManager.IMPORTANCE_HIGH));
            b = new Notification.Builder(ctx, "ask");
        } else {
            b = new Notification.Builder(ctx);
            b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        }
        return b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setOnlyAlertOnce(true)
                .setContentIntent(PendingIntent.getActivity(ctx, id, new Intent(ctx, MainActivity.class),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }

    /** The tap on the notification: written on the shift, booked, and said back, because he is about to sleep on it. */
    static void answer(Context ctx, String key, int kind, int h, int nap) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        int id = askId(key, kind, h);
        if (nap < 0) { if (nm != null) nm.cancel(id); return; }
        RosterDb.get(ctx).editDay("d", key, raw -> {
            List<int[]> l = ShiftStore.parseAll(raw);
            for (int i = 0; i < l.size(); i++) {
                int[] s = l.get(i);
                if (s[0] == kind && s[1] == h) l.set(i, ShiftStore.withNap(s, nap));
            }
            return ShiftStore.encode(l);
        });
        DataLayer.clearCaches();
        schedule(ctx);
        // said only when it is true: a tap the next morning books nothing
        boolean booked = ("," + Reminder.sp(ctx).getString(K_WAKE, "") + ",").contains("," + wakeId(key, kind, h) + ",");
        if (nm == null) return;
        if (booked) nm.notify(id, card(ctx, nm, id, Loc.s(R.string.nap_card_title), setLine(nap)).build());
        else nm.cancel(id);
    }

    /** «المنبه هيرن الساعة ٣ ص»: the same sentence on the card, the day sheet and Today. */
    static String setLine(int nap) {
        return Loc.f(R.string.nap_set_line, ShiftWidget.clockMin(ShiftStore.napStartMin(nap) + ShiftStore.NAP_HOURS * 60));
    }
}
