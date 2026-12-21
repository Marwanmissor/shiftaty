package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * «ملخص الشهر»: the month written out, in the words he would use to tell someone how it went.
 *
 * It is a paragraph, not a screen: something he can read once or send to a colleague. Every figure in it comes from
 * the same Attendance the screens print, so the summary cannot disagree with the app it was written in - and it never
 * says a number the app does not print elsewhere: no hours, no averages, no projections.
 */
final class MonthSummary {

    private MonthSummary() {}

    /** The lines of the summary, one per sentence, in the order he would say them. */
    static List<String> lines(MainActivity a) {
        List<String> out = new ArrayList<>();
        Calendar ps = a.periodStart(), pe = a.periodEnd();
        String from = MainActivity.ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ps.get(Calendar.MONTH)];
        String to = MainActivity.ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[pe.get(Calendar.MONTH)];
        out.add(Loc.f(R.string.sum_title, from, to));
        PeriodAgg g = PeriodAgg.of(a, ps, pe, a.today());
        for (int h : a.hospitals()) {
            Attendance at = Attendance.of(a, g, h);
            if (!at.hasRoster()) continue;
            String line = a.hospNameShort(h) + ": " + DataLayer.attendedLine(at);
            if (at.target.isSet()) line += " · " + DataLayer.coverageLine(at);
            out.add(line);
        }
        // the leave and the make-up, said only when there is something to say
        if (g.stc[4] > 0) out.add(Loc.f(R.string.sum_leave, MainActivity.ar(g.stc[4])));
        if (g.stc[5] > 0) out.add(Loc.f(R.string.sum_absent, MainActivity.ar(g.stc[5])));
        double owed = 0;
        for (int h : a.hospitals()) owed += Attendance.of(a, g, h).deducted;
        if (owed > 0) out.add(Loc.f(R.string.sum_makeup, DataLayer.shiftsCount(owed)));
        return out;
    }

    /** The whole summary as one block of text, one line each. */
    static String text(MainActivity a) {
        StringBuilder b = new StringBuilder();
        for (String l : lines(a)) b.append(l).append('\n');
        return b.toString().trim();
    }
}
