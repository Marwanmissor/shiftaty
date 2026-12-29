package com.marwan.shifts;

import android.content.res.Resources;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The English display name of a hospital when the user has not typed one himself.
 *
 * Ordinary words are translated from res/raw/hosp_words.txt, a facility word (hospital, center,
 * institute ...) moves to the end because that is how English orders it, and any word the file does
 * not know is spelled phonetically. So a name he invents still shows something readable, and the
 * English field in Settings is how he fixes the spelling. This is not a translator: it knows the
 * vocabulary of hospital names and nothing else.
 */
final class HospName {
    private HospName() {}

    private static Map<String, String> lex;
    private static Set<String> facility;

    private static synchronized void load(Resources r) {
        if (lex != null) return;
        Map<String, String> m = new HashMap<>();
        Set<String> f = new HashSet<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(r.openRawResource(R.raw.hosp_words), "UTF-8"))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) continue;
                boolean head = line.startsWith("!");
                if (head) line = line.substring(1).trim();
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String k = clean(line.substring(0, eq).trim()), v = line.substring(eq + 1).trim();
                if (k.length() == 0 || v.length() == 0) continue;
                m.put(k, v);
                if (head) f.add(k);
            }
        } catch (Exception e) {
            // no file, no vocabulary: everything falls back to the phonetic spelling
        }
        lex = m;
        facility = f;
    }

    static String en(Resources r, String arabic) {
        load(r);
        return en(arabic, lex, facility);
    }

    /** The name for the English UI, or "" when there is nothing usable to show. */
    static String en(String arabic, Map<String, String> words, Set<String> heads) {
        if (arabic == null) return "";
        String s = arabic.trim();
        if (s.length() == 0) return "";
        if (Translit.isLatin(s)) return s;
        String[] ws = s.split("\\s+");
        List<String> body = new ArrayList<>(), tail = new ArrayList<>();
        for (int i = 0; i < ws.length; i++) {
            String w = clean(ws[i]);
            if (w.length() == 0) continue;
            if (i + 1 < ws.length) {
                String two = w + " " + clean(ws[i + 1]);
                String hit = words.get(two);
                if (hit != null) {
                    body.add(hit);
                    i++;
                    continue;
                }
            }
            String[] hit = lookup(words, w);
            if (hit != null) {
                if (heads.contains(hit[0])) tail.add(hit[1]);
                else body.add(hit[1]);
                continue;
            }
            // a bare number is part of the name («مستشفى 6 أكتوبر»): it is kept, in Latin digits, and not
            // handed to the phonetic renderer, which has nothing to say about a digit on its own
            if (w.matches("[0-9\u0660-\u0669\u06F0-\u06F9]+")) {
                body.add(SettingsScreen.plainDigits(w));
                continue;
            }
            String ph = Translit.toLatin(ws[i]);
            if (ph.length() > 0) body.add(ph);
        }
        StringBuilder o = new StringBuilder();
        for (String p : body) if (p.length() > 0) { if (o.length() > 0) o.append(' '); o.append(p); }
        for (String p : tail) if (p.length() > 0) { if (o.length() > 0) o.append(' '); o.append(p); }
        return o.toString().trim();
    }

    /** {word in the list, its English} for a word that may carry the article: المستشفى / للمستشفى / بالمستشفى. */
    private static String[] lookup(Map<String, String> words, String w) {
        String hit = words.get(w);
        if (hit != null) return new String[]{w, hit};
        for (String pre : new String[]{"\u0627\u0644", "\u0644\u0644", "\u0628\u0627\u0644", "\u0643\u0627\u0644", "\u0641\u0627\u0644", "\u0648\u0627\u0644"}) {
            if (w.length() > pre.length() && w.startsWith(pre)) {
                String base = w.substring(pre.length());
                String h = words.get(base);
                if (h != null) return new String[]{base, h};
            }
        }
        return null;
    }

    /** Drops diacritics and the tatweel so a hand-typed name still matches the word list. */
    static String clean(String w) {
        StringBuilder o = new StringBuilder();
        for (char c : w.toCharArray()) {
            if (c >= '\u064B' && c <= '\u0652') continue;   // fatha, damma, kasra, shadda, sukun ...
            if (c == '\u0640') continue;                     // tatweel
            // the letter forms that read the same are one name when a name is looked up: the three hamza forms of
            // alef, the alef maqsura, and the ta marbuta. This is matching only - clean() never draws a name, so
            // his spelling on screen is untouched (the sealed plan's HospName item)
            if (c == '\u0623' || c == '\u0625' || c == '\u0622') c = '\u0627';
            else if (c == '\u0649') c = '\u064A';
            else if (c == '\u0629') c = '\u0647';
            o.append(c);
        }
        return o.toString().trim();
    }
}
