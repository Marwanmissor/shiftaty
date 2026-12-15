package com.marwan.shifts;
/**
 * The «شارك التطبيق» code, already encoded: the permanent APK link as a QR matrix (version 5, ECC M, mask chosen
 * by the encoder). Storing the finished matrix instead of an encoder keeps the app free of libraries and keeps the
 * modules exactly one pixel-grid unit wide at any size, so the code stays crisp when it is drawn large.
 */
final class QrData {
    private QrData() {}
    static final int N = 37;
    /** One hex string per row, most significant bit on the left, padded to a whole number of hex digits. */
    static final String[] ROWS = {
        "1fdea8af7f", "104f16c441", "174668c65d", "175e642f5d",
        "175964a75d", "1057760041", "1fd555557f", "001e7ae400",
        "117b5bc2f9", "0faacc831a", "024a68be04", "1db4bf9476",
        "1ee458f2e7", "18073cae18", "1edf61ffbc", "0cb7cf9536",
        "126425d0ee", "019115b692", "1ac255e7f4", "03ad88b636",
        "1a7aa9c4ec", "1627a967b0", "1042242e3c", "1fb372c2b4",
        "0cd6f2d1ef", "17abc46730", "04786c7e30", "01a539a587",
        "1b419ac9f6", "0015746710", "1fdd79b550", "10462fe11f",
        "175fc4d1fd", "174c9024e9", "17401976c4", "10494c9416",
        "1fdafbf2ef",
    };

    /** True when the module at column x, row y is dark. */
    static boolean dark(int x, int y) {
        if (x < 0 || y < 0 || x >= N || y >= N) return false;
        String row = ROWS[y];
        // the row is an N-bit value written in whole hex digits, so the zero padding is at the top: the leftmost
        // module is bit N-1, not the highest bit of the padded string (C-6)
        int bit = N - 1 - x;
        int hexIdx = row.length() - 1 - bit / 4;
        int nibble = Character.digit(row.charAt(hexIdx), 16);
        return ((nibble >> (bit % 4)) & 1) == 1;
    }
}
