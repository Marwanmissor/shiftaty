package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The shape half of a look: which layout, and which meter arrangement. The palette is {@link Selection}'s and the
 * shape is this class's, so choosing a colour cannot reset the shape he picked and choosing a shape cannot move his
 * day/night side. It is saved under its own two keys and read once at start, so the picker's mark and the screen he
 * looks at come from the same stored answer.
 *
 * A fresh install and an install upgrading from beta13 both read 0 and 0, which is the single panel and the one ring:
 * what the app draws today. Nothing is reset by the upgrade, and nothing has to be migrated.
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

    static Shape read(SharedPreferences sp) {
        LayoutSpec.MeterStyle[] all = LayoutSpec.MeterStyle.values();
        int m = sp.getInt(K_METER, 0);
        return new Shape(sp.getInt(K_LAYOUT, 0), all[Math.max(0, Math.min(all.length - 1, m))]);
    }

    void save(SharedPreferences sp) {
        sp.edit().putInt(K_LAYOUT, layout).putInt(K_METER, meter.ordinal()).apply();
    }

    /** Puts this shape where the screens read it. */
    void apply() {
        UiKit.LAYOUT = layout;
        UiKit.METER = meter;
    }
}
