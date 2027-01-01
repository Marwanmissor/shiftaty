package com.marwan.shifts;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class ShiftWidget extends AppWidgetProvider {
    /**
     * One build at a time, on one thread. A thread per onUpdate stacked up whenever the system asked twice in a
     * row, and refresh() built on whatever thread called it - the app's main thread among them - so two builds
     * could read and write the same views at once.
     */
    private static final java.util.concurrent.ExecutorService WORKER =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "widget");
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            });
    /**
     * A build already queued for every widget is enough: the next one would read the same roster and draw the same
     * thing. Builds for one widget (a resize) are never merged, so they cannot swallow a full refresh.
     */
    private static final java.util.concurrent.atomic.AtomicBoolean QUEUED =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** Row ids in each layout: the day label, the code badge and its background, the text, the hospital, the row. */
    private static final int[][] ROWS = {
            {R.id.w_day0, R.id.w_badge0, R.id.w_badgebg0, R.id.w_code0, R.id.w_info0, R.id.w_hosp0, R.id.w_rowbg0},
            {R.id.w_day1, R.id.w_badge1, R.id.w_badgebg1, R.id.w_code1, R.id.w_info1, R.id.w_hosp1, R.id.w_rowbg1},
            {R.id.w_day2, R.id.w_badge2, R.id.w_badgebg2, R.id.w_code2, R.id.w_info2, R.id.w_hosp2, R.id.w_rowbg2}};
    /** The row containers, so a row with no day on it can be taken out of the widget instead of drawn empty. */
    private static final int[] ROWBOX = {R.id.w_r0, R.id.w_r1, R.id.w_r2};

    /** Badge letters by kind; a kind with no letter gets no badge. */
    private static final String[] CODE = new String[10];
    static {
        CODE[0] = "D"; CODE[1] = "N"; CODE[2] = "X"; CODE[5] = "A"; CODE[6] = "B"; CODE[8] = "AC"; CODE[9] = "BC";
    }

    @Override
    public void onUpdate(final Context ctx, final AppWidgetManager mgr, final int[] ids) {
        // the system asks for this on the main thread, and building one widget costs about a tenth of a second:
        // it reads forty-five days and lays out three rows of text. Measured, not guessed, in WidgetCostTest.
        post(ctx.getApplicationContext(), ids);
    }

    /** A resize or a move of the size class: only this widget is redrawn, in the layout its new height asks for. */
    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle newOptions) {
        post(ctx.getApplicationContext(), new int[] {id});
    }

    /** Rebuilds every widget on the home screen. Safe from any thread: the build itself is queued. */
    /** How many times the widget has been asked to redraw. A test seam, like PeriodAgg.NOW, and nothing reads it. */
    static volatile int refreshes;

    static void refresh(Context ctx) {
        refreshes++;
        post(ctx.getApplicationContext(), null);
    }

    /** The action that redraws the widget at the moment its next-prayer line goes stale. */
    static String tickAction(Context ctx) { return ctx.getPackageName() + ".WIDGET_TICK"; }

    /**
     * The moment the widget's next-prayer line stops being true: the next prayer still ahead in Cairo, or midnight when
     * the day's prayers are all gone and the line switches to tomorrow's first one. Zero when the times are not
     * cached, because then there is no line to go stale.
     */
    static long nextTickAt(SharedPreferences sp) {
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        String[] t = PrayerCache.day(sp, MainActivity.key(now));
        int min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        if (t != null) {
            for (int i = 0; i < t.length && i < 5; i++) {
                if (t[i] == null || t[i].length() < 4) continue;
                int p = minutes(t[i]);
                if (p <= min) continue;
                Calendar at = (Calendar) now.clone();
                at.set(Calendar.HOUR_OF_DAY, p / 60);
                at.set(Calendar.MINUTE, p % 60);
                at.set(Calendar.SECOND, 5);
                at.set(Calendar.MILLISECOND, 0);
                return at.getTimeInMillis();
            }
        }
        Calendar mid = (Calendar) now.clone();
        mid.add(Calendar.DAY_OF_MONTH, 1);
        mid.set(Calendar.HOUR_OF_DAY, 0);
        mid.set(Calendar.MINUTE, 1);
        mid.set(Calendar.SECOND, 0);
        mid.set(Calendar.MILLISECOND, 0);
        return mid.getTimeInMillis();
    }

    /** Books that redraw. Inexact: the line only has to stop naming a prayer that has gone, not to the second. */
    static void scheduleTick(Context ctx) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE);
            long at = nextTickAt(sp);
            if (at <= 0) return;
            android.app.AlarmManager am = (android.app.AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            android.content.Intent i = new android.content.Intent(ctx, ShiftWidget.class).setAction(tickAction(ctx));
            int flags = android.os.Build.VERSION.SDK_INT >= 23
                    ? android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
                    : android.app.PendingIntent.FLAG_UPDATE_CURRENT;
            android.app.PendingIntent pi = android.app.PendingIntent.getBroadcast(ctx, 4711, i, flags);
            am.set(android.app.AlarmManager.RTC, at, pi);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onReceive(Context ctx, android.content.Intent intent) {
        CrashLog.install(ctx);
        super.onReceive(ctx, intent);
        if (intent != null && tickAction(ctx).equals(intent.getAction())) refresh(ctx);
    }

    private static void post(final Context app, final int[] only) {
        if (only == null && !QUEUED.compareAndSet(false, true)) return;
        WORKER.execute(() -> {
            if (only == null) QUEUED.set(false);   // before the roster is read: a change that lands during this build queues one more
            try {
                Loc.attach(app);   // the widget can run in a fresh process, so the tables must be loaded here
                // and so must the app's own typeface: the widget can be the first thing that draws after the process
                // starts, and without this it came out in the system font while the rest of the app was Plex
                Fonts.load(app);
                MainActivity.applyTimes(app.getSharedPreferences("shifts", Context.MODE_PRIVATE));
                AppWidgetManager m = AppWidgetManager.getInstance(app);
                int[] ids = only != null ? only : m.getAppWidgetIds(new ComponentName(app, ShiftWidget.class));
                if (ids == null || ids.length == 0) return;
                Data d = load(app);   // one roster read for every widget on the screen
                for (int id : ids) m.updateAppWidget(id, render(app, d, layoutFor(m, id), widthOf(m, id)));
                // the next-prayer line is a clock reading, and nothing redraws the widget when a prayer passes: the
                // system's own update can be half an hour away or deferred, so the widget asked for the moment the
                // line goes stale instead of naming a prayer that has already gone (the review's claim, 24 December)
                scheduleTick(app);
            } catch (Throwable ignored) {
            }
        });
    }

    /**
     * «المغرب ٥:١٩» for the next prayer still ahead today, or the first one tomorrow once the day's are gone. Null
     * when the times are not cached yet, which is the state before the app has ever fetched them.
     */
    static String nextPrayer(Context ctx, SharedPreferences sp) {
        try {
            // Cairo, not the phone's zone: the times in the cache are Cairo's, and a phone set to another country
            // picked the prayer by a clock the times were never written in (the beta4 work order, item 3)
            Calendar now = Calendar.getInstance(Reminder.CAIRO);
            int min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
            String[] t = PrayerCache.day(sp, MainActivity.key(now));
            if (t != null) for (int i = 0; i < t.length && i < 5; i++) {
                if (t[i] == null || t[i].length() < 4) continue;
                int p = minutes(t[i]);
                if (p <= min) continue;
                return Loc.s(Reminder.prayerName(i)) + " " + Prayer.fmt12(t[i], !Loc.en);
            }
            Calendar tm = (Calendar) now.clone();
            tm.add(Calendar.DAY_OF_MONTH, 1);
            String[] n = PrayerCache.day(sp, MainActivity.key(tm));
            if (n == null || n.length == 0 || n[0] == null) return null;
            return Loc.s(R.string.s244) + " " + Loc.s(Reminder.prayerName(0)) + " " + Prayer.fmt12(n[0], !Loc.en);
        } catch (Throwable t) { return null; }
    }

    /** "05:19" as minutes past midnight. */
    static int minutes(String hhmm) {
        try {
            int c = hhmm.indexOf(':');
            if (c < 0) return -1;
            return Integer.parseInt(hhmm.substring(0, c).trim()) * 60 + Integer.parseInt(hhmm.substring(c + 1).trim());
        } catch (Throwable t) { return -1; }
    }

    /** How wide the launcher says this widget is, in dp; 0 when it does not say. */
    static int widthOf(AppWidgetManager m, int id) {
        Bundle o = m.getAppWidgetOptions(id);
        return o == null ? 0 : Math.max(0, o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0));
    }

    /** The layout a widget's size asks for: one line a row, the hospital under it, or the large type. */
    static int layoutFor(AppWidgetManager m, int id) {
        Bundle o = m.getAppWidgetOptions(id);
        if (o == null) return pick(0, 0);
        return pick(o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
                o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0));
    }

    /**
     * How wide the three row layouts need to be: the day, the shift code and the shift's own text share one line, and
     * under this the text column is squeezed to an ellipsis that says nothing. The widget's own four-cell width is
     * 250dp and a launcher will drag it down to 110dp, so this is a size he can actually make.
     */
    static final int ROW_MIN_W = 180;

    /**
     * The layout for a cell {@code wDp} wide and {@code hDp} tall: four sizes, and the smallest still shows today and
     * opens it.
     *
     * The height alone used to choose, so a widget dragged to two cells wide and four tall kept a row built for four
     * cells and printed the shift's text as an ellipsis. Width decides first, because a row that cannot fit its three
     * pieces is the one thing no height can fix; below {@link #ROW_MIN_W} the widget shows today alone, which is the
     * one row that fits what it has. A launcher that reports no size at all (0) keeps the height-only choice it
     * always had, rather than being dropped to the smallest layout on a guess.
     */
    static int pick(int hDp, int wDp) {
        if (wDp > 0 && wDp < ROW_MIN_W) return R.layout.widget_xs;
        return hDp >= 220 ? R.layout.widget_l : hDp >= 150 ? R.layout.widget_m : hDp >= 110 ? R.layout.widget : R.layout.widget_xs;
    }

    /** What the three rows say, read once per build. {@code days} is null when the roster could not be opened. */
    static final class Data {
        final boolean dbError;
        final Day[] days;
        Data(boolean dbError, Day[] days) { this.dbError = dbError; this.days = days; }
    }

    /** One row's day: its date and every roster entry on it. */
    static final class Day {
        final Calendar date;
        final List<int[]> shifts;
        Day(Calendar date, List<int[]> shifts) { this.date = date; this.shifts = shifts; }
    }

    static Data load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        boolean okDb;
        try { RosterDb.get(ctx); okDb = RosterDb.migrationError == null; } catch (Exception e) { okDb = false; }
        if (!okDb) return new Data(true, null);
        Calendar c = Calendar.getInstance();
        // read from yesterday too: a night shift that began yesterday and is still running belongs on today's row
        Calendar from = (Calendar) c.clone();
        from.add(Calendar.DAY_OF_MONTH, -1);
        // only the roster on screen: the widget used to draw every hospital on the phone, so a shift that belongs
        // to another roster showed up in it
        Map<String, List<int[]>> mp = Reminder.shiftsMap(ctx, sp, from, 46, DataLayer.onScreenMask(sp));
        return new Data(false, rows(mp, c, c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)));
    }

    /**
     * Picks the three rows from a roster map: today, the first working day after it, and the working day after that.
     * A night that began yesterday and is still running at {@code nowMin} is shown on today's row. Days with only
     * off or leave or absence are skipped for the two later rows. A missing row is null. Pure: no Android calls.
     */
    static Day[] rows(Map<String, List<int[]>> mp, Calendar today, int nowMin) {
        Day[] out = new Day[3];
        List<int[]> now = new ArrayList<int[]>();
        Calendar y = (Calendar) today.clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        for (int[] x : at(mp, DataLayer.key(y))) {
            if (!working(x) || x[0] >= ShiftStore.END_MIN.length) continue;
            int end = ShiftStore.END_MIN[x[0]];
            if (end > 1440 && nowMin < end - 1440) now.add(x);
        }
        now.addAll(at(mp, DataLayer.key(today)));
        out[0] = new Day((Calendar) today.clone(), now);
        Calendar d = (Calendar) today.clone();
        int found = 0;
        for (int i = 1; i < 45 && found < 2; i++) {
            d.add(Calendar.DAY_OF_MONTH, 1);
            List<int[]> l = at(mp, DataLayer.key(d));
            if (!hasWork(l)) continue;
            out[1 + found] = new Day((Calendar) d.clone(), l);
            found++;
        }
        return out;
    }

    /** A roster entry is a shift he works: not off, not leave, not absence. */
    /**
     * The word for a day with no working shift. A blank day is a day he has not recorded, and «أوف» on the home
     * screen is a statement about it that he never made; a leave day and an absence each say their own word.
     */
    static String emptyDayWord(java.util.List<int[]> shifts) {
        String word = "";
        if (shifts == null) return word;
        for (int[] x : shifts) {
            int stv = x.length > 2 ? x[2] : 0;
            if (ShiftStore.isLeave(stv)) return Loc.s(R.string.word_leave);
            if (ShiftStore.isAbsent(stv)) return Loc.s(R.string.word_absent);
            if (ShiftStore.off(x[0])) word = Loc.s(R.string.widget_off);
        }
        return word;
    }

    static boolean working(int[] x) {
        return !ShiftStore.off(x[0]) && !(x.length > 2 && ShiftStore.noWork(x[2]));
    }

    static boolean hasWork(List<int[]> l) {
        for (int[] x : l) if (working(x)) return true;
        return false;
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

    static List<int[]> at(Map<String, List<int[]>> m, String k) {
        List<int[]> l = m.get(k);
        return l == null ? new ArrayList<int[]>() : l;
    }

    static RemoteViews build(Context ctx) { return render(ctx, load(ctx), R.layout.widget); }

    static RemoteViews render(Context ctx, Data d, int layout) { return render(ctx, d, layout, 0); }

    /**
     * The card at the width the launcher gives it. {@code wDp} is that width, so the one-line row is fitted to the
     * room it really has; 0 means the width is not known and the smallest cell's estimate is used.
     */
    static RemoteViews render(Context ctx, Data d, int layout, int wDp) {
        SharedPreferences sp = ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), layout);
        PendingIntent pi = PendingIntent.getActivity(ctx, 1, new Intent(ctx, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        rv.setOnClickPendingIntent(R.id.w_root, pi);
        // the widget states its own direction from the app's language, the way the calendar's codes row does: the
        // launcher hands a widget the phone's direction, so an app running in Arabic on an English phone drew the
        // whole card backwards - the hospital first and today last
        rv.setInt(R.id.w_root, "setLayoutDirection", Loc.direction());
        // the card is painted before anything can return early: the lock and the read error used to return above the
        // colouring, and widget_bg is white, so a locked or broken widget was a white block on an AMOLED screen
        // (the third review, item 7)
        int themeId = UiKit.resolve(ctx, Selection.of(ctx).id(ctx));
        int[] pal = UiKit.palette(ctx, themeId);
        rv.setInt(R.id.w_bg, "setColorFilter", pal[0]);
        if (AppLock.up(ctx)) {
            // the app is behind its lock, so the widget says so instead of printing the shifts beside it
            for (int[] ids : ROWS) {
                // the row backgrounds are white in the layout, and this return is above the colouring below: a locked
                // widget was three white bars on an AMOLED card (the beta4 work order, item 3)
                rv.setInt(ids[6], "setColorFilter", pal[1]);
                rv.setViewVisibility(ids[1], View.GONE);
                // the letter of the last build stayed on the locked row: the widget said «مقفول» with a shift's
                // code printed beside it, which is the roster showing through the lock
                rv.setViewVisibility(ids[3], View.GONE);
                rv.setTextViewText(ids[3], "");
                rv.setTextViewText(ids[4], "");
                rv.setTextViewText(ids[0], "");
                rv.setTextViewText(ids[5], "");
            }
            rv.setViewVisibility(R.id.w_prayer, View.GONE);
            // one line on a locked widget: the two rows under it have nothing to say and were drawn as empty cards
            rv.setViewVisibility(ROWBOX[1], View.GONE);
            rv.setViewVisibility(ROWBOX[2], View.GONE);
            rv.setTextViewText(R.id.w_title, Loc.s(R.string.app_name));
            rv.setTextViewText(ROWS[0][4], Loc.s(R.string.widget_locked));
            rv.setTextColor(R.id.w_title, pal[5]);
            rv.setTextColor(ROWS[0][4], pal[6]);
            return rv;
        }
        if (d.dbError) {
            for (int[] ids : ROWS) {
                rv.setInt(ids[6], "setColorFilter", pal[1]);
                rv.setViewVisibility(ids[1], View.GONE); rv.setTextViewText(ids[4], ""); rv.setTextViewText(ids[0], "");
                rv.setViewVisibility(ids[3], View.GONE); rv.setTextViewText(ids[3], "");
            }
            // one row can carry the error: the two rows under it have nothing to say, and the prayer time is not a
            // thing to print beside "the roster could not be read"
            rv.setViewVisibility(R.id.w_prayer, View.GONE);
            rv.setViewVisibility(ROWBOX[1], View.GONE);
            rv.setViewVisibility(ROWBOX[2], View.GONE);
            // the title was cleared with the rest of the row and never set again, so the row that says the roster could
            // not be read had no name on it and its colour was left from the last build
            rv.setTextViewText(R.id.w_title, Loc.s(R.string.app_name));
            rv.setTextColor(R.id.w_title, pal[5]);
            rv.setTextViewText(ROWS[0][4], Loc.s(R.string.s257));
            // the warning colour is the app's, made legible on this widget's own card: a fixed red on a dark card
            // was a hue nothing else in the app has
            rv.setTextColor(ROWS[0][4], UiKit.readable(Extras.RED, pal[1], pal[5], 4.5));
            return rv;
        }
        int bg = pal[0], card = pal[1], accent = pal[2], txt = pal[5], muted = pal[6];
        // the card is glass on the home screen: the surface lets the wallpaper through on every theme, and stays the
        // phone's own black on AMOLED, where a translucent card would grey the black he chose (the beta5 work order,
        // phase 5)
        // the surface's own opacity, not an alpha in its colour: the tint the widget applies keeps the bitmap's
        // opacity, so a colour with alpha in it still painted a solid card
        // the widget resolves its own skin from this context and this phone's stored theme. It used to read the
        // skin the activity had applied, which is null in a fresh process: the widget was the one screen that could
        // draw with a theme that had never been built here.
        UiKit.Skin skin = UiKit.skinFor(ctx, themeId);
        // the skin's own flag, not the theme id: THEME_MERGE_NIGHT is amoled too, and the id test missed it
        float glassAlpha = skin.amoled ? 1f : 0.62f;
        // the widget resolves its own skin from this context and this phone's stored theme. It used to read the
        // skin the activity had applied, which is null in a fresh process: the widget was the one screen that could
        // draw with a theme that had never been built here.
        int labelColor = skin.labelOnCard;
        // the tall layouts are the two that hold a second line: the smallest one was drawn with the hospital line on
        // every row it never had room for (the beta4 work order, item 3)
        boolean twoLines = layout == R.layout.widget_m || layout == R.layout.widget_l;
        rv.setInt(R.id.w_bg, "setColorFilter", skin.amoled ? 0xFF000000 : bg);
        // setImageAlpha, not setAlpha: View.setAlpha is not a remotable method before Android 12 and the widget
        // threw on an Android 11 phone, so the glass was solid there or the card did not draw at all
        rv.setInt(R.id.w_bg, "setImageAlpha", Math.round(glassAlpha * 255f));
        // the next prayer under the title, so one look answers both questions: the next shift and the next prayer
        rv.setTextViewText(R.id.w_title, Loc.s(R.string.app_name));
        String pray = nextPrayer(ctx, sp);
        rv.setTextColor(R.id.w_prayer, labelColor);
        rv.setTextViewText(R.id.w_prayer, pray == null ? "" : pray);
        rv.setViewVisibility(R.id.w_prayer, pray == null ? View.GONE : View.VISIBLE);
        // the app name is not data, but it still has to be readable: the accent fell under 4.5:1 on four light themes
        rv.setTextColor(R.id.w_title, skin.titleOnBg);
        for (int i = 0; i < 3; i++) {
            int[] ids = ROWS[i];
            Day day = d.days[i];
            // a row is shown again whenever it has a day: the widget reuses the views it already has, so a row this
            // code hid on an earlier update stayed hidden for ever
            rv.setViewVisibility(ROWBOX[i], View.VISIBLE);
            rv.setInt(ids[6], "setColorFilter", card);
            // today carries a little more weight than the days after it: one step larger and in the row's own ink
            // rather than the label colour, so the eye lands on today first (the beta5 work order, phase 5)
            rv.setTextColor(ids[0], i == 0 ? txt : labelColor);
            rv.setTextColor(ids[4], txt);
            rv.setTextColor(ids[5], labelColor);
            // «النهاردة» stood one size above the other two days, and he read it as too big for the row: the day
            // column now has one size, so today is marked by the word and by its colour, not by a larger letter.
            // The size is the layout's own base, in sp, so it grows with the cell the widget has and with the
            // phone's font scale: the two used to be one number for all four layouts, and a four-cell-tall widget
            // drew its rows at the small layout's size.
            // the day word sits clearly under the line it labels: at four cells the line is 14sp and the word 11,
            // so the shift is what he reads first and the day only says which day
            rv.setTextViewTextSize(ids[0], android.util.TypedValue.COMPLEX_UNIT_SP, daySp(layout));
            rv.setTextViewTextSize(ids[4], android.util.TypedValue.COMPLEX_UNIT_SP,
                    rowSp(layout) + (i == 0 ? 1f : 0f));
            List<int[]> ws = new ArrayList<int[]>();
            if (day != null) for (int[] x : day.shifts) if (working(x)) ws.add(x);
            if (day == null) {
                rv.setTextViewText(ids[0], "");
                rv.setViewVisibility(ids[1], View.GONE);
                rv.setViewVisibility(ids[3], View.GONE);
                rv.setTextViewText(ids[3], "");
                rv.setTextViewText(ids[5], "");
                // a day with no record at all is not drawn: three empty cards read as a widget that has lost its data
                // (the beta5 work order, phase 5). When none of the three days has a record the first row keeps the
                // one sentence that says so, so the widget is never a bare header
                boolean anyDay = false;
                for (Day other : d.days) if (other != null) anyDay = true;
                if (!anyDay && i == 0) {
                    rv.setTextViewText(ids[4], Loc.s(R.string.widget_none));
                } else {
                    rv.setTextViewText(ids[4], "");
                    rv.setViewVisibility(ROWBOX[i], View.GONE);
                }
                continue;
            }
            String dayText = i == 0 ? Loc.s(R.string.widget_today) : dayLabel(day.date);
            rv.setTextViewText(ids[0], dayText);
            if (ws.isEmpty()) {
                // a blank day, a leave day and an absence all read as «أوف» here, and a blank day is not recorded:
                // the widget now says which of the three it is, and says nothing at all for a day with no entry
                // an empty roster used to leave the first row blank beside «النهاردة»: the sentence that says so sat on a
                // branch rows() can never reach, because it always builds today
                boolean anyWork = false;
                for (Day other : d.days) if (other != null) for (int[] x : other.shifts) if (working(x)) { anyWork = true; break; }
                String word = emptyDayWord(day.shifts);
                rv.setTextViewText(ids[4], word.length() == 0 && !anyWork && i == 0 ? Loc.s(R.string.widget_none) : word);
                rv.setViewVisibility(ids[1], View.GONE);
                // a day with no working shift has no shift code, and the last build's letter was left on the row
                rv.setViewVisibility(ids[3], View.GONE);
                rv.setTextViewText(ids[3], "");
                rv.setTextViewText(ids[5], "");
                rv.setOnClickPendingIntent(ids[6], dayIntent(ctx, day.date, 200 + i));
                continue;
            }
            // the row opens that day, not just the app: the widget is a shortcut to the three days it shows
            rv.setOnClickPendingIntent(ids[6], dayIntent(ctx, day.date, 200 + i));
            int[] first = ws.get(0);
            String code = first[0] < CODE.length ? CODE[first[0]] : null;
            if (code == null) {
                rv.setViewVisibility(ids[1], View.GONE);
                rv.setViewVisibility(ids[3], View.GONE);
                rv.setTextViewText(ids[3], "");
            } else {
                // the badge is the hospital's colour: a track's own record carries no colour of its own, so reading
                // «hc» of the track's id gave every second track the palette entry of its record number
                int owner = DataLayer.parentOf(sp, first[1]);
                int hc = MainActivity.matte(sp.getInt("hc" + owner, MainActivity.PALETTE[owner % MainActivity.PALETTE.length]));
                rv.setViewVisibility(ids[1], View.VISIBLE);
                rv.setViewVisibility(ids[3], View.VISIBLE);
                rv.setInt(ids[2], "setColorFilter", hc);
                rv.setTextViewText(ids[3], code);
                // the letter stands beside the bar now, on the row's own card rather than on a solid fill, so it is
                // the hospital's colour made legible on that card instead of ink chosen for a filled square
                rv.setTextColor(ids[3], UiKit.readable(hc, card, txt, 4.5));
            }
            StringBuilder shifts = new StringBuilder();
            LinkedHashSet<String> hosps = new LinkedHashSet<String>();
            int shiftCount = 0;
            for (int[] x : ws) {
                if (shifts.length() > 0) shifts.append(" + ");
                if (x[0] < ShiftStore.START_MIN.length) {
                    // the badge already carries the letter; the name is printed only when there is no letter to carry
                    if (code == null) shifts.append(MainActivity.KIND_NAME[x[0]]).append(" ");
                    shifts.append(ShiftWidget.span(ShiftStore.START_MIN[x[0]], ShiftStore.END_MIN[x[0]]));
                }
                shiftCount++;
                hosps.add(Reminder.hname(ctx, sp, x[1]));
            }
            // a day with several shifts or several hospitals cannot print them all in a home-screen cell: the first
            // one is named and the rest are counted, so the row says everything it is about without cutting a word
            String firstSpan = "";
            if (shiftCount > 1) {
                firstSpan = ws.get(0)[0] < ShiftStore.START_MIN.length
                        ? span(ShiftStore.START_MIN[ws.get(0)[0]], ShiftStore.END_MIN[ws.get(0)[0]]) : "";
                shifts.setLength(0);
                shifts.append(firstSpan).append(" +").append(MainActivity.ar(shiftCount - 1));
            }
            String hosp = join(hosps);
            if (twoLines) {
                rv.setTextViewText(ids[4], shifts.toString());
                rv.setTextViewText(ids[5], hosp);
                rv.setViewVisibility(ids[5], View.VISIBLE);
            } else {
                // with more than one hospital the count is already on the name, and printing it again beside the
                // shift was the pair of "+1"s that made the line too long for the smallest cell
                String line = (hosps.size() > 1 ? firstSpan : shifts.toString()) + "  " + hosp;
                rv.setTextViewText(ids[4], line);
                // the single line carries the shift and the hospital, and on the smallest cell the name was the first
                // thing an ellipsis ate. He wants the widget to show everything, so the line is set at the largest
                // size that still fits instead of being cut: the row keeps the shift, the name and the count.
                // the fitted line sets the hierarchy for the whole row: the day word never reads above the shift it
                // labels, however small the line has to come down to fit
                float rowDp = XS_ROW_DP;
                if (layout == R.layout.widget && wDp > 0) {
                    float lead = widthDp(ctx, dayText, true, daySp(layout)) + 14f;
                    if (code != null) lead += widthDp(ctx, code, true, 12f) + 6f;
                    rowDp = Math.max(60f, wDp - WIDGET_ROW_INSET - lead);
                }
                float fit = fitSize(ctx, line, rowDp, rowSp(layout));
                rv.setTextViewTextSize(ids[4], android.util.TypedValue.COMPLEX_UNIT_SP, fit);
                rv.setTextViewTextSize(ids[0], android.util.TypedValue.COMPLEX_UNIT_SP,
                        Math.max(8f, Math.min(daySp(layout), Math.round(fit) - 2f)));
            }
        }
        return rv;
    }

    /**
     * The row's own base size for each layout, in sp: the same numbers the four layouts declare, so the row's type
     * grows with the cell the widget has. In sp, not dp or px, so the phone's font scale moves it too.
     */
    static float rowSp(int layout) {
        return layout == R.layout.widget_l ? 17f : layout == R.layout.widget_m ? 14f
                : layout == R.layout.widget_xs ? 12f : 13f;
    }

    /**
     * The day word, below the line it labels: 11sp against the line's 14 on the four-cell widget, and the same ratio
     * on the other three, so the hierarchy is one ratio and not a number copied into four places.
     */
    static float daySp(int layout) {
        return Math.round(rowSp(layout) * 11f / 13f);
    }

    /** What widget.xml takes off the width before the text column: the card's 12dp and the row's 8dp on each side. */
    static final float WIDGET_ROW_INSET = 40f;

    /** How wide a run of text is at a given size, in dp: the row's other pieces take their share before the line. */
    static float widthDp(android.content.Context ctx, String s, boolean bold, float sp) {
        if (s == null || s.isEmpty()) return 0f;
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Fonts.ui(bold));
        android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        p.setTextSize(sp * dm.scaledDensity);
        return p.measureText(s) / dm.density;
    }

    /** The width the smallest layout gives its row, in dp, minus the row's own padding. */
    static final float XS_ROW_DP = 88f;



    /**
     * The largest text size, in sp, at which this line fits the given width. Measured at one sp and scaled, then
     * trimmed a little: the row has padding of its own and a glyph is not a rectangle.
     */
    static float fitSize(android.content.Context ctx, String line, float widthDp, float want) {
        if (line == null || line.isEmpty()) return want;
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Fonts.ui(false));
        android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        // one sp, not one px: the answer is used as sp, and measuring at one px returned a size in px that the
        // widget then drew as sp - three times too large at this density, so the line was cut with an ellipsis
        p.setTextSize(dm.scaledDensity);
        float atOne = p.measureText(line);
        if (atOne <= 0) return want;
        float fits = widthDp * dm.density / atOne * 0.95f;
        return Math.max(7f, Math.min(want, fits));
    }

    /** Day name and date, as the roster prints them: "الاتنين 14". */
    /** The intent that opens the app on one day: the calendar of its period, with that day's sheet open. */
    static PendingIntent dayIntent(Context ctx, Calendar day, int req) {
        android.content.Intent i = new android.content.Intent(ctx, MainActivity.class);
        i.putExtra("day", MainActivity.key(day));
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static String dayLabel(Calendar c) {
        int wd = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        return MainActivity.DAYS[wd] + " " + MainActivity.ar(c.get(Calendar.DAY_OF_MONTH));
    }

    /**
     * The shift's clock in the direction the eye reads. A range written "start - end" in Arabic is laid out from the
     * right, so the end lands first and «٨م - ٨ص» reads backwards; the arrow points the way the shift runs instead.
     */
    static String span(int startMin, int endMin) {
        return clockMin(startMin) + (Loc.en ? " \u2192 " : " \u2190 ") + clockMin(endMin);
    }

    /** The hospitals of a row: the first is named, the rest are counted, because a cell cannot hold four names. */
    static String join(LinkedHashSet<String> s) {
        if (s.size() <= 1) return s.isEmpty() ? "" : s.iterator().next();
        String first = s.iterator().next();
        return first + " +" + MainActivity.ar(s.size() - 1);
    }
}
