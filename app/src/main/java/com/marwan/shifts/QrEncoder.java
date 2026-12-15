package com.marwan.shifts;

import java.util.Arrays;

/**
 * Minimal QR encoder: byte mode, ECC level M, versions 1-15, no quiet zone.
 * Written by hand so the app needs no library. Result is boolean[row][column], true = dark.
 */
final class QrEncoder {
    private QrEncoder() {}

    private static final int MAX_VERSION = 15;

    /** Per version: ECC codewords per block, group-1 blocks, group-1 data codewords, group-2 blocks, group-2 data. */
    private static final int[][] ECC_M = {
        {},
        {10, 1, 16, 0, 0},
        {16, 1, 28, 0, 0},
        {26, 1, 44, 0, 0},
        {18, 2, 32, 0, 0},
        {24, 2, 43, 0, 0},
        {16, 4, 27, 0, 0},
        {18, 4, 31, 0, 0},
        {22, 2, 38, 2, 39},
        {22, 3, 36, 2, 37},
        {26, 4, 43, 1, 44},
        {30, 1, 50, 4, 51},
        {22, 6, 36, 2, 37},
        {22, 8, 37, 1, 38},
        {24, 4, 40, 5, 41},
        {24, 5, 41, 5, 42},
    };

    /** Alignment pattern centre coordinates per version. */
    private static final int[][] ALIGN = {
        {}, {},
        {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34},
        {6, 22, 38}, {6, 24, 42}, {6, 26, 46}, {6, 28, 50}, {6, 30, 54}, {6, 32, 58}, {6, 34, 62},
        {6, 26, 46, 66}, {6, 26, 48, 70},
    };

    // Finder-like 1:1:3:1:1 patterns with four light modules on one side (penalty rule 3).
    private static final boolean[] PAT_A = {true, false, true, true, true, false, true, false, false, false, false};
    private static final boolean[] PAT_B = {false, false, false, false, true, false, true, true, true, false, true};

    /** Encodes with the lowest-penalty mask. Returns null when the data does not fit version 15. */
    static boolean[][] encode(byte[] data) {
        return encode(data, -1);
    }

    /** Encodes with the given mask 0-7, or the lowest-penalty mask when forcedMask is outside 0-7. */
    static boolean[][] encode(byte[] data, int forcedMask) {
        if (data == null) return null;
        int version = pickVersion(data.length);
        if (version == 0) return null;
        int size = 17 + 4 * version;
        byte[] codewords = buildCodewords(data, version);
        boolean[][] base = new boolean[size][size];
        boolean[][] fn = new boolean[size][size];
        drawFunctionPatterns(version, base, fn);
        placeData(base, fn, codewords);
        if (forcedMask >= 0 && forcedMask <= 7) return masked(base, fn, forcedMask);
        boolean[][] best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int m = 0; m < 8; m++) {
            boolean[][] cand = masked(base, fn, m);
            int s = penalty(cand);
            if (s < bestScore) {
                bestScore = s;
                best = cand;
            }
        }
        return best;
    }

    // ---- capacity and data stream ----

    private static int dataCodewords(int v) {
        int[] p = ECC_M[v];
        return p[1] * p[2] + p[3] * p[4];
    }

    /** Smallest version that holds the data in byte mode, or 0 when none does. */
    private static int pickVersion(int n) {
        for (int v = 1; v <= MAX_VERSION; v++) {
            long countBits = v < 10 ? 8 : 16;
            long needed = 4 + countBits + 8L * n;
            if (needed <= (long) dataCodewords(v) * 8) return v;
        }
        return 0;
    }

    /** Data bits, terminator, padding, ECC per block, then interleaving. */
    private static byte[] buildCodewords(byte[] data, int v) {
        int[] p = ECC_M[v];
        int ecc = p[0];
        int b1 = p[1], d1 = p[2], b2 = p[3], d2 = p[4];
        int dataCw = dataCodewords(v);
        byte[] stream = new byte[dataCw];
        int pos = putBits(stream, 0, 0x4, 4);            // byte mode
        pos = putBits(stream, pos, data.length, v < 10 ? 8 : 16);
        for (byte b : data) pos = putBits(stream, pos, b & 0xFF, 8);
        pos += Math.min(4, dataCw * 8 - pos);             // terminator, zeros already in place
        int start = (pos + 7) / 8;
        for (int i = start; i < dataCw; i++) {
            stream[i] = (byte) (((i - start) & 1) == 0 ? 0xEC : 0x11);
        }

        int blocks = b1 + b2;
        byte[][] dataBlk = new byte[blocks][];
        byte[][] eccBlk = new byte[blocks][];
        int[] gen = rsDivisor(ecc);
        int off = 0;
        for (int b = 0; b < blocks; b++) {
            int len = b < b1 ? d1 : d2;
            dataBlk[b] = Arrays.copyOfRange(stream, off, off + len);
            eccBlk[b] = rsRemainder(dataBlk[b], gen);
            off += len;
        }

        // interleave so that burst damage is spread over all blocks
        byte[] out = new byte[dataCw + ecc * blocks];
        int k = 0;
        int maxData = Math.max(d1, d2);
        for (int i = 0; i < maxData; i++) {
            for (int b = 0; b < blocks; b++) {
                if (i < dataBlk[b].length) out[k++] = dataBlk[b][i];
            }
        }
        for (int i = 0; i < ecc; i++) {
            for (int b = 0; b < blocks; b++) out[k++] = eccBlk[b][i];
        }
        return out;
    }

    private static int putBits(byte[] buf, int pos, int val, int n) {
        for (int i = n - 1; i >= 0; i--) {
            if (((val >>> i) & 1) != 0) buf[pos >>> 3] |= (byte) (0x80 >>> (pos & 7));
            pos++;
        }
        return pos;
    }

    // ---- Reed-Solomon over GF(256), polynomial 0x11D ----

    private static int gfMul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z;
    }

    /** Generator polynomial of the given degree, leading x^degree term omitted. */
    private static int[] rsDivisor(int degree) {
        int[] r = new int[degree];
        r[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                r[j] = gfMul(r[j], root);
                if (j + 1 < degree) r[j] ^= r[j + 1];
            }
            root = gfMul(root, 2);
        }
        return r;
    }

    private static byte[] rsRemainder(byte[] data, int[] div) {
        int n = div.length;
        int[] r = new int[n];
        for (byte b : data) {
            int factor = ((b & 0xFF) ^ r[0]) & 0xFF;
            System.arraycopy(r, 1, r, 0, n - 1);
            r[n - 1] = 0;
            for (int i = 0; i < n; i++) r[i] ^= gfMul(div[i], factor);
        }
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) out[i] = (byte) r[i];
        return out;
    }

    // ---- matrix layout ----

    private static boolean bit(int v, int i) {
        return ((v >>> i) & 1) != 0;
    }

    private static void drawFunctionPatterns(int v, boolean[][] m, boolean[][] fn) {
        int size = m.length;
        drawFinder(m, fn, 0, 0);
        drawFinder(m, fn, size - 7, 0);
        drawFinder(m, fn, 0, size - 7);

        // timing patterns: alternate dark/light between the finders
        for (int i = 8; i < size - 8; i++) {
            boolean d = i % 2 == 0;
            m[6][i] = d;
            fn[6][i] = true;
            m[i][6] = d;
            fn[i][6] = true;
        }

        int[] pos = ALIGN[v];
        for (int i = 0; i < pos.length; i++) {
            for (int j = 0; j < pos.length; j++) {
                // skip the three centres that would sit on a finder
                if ((i == 0 && j == 0) || (i == 0 && j == pos.length - 1) || (i == pos.length - 1 && j == 0)) continue;
                int cx = pos[j], cy = pos[i];
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        m[cy + dy][cx + dx] = Math.max(Math.abs(dx), Math.abs(dy)) != 1;
                        fn[cy + dy][cx + dx] = true;
                    }
                }
            }
        }

        // reserve format cells; their values are written per mask later
        for (int i = 0; i <= 8; i++) {
            fn[8][i] = true;
            fn[i][8] = true;
        }
        for (int i = 0; i < 8; i++) {
            fn[8][size - 1 - i] = true;
            fn[size - 1 - i][8] = true;
        }
        drawFormat(m, 0);
        m[size - 8][8] = true;      // always-dark module
        fn[size - 8][8] = true;

        if (v >= 7) {
            int rem = v;
            for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
            int bits = (v << 12) | rem;
            for (int i = 0; i < 18; i++) {
                boolean b = bit(bits, i);
                int a = size - 11 + i % 3;
                int c = i / 3;
                m[c][a] = b;
                m[a][c] = b;
                fn[c][a] = true;
                fn[a][c] = true;
            }
        }
    }

    private static void drawFinder(boolean[][] m, boolean[][] fn, int left, int top) {
        int size = m.length;
        for (int dy = -1; dy <= 7; dy++) {
            for (int dx = -1; dx <= 7; dx++) {
                int x = left + dx, y = top + dy;
                if (x < 0 || y < 0 || x >= size || y >= size) continue;
                boolean dark = (dx >= 0 && dx <= 6 && (dy == 0 || dy == 6))
                        || (dy >= 0 && dy <= 6 && (dx == 0 || dx == 6))
                        || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4);
                m[y][x] = dark;
                fn[y][x] = true;
            }
        }
    }

    /** Writes both copies of the 15-bit format word: EC level M (bits 00), then the mask number. */
    private static void drawFormat(boolean[][] m, int mask) {
        int size = m.length;
        int data = mask;
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = ((data << 10) | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) m[i][8] = bit(bits, i);
        m[7][8] = bit(bits, 6);
        m[8][8] = bit(bits, 7);
        m[8][7] = bit(bits, 8);
        for (int i = 9; i < 15; i++) m[8][14 - i] = bit(bits, i);
        for (int i = 0; i < 8; i++) m[8][size - 1 - i] = bit(bits, i);
        for (int i = 8; i < 15; i++) m[size - 15 + i][8] = bit(bits, i);
    }

    /** Zig-zag placement from the bottom-right, skipping function modules and the vertical timing column. */
    private static void placeData(boolean[][] m, boolean[][] fn, byte[] cw) {
        int size = m.length;
        int total = cw.length * 8;
        int idx = 0;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean upward = ((right + 1) & 2) == 0;
                    int y = upward ? size - 1 - vert : vert;
                    if (!fn[y][x] && idx < total) {
                        m[y][x] = ((cw[idx >>> 3] & 0xFF) >>> (7 - (idx & 7)) & 1) != 0;
                        idx++;
                    }
                }
            }
        }
    }

    private static boolean maskBit(int mask, int x, int y) {
        switch (mask) {
            case 0: return (y + x) % 2 == 0;
            case 1: return y % 2 == 0;
            case 2: return x % 3 == 0;
            case 3: return (y + x) % 3 == 0;
            case 4: return (y / 2 + x / 3) % 2 == 0;
            case 5: return (y * x) % 2 + (y * x) % 3 == 0;
            case 6: return ((y * x) % 2 + (y * x) % 3) % 2 == 0;
            default: return ((y + x) % 2 + (y * x) % 3) % 2 == 0;
        }
    }

    private static boolean[][] masked(boolean[][] base, boolean[][] fn, int mask) {
        int size = base.length;
        boolean[][] m = new boolean[size][];
        for (int y = 0; y < size; y++) {
            m[y] = base[y].clone();
            for (int x = 0; x < size; x++) {
                if (!fn[y][x] && maskBit(mask, x, y)) m[y][x] = !m[y][x];
            }
        }
        drawFormat(m, mask);
        return m;
    }

    // ---- mask penalty (the four standard rules) ----

    private static boolean at(boolean[][] m, int a, int b, boolean vertical) {
        return vertical ? m[b][a] : m[a][b];
    }

    private static int penalty(boolean[][] m) {
        int size = m.length;
        int p = 0;
        for (int dir = 0; dir < 2; dir++) {
            boolean vert = dir == 1;
            for (int a = 0; a < size; a++) {
                // rule 1: runs of five or more of one colour
                int run = 1;
                for (int b = 1; b < size; b++) {
                    if (at(m, a, b, vert) == at(m, a, b - 1, vert)) {
                        run++;
                    } else {
                        if (run >= 5) p += run - 2;
                        run = 1;
                    }
                }
                if (run >= 5) p += run - 2;
                // rule 3: finder-like patterns
                for (int b = 0; b + 11 <= size; b++) {
                    boolean ma = true, mb = true;
                    for (int k = 0; k < 11; k++) {
                        boolean v = at(m, a, b + k, vert);
                        if (v != PAT_A[k]) ma = false;
                        if (v != PAT_B[k]) mb = false;
                    }
                    if (ma || mb) p += 40;
                }
            }
        }
        // rule 2: 2x2 blocks of one colour
        for (int y = 0; y < size - 1; y++) {
            for (int x = 0; x < size - 1; x++) {
                boolean v = m[y][x];
                if (v == m[y][x + 1] && v == m[y + 1][x] && v == m[y + 1][x + 1]) p += 3;
            }
        }
        // rule 4: dark-module balance
        int dark = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) if (m[y][x]) dark++;
        }
        int percent = dark * 100 / (size * size);
        p += (Math.abs(percent - 50) / 5) * 10;
        return p;
    }
}
