package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * «دوّر في الروستر»: a search over the roster he has written, not a filter of the month on screen.
 *
 * It matches what he would type to find a day again: a hospital's name (in either language, full or short), a shift's
 * code or its name, a note he wrote on a day, or a day's date as he writes it. The result is the day, its hospital and
 * its shift, so a tap can take him to it.
 *
 * The search covers the periods the app keeps, newest first, and stops at a limit so a query like «ا» cannot build
 * ten thousand rows.
 */
final class RosterSearch {

    private final MainActivity a;

    RosterSearch(MainActivity a) { this.a = a; }

    /** One day found: which day, which shift on it, and the line that says what it is. */
    static final class Hit {
        final Calendar day;
        final int[] shift;
        Hit(Calendar day, int[] shift) { this.day = day; this.shift = shift; }
    }

    static final int LIMIT = 60;

    /**
     * The days that match, newest first. A query of one letter is allowed but capped: he types a name, and a name is
     * two letters or more in both languages, so the cap is only there to keep a stray keystroke from walking the year.
     */
    List<Hit> find(String query) {
        List<Hit> out = new ArrayList<>();
        String q = digits(query == null ? "" : query.trim().toLowerCase());
        if (q.length() == 0) return out;
        // the months on both sides of this one, this one first: the search walked backwards only, so a shift he had
        // already written for next month could not be found at all (the fourth review, item 1)
        for (int step = 0; step < 24 && out.size() < LIMIT; step++) {
            int off = step == 0 ? 0 : (step % 2 == 1 ? -(step + 1) / 2 : step / 2);
            Calendar ps = PeriodCalc.start(a.today(), a.startDay(), off);
            Calendar pe = PeriodCalc.end(ps);
            // a day cursor, not a raw clone: a midnight on the clock change skipped or repeated a day
            Calendar d = DataLayer.dayCursor(pe);
            while (!d.before(ps) && out.size() < LIMIT) {
                String k = MainActivity.key(d);
                for (int[] s : a.shiftsOn(k)) {
                    if (matches(k, d, s, q)) out.add(new Hit((Calendar) d.clone(), s));
                    if (out.size() >= LIMIT) break;
                }
                d.add(Calendar.DAY_OF_MONTH, -1);
            }
        }
        return out;
    }

    boolean matches(String key, Calendar day, int[] s, String q) {
        // the date, as he would type it: the number, or the month and the number
        if (String.valueOf(day.get(Calendar.DAY_OF_MONTH)).contains(q)) return true;
        // the month's own name, as he writes it: «ديسمبر», beside the number he could have typed
        // the query is folded to lower case before it gets here, so the month has to be folded too: «December» was
        // never matched by «december», and an English month search found nothing at all
        if (MainActivity.MONTHS[day.get(Calendar.MONTH)].toLowerCase(java.util.Locale.ROOT).contains(q)) return true;
        String code = MainActivity.KIND_NAME[s[0]] == null ? "" : MainActivity.KIND_NAME[s[0]].toLowerCase();
        if (code.contains(q)) return true;
        // the word he reads on the day, and each mark spelled out: «N», «إجازة», «متأخر», «خصم»
        String label = a.kindLbl(s);
        if (label != null && label.toLowerCase().contains(q)) return true;
        if (s.length > 2 && UiKit.stText(s[2]).toLowerCase().contains(q)) return true;
        if (!MainActivity.off(s[0])) {
            String full = a.hospName(s[1]).toLowerCase(), shortName = a.hospNameShort(s[1]).toLowerCase();
            if (full.contains(q) || shortName.contains(q)) return true;
        }
        String note = a.note(key, s);
        return note != null && digits(note.toLowerCase()).contains(q);
    }

    /**
     * A query in the digits he actually types. The day is compared against "15", and he writes ١٥, so a search in
     * Arabic-Indic digits found nothing at all. Both Arabic-Indic and the Persian forms fold onto ASCII.
     */
    static String digits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '\u0660' && c <= '\u0669') b.append((char) ('0' + (c - '\u0660')));
            else if (c >= '\u06F0' && c <= '\u06F9') b.append((char) ('0' + (c - '\u06F0')));
            else b.append(c);
        }
        return b.toString();
    }

    /** The line under a result: the day, then what is on it. */
    String line(Hit h) {
        String date = MainActivity.ar(h.day.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[h.day.get(Calendar.MONTH)];
        if (MainActivity.off(h.shift[0])) return date + " · " + a.kindLbl(h.shift);
        return date + " · " + a.hospNameShort(h.shift[1]) + " · " + a.kindLbl(h.shift);
    }
}
