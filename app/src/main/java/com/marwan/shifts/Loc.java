package com.marwan.shifts;

import android.content.Context;
import android.content.res.Resources;
import android.view.View;
import android.widget.TextView;

/**
 * Locale plumbing. Every user-facing string lives in res/values/strings.xml (English, the default)
 * and res/values-ar/strings.xml (Arabic); the phone's language picks which one the app reads, and the
 * layout direction follows it too. Text is looked up through s()/f() so nothing is hardcoded in the code.
 */
final class Loc {
    private Loc() {}

    static Resources res;
    /** True when the app is running in English (any non-Arabic phone language falls back to English). */
    static boolean en = false;
    /** True when the layout is right to left (Arabic). */
    static boolean rtl = true;

    static void attach(Context c) {
        if (c == null) return;
        // The app-wide language choice lives in the "shifts" prefs, and a background worker (the reminder, the
        // widget) hands us the bare application context, whose resources follow the phone. Wrapping it first is
        // what keeps one language across the whole app: before this, a worker could flip every later screen to
        // the phone's language while the tab bar kept the one picked in settings.
        Resources r;
        try { r = MainActivity.withLang(c).getResources(); } catch (Throwable t) { r = c.getResources(); }
        if (r == null) return;
        res = r;
        try { en = !r.getBoolean(R.bool.is_arabic); } catch (Exception e) { en = true; }
        try { rtl = r.getConfiguration().getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL; } catch (Exception e) { rtl = !en; }
        loadArrays();
    }

    /**
     * A line that opens with the warning sign. Arabic reads right to left, and left to itself the platform draws the
     * sign on the far side of the line, so the warning looks like the last thing said instead of the first. The
     * invisible right-to-left marks either side of the sign keep it at the head of an Arabic line and change
     * nothing in English.
     */
    static String warn(String s) { return (rtl ? "\u200F\u26a0\u200F " : "\u26a0 ") + s; }

    /**
     * Lays a line out in the language's own direction. The warning line needs it: a sign at the head of a mixed
     * line otherwise falls to the far end, which in Arabic reads as if the warning came after the words.
     */
    static void direction(TextView v) {
        if (v == null) return;
        v.setTextDirection(rtl ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
    }

    /**
     * A string, or the key's own name in brackets when it cannot be read. The bracketed name keeps a missing key
     * from crashing a screen and keeps it from disappearing: an empty label is a bug, and a blank space is how it
     * stayed one for a whole release, because a release build had nothing to show for it but the gap.
     */
    static String s(int id) {
        try { return res.getString(id); } catch (Exception e) { return missing(id, e); }
    }

    static String f(int id, Object... args) {
        try { return res.getString(id, args); } catch (Exception e) { return missing(id, e); }
    }

    private static String missing(int id, Exception e) {
        String name = "?";
        try { name = res == null ? "?" : res.getResourceEntryName(id); } catch (Throwable ignored) {}
        try { android.util.Log.e("Shiftaty", "string " + name + " could not be read: " + e); }
        catch (Throwable ignored) {}
        // the name of the missing key, in every build: it is what the screen shows instead of a silent gap, and it
        // is what he can search the source for. A gap in a release build hid the bug from the only person who
        // could see the screen.
        return "[" + name + "]";
    }

    /** Arabic count agreement: 0 and 1 take the singular, 2 the dual, 3-10 the plural, 11+ the singular again. */
    static String plural(int n, int one, int two, int few, int many) {
        int a = Math.abs(n) % 100;
        if (a == 0 || a == 1) return s(one);
        if (a == 2) return s(two);
        if (a >= 3 && a <= 10) return s(few);
        return s(many);
    }

    /** Numbers: Arabic-Indic digits in Arabic, plain digits in English. */
    static String num(int n) { return en ? String.valueOf(n) : arabicDigits(String.valueOf(n)); }

    static String arabicDigits(String s) {
        if (en) return s;
        StringBuilder o = new StringBuilder();
        for (char ch : s.toCharArray()) o.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + ch - '0') : ch);
        return o.toString();
    }

    /** The shift-name, weekday, month and theme tables, filled from resources for the current language. */
    static void loadArrays() {
        copy(R.array.days, UiKit.DAYS);
        copy(R.array.days_short, UiKit.DAYS_SHORT);
        copy(R.array.months, UiKit.MONTHS);
        copy(R.array.kind_names, UiKit.KIND_NAME);
        copy(R.array.theme_names, UiKit.THEME_NAME);
        copy(R.array.status_names, UiKit.ST_NAME);
    }

    private static void copy(int id, String[] into) {
        try {
            String[] a = res.getStringArray(id);
            for (int i = 0; i < into.length && i < a.length; i++) into[i] = a[i];
        } catch (Exception ignored) {}
    }
}
