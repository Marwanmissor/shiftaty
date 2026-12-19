package com.marwan.shifts;

import java.util.ArrayList;
import java.util.List;

/**
 * Hisn al-Muslim, as IslamHouse publishes it, and nothing else.
 *
 * The book is «حصن المسلم من أذكار الكتاب والسنة» by الشيخ سعيد بن علي بن وهف القحطاني, taken from IslamHouse's own
 * file (islamhouse.com/ar/books/2522) and split into chapters and adhkar without touching a word of it: each dhikr
 * keeps the book's «((...))» and its own takhrij, the reference the book prints under it. The only thing removed is
 * the empty «()» the Word file leaves where its footnote markers sat, which is not part of the wording.
 *
 * The permission we rely on is IslamHouse's own: their FAQ (d1.islamhouse.com/html/faq.htm, answer 2) allows the
 * content to be used and republished by any means, unchanged, provided the source is named. Their answer 12 sends
 * anything sold to the rights holder, so the app stays free: no ads, no billing, no purchases. If that ever
 * changes, this text comes out until it is settled with the rights holder. The credit and the link are on the
 * reader's own header and in the About sheet.
 */
final class Azkar {
    private Azkar() {}

    static final String ASSET = "azkar.txt";
    static final String POS_KEY = "x_azkar";   // "chapter|entry", the last dhikr he was reading

    /** One chapter of the book: its own number, its own title, and the adhkar under it. */
    static final class Chapter {
        final int n;
        final String title;
        final List<Entry> items = new ArrayList<>();
        Chapter(int n, String title) { this.n = n; this.title = title; }
    }

    /** One dhikr: the book's number for it, its place among the variants, the text, and the book's takhrij. */
    static final class Entry {
        final int n, v;
        final String text, ref;
        Entry(int n, int v, String text, String ref) { this.n = n; this.v = v; this.text = text; this.ref = ref; }
    }

    /**
     * The whole book out of the asset. A line is either «C|chapter|title» or «A|number|variant|text|reference»;
     * anything else is not part of the book and is skipped rather than guessed at.
     */
    static List<Chapter> chapters(String raw) {
        List<Chapter> out = new ArrayList<>();
        if (raw == null) return out;
        Chapter cur = null;
        int from = 0;
        while (from < raw.length()) {
            int to = raw.indexOf('\n', from);
            if (to < 0) to = raw.length();
            String line = raw.substring(from, to);
            from = to + 1;
            if (line.length() < 3) continue;
            char kind = line.charAt(0);
            String rest = line.substring(2);
            if (kind == 'C') {
                int p = rest.indexOf('|');
                if (p <= 0) continue;
                try {
                    cur = new Chapter(Integer.parseInt(rest.substring(0, p)), rest.substring(p + 1));
                    out.add(cur);
                } catch (NumberFormatException ignored) {}
            } else if (kind == 'A' && cur != null) {
                String[] f = rest.split("\\|", 4);
                if (f.length < 4) continue;
                try {
                    cur.items.add(new Entry(Integer.parseInt(f[0]), Integer.parseInt(f[1]), f[2], f[3]));
                } catch (NumberFormatException ignored) {}
            }
        }
        return out;
    }

    /** How many adhkar the whole asset holds. */
    static int count(List<Chapter> chapters) {
        int n = 0;
        for (Chapter c : chapters) n += c.items.size();
        return n;
    }

    /** The last place he was reading, as "chapter|entry". Anything else reads as the first chapter. */
    static int[] position(String raw) {
        if (raw != null) {
            String[] p = raw.split("\\|");
            if (p.length == 2) {
                try {
                    int c = Integer.parseInt(p[0].trim()), e = Integer.parseInt(p[1].trim());
                    if (c >= 1 && c <= 132 && e >= 0) return new int[]{c, e};
                } catch (NumberFormatException ignored) {}
            }
        }
        return new int[]{1, 0};
    }

    static String store(int chapter, int entry) { return chapter + "|" + entry; }
}
