package com.marwan.shifts;

/**
 * Version names compared as numbers, the way the release tags are written: v4.4.3.1 is four parts, v4.5 is two.
 * A beta carries a "-betaN" tail (v5.0.0-beta2), which sorts above the release before it and below the same
 * number without the tail. A tag that is neither is ignored rather than guessed at, so a stray tag can never
 * look like an update.
 */
final class Version {
    private Version() {}

    /** "v4.4.3.1" or "4.4.3.1" to {4,4,3,1}, and "v5.0.0-beta2" to {5,0,0}; null when it is neither. */
    static int[] parse(String s) {
        if (s == null) return null;
        s = s.trim();
        if (s.length() > 0 && (s.charAt(0) == 'v' || s.charAt(0) == 'V')) s = s.substring(1);
        if (s.length() == 0) return null;
        String core = s;
        int dash = s.indexOf('-');
        if (dash >= 0) {
            // only a numbered beta is a version; "v4.4.4-beta" or "-rc1" stay unreadable
            if (betaOf(s) <= 0) return null;
            core = s.substring(0, dash);
        }
        String[] parts = core.split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (p.length() == 0 || p.length() > 4) return null;
            for (int c = 0; c < p.length(); c++) if (!ShiftStore.dig(p.charAt(c))) return null;
            out[i] = Integer.parseInt(p);
        }
        return out;
    }

    /**
     * Which beta the name is: 0 for a plain release, 1 or more for "-betaN", -1 when the tail is not a beta.
     * A plain release beats any beta of the same number.
     */
    static int betaOf(String s) {
        if (s == null) return -1;
        s = s.trim();
        if (s.length() > 0 && (s.charAt(0) == 'v' || s.charAt(0) == 'V')) s = s.substring(1);
        int dash = s.indexOf('-');
        if (dash < 0) return 0;
        String tail = s.substring(dash + 1);
        if (!tail.regionMatches(true, 0, "beta", 0, 4)) return -1;
        String num = tail.substring(4);
        if (num.length() == 0 || num.length() > 4) return -1;
        for (int c = 0; c < num.length(); c++) if (!ShiftStore.dig(num.charAt(c))) return -1;
        int n = Integer.parseInt(num);
        return n > 0 ? n : -1;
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
        if (a == null || b == null) return false;
        int byNumber = compare(a, b);
        if (byNumber != 0) return byNumber > 0;
        // same number: a plain release is newer than a beta, and beta2 is newer than beta1
        return rank(tag) > rank(current);
    }

    /** A plain release ranks above every beta of the same number; a beta ranks by its number. */
    private static int rank(String s) {
        int beta = betaOf(s);
        return beta == 0 ? Integer.MAX_VALUE : beta;
    }

    /** The tag without its leading v, for printing. */
    static String plain(String tag) {
        if (tag == null) return "";
        tag = tag.trim();
        return tag.length() > 0 && (tag.charAt(0) == 'v' || tag.charAt(0) == 'V') ? tag.substring(1) : tag;
    }
}
