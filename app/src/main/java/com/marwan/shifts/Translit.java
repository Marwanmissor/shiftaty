package com.marwan.shifts;

/**
 * Phonetic Arabic to Latin rendering, used only to show a hospital name in the English UI when the
 * user has not typed an English name himself. It is not a translation: it maps letters and common
 * digraphs and breaks up consonant clusters so the result can be read aloud. The English name field
 * in Settings is how he gets the spelling exactly right, and anything he types wins over this.
 */
final class Translit {
    private Translit() {}

    private static final String AR = "\u0627\u0623\u0625\u0622\u0628\u062a\u062b\u062c\u062d\u062e\u062f\u0630\u0631\u0632\u0633\u0634\u0635\u0636\u0637\u0638\u0639\u063a\u0641\u0642\u0643\u0644\u0645\u0646\u0647\u0648\u064a\u0649\u0629\u0621\u0626\u0624\u0640";
    private static final String[] LAT = {
            "a", "a", "e", "a",            // ا أ إ آ
            "b", "t", "th", "g", "h", "kh", // ب ت ث ج ح خ
            "d", "z", "r", "z", "s", "sh",  // د ذ ر ز س ش
            "s", "d", "t", "z", "a", "gh",  // ص ض ط ظ ع غ
            "f", "q", "k", "l", "m", "n",   // ف ق ك ل م ن
            "h", "w", "y", "a", "a", "", "e", "o", "" // ه و ي ى ة ء ئ ؤ ـ
    };

    /** True when the text already reads as Latin and has no Arabic letters left to render. */
    static boolean isLatin(String s) {
        boolean latin = false;
        for (char c : s.toCharArray()) {
            if (index(c) >= 0) return false;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) latin = true;
        }
        return latin;
    }

    private static int index(char c) { return AR.indexOf(c); }

    /** Phonetic Latin rendering of an Arabic name; "" when there is nothing usable to show. */
    static String toLatin(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.length() == 0) return "";
        if (isLatin(s)) return s;
        StringBuilder out = new StringBuilder();
        for (String word : s.split("\\s+")) {
            String w = word(word);
            if (w.length() == 0) continue;
            if (out.length() > 0) out.append(' ');
            out.append(w);
        }
        String[] parts = out.toString().trim().split("\\s+");
        StringBuilder cap = new StringBuilder();
        for (String p : parts) {
            if (p.length() == 0) continue;
            if (cap.length() > 0) cap.append(' ');
            cap.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        String r = cap.toString();
        // a digit counts only beside Arabic letters: «6 أكتوبر» is a place and its number is the whole point of the
        // word, while a field holding nothing but digits has no name to render and stays empty
        boolean any = false;
        for (char c : r.toCharArray()) if (Character.isLetter(c)) any = true;
        if (!any) {
            boolean arabic = false;
            for (char c : s.toCharArray()) if (index(c) >= 0) arabic = true;
            if (arabic) for (char c : r.toCharArray()) if (Character.isDigit(c)) any = true;
        }
        return any ? r : "";
    }

    private static String word(String w) {
        StringBuilder o = new StringBuilder();
        int i = 0;
        // the article: المستشفى -> el mesteshfa
        if (w.length() > 2 && (w.charAt(0) == '\u0627' || w.charAt(0) == '\u0623') && w.charAt(1) == '\u0644') {
            o.append("el ");
            i = 2;
        }
        StringBuilder body = new StringBuilder();
        for (; i < w.length(); i++) {
            char c = w.charAt(i);
            int k = index(c);
            if (k < 0) {
                // a digit or a Latin letter inside an Arabic name is part of the name: «مستشفى 6 أكتوبر» is a
                // district, and dropping the 6 turned it into a hospital called Oktober
                if (Character.isLetterOrDigit(c)) body.append(Character.toLowerCase(c));
                continue;                           // diacritics, tatweel, punctuation
            }
            if (c == '\u0648') { body.append(vowelNext(w, i) ? "w" : "u"); continue; }   // و
            // the Egyptian ending «ـيه» / «ـية» is read "eya", not "ih" or "ia": «العليميه» came out
            // "El Aalmih", which is not a word anyone can read aloud (his recording, item 6)
            if (c == '\u064a' && i + 1 == w.length() - 1 && (w.charAt(i + 1) == '\u0647' || w.charAt(i + 1) == '\u0629')) {
                body.append("eya");
                i++;
                continue;
            }
            if (c == '\u064a') {                                                            // ي
                if (i == w.length() - 1) body.append("y");                                  // family-name ending: صيدناوي -> Sednawy
                else if (vowelNext(w, i)) body.append("y");
                else if (i + 2 == w.length()) body.append("i");                             // long i before a last letter: \u0627\u0644\u0646\u064a\u0644 -> El Nil
                else body.append("e");                                                      // short vowel between two consonants
                continue;
            }
            if (c == '\u0649') { body.append("a"); continue; }                            // ى
            body.append(LAT[k]);
        }
        return o.append(clusters(body.toString().toLowerCase())).toString().trim();
    }

    /** و and ي act as consonants (w, y) when a vowel follows them, otherwise as long vowels. */
    private static boolean vowelNext(String w, int i) {
        if (i + 1 >= w.length()) return false;
        char n = w.charAt(i + 1);
        return n == '\u0627' || n == '\u0649' || n == '\u0648' || n == '\u064a' || n == '\u0629';
    }

    /** Arabic writes no short vowels, so break runs of three or more consonants with an "e". */
    static String clusters(String s) {
        // a digit is part of the name, not a consonant: «6 أكتوبر» keeps its 6 and takes no vowel beside it
        if (s.matches(".*\\d.*")) {
            StringBuilder o = new StringBuilder();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+|\\D+").matcher(s);
            while (m.find()) {
                String g = m.group();
                o.append(Character.isDigit(g.charAt(0)) ? g : clusters(g));
            }
            return o.toString();
        }
        String[] units = units(s);
        StringBuilder o = new StringBuilder();
        int i = 0;
        while (i < units.length) {
            if (isVowel(units[i])) { o.append(units[i++]); continue; }
            int j = i;
            while (j < units.length && !isVowel(units[j])) j++;
            int len = j - i;
            for (int k = i; k < j; k++) {
                o.append(units[k]);
                // a run of three or more consonants gets an "e" after every other one
                if (len >= 3 && (k - i) % 2 == 0 && k < j - 1) o.append('e');
                else if (len == 2 && i == 0 && k == i) o.append('e');   // gdid -> gedid
            }
            i = j;
        }
        return o.toString();
    }

    private static boolean isVowel(String u) { return u.length() == 1 && "aeiou".indexOf(u.charAt(0)) >= 0; }

    /** Splits Latin text into letters, keeping sh / kh / th / gh / ch together as one consonant. */
    private static String[] units(String s) {
        java.util.List<String> l = new java.util.ArrayList<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (i + 1 < s.length()) {
                String two = s.substring(i, i + 2);
                if (two.equals("sh") || two.equals("kh") || two.equals("th") || two.equals("gh") || two.equals("ch")) {
                    l.add(two); i++; continue;
                }
            }
            l.add(String.valueOf(c));
        }
        return l.toArray(new String[0]);
    }
}
