package com.marwan.shifts;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The shift alerts and the rest alarm, kept a second time where a phone that restarted and was not unlocked can read
 * them. A phone that restarts at two in the morning while he sleeps through his rest would otherwise reach three with
 * nothing booked.
 *
 * That store is readable before the unlock, so it carries no hospital name: a time, an id and a general sentence. The
 * ids are the ones the full booking uses, so after the unlock the real alert replaces this one and never doubles it.
 */
final class RingMirror {
    private RingMirror() {}

    static final String NAME = "shifts_rings", ACT = BuildConfig.APPLICATION_ID + ".RINGLOCKED";
    static final String PRE = "pre", NAP = "nap";
    private static final String K_BOOKED = "booked";
    private static final int MAX = 40;

    static void add(JSONArray rows, long at, int id, String title, String text) {
        if (rows.length() >= MAX) return;
        try { rows.put(new JSONObject().put("at", at).put("id", id).put("t", title).put("b", text)); } catch (Exception ignored) {}
    }

    /** One part's alarms as they stand now. Committed, because the restart it exists for can come next. */
    static synchronized void save(Context ctx, String part, JSONArray rows) {
        SharedPreferences d = PrayerMirror.dp(ctx, NAME);
        if (d == null) return;
        try {
            // the phone is open again: what the locked start booked gives way to the full set
            if (d.getBoolean(K_BOOKED, false)) {
                for (String p : new String[]{PRE, NAP}) each(d, p, r -> {
                    PendingIntent old = Reminder.pi(ctx, r.getInt("id"), new Intent(ctx, Reminder.class).setAction(ACT), PendingIntent.FLAG_NO_CREATE);
                    AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
                    if (old != null && am != null) { am.cancel(old); old.cancel(); }
                });
            }
            String now = rows.toString();
            if (now.equals(d.getString(part, "")) && !d.getBoolean(K_BOOKED, false)) return;
            d.edit().putString(part, now).putBoolean(K_BOOKED, false).commit();
        } catch (Throwable ignored) {}
    }

    /** Books what is still ahead, from this copy alone: called on a start that no unlock has followed yet. */
    static synchronized void book(Context ctx) {
        SharedPreferences d = PrayerMirror.dp(ctx, NAME);
        if (d == null) return;
        d.edit().putBoolean(K_BOOKED, true).commit();
        for (String p : new String[]{PRE, NAP}) each(d, p, r -> {
            if (r.getLong("at") <= PeriodAgg.now()) return;
            Intent in = new Intent(ctx, Reminder.class).setAction(ACT).putExtra("id", r.getInt("id"))
                    .putExtra("title", r.getString("t")).putExtra("text", r.getString("b"));
            Reminder.setAt(ctx, r.getLong("at"), Reminder.pi(ctx, r.getInt("id"), in, PendingIntent.FLAG_UPDATE_CURRENT));
        });
    }

    /** It rings from the card: the ring screen reads the app's own settings, which are shut until the unlock. */
    static void arrive(Context ctx, Intent in) {
        Reminder.postAlarm(ctx, in.getIntExtra("id", 0), in.getStringExtra("title"), in.getStringExtra("text"), null, false, true);
    }

    private interface Row { void on(JSONObject r) throws Exception; }

    private static void each(SharedPreferences d, String part, Row f) {
        JSONArray a;
        try { a = new JSONArray(d.getString(part, "[]")); } catch (Exception e) { return; }
        for (int i = 0; i < a.length(); i++) try { f.on(a.getJSONObject(i)); } catch (Throwable ignored) {}
    }
}
