package com.marwan.shifts;

import java.util.LinkedHashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Prayer times as the source gives them. The times arrive in the city's own clock and are kept exactly as
 * written: no conversion, no TimeZone.getDefault(), no Calendar built from the phone. The source already knows
 * about summer and winter time, so the app never has to.
 *
 * The API answers with a whole month, which is what the cache holds: one request fills every day of it.
 */
final class Prayer {
    private Prayer() {}

    /** The five prayers, in the order they are shown. */
    static final String[] KEY = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};

    /** "05:01 (EET)" and "05:07" both become "05:01" and "05:07". */
    static String strip(String t) {
        if (t == null) return "";
        t = t.trim();
        int sp = t.indexOf(' ');
        return sp > 0 ? t.substring(0, sp) : t;
    }

    /** "05:07" to 307 minutes past midnight, or -1 when it is not a time. */
    static int min(String hhmm) {
        String t = strip(hhmm);
        int c = t.indexOf(':');
        if (c < 1 || c > 2) return -1;
        for (int i = 0; i < t.length(); i++) if (i != c && !ShiftStore.dig(t.charAt(i))) return -1;
        // "05:" and "05:7" are not times. Parsing them threw, and the throw took the whole month with it
        if (t.length() != c + 3) return -1;
        int h, m;
        try {
            h = Integer.parseInt(t.substring(0, c)); m = Integer.parseInt(t.substring(c + 1));
        } catch (NumberFormatException notATime) {
            return -1;
        }
        if (h < 0 || h > 23 || m < 0 || m > 59) return -1;
        return h * 60 + m;
    }

    /** Minutes past midnight back to "05:07". */
    static String hhmm(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return (m / 60 < 10 ? "0" : "") + (m / 60) + ":" + (m % 60 < 10 ? "0" : "") + (m % 60);
    }

    /**
     * A month response to day key ("2026-12-09") mapped to the five times in KEY order.
     * The date comes from the source's own gregorian field, never from the order of the array.
     */
    static LinkedHashMap<String, String[]> parseMonth(String json) {
        LinkedHashMap<String, String[]> out = new LinkedHashMap<>();
        if (json == null) return out;
        try {
            JSONObject root = new JSONObject(json);
            JSONArray data = root.optJSONArray("data");
            if (data == null) return out;
            for (int i = 0; i < data.length(); i++) {
                JSONObject day = data.optJSONObject(i);
                if (day == null) continue;
                JSONObject date = day.optJSONObject("date");
                JSONObject greg = date == null ? null : date.optJSONObject("gregorian");
                String d = greg == null ? null : greg.optString("date", "");
                String key = key(d);
                if (key == null) continue;
                JSONObject t = day.optJSONObject("timings");
                if (t == null) continue;
                String[] v = new String[KEY.length];
                boolean ok = true;
                for (int p = 0; p < KEY.length; p++) {
                    v[p] = strip(t.optString(KEY[p], ""));
                    if (min(v[p]) < 0) { ok = false; break; }
                }
                if (ok) out.put(key, v);
            }
        } catch (Exception ignored) {}
        return out;
    }

    /** "01-12-2026" (the source's format) to "2026-12-01". */
    static String key(String ddMMyyyy) {
        if (ddMMyyyy == null) return null;
        String[] p = ddMMyyyy.trim().split("-");
        if (p.length != 3) return null;
        for (String x : p) { if (x.length() != 2 && x.length() != 4) return null; for (int i = 0; i < x.length(); i++) if (!ShiftStore.dig(x.charAt(i))) return null; }
        if (p[2].length() != 4) return null;
        return p[2] + "-" + p[1] + "-" + p[0];
    }

    /** The month key of a day key: "2026-12-09" to "2026-12". */
    static String monthOf(String dayKey) {
        return dayKey != null && dayKey.length() >= 7 ? dayKey.substring(0, 7) : "";
    }

    /** Index of the next prayer that has not come yet, or -1 when today's five have all passed. */
    /**
     * The prayer the strip lights: the first one still ahead, and tomorrow's Fajr once the last prayer of the day has
     * passed. The row used to light nothing at all after Isha, which reads as a broken row at one in the morning; the
     * times on the row are still today's, and the one lit is the next one he will hear.
     */
    static int nextOrWrap(String[] times, int nowMin) {
        int i = next(times, nowMin);
        return i >= 0 ? i : (times != null && times.length > 0 ? 0 : -1);
    }

    static int next(String[] times, int nowMin) {
        if (times == null) return -1;
        for (int i = 0; i < times.length; i++) {
            int m = min(times[i]);
            if (m >= 0 && m > nowMin) return i;
        }
        return -1;
    }

    /** 24 hour "18:18" to 12 hour "٦:١٨ م" / "6:18 PM". Arabic digits are the caller's job. */
    static String fmt12(String hhmm, boolean arabic) {
        int m = min(hhmm);
        if (m < 0) return "";
        int h = m / 60, mm = m % 60;
        int h12 = h % 12;
        if (h12 == 0) h12 = 12;
        String body = h12 + ":" + (mm < 10 ? "0" + mm : String.valueOf(mm));
        // the hour in the app's own digits: an Arabic screen was reading "7:04 م", Latin digits beside an Arabic
        // meridiem, while every other time in the app is printed in the phone's numerals
        if (arabic) body = Extras.arDigits(body);
        boolean pm = h >= 12;
        if (arabic) return body + " " + (pm ? "م" : "ص");
        return body + (pm ? " PM" : " AM");
    }

    /** Which prayers fall inside a shift that runs from startMin to endMin (minutes past the day's midnight). */
    static boolean insideShift(int prayerMin, int startMin, int endMin) {
        int p = prayerMin;
        if (p < startMin) p += 1440;          // the prayer is before the shift began, so it is the next morning's
        return p >= startMin && p <= endMin;
    }

}
