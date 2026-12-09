package com.marwan.shifts;

import android.content.Context;
import android.graphics.Typeface;

/**
 * The app's two faces: IBM Plex Sans Arabic for every piece of interface text (the face he approved for the
 * header, now the whole app), and Scheherazade New for the basmala, which needs the full tashkeel.
 * Both are shipped in assets/fonts so nothing is downloaded and the app still asks for no permissions.
 */
final class Fonts {
    private Fonts() {}

    private static Typeface reg, med, semi, bold, scheh;
    private static boolean loaded;

    static void load(Context c) {
        if (loaded || c == null) return;
        loaded = true;
        reg = asset(c, "IBMPlexSansArabic-Regular.ttf");
        med = asset(c, "IBMPlexSansArabic-Medium.ttf");
        semi = asset(c, "IBMPlexSansArabic-SemiBold.ttf");
        bold = asset(c, "IBMPlexSansArabic-Bold.ttf");
        scheh = asset(c, "ScheherazadeNew-Regular.ttf");
        if (reg == null) reg = Typeface.DEFAULT;
        if (med == null) med = reg;
        if (semi == null) semi = med;
        if (bold == null) bold = semi;
        if (scheh == null) scheh = reg;
    }

    private static Typeface asset(Context c, String name) {
        try { return Typeface.createFromAsset(c.getAssets(), "fonts/" + name); }
        catch (Throwable t) { return null; }
    }

    /** Interface text: Medium where the old code asked for bold, Regular everywhere else. */
    static Typeface ui(boolean boldText) {
        if (!loaded || reg == null) return boldText ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        return boldText ? med : reg;
    }

    /** Titles and the big numbers: SemiBold reads calmer than Bold at large sizes. */
    static Typeface title() { return loaded && semi != null ? semi : ui(true); }

    /** The basmala band: Scheherazade New, the only place this face is used. */
    static Typeface basmala() { return loaded && scheh != null ? scheh : ui(false); }
}
