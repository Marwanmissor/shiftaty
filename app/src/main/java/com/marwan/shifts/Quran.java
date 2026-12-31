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
        final int index, ayas, start;
        final String name, tname, ename, type;
        Surah(int index, int ayas, String name) { this(index, ayas, 0, name, "", "", ""); }
        Surah(int index, int ayas, int start, String name, String tname, String ename, String type) {
            this.index = index; this.ayas = ayas; this.start = start;
            this.name = name; this.tname = tname; this.ename = ename; this.type = type;
        }
        /** True for a Meccan surah: Tanzil's own word for it, and what the index prints. */
        boolean meccan() { return "Meccan".equals(type); }
    }

    /** One ayah as the file holds it. */
    static final class Ayah {
        final int surah, number;
        final String text;
        Ayah(int surah, int number, String text) { this.surah = surah; this.number = number; this.text = text; }
    }

    private static final Pattern SURA = Pattern.compile("<sura index=\"(\\d+)\" ayas=\"(\\d+)\""
            + "(?:\\s+start=\"(\\d+)\")?[^>]*?name=\"([^\"]*)\""
            + "(?:[^>]*?tname=\"([^\"]*)\")?(?:[^>]*?ename=\"([^\"]*)\")?(?:[^>]*?type=\"([^\"]*)\")?");

    /** The surah list from Tanzil's metadata. 114 entries, in order. */
    static List<Surah> surahs(String metaXml) {
        List<Surah> out = new ArrayList<>();
        if (metaXml == null) return out;
        Matcher m = SURA.matcher(metaXml);
        while (m.find()) {
            out.add(new Surah(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                    m.group(3) == null ? 0 : Integer.parseInt(m.group(3)), m.group(4),
                    m.group(5) == null ? "" : m.group(5), m.group(6) == null ? "" : m.group(6),
                    m.group(7) == null ? "" : m.group(7)));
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

    /**
     * The last place he was reading. The text reader writes "surah|ayah" and the mushaf writes "page|surah|ayah" into
     * the same key, so both shapes are read here: the surah and the ayah are the last two of it. Reading only the
     * two-part form sent the text reader back to the first ayah whenever the mushaf had written last (W1).
     * Anything else reads as the first ayah of the first surah.
     */
    static int[] position(String raw) {
        if (raw != null) {
            String[] p = raw.split("\\|");
            if (p.length == 3) p = new String[]{p[1], p[2]};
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

    /**
     * The basmala exactly as Tanzil writes it: Al-Fatiha's first ayah, which is the same string that heads the first
     * ayah of every surah except At-Tawbah. Taken from the text, never typed in, so the two can never disagree.
     */
    static String basmala(java.util.Map<Integer, List<Ayah>> all) {
        List<Ayah> f = all == null ? null : all.get(1);
        return f == null || f.isEmpty() ? "" : f.get(0).text.trim();
    }

    /**
     * A surah's first ayah split for drawing only: the basmala it opens with, and the ayah's own words after it.
     *
     * Tanzil's Uthmani file puts the basmala at the head of the first ayah of suras 2-114 except At-Tawbah, so a page
     * that drew the ayah as one run would bury it in the verse. The reader draws it on a line of its own, centred,
     * and the ayah keeps its number and its text: nothing is removed, and {null, text} is returned whenever there is
     * nothing to separate (Al-Fatiha, whose first ayah IS the basmala; At-Tawbah, which has none; every other ayah).
     */
    static String[] basmalaSplit(Ayah ay, String basmala) {
        if (ay == null || basmala == null || basmala.length() == 0) return new String[]{null, ay == null ? "" : ay.text};
        if (ay.surah == 1 || ay.surah == 9 || ay.number != 1) return new String[]{null, ay.text};
        String t = ay.text;
        int cut = headEnd(t, basmala);
        if (cut <= 0) return new String[]{null, t};
        String rest = t.substring(cut).replaceFirst("^\\s+", "");
        if (rest.length() == 0) return new String[]{null, t};
        return new String[]{t.substring(0, cut).trim(), rest};
    }

    /**
     * Where the basmala ends inside a surah's first ayah, matched on its letters rather than its harakat.
     *
     * At-Tin and Al-Qadr write the basmala with a shadda where the other surahs write a kasra, and both are Tanzil's
     * own text, so the head is found letter by letter and cut where the ayah's own words begin. Nothing is rewritten:
     * the two halves are the ayah's own characters, in its own order.
     */
    private static int headEnd(String text, String basmala) {
        int i = 0, j = 0;
        while (j < basmala.length()) {
            if (i >= text.length()) return -1;
            char a = text.charAt(i), b = basmala.charAt(j);
            if (mark(a)) { i++; continue; }
            if (mark(b)) { j++; continue; }
            if (fold(a) != fold(b)) return -1;
            i++; j++;
        }
        // the marks that trail the basmala's last letter, then the space that ends the head
        while (i < text.length() && mark(text.charAt(i))) i++;
        return i;
    }

    private static boolean mark(char c) { return (c >= 0x064B && c <= 0x0652) || c == 0x0670 || c == 0x06DF; }

    private static char fold(char c) {
        if (c == 0x0622 || c == 0x0623 || c == 0x0625) return 0x0627;
        if (c == 0x0649) return 0x064A;
        if (c == 0x0629) return 0x0647;
        return c;
    }

    /**
     * A place in the mushaf: the number of a page or of a juz, and the surah and ayah it begins at. Tanzil's own
     * metadata carries all 604 pages and all 30 juzs, so the reader can show the mushaf's own pages offline instead
     * of cutting the text by the height of the glass.
     */
    static final class Mark {
        final int index, surah, ayah;
        Mark(int index, int surah, int ayah) { this.index = index; this.surah = surah; this.ayah = ayah; }
    }

    private static final Pattern PAGE = Pattern.compile("<page index=\"(\\d+)\" sura=\"(\\d+)\" aya=\"(\\d+)\"");
    private static final Pattern JUZ = Pattern.compile("<juz index=\"(\\d+)\" sura=\"(\\d+)\" aya=\"(\\d+)\"");

    /** The 604 pages of the Madinah mushaf, each with the surah and ayah it begins at. */
    static List<Mark> pages(String metaXml) { return marks(metaXml, PAGE); }

    /** The 30 juzs, each with the surah and ayah it begins at. */
    static List<Mark> juzs(String metaXml) { return marks(metaXml, JUZ); }

    private static List<Mark> marks(String xml, Pattern p) {
        List<Mark> out = new ArrayList<>();
        if (xml == null) return out;
        Matcher m = p.matcher(xml);
        while (m.find()) {
            try {
                out.add(new Mark(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                        Integer.parseInt(m.group(3))));
            } catch (NumberFormatException ignored) {}
        }
        return out;
    }

    /** The page a surah and ayah sit on: the last page that begins at or before it. */
    static int pageOf(List<Mark> pages, int surah, int ayah) { return placeOf(pages, surah, ayah); }

    /** The juz a surah and ayah sit in: the last juz that begins at or before it. */
    static int juzOf(List<Mark> juzs, int surah, int ayah) { return placeOf(juzs, surah, ayah); }

    private static int placeOf(List<Mark> marks, int surah, int ayah) {
        if (marks.isEmpty()) return 0;
        int found = marks.get(0).index;
        for (Mark m : marks) {
            if (m.surah < surah || (m.surah == surah && m.ayah <= ayah)) found = m.index;
            else break;
        }
        return found;
    }

    /** The surah and ayah a page begins at. */
    static int[] pageStart(List<Mark> pages, int page) {
        for (Mark m : pages) if (m.index == page) return new int[]{m.surah, m.ayah};
        return new int[]{1, 1};
    }

    /** The last ayah a page holds: the ayah before the next page begins, or the end of the surah it closes. */
    static int[] pageEnd(List<Mark> pages, List<Surah> surahs, int page) {
        int[] start = pageStart(pages, page);
        int[] next = null;
        for (Mark m : pages) if (m.index == page + 1) next = new int[]{m.surah, m.ayah};
        if (next == null) return new int[]{114, ayas(surahs, 114)};
        if (next[0] == start[0]) return new int[]{next[0], Math.max(start[1], next[1] - 1)};
        // the page ends at the last ayah of the surah it started in
        return new int[]{start[0], ayas(surahs, start[0])};
    }

    private static int ayas(List<Surah> surahs, int index) {
        for (Surah s : surahs) if (s.index == index) return s.ayas;
        return 1;
    }

    /**
     * The surahs whose name, transliteration, English name or number match what he typed. Matching only: the text of
     * the Quran is never touched, and the folding below is applied to the query and to the names, never to an ayah.
     */
    static List<Surah> search(List<Surah> surahs, String query) {
        List<Surah> out = new ArrayList<>();
        String q = norm(query);
        if (q.length() == 0) return new ArrayList<>(surahs);
        for (Surah s : surahs) {
            if (norm(s.name).contains(q) || norm(s.tname).contains(q) || norm(s.ename).contains(q)
                    || String.valueOf(s.index).equals(q)) out.add(s);
        }
        return out;
    }

    /** Folds case, drops the harakat and the tatweel, and unifies the alef, ya and ta marbuta forms, for matching. */
    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x064B && c <= 0x0652) continue;                 // harakat
            if (c == 0x0640) continue;                                 // tatweel
            if (c == 0x0622 || c == 0x0623 || c == 0x0625) c = 0x0627; // alef forms
            if (c == 0x0649) c = 0x064A;                               // alef maqsura
            if (c == 0x0629) c = 0x0647;                               // ta marbuta
            if (Character.isWhitespace(c) || c == '-' || c == '\'') continue;
            b.append(Character.toLowerCase(c));
        }
        return b.toString();
    }
}
