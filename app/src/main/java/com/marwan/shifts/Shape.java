package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The shape half of a look: which layout, and which meter arrangement. The palette is {@link Selection}'s and the
 * shape is this class's, so choosing a colour cannot reset the shape he picked and choosing a shape cannot move his
 * day/night side. It is saved under its own two keys and read once at start, so the picker's mark and the screen he
 * looks at come from the same stored answer.
 *
 * A fresh install reads the plan's default look, AMOLED (#5, index 4) with its bars, and an install upgrading from an
 * earlier build has its saved index moved once onto the twenty-look table, so a saved shape lands on the look it was
 * and not on whatever took its number.
 */
final class Shape {

    /** The keys a backup carries with the rest of the settings. */
    static final String K_LAYOUT = "layIdx", K_METER = "metIdx";

    final int layout;
    final LayoutSpec.MeterStyle meter;

    Shape(int layout, LayoutSpec.MeterStyle meter) {
        this.layout = Math.max(0, Math.min(LayoutSpec.ALL.length - 1, layout));
        LayoutSpec.MeterStyle[] all = LayoutSpec.MeterStyle.values();
        this.meter = meter == null ? LayoutSpec.MeterStyle.RING : all[Math.max(0, Math.min(all.length - 1, meter.ordinal()))];
    }

    static SharedPreferences prefs(Context c) { return Selection.prefs(c); }

    static Shape of(Context c) { return read(prefs(c)); }

    /** The marker that says the saved arrangement has been moved onto the six once. */
    private static final String K_SIX = "metSix";
    /** The marker that says the saved layout has been moved onto the six identities once. */
    private static final String K_LAYOUT_SIX = "laySix";
    /** The marker that says the saved layout has been moved onto the twenty looks once. */
    private static final String K_LAYOUT_TWENTY = "layTwenty";

    static Shape read(SharedPreferences sp) {
        migrateSix(sp);
        migrateLayouts(sp);
        migrateTwenty(sp);
        int layout = sp.getInt(K_LAYOUT, LayoutSpec.DEFAULT);
        // A theme and its shape are one choice. The app used to keep them apart, so a man who picked Emerald from the
        // colour cards got Emerald's green on another theme's page, and that is what every theme looked like. One of
        // the six shapes is always the one his theme owns; a shape from the longer list is one he picked by hand, so
        // it stays until he picks a theme.
        if (layout < UiKit.FAMILIES.length) {
            layout = Math.max(0, Math.min(UiKit.FAMILIES.length - 1, Selection.read(sp).family));
        }
        // the meter is the shape's own, read from the table and not from the saved number: three arrangements that no
        // shape draws any more could still be named by an old save
        layout = Math.min(Presets.ALL.length - 1, layout);
        return new Shape(layout, Presets.ALL[layout].meter);
    }

    /**
     * The arrangements were seven and the stacked pair is gone, so a saved ordinal means a different shape now: the
     * centred pair that was 4 reads as the compact badge, and the compact badge that was 5 reads as the strip. The
     * saved number is moved once, the way the families were: the four that kept their place keep it, the centred pair
     * and the compact badge move down one, the strip moves down one, and the stacked pair - the shape he killed on
     * sight - lands on the side pair he kept over it (my call: it is the nearest shape still in the app).
     */
    static void migrateSix(SharedPreferences sp) {
        if (sp.getBoolean(K_SIX, false)) return;
        if (!sp.contains(K_METER)) {
            sp.edit().putBoolean(K_SIX, true).apply();
            return;
        }
        int[] onto = {0, 1, 2, 2, 3, 4, 5};
        int was = sp.getInt(K_METER, 0);
        int now = was >= 0 && was < onto.length ? onto[was] : was;
        sp.edit().putInt(K_METER, now).putBoolean(K_SIX, true).apply();
    }

    /**
     * The layouts were four and they are six, in another order. A saved ordinal means a different page now - what was
     * CARDS is the third identity and what was EDITORIAL the second - so the four move once, by this table, and the
     * two identities that were added are never reached by an old save. His release plan asked for the move to be
     * deliberate: a saved layout has to land on the page it was, not on the page that took its number.
     */
    static void migrateLayouts(SharedPreferences sp) {
        if (sp.getBoolean(K_LAYOUT_SIX, false)) return;
        // a fresh install has no saved layout: it opens on the default look and is not moved onto it
        if (!sp.contains(K_LAYOUT)) {
            sp.edit().putBoolean(K_LAYOUT_SIX, true).apply();
            return;
        }
        int[] onto = {0, 2, 1, 3};   // PANEL, CARDS, EDITORIAL, LEDGER -> PANEL, CARDS, EDITORIAL, COMPACT
        int was = sp.getInt(K_LAYOUT, 0);
        // a value outside the old table is left for the constructor to clamp: a migration that remapped it would
        // decide a look for a number that never named one
        int now = was >= 0 && was < onto.length ? onto[was] : was;
        sp.edit().putInt(K_LAYOUT, now).putBoolean(K_LAYOUT_SIX, true).apply();
    }

    /**
     * The six identities became twenty looks. A saved index from the six era means a different look now, so the six
     * move once onto the look that keeps their architecture: the single panel is look #7 Panel, the editorial sheet is
     * look #8 Ledger, the stacked cards are look #3 Emerald, the compact cards are look #4 Sandstone, and AMOLED and
     * High Contrast keep their numbers because they are looks #5 and #6.
     */
    static void migrateTwenty(SharedPreferences sp) {
        if (sp.getBoolean(K_LAYOUT_TWENTY, false)) return;
        // a fresh install has no saved layout: it opens on the default look and is not moved onto it
        if (!sp.contains(K_LAYOUT)) {
            sp.edit().putBoolean(K_LAYOUT_TWENTY, true).apply();
            return;
        }
        int[] onto = {6, 7, 2, 3, 4, 5};
        int was = sp.getInt(K_LAYOUT, 0);
        int now = was >= 0 && was < onto.length ? onto[was] : was;
        sp.edit().putInt(K_LAYOUT, now).putBoolean(K_LAYOUT_TWENTY, true).apply();
    }

    void save(SharedPreferences sp) {
        // the markers go with it: a shape written by this version is already in the six, so reading it back must not
        // move it again
        sp.edit().putInt(K_LAYOUT, layout).putInt(K_METER, meter.ordinal())
                .putBoolean(K_SIX, true).putBoolean(K_LAYOUT_SIX, true).putBoolean(K_LAYOUT_TWENTY, true).apply();
    }

    /** Puts this shape where the screens read it. */
    void apply() {
        UiKit.LAYOUT = layout;
        UiKit.METER = meter;
    }
}
