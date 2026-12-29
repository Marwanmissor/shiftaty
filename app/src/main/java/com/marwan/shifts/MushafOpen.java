package com.marwan.shifts;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.List;

/**
 * The way into the mushaf, and the only one: the two entry points (the Tools tile and the row on Today) both come
 * through here, so there is never a build where a tile opens a reader with no pages and no way to get them.
 *
 * First open on a phone with no pages: the download screen says what the pages are and how big, fetches them once, and
 * hands over to the reader when the marker is written. After that the same call goes straight to the reader, because
 * the pages are already there. The pages live in the app's own files folder, so a backup of the app's data carries
 * them and a reinstall does not fetch them again.
 */
final class MushafOpen {

    private MushafOpen() {}

    /** Where the pages are written from now on: the app's own folder, where a cache clear cannot reach them. */
    static File dir(Context c) { return Store.quran(c); }

    /** The folder the build before this one kept the pages in. Read when the new one is empty, so nothing is fetched twice. */
    static File legacy(Context c) { return new File(c.getFilesDir(), "mushaf"); }

    /**
     * Where the pages actually are. A phone that already has the set keeps using it where it lies - the pages are
     * ninety-six megabytes and a move between the two folders is a copy, not a rename - and a phone with none of them
     * starts in the new folder. The check is the same one the reader makes: the marker, then every page.
     */
    static File pages(Context c) {
        File now = dir(c);
        if (Mushaf.folder(now).complete()) return now;
        File old = legacy(c);
        if (Mushaf.folder(old).complete()) return old;
        return now;
    }

    /**
     * The reader, if the pages are there; the download screen first if they are not.
     *
     * Backing out of that screen opens the text instead of closing everything he tapped for: the book's own text
     * ships with the app, so it works with no network and no ninety-six megabytes. The sheet still comes first,
     * because the pages are a download he pays for and nobody starts that on his behalf.
     */
    static void open(MainActivity a) {
        final File have = pages(a);
        if (Mushaf.folder(have).complete()) { reader(a, have); return; }
        final File dir = dir(a);
        MushafInstall install = new MushafInstall(a, dir, MushafFetch.http());
        install.show(() -> reader(a, dir), () -> text(a));
    }

    /** The bundled text, on its own: the book opens with no pages and no network. */
    static void text(MainActivity a) { new QuranReader(a).open(); }

    /** The reader itself, on the pages on the phone, wherever they are. */
    static void reader(MainActivity a) { reader(a, pages(a)); }

    static void reader(MainActivity a, File where) {
        String xml = text(a, Quran.META_ASSET);
        if (xml == null) return;
        List<Quran.Surah> surahs = Quran.surahs(xml);
        List<Quran.Mark> pages = Quran.pages(xml), juzs = Quran.juzs(xml);
        new MushafReader(a, Mushaf.folder(where), surahs, pages, juzs).open();
    }

    /** One of the app's own text assets, or null when it cannot be read. */
    static String text(Context c, String asset) {
        try (InputStream in = c.getAssets().open(asset)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            return out.toString("UTF-8");
        } catch (Exception e) {
            return null;
        }
    }
}
