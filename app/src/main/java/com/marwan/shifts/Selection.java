package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Which look the app draws: a family, and a mode.
 *
 * A family is one design with a day side and a night side. The mode is one of three: follow the phone, or the family's
 * day side, or its night side. Following the phone keeps the family - a man on Ink who follows the system gets Ink by
 * day and Ink by night, not Matte - and an explicit side he chose stays his, whatever the phone does afterwards.
 *
 * This is the only writer of the theme settings. Everything that draws reads it through {@link #id(Context)}, so no
 * second path can decide a look of its own.
 */
final class Selection {

    static final int FOLLOW = 0, DAY = 1, NIGHT = 2;

    /** The key the picker and the old versions wrote: kept for the one-time migration, never written again. */
    private static final String K_LEGACY = "theme";
    /** The marker that says the theme settings have been read into this model once. */
    private static final String K_MIGRATED = "themeSel";
    private static final String K_FAMILY = "themeFam", K_MODE = "themeMode";
    /** The marker that says the saved family index has been moved onto the six families once. */
    private static final String K_SIX = "themeFam6";

    final int family, mode;

    Selection(int family, int mode) {
        int f = family < 0 || family >= UiKit.FAMILIES.length ? 0 : family;
        this.family = f;
        this.mode = mode < FOLLOW || mode > NIGHT ? FOLLOW : mode;
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    static Selection of(Context c) { return read(prefs(c)); }

    static Selection read(SharedPreferences sp) {
        migrate(sp);
        migrateSix(sp);
        return new Selection(sp.getInt(K_FAMILY, 0), sp.getInt(K_MODE, FOLLOW));
    }

    /**
     * The eight families became six. A saved family index means a different look now, so it is moved once: the four
     * that were kept keep their place, and the four that went - Swiss print, Timetable, and the two Monet rows - land
     * on Liquid Glass, which is the app's own look and carries the wallpaper's colours the way the Monet rows did.
     */
    static void migrateSix(SharedPreferences sp) {
        if (sp.getBoolean(K_SIX, false)) return;
        int[] onto = {0, 1, 2, 3, 0, 0, 5, 0};
        int was = sp.getInt(K_FAMILY, 0);
        int now = was >= 0 && was < onto.length ? onto[was] : 0;
        sp.edit().putInt(K_FAMILY, now).putBoolean(K_SIX, true).apply();
    }

    /**
     * A fresh install follows the phone, on the app's own family. An install that has a look already keeps it: the
     * side it was showing becomes its mode, so nothing is reset and nothing silently starts following the phone that
     * was pinned before.
     */
    static void migrate(SharedPreferences sp) {
        if (sp.getBoolean(K_MIGRATED, false)) return;
        // the marker can be lost while the model it guards is still there - an export or a restore removes keys it
        // did not write (ExportLayer.java:1265) - and re-running the migration then read the old `theme` value back
        // over his choice. A stored family or mode is proof the model exists, so the migration refuses on that too.
        if (sp.contains(K_FAMILY) || sp.contains(K_MODE)) {
            sp.edit().putBoolean(K_MIGRATED, true).apply();
            return;
        }
        SharedPreferences.Editor ed = sp.edit();
        int family = 0, mode = FOLLOW;
        if (sp.contains(K_LEGACY)) {
            int t = UiKit.norm(sp.getInt(K_LEGACY, 0));
            if (t == UiKit.FOLLOW_SYSTEM) {
                family = 0;
                mode = FOLLOW;
            } else {
                int row = UiKit.pickRowOf(t), fam = familyOf(t);
                if (fam >= 0) {
                    family = fam;
                    // a row pick rode the phone unless a side was pinned by hand; a concrete side stays that side
                    int side = row >= 0 ? sp.getInt("themeSide" + UiKit.PICK[row], 0) : 0;
                    if (side == 1) mode = DAY;
                    else if (side == 2) mode = NIGHT;
                    else if (row >= 0 && UiKit.PICK[row] == t) mode = FOLLOW;
                    else mode = UiKit.themeAt(t).light ? DAY : NIGHT;
                } else {
                    // a look the eight families do not hold lands on the app's own family, following the phone, which
                    // is what kept() has always answered with
                    family = 0;
                    mode = FOLLOW;
                }
            }
        }
        ed.putInt(K_FAMILY, family).putInt(K_MODE, mode).putBoolean(K_MIGRATED, true);
        for (String k : new java.util.ArrayList<>(sp.getAll().keySet()))
            if (k.startsWith("themeSide")) ed.remove(k);
        ed.apply();
    }

    /** Whether an id is one of a family's own two sides, rather than a look the picker no longer offers. */
    static boolean isSide(int t) {
        for (UiKit.Family f : UiKit.FAMILIES) if (f.day == t || f.night == t) return true;
        return false;
    }

    /** The family an id belongs to, or -1 when it is a look the eight families do not hold. */
    static int familyOf(int t) {
        for (int i = 0; i < UiKit.FAMILIES.length; i++)
            if (UiKit.FAMILIES[i].day == t || UiKit.FAMILIES[i].night == t) return i;
        return -1;
    }

    /** The selection a picker cell stands for: that family, on the side he tapped. */
    static Selection fromTheme(int t, Selection was) {
        t = UiKit.norm(t);
        if (t == UiKit.FOLLOW_SYSTEM) return new Selection(was == null ? 0 : was.family, FOLLOW);
        int fam = familyOf(t);
        if (fam < 0) return new Selection(was == null ? 0 : was.family, FOLLOW);
        return new Selection(fam, UiKit.FAMILIES[fam].day == t ? DAY : NIGHT);
    }

    /**
     * Choosing a family keeps the side he is on. The family and the day/night variant are two decisions, and the
     * picker asks for them separately: picking a family while on night must leave him on that family's night, not
     * drop him back to day - which is what tapping a family's day row did, and what he reported from his phone.
     */
    static Selection fromFamily(int fam, Selection was) {
        int f = fam < 0 || fam >= UiKit.FAMILIES.length ? (was == null ? 0 : was.family) : fam;
        return new Selection(f, was == null ? FOLLOW : was.mode);
    }

    void save(SharedPreferences sp) {
        sp.edit().putInt(K_FAMILY, family).putInt(K_MODE, mode).putBoolean(K_MIGRATED, true).apply();
    }

    /** The theme id this selection draws right now: following the phone answers with the phone's own side. */
    int id(Context c) {
        UiKit.Family f = UiKit.FAMILIES[family];
        if (mode == DAY) return f.day;
        if (mode == NIGHT) return f.night;
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return night ? f.night : f.day;
    }
}
