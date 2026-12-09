package com.marwan.shifts;

/**
 * Version names compared as numbers, the way the release tags are written: v4.4.3.1 is four parts, v4.5 is two.
 * A tag that is not a plain dotted number is ignored rather than guessed at, so a stray tag can never look like
 * an update.
 */
final class Version {
    private Version() {}

    /** "v4.4.3.1" or "4.4.3.1" to {4,4,3,1}; null when it is not a dotted number. */
    static int[] parse(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.length() > 0 && (s.charAt(0) == 'v' || s.charAt(0) == 'V')) s = s.substring(1);
        if (s.length() == 0) return null;
        String[] parts = s.split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (p.length() == 0 || p.length() > 4) return null;
            for (int c = 0; c < p.length(); c++) if (!ShiftStore.dig(p.charAt(c))) return null;
            out[i] = Integer.parseInt(p);
        }
        return out;
    }

    /** Negative when a is older, 0 when they are the same, positive when a is newer. Missing parts count as 0. */
    static int compare(int[] a, int[] b) {
        if (a == null || b == null) return 0;
        int n = Math.max(a.length, b.length);
        for (int i = 0; i < n; i++) {
            int x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    /** True when the tag on the release is a newer version than the one running. */
    static boolean newer(String tag, String current) {
        int[] a = parse(tag), b = parse(current);
        return a != null && b != null && compare(a, b) > 0;
    }

    /** The tag without its leading v, for printing. */
    static String plain(String tag) {
        if (tag == null) return "";
        tag = tag.trim();
        return tag.length() > 0 && (tag.charAt(0) == 'v' || tag.charAt(0) == 'V') ? tag.substring(1) : tag;
    }
}
