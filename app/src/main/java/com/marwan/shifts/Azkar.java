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
    /**
     * How many times the book says a dhikr is said, read out of that dhikr's own words - the number the book prints
     * and nothing else. 0 means the book states none, and the screen says so rather than inventing one.
     *
     * The book writes the number in its own prose: «ثلاثاً», «سبع مرات», «مائة مرة», «مرتين», and for a few as
     * digits in brackets. This reads only those forms; a sentence that happens to contain a number of something
     * else (a day, an hour, a verse) is not a repetition count and is not read as one.
     */
    static int repeats(Entry e) {
        if (e == null) return 0;
        int n = repeatsIn(e.text);
        return n > 0 ? n : repeatsIn(e.ref);
    }

    /** The number stated in one piece of the book's own text, or 0. */
    static int repeatsIn(String s) {
        if (s == null || s.length() == 0) return 0;
        // the book prints its counts with the harakat, so «ثلاثَ مرَّاتٍ» is read as «ثلاث مرات»: the marks are
        // taken off before the words are looked for, and the words themselves stay exactly as the book wrote them
        String plain = s.replaceAll("[\\u064B-\\u0652\\u0670\\u0640\\u06D6-\\u06ED]", "");
        // the forms the book uses, longest first so «عشر مرات» is not read as «عشرا»
        String[][] words = {
                {"مائة مرة", "100"}, {"مئة مرة", "100"},
                {"أربعين مرة", "40"}, {"ثلاثين مرة", "30"}, {"عشرين مرة", "20"},
                {"خمس عشرة مرة", "15"}, {"اثنتي عشرة مرة", "12"}, {"إحدى عشرة مرة", "11"},
                // «ثلاثاً وثلاثين» is thirty-three; the bare «ثلاثاً» inside it is not a count of three
                {"ثلاثا وثلاثين", "33"}, {"أربعا وثلاثين", "34"}, {"سبعا وثلاثين", "37"},
                {"عشر مرات", "10"},
                {"تسع مرات", "9"}, {"ثماني مرات", "8"}, {"سبع مرات", "7"},
                {"ست مرات", "6"}, {"خمس مرات", "5"}, {"أربع مرات", "4"}, {"ثلاث مرات", "3"},
                {"ثلاثا", "3"}, {"مرتين", "2"},
                {"مرة واحدة", "1"},
        };
        for (String[] w : words) if (plain.contains(w[0])) return Integer.parseInt(w[1]);
        // a number the book prints as a digit: «(٣ مرات)», «٣ مرّات», «(30 مرة)»
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("([0-9\u0660-\u0669]{1,3})\\s*مر(ة|ات)")
                .matcher(plain);
        if (m.find()) {
            StringBuilder d = new StringBuilder();
            for (char ch : m.group(1).toCharArray())
                d.append(ch >= '\u0660' && ch <= '\u0669' ? (char) ('0' + (ch - '\u0660')) : ch);
            try { return Integer.parseInt(d.toString()); } catch (Exception bad) { return 0; }
        }
        return 0;
    }

    /** The key one dhikr's counter is stored under: the chapter it is in, the book's number for it and its variant. */
    static String repeatKey(int chapter, Entry e) { return "azk_" + chapter + "_" + e.n + "_" + e.v; }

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
