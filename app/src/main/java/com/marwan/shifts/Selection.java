package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Active look selection: identity family (0..5) and day/night/follow mode.
 */
final class Selection {

    static final int FOLLOW = 0, DAY = 1, NIGHT = 2;

    /** The family a fresh install opens on: the plan's default look, AMOLED (#5), which is family 4. */
    static final int AMOLED_FAMILY = 4;

    private static final String K_LEGACY = "theme";
    private static final String K_MIGRATED = "themeSel";
    private static final String K_FAMILY = "themeFam", K_MODE = "themeMode";
    private static final String K_SIX = "themeFam6";

    final int family, mode;

    Selection(int family, int mode) {
        int f = family < 0 || family >= UiKit.FAMILIES.length ? AMOLED_FAMILY : family;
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
        return new Selection(sp.getInt(K_FAMILY, AMOLED_FAMILY), sp.getInt(K_MODE, FOLLOW));
    }

    static void migrateSix(SharedPreferences sp) {
        if (sp.getBoolean(K_SIX, false)) return;
        // nothing saved is a fresh install: it opens on the plan's default and must not be moved onto it as if it
        // had been on an old family
        if (!sp.contains(K_FAMILY)) {
            sp.edit().putBoolean(K_SIX, true).apply();
            return;
        }
        // the eight families of the build he is upgrading from, in their order: merge, ink, emerald, sandstone,
        // swiss, timetable, high contrast, monet. Swiss and timetable are gone, so they land on the app's own family
        // (0); high contrast keeps its place (5) and monet lands on 0. This is history, not the current list: a
        // phone that already carries themeFam6 never runs it again.
        int[] onto = {0, 1, 2, 3, 0, 0, 5, 0};
        int was = sp.getInt(K_FAMILY, 0);
        int now = was >= 0 && was < onto.length ? onto[was] : 0;
        sp.edit().putInt(K_FAMILY, now).putBoolean(K_SIX, true).apply();
    }

    static void migrate(SharedPreferences sp) {
        if (sp.getBoolean(K_MIGRATED, false)) return;
        // a fresh install has nothing to migrate, and writing a family for it would open the app on the family this
        // table moves an old one onto instead of on the default look
        if (!sp.contains(K_LEGACY) && !sp.contains(K_FAMILY)) {
            sp.edit().putBoolean(K_MIGRATED, true).apply();
            return;
        }
        if (sp.contains(K_FAMILY) || sp.contains(K_MODE)) {
            sp.edit().putBoolean(K_MIGRATED, true).apply();
            return;
        }
        SharedPreferences.Editor ed = sp.edit();
        // a stored theme id that no longer names a family lands on the plan's default (AMOLED), not on family 0:
        // 0 is Liquid Glass, which is no longer what a phone that lost its look should open on
        int family = AMOLED_FAMILY, mode = FOLLOW;
        if (sp.contains(K_LEGACY)) {
            int t = UiKit.norm(sp.getInt(K_LEGACY, 0));
            if (t == UiKit.FOLLOW_SYSTEM) {
                family = AMOLED_FAMILY;
                mode = FOLLOW;
            } else {
                int fam = familyOf(t);
                if (fam >= 0) {
                    family = fam;
                    mode = UiKit.themeAt(t).light ? DAY : NIGHT;
                }
            }
        }
        ed.putInt(K_FAMILY, family).putInt(K_MODE, mode)
          .putBoolean(K_MIGRATED, true).putBoolean(K_SIX, true);
        for (String k : new java.util.ArrayList<>(sp.getAll().keySet()))
            if (k.startsWith("themeSide")) ed.remove(k);
        ed.apply();
    }

    static int familyOf(int t) {
        for (int i = 0; i < UiKit.FAMILIES.length; i++)
            if (UiKit.FAMILIES[i].day == t || UiKit.FAMILIES[i].night == t) return i;
        return -1;
    }

    static Selection fromTheme(int t, Selection was) {
        t = UiKit.norm(t);
        if (t == UiKit.FOLLOW_SYSTEM) return new Selection(was == null ? 0 : was.family, FOLLOW);
        int fam = familyOf(t);
        if (fam < 0) return new Selection(was == null ? 0 : was.family, FOLLOW);
        return new Selection(fam, UiKit.FAMILIES[fam].day == t ? DAY : NIGHT);
    }

    void save(SharedPreferences sp) {
        // Always stamp K_SIX so a saved AMOLED (4) or High Contrast (5) is never migrated backwards
        sp.edit().putInt(K_FAMILY, family).putInt(K_MODE, mode)
          .putBoolean(K_MIGRATED, true).putBoolean(K_SIX, true).apply();
    }

    int id(Context c) {
        UiKit.Family f = UiKit.FAMILIES[family];
        if (mode == DAY) return f.day;
        if (mode == NIGHT) return f.night;
        boolean night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        return night ? f.night : f.day;
    }
}
