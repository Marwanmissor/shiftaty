package com.marwan.shifts;

import android.content.SharedPreferences;
import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONObject;

/**
 * The prayer times the app has actually been given, kept on the phone. The cache holds whole months: the month on
 * screen and the one after it, so a month that starts while the phone is offline still has its times.
 *
 * The times are stored exactly as the source wrote them. Nothing is converted, and a month that was never fetched
 * is never filled in by guessing.
 */
final class PrayerCache {
    private PrayerCache() {}

    static final String K_CACHE = "prayCache", K_MONTH = "prayMonth", K_UPDATED = "prayUpdated", K_CITY = "prayCity";
    /** Cairo, and the one entry the city list has for now: a second city is a new value here, not a migration. */
    static final String CITY = "Cairo", COUNTRY = "Egypt", METHOD = "5";

    /** The whole cache, flattened to day key to the five times. */
    static LinkedHashMap<String, String[]> days(SharedPreferences sp) {
        LinkedHashMap<String, String[]> out = new LinkedHashMap<>();
        String raw = sp.getString(K_CACHE, "");
        if (raw == null || raw.length() == 0) return out;
        try {
            JSONObject root = new JSONObject(raw);
            java.util.Iterator<String> months = root.keys();
            while (months.hasNext()) {
                String m = months.next();
                JSONObject month = root.optJSONObject(m);
                if (month == null) continue;
                java.util.Iterator<String> ds = month.keys();
                while (ds.hasNext()) {
                    String d = ds.next();
                    org.json.JSONArray a = month.optJSONArray(d);
                    if (a == null || a.length() != Prayer.KEY.length) continue;
                    String[] v = new String[Prayer.KEY.length];
                    for (int i = 0; i < v.length; i++) v[i] = a.optString(i, "");
                    if (Prayer.min(v[0]) >= 0) out.put(d, v);
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    /** One day's five times, or null when that day was never fetched. */
    static String[] day(SharedPreferences sp, String dayKey) {
        if (dayKey == null) return null;
        return days(sp).get(dayKey);
    }

    /** Writes one month in, dropping any month that is neither this one nor the next. */
    static void save(SharedPreferences sp, String month, LinkedHashMap<String, String[]> fresh) {
        if (month == null || fresh == null || fresh.isEmpty()) return;
        String next = PatternLearn.addMonths(month + "-01", 1).substring(0, 7);
        LinkedHashMap<String, String[]> keep = days(sp);
        try {
            JSONObject root = new JSONObject();
            JSONObject m = new JSONObject();
            for (Map.Entry<String, String[]> e : fresh.entrySet()) {
                org.json.JSONArray a = new org.json.JSONArray();
                for (String t : e.getValue()) a.put(t);
                m.put(e.getKey(), a);
            }
            root.put(month, m);
            // the month after it, if it was already fetched, stays: a month starting offline still has times
            for (Map.Entry<String, String[]> e : keep.entrySet()) {
                String mk = Prayer.monthOf(e.getKey());
                if (!mk.equals(next)) continue;
                JSONObject other = root.optJSONObject(next);
                if (other == null) { other = new JSONObject(); root.put(next, other); }
                org.json.JSONArray a = new org.json.JSONArray();
                for (String t : e.getValue()) a.put(t);
                other.put(e.getKey(), a);
            }
            sp.edit().putString(K_CACHE, root.toString()).putString(K_MONTH, month)
              .putString(K_UPDATED, monthDay()).apply();
        } catch (Throwable ignored) {}
    }

    /** "9 ديسمبر": the day the times were last written. */
    static String monthDay() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return c.get(java.util.Calendar.DAY_OF_MONTH) + "-" + (c.get(java.util.Calendar.MONTH) + 1) + "-" + c.get(java.util.Calendar.YEAR);
    }

    /** The month the cache was last filled for, "2026-12", or "" when it never was. */
    static String month(SharedPreferences sp) { return sp.getString(K_MONTH, ""); }

    static boolean covers(SharedPreferences sp, String monthKey) {
        String[] t = day(sp, monthKey + "-01");
        return t != null;
    }

    /** The source for a month, exactly as verified: no key, method 5, the city's own clock. */
    static String url(String yearMonth) {
        return "https://api.aladhan.com/v1/calendarByCity/" + yearMonth.substring(0, 4) + "/" + yearMonth.substring(5, 7)
                + "?city=" + CITY + "&country=" + COUNTRY + "&method=" + METHOD;
    }

    /** The stored day key for a Calendar, in the same "yyyy-MM-dd" the source writes. */
    static String key(java.util.Calendar c) {
        int y = c.get(java.util.Calendar.YEAR), m = c.get(java.util.Calendar.MONTH) + 1, d = c.get(java.util.Calendar.DAY_OF_MONTH);
        return y + "-" + (m < 10 ? "0" + m : String.valueOf(m)) + "-" + (d < 10 ? "0" + d : String.valueOf(d));
    }
}
