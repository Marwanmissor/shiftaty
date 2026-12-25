package com.marwan.shifts;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

/**
 * What each page is supposed to be, so the page that arrives can be checked before it is kept.
 *
 * The set publishes a manifest, and the manifest carries a page's number and its address and nothing else - no size, no
 * hash. So the pin is ours, taken from the set itself: every page's exact byte count and the first sixteen hex digits
 * of its SHA-256, written down once in `assets/mushaf-pages.txt`. A page that does not match is not written at all and
 * counts as a failure with its name, which means a mirror that changes one file cannot put a different page into the
 * book and still seal it.
 *
 * Sixteen hex digits is 64 bits: a substitution that collides with it is not a thing that happens by accident, and the
 * size is checked first, which catches truncation and the wrong file before a hash is even computed.
 */
final class MushafPins {

    /** One page's expected size and hash. */
    static final class Pin {
        final int size;
        final String hash;
        Pin(int size, String hash) { this.size = size; this.hash = hash; }
    }

    private final Map<Integer, Pin> pins = new HashMap<>();
    private int lines;

    private MushafPins(int lines) { this.lines = lines; }

    /** The table as the app ships it, from the app's assets. */
    static MushafPins load(InputStream in) throws IOException {
        MushafPins p = new MushafPins(0);
        int n = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.length() == 0 || line.startsWith("#")) continue;
                String[] f = line.split("\\s+");
                if (f.length < 3) continue;
                try {
                    p.pins.put(Integer.parseInt(f[0]), new Pin(Integer.parseInt(f[1]), f[2].toLowerCase()));
                    n++;
                } catch (NumberFormatException ignored) { }
            }
        }
        p.lines = n;
        return p;
    }

    /** The pins from an already-loaded table, for a test. */
    static MushafPins of(Map<Integer, Pin> m) {
        MushafPins p = new MushafPins(m.size());
        p.pins.putAll(m);
        return p;
    }

    int count() { return lines; }

    Pin pin(int page) { return pins.get(page); }

    /** True when the page is exactly what the set says it is. */
    boolean ok(int page, byte[] bytes) {
        Pin p = pins.get(page);
        if (p == null || bytes == null) return false;
        if (bytes.length != p.size) return false;
        return p.hash.equals(hash(bytes));
    }

    /** The first sixteen hex digits of the page's SHA-256. */
    static String hash(byte[] bytes) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest(bytes);
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 8; i++) b.append(String.format("%02x", h[i]));
            return b.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
