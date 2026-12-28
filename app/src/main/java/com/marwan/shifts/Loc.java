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

    /**
     * The resources of the chosen language. Volatile because the reminder and the widget attach from a background
     * thread while a screen reads it on the main one (the fifth review, item 9): without it a screen could read a
     * half-published value, or keep reading the old one after the language changed.
     */
    static volatile Resources res;
    /** True when the app is running in English (any non-Arabic phone language falls back to English). */
    static volatile boolean en = false;
    /**
     * True when the layout is right to left (Arabic). The default follows the system's own direction - left to right
     * - until attach() reads the app's language: defaulting to Arabic made a context that had not attached yet report
     * a right-to-left layout, which is how an English UI could draw its direction from a guess.
     */
    static volatile boolean rtl = false;

    /**
     * The one place the layout direction is set: on the window's own root, once, from the language that was resolved
     * above. Every view under it inherits, so no screen decides a direction of its own - that is what the tangle of
     * per-screen calls was, and this is the single source it becomes.
     */
    static void applyDirection(android.view.View root) {
        if (root == null) return;
        int dir = direction();
        if (root.getLayoutDirection() != dir) root.setLayoutDirection(dir);
    }

    /**
     * The app's layout direction as a value, for the callers that cannot take a view at all: the widget hands its
     * direction to a RemoteViews id, and it used to write its own ternary to say so.
     */
    static int direction() {
        return rtl ? android.view.View.LAYOUT_DIRECTION_RTL : android.view.View.LAYOUT_DIRECTION_LTR;
    }

    /**
     * The direction the app's language gives a configuration: a locale carries its own direction with it, and a
     * context created from a configuration that kept the phone's direction drew an Arabic app left to right.
     */
    static void applyLanguageDirection(android.content.res.Configuration c, java.util.Locale l) {
        if (c == null || l == null) return;
        c.setLayoutDirection(l);
    }

    /**
     * A run that stays left to right in both languages: a clock, a figure, a chevron the bidi pass would mirror.
     *
     * The marker is left on this one view and on no other, so the direction test treats exactly it as the exception and
     * never the subtree under it: a call near the top of a screen must not exempt the screen.
     */
    static void ltrRun(android.view.View v) {
        if (v == null) return;
        v.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);
        v.setTextDirection(android.view.View.TEXT_DIRECTION_LTR);
        v.setTag(R.id.direction_exception, "ltr");
    }

    /**
     * The app's text direction on a view that has to state its own - alignment that follows the language rather than a
     * run that is the exception. Not marked: nothing about it is an exception.
     */
    static void applyTextDirection(android.widget.TextView v) {
        if (v == null) return;
        v.setTextDirection(rtl ? android.view.View.TEXT_DIRECTION_RTL : android.view.View.TEXT_DIRECTION_LTR);
    }

    /** A run that stays right to left in both languages: scripture. Same marker, same rule as {@link #ltrRun}. */
    static void rtlRun(android.view.View v) {
        if (v == null) return;
        v.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        v.setTextDirection(android.view.View.TEXT_DIRECTION_RTL);
        v.setTag(R.id.direction_exception, "rtl");
    }

    /**
     * A figure as it is written for him: the app's own digits, and a decimal isolated as one left-to-right run.
     *
     * The isolation lives here rather than at each call site because a decimal inside an Arabic sentence is
     * reordered by the bidi algorithm - «١٢٫٥» printed as «٥٫١٢» - and a call site that forgets to wrap it prints the
     * number backwards. Two places wrote this figure before, and only one of them wrapped it.
     */
    static String num(String digits) {
        if (digits == null) return "";
        boolean decimal = digits.indexOf('.') >= 0;
        if (en) return decimal ? "\u2066" + digits + "\u2069" : digits;
        String mark = s(R.string.s285);
        StringBuilder o = new StringBuilder();
        for (char ch : digits.toCharArray())
            o.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + ch - '0') : ch == '.' ? mark.charAt(0) : ch);
        return decimal ? "\u2066" + o + "\u2069" : o.toString();
    }

    static synchronized void attach(Context c) {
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
     * A line that opens with the warning sign. No invisible marks: in the text engine's own layout an Arabic
     * paragraph already puts the sign at the head of the line, and only a line forced left to right puts it at
     * the end. What the line needs is its own direction, which direction() gives it.
     */
    static String warn(String s) { return "\u26A0 " + s; }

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
        // English has one plural and one singular: the Arabic dual and the 3-10 form are not its grammar, and
        // applying them said "0 day" (the sealed plan item on this function)
        if (en) return s(n == 1 ? one : many);
        int a = Math.abs(n) % 100;
        if (a == 0 || a == 1) return s(one);
        if (a == 2) return s(two);
        if (a >= 3 && a <= 10) return s(few);
        return s(many);
    }

    /** The comma between the items of a list, in the language's own shape: «،» in Arabic, "," in English. */
    static String listSep() { return en ? ", " : "\u060c "; }

    /** Numbers: Arabic-Indic digits in Arabic, plain digits in English. */
    static String num(int n) { return en ? String.valueOf(n) : arabicDigits(String.valueOf(n)); }

    static String arabicDigits(String s) {
        if (en) return s;
        StringBuilder o = new StringBuilder();
        for (char ch : s.toCharArray()) o.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + ch - '0') : ch);
        return o.toString();
    }

    /** The shift-name, weekday, month and theme tables, filled from resources for the current language. */
    static synchronized void loadArrays() {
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
