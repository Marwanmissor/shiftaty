package com.marwan.shifts;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Quran text, exactly as Tanzil publishes it, and nothing else.
 *
 * The two assets are copies of Tanzil's own files: quran-uthmani.txt is the Uthmani export in the form
 * surah|ayah|text (plus Tanzil's copyright block at the end, kept as it is), and quran-data.xml is Tanzil's own
 * metadata, which carries the surah names and the ayah count of each surah. Nothing here rewrites, normalises,
 * trims or re-orders a letter of the text: the reader splits the file on the pipe that Tanzil itself wrote.
 *
 * Terms of use, from tanzil.net: "Permission is granted to copy and distribute verbatim copies of the Quran text
 * provided here, but changing the text is not allowed. The text can be used in any website or application,
 * provided that its source (Tanzil Project) is clearly indicated, and a link is made to tanzil.net". The credit and
 * the link are in the app's About sheet (SettingsScreen.aboutDialog) and in the reader's own header.
 */
final class Quran {
    private Quran() {}

    static final String TEXT_ASSET = "quran-uthmani.txt";
    static final String META_ASSET = "quran-data.xml";
    static final String POS_KEY = "x_quran";       // "surah|ayah", the last place he was reading

    /** One surah: its number, its name from Tanzil's metadata, how many ayahs it has, and where it starts. */
    static final class Surah {
        final int index, ayas;
        final String name;
        Surah(int index, int ayas, String name) { this.index = index; this.ayas = ayas; this.name = name; }
    }

    /** One ayah as the file holds it. */
    static final class Ayah {
        final int surah, number;
        final String text;
        Ayah(int surah, int number, String text) { this.surah = surah; this.number = number; this.text = text; }
    }

    private static final Pattern SURA = Pattern.compile("<sura index=\"(\\d+)\" ayas=\"(\\d+)\"[^>]*?name=\"([^\"]*)\"");

    /** The surah list from Tanzil's metadata. 114 entries, in order. */
    static List<Surah> surahs(String metaXml) {
        List<Surah> out = new ArrayList<>();
        if (metaXml == null) return out;
        Matcher m = SURA.matcher(metaXml);
        while (m.find()) {
            out.add(new Surah(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), m.group(3)));
        }
        return out;
    }

    /**
     * One surah's ayahs out of the text file, in the order the file holds them. A line is surah|ayah|text and
     * nothing else; a line that does not have that shape (Tanzil's copyright block, a blank line) is not an ayah.
     */
    static List<Ayah> surahAyahs(String text, int surah) {
        List<Ayah> out = new ArrayList<>();
        if (text == null) return out;
        int from = 0;
        while (from < text.length()) {
            int to = text.indexOf('\n', from);
            if (to < 0) to = text.length();
            String line = text.substring(from, to);
            from = to + 1;
            if (line.length() == 0 || line.charAt(0) == '#') continue;
            int p1 = line.indexOf('|');
            if (p1 <= 0) continue;
            int p2 = line.indexOf('|', p1 + 1);
            if (p2 < 0) continue;
            int s, a;
            try { s = Integer.parseInt(line.substring(0, p1)); a = Integer.parseInt(line.substring(p1 + 1, p2)); }
            catch (NumberFormatException e) { continue; }
            if (s != surah) continue;
            out.add(new Ayah(s, a, line.substring(p2 + 1)));
        }
        return out;
    }

    /**
     * Every ayah in the file, grouped by surah, in one pass: the reader shows one surah at a time but has to be
     * able to jump anywhere, and re-reading the whole file for each surah would be a second of work per tap.
     */
    static java.util.Map<Integer, List<Ayah>> split(String text) {
        java.util.Map<Integer, List<Ayah>> out = new java.util.HashMap<>();
        if (text == null) return out;
        int from = 0;
        while (from < text.length()) {
            int to = text.indexOf('\n', from);
            if (to < 0) to = text.length();
            String line = text.substring(from, to);
            from = to + 1;
            if (line.length() == 0 || line.charAt(0) == '#') continue;
            int p1 = line.indexOf('|');
            if (p1 <= 0) continue;
            int p2 = line.indexOf('|', p1 + 1);
            if (p2 < 0) continue;
            int s, a;
            try { s = Integer.parseInt(line.substring(0, p1)); a = Integer.parseInt(line.substring(p1 + 1, p2)); }
            catch (NumberFormatException e) { continue; }
            List<Ayah> l = out.get(s);
            if (l == null) { l = new ArrayList<>(); out.put(s, l); }
            l.add(new Ayah(s, a, line.substring(p2 + 1)));
        }
        return out;
    }

    /** How many ayahs the whole file holds, which must be 6236. */
    static int ayahCount(String text) {
        int n = 0;
        if (text == null) return 0;
        int from = 0;
        while (from < text.length()) {
            int to = text.indexOf('\n', from);
            if (to < 0) to = text.length();
            String line = text.substring(from, to);
            from = to + 1;
            if (line.length() == 0 || line.charAt(0) == '#') continue;
            int p1 = line.indexOf('|');
            if (p1 <= 0) continue;
            int p2 = line.indexOf('|', p1 + 1);
            if (p2 < 0) continue;
            try { Integer.parseInt(line.substring(0, p1)); Integer.parseInt(line.substring(p1 + 1, p2)); n++; }
            catch (NumberFormatException ignored) {}
        }
        return n;
    }

    /** The last place he was reading, as "surah|ayah". Anything else reads as the first ayah of the first surah. */
    static int[] position(String raw) {
        if (raw != null) {
            String[] p = raw.split("\\|");
            if (p.length == 2) {
                try {
                    int s = Integer.parseInt(p[0].trim()), a = Integer.parseInt(p[1].trim());
                    if (s >= 1 && s <= 114 && a >= 1) return new int[]{s, a};
                } catch (NumberFormatException ignored) {}
            }
        }
        return new int[]{1, 1};
    }

    static String store(int surah, int ayah) { return surah + "|" + ayah; }

    /** The surah's own name for a number, or the number itself when the metadata is missing. */
    static String name(List<Surah> surahs, int index) {
        for (Surah s : surahs) if (s.index == index) return s.name;
        return String.valueOf(index);
    }
}
