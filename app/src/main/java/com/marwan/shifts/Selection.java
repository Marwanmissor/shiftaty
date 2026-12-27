package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/**
 * Active look selection: identity family (0..5) and day/night/follow mode.
 */
final class Selection {

    static final int FOLLOW = 0, DAY = 1, NIGHT = 2;

    private static final String K_LEGACY = "theme";
    private static final String K_MIGRATED = "themeSel";
    private static final String K_FAMILY = "themeFam", K_MODE = "themeMode";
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

    static void migrateSix(SharedPreferences sp) {
        if (sp.getBoolean(K_SIX, false)) return;
        int[] onto = {0, 1, 2, 3, 4, 5, 5, 0};
        int was = sp.getInt(K_FAMILY, 0);
        int now = was >= 0 && was < onto.length ? onto[was] : 0;
        sp.edit().putInt(K_FAMILY, now).putBoolean(K_SIX, true).apply();
    }

    static void migrate(SharedPreferences sp) {
        if (sp.getBoolean(K_MIGRATED, false)) return;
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
