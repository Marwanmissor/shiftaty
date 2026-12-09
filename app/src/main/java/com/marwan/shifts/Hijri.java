package com.marwan.shifts;

import java.util.Calendar;

/**
 * The Hijri date under the Gregorian one in the header. Android 7 and up carries the Umm al-Qura calendar
 * (the one Saudi Arabia uses, and the one the approved header render was drawn with), so that is what the app
 * shows there. On older phones, which have no ICU, the same date comes from the tabular calendar, which can
 * differ by a day: it is the closest thing available without shipping a month table.
 */
final class Hijri {
    private Hijri() {}

    /** Arabic month names, index 1..12. */
    static final String[] MONTHS_AR = {
        "", "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };
    static final String[] MONTHS_EN = {
        "", "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah"
    };

    /** {year, month 1..12, day} for a Gregorian calendar day. */
    static int[] of(Calendar greg) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 24) return umalqura(greg);
        } catch (Throwable ignored) {}
        return tabular(greg.get(Calendar.YEAR), greg.get(Calendar.MONTH) + 1, greg.get(Calendar.DAY_OF_MONTH));
    }

    private static int[] umalqura(Calendar greg) {
        android.icu.util.Calendar ic = android.icu.util.Calendar.getInstance(
                android.icu.util.TimeZone.getDefault(),
                new android.icu.util.ULocale("ar_SA@calendar=islamic-umalqura"));
        ic.setTimeInMillis(greg.getTimeInMillis());
        return new int[]{ic.get(android.icu.util.Calendar.YEAR), ic.get(android.icu.util.Calendar.MONTH) + 1,
                ic.get(android.icu.util.Calendar.DAY_OF_MONTH)};
    }

    /** Kuwaiti algorithm: arithmetic, no tables, good enough as the pre-7.0 fallback. */
    private static int[] tabular(int y, int m, int d) {
        long jd = (1461L * (y + 4800 + (m - 14) / 12)) / 4 + (367L * (m - 2 - 12 * ((m - 14) / 12))) / 12
                - (3L * ((y + 4900 + (m - 14) / 12) / 100)) / 4 + d - 32075;
        long l = jd - 1948440 + 10632;
        long n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        long j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        int month = (int) ((24 * l) / 709);
        int day = (int) (l - (709 * month) / 24);
        int year = (int) (30 * n + j - 30);
        if (month < 1) month = 1;
        if (month > 12) month = 12;
        return new int[]{year, month, day};
    }

    /** "٢٩ جمادى الآخرة ١٤٤٨" in Arabic, "29 Jumada al-Akhirah 1448" in English. */
    static String label(Calendar greg) {
        int[] h = of(greg);
        String month = (Loc.en ? MONTHS_EN : MONTHS_AR)[h[1]];
        return Loc.num(h[2]) + " " + month + " " + Loc.num(h[0]);
    }
}
