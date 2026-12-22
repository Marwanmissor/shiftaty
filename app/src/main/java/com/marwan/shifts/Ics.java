package com.marwan.shifts;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds an iCalendar (.ics) file so the roster can be added to Google / Samsung / Outlook calendars (pure Java,
 * unit tested). Times are "floating" local times (no time zone), which every calendar app shows as written.
 */
final class Ics {
    private Ics() {}

    private static final String CRLF = "\r\n";

    private static String two(int n) { return n < 10 ? "0" + n : String.valueOf(n); }

    /** "2026-12-09" plus minutes after midnight (may pass 1440 for the next day) -> "20261209T200000". */
    static String stamp(String date, int minutes) {
        int y = Integer.parseInt(date.substring(0, 4)), m = Integer.parseInt(date.substring(5, 7)), d = Integer.parseInt(date.substring(8, 10));
        // UTC on purpose: these are floating wall-clock strings, so no zone's clock change may move them (C-1)
        java.util.Calendar c = new java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(y, m - 1, d, 0, 0, 0);
        c.add(java.util.Calendar.MINUTE, minutes);
        return c.get(java.util.Calendar.YEAR) + two(c.get(java.util.Calendar.MONTH) + 1) + two(c.get(java.util.Calendar.DAY_OF_MONTH))
                + "T" + two(c.get(java.util.Calendar.HOUR_OF_DAY)) + two(c.get(java.util.Calendar.MINUTE)) + "00";
    }

    /** "2026-12-09" plus days -> "20261209" (all-day events). */
    static String dateOnly(String date, int plusDays) {
        int y = Integer.parseInt(date.substring(0, 4)), m = Integer.parseInt(date.substring(5, 7)), d = Integer.parseInt(date.substring(8, 10));
        java.util.Calendar c = new java.util.GregorianCalendar(y, m - 1, d, 12, 0, 0);
        c.add(java.util.Calendar.DAY_OF_MONTH, plusDays);
        return c.get(java.util.Calendar.YEAR) + two(c.get(java.util.Calendar.MONTH) + 1) + two(c.get(java.util.Calendar.DAY_OF_MONTH));
    }

    /** RFC 5545 text escaping. */
    static String esc(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "").replace("\n", "\\n");
    }

    private static int utf8(int cp) { return cp < 0x80 ? 1 : cp < 0x800 ? 2 : cp < 0x10000 ? 3 : 4; }

    /** Lines longer than 75 bytes (UTF-8) continue on the next line after one space, never inside a character. */
    static void fold(StringBuilder out, String line) {
        int i = 0, limit = 75;
        boolean first = true;
        if (line.length() == 0) { out.append(CRLF); return; }
        while (i < line.length()) {
            int bytes = first ? 0 : 1, j = i;
            while (j < line.length()) {
                int cp = line.codePointAt(j), w = utf8(cp);
                if (bytes + w > limit) break;
                bytes += w; j += Character.charCount(cp);
            }
            if (!first) out.append(' ');
            out.append(line, i, j).append(CRLF);
            i = j; first = false;
        }
    }

    static final class Builder {
        private final StringBuilder sb = new StringBuilder();
        private final String stampNow;
        private int n = 0;
        private final java.util.HashMap<String, Integer> seen = new java.util.HashMap<>();

        /** The same event gets the same UID on every export: its date and start, and how many were already in that slot (C-8). */
        private String uid(String slot) {
            Integer k = seen.get(slot);
            int i = k == null ? 0 : k;
            seen.put(slot, i + 1);
            n++;
            return "UID:shiftaty-" + slot + "-" + i + "@shiftaty";
        }

        Builder(String calName, String nowStamp) {
            stampNow = nowStamp;
            fold(sb, "BEGIN:VCALENDAR");
            fold(sb, "VERSION:2.0");
            fold(sb, "PRODID:-//Shiftaty//Roster//EN");
            fold(sb, "CALSCALE:GREGORIAN");
            fold(sb, "X-WR-CALNAME:" + esc(calName));
        }

        /** A timed event; start and end are minutes after midnight of `date` (end may pass 1440). */
        Builder timed(String date, int startMin, int endMin, String summary, String desc) {
            return timed(date, startMin, endMin, summary, desc, null);
        }

        /**
         * The same, with the event's own identity in its UID. The UID was built from the slot and from how many
         * events the export had already put in that slot, so adding one shift renumbered the events after it: the
         * calendar kept the old ones and added the new ones, and every later event was duplicated.
         */
        Builder timed(String date, int startMin, int endMin, String summary, String desc, String id) {
            fold(sb, "BEGIN:VEVENT");
            fold(sb, uid(date + "-" + startMin + (id == null || id.length() == 0 ? "" : "-" + id)));
            fold(sb, "DTSTAMP:" + stampNow);
            fold(sb, "DTSTART:" + stamp(date, startMin));
            fold(sb, "DTEND:" + stamp(date, endMin));
            fold(sb, "SUMMARY:" + esc(summary));
            if (desc != null && desc.length() > 0) fold(sb, "DESCRIPTION:" + esc(desc));
            fold(sb, "END:VEVENT");
            return this;
        }

        /** An all-day event (leave). */
        Builder allDay(String date, String summary) {
            fold(sb, "BEGIN:VEVENT");
            fold(sb, uid(date + "-day"));
            fold(sb, "DTSTAMP:" + stampNow);
            fold(sb, "DTSTART;VALUE=DATE:" + dateOnly(date, 0));
            fold(sb, "DTEND;VALUE=DATE:" + dateOnly(date, 1));
            fold(sb, "SUMMARY:" + esc(summary));
            fold(sb, "TRANSP:TRANSPARENT");
            fold(sb, "END:VEVENT");
            return this;
        }

        int count() { return n; }

        String build() {
            StringBuilder o = new StringBuilder(sb);
            fold(o, "END:VCALENDAR");
            return o.toString();
        }
    }
}
