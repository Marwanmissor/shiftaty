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

    /** Where the pages live on the phone. */
    static File dir(Context c) { return new File(c.getFilesDir(), "mushaf"); }

    /** The reader, if the pages are there; the download screen first if they are not. */
    static void open(MainActivity a) {
        final File dir = dir(a);
        if (Mushaf.folder(dir).complete()) { reader(a); return; }
        MushafInstall install = new MushafInstall(a, dir, MushafFetch.http());
        install.show(() -> reader(a));
    }

    /** The reader itself, on the pages on the phone. */
    static void reader(MainActivity a) {
        String xml = text(a, Quran.META_ASSET);
        if (xml == null) return;
        List<Quran.Surah> surahs = Quran.surahs(xml);
        List<Quran.Mark> pages = Quran.pages(xml), juzs = Quran.juzs(xml);
        new MushafReader(a, Mushaf.folder(dir(a)), surahs, pages, juzs).open();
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
