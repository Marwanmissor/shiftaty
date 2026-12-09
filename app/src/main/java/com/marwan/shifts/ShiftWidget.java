package com.marwan.shifts;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.List;

public class ShiftWidget extends AppWidgetProvider {
    /**
     * The system asks for this on the main thread, and building one widget costs about a tenth of a second: it
     * reads forty-five days and lays out three lines of text. Measured, not guessed, in WidgetCostTest. So the
     * build happens on its own thread and the main thread goes back to what it was doing.
     */
    @Override
    public void onUpdate(final Context ctx, final AppWidgetManager mgr, final int[] ids) {
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                Loc.attach(app);   // the widget can run in a fresh process, so the tables must be loaded here
                MainActivity.applyTimes(app.getSharedPreferences("shifts", Context.MODE_PRIVATE));
                RemoteViews rv = build(app);
                for (int id : ids) mgr.updateAppWidget(id, rv);
            } catch (Throwable ignored) {}
        }, "widget").start();
    }

    static void refresh(Context ctx) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(ctx);
            int[] ids = m.getAppWidgetIds(new ComponentName(ctx, ShiftWidget.class));
            if (ids.length == 0) return;
            RemoteViews rv = build(ctx);
            for (int id : ids) m.updateAppWidget(id, rv);
        } catch (Exception ignored) {}
    }

    static String clock(int h) { return MainActivity.ar(h % 12 == 0 ? 12 : h % 12) + (h < 12 ? Loc.s(R.string.s255) : Loc.s(R.string.s256)); }

    /** "8 صباحا" for a whole hour, "8:30 مساء" when the shift starts on a half or quarter hour. */
    static String clockMin(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        int h = m / 60, mm = m % 60;
        String head = MainActivity.ar(h % 12 == 0 ? 12 : h % 12);
        if (mm > 0) head += ":" + Extras.arDigits(mm < 10 ? "0" + mm : "" + mm);
        return head + (h < 12 ? Loc.s(R.string.s255) : Loc.s(R.string.s256));
    }

    static CharSequence line(SharedPreferences sp, List<int[]> l) {
        if (l.isEmpty()) return Loc.s(R.string.s121);
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        for (int[] x : l) {
            if (sb.length() > 0) sb.append("  +  ");
            if (!MainActivity.off(x[0])) {
                int hc = MainActivity.matte(sp.getInt("hc" + x[1], MainActivity.PALETTE[x[1] % MainActivity.PALETTE.length]));
                int a = sb.length();
                sb.append("●");
                sb.setSpan(new android.text.style.ForegroundColorSpan(hc), a, sb.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.append(" ");
            }
            sb.append(MainActivity.KIND_NAME[x[0]]);
            if (!MainActivity.off(x[0])) sb.append(" ").append(clockMin(ShiftStore.START_MIN[x[0]])).append(" - ").append(Reminder.hname(sp, x[1]));
        }
        return sb;
    }

    static List<int[]> at(java.util.Map<String, List<int[]>> m, String k) {
        List<int[]> l = m.get(k);
        return l == null ? new java.util.ArrayList<int[]>() : l;
    }

    static RemoteViews build(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget);
        Calendar c = Calendar.getInstance();
        boolean okDb;
        try { RosterDb.get(ctx); okDb = RosterDb.migrationError == null; } catch (Exception e) { okDb = false; }
        if (!okDb) {
            rv.setTextViewText(R.id.w_today, Loc.s(R.string.s257)); rv.setTextViewText(R.id.w_tom, ""); rv.setTextViewText(R.id.w_next, "");
            rv.setTextColor(R.id.w_today, 0xFFFF5470);
            rv.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(ctx, 1, new Intent(ctx, MainActivity.class), 201326592));
            return rv;
        }
        java.util.Map<String, List<int[]>> mp = Reminder.shiftsMap(ctx, sp, c, 45);
        List<int[]> t0 = at(mp, MainActivity.key(c));
        rv.setTextViewText(R.id.w_today, new android.text.SpannableStringBuilder(Loc.s(R.string.s258)).append(line(sp, t0)));
        rv.setTextColor(R.id.w_today, color(sp, t0));
        Calendar d = (Calendar) c.clone(); d.add(Calendar.DAY_OF_MONTH, 1);
        List<int[]> t1 = at(mp, MainActivity.key(d));
        rv.setTextViewText(R.id.w_tom, new android.text.SpannableStringBuilder(Loc.s(R.string.s259)).append(line(sp, t1)));
        rv.setTextColor(R.id.w_tom, color(sp, t1));
        CharSequence next = "";
        Calendar n = (Calendar) c.clone(); n.add(Calendar.DAY_OF_MONTH, 2);
        for (int i = 0; i < 40 && next.length() == 0; i++, n.add(Calendar.DAY_OF_MONTH, 1)) {
            List<int[]> l = at(mp, MainActivity.key(n));
            boolean w = false; for (int[] x : l) if (!MainActivity.off(x[0])) w = true;
            if (w) {
                int wd = (n.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                next = new android.text.SpannableStringBuilder(Loc.s(R.string.s260) + MainActivity.DAYS[wd] + " " + MainActivity.ar(n.get(Calendar.DAY_OF_MONTH)) + " - ").append(line(sp, l));
            }
        }
        rv.setTextViewText(R.id.w_next, next);
        PendingIntent pi = PendingIntent.getActivity(ctx, 1, new Intent(ctx, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        rv.setOnClickPendingIntent(R.id.w_root, pi);
        return rv;
    }

    static int color(SharedPreferences sp, List<int[]> l) {
        for (int[] x : l) if (!MainActivity.off(x[0])) return 0xFFE6F1FF;
        return 0xFF7A8BA8;
    }
}
