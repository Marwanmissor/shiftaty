package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The download screen: what the pages are, how big they are, and that it happens once, then the download itself with
 * the pages in hand, the size left, and a cancel that keeps what has arrived.
 *
 * NOT WIRED TO ANYTHING, ON PURPOSE. He decided the pages go inside the APK - «مينفعش يبقا كده منغير تحميل» - so no
 * screen offers a download and no code calls this. It stays in the tree, behind the same page-source seam, because the
 * size question could come back and this is the whole of that answer already built. Nothing in the app constructs it.
 *
 * The rules it shows are {@link MushafFetch}'s: nothing restarts from zero, nothing is readable until the last page is
 * checked, and a failure says what failed and offers a retry that carries on from where it stopped.
 */
class MushafInstall {

    final MainActivity a;
    /** The pages' folder on the phone. */
    final File dir;
    /** The source of the bytes: the published set in the app, a fake in a test. */
    final MushafFetch.Source src;
    /**
     * The stop flag of the run that is going now. A new run gets a new one, so a cancel followed by a start cannot
     * hand the twelve threads of the first run the second run's flag and let them go on writing (Gemini on a6e7511,
     * 25 December).
     */
    AtomicBoolean stop = new AtomicBoolean(false);
    /** Which run is the current one: a finished thread from an older run has nothing to say about this one. */
    final java.util.concurrent.atomic.AtomicInteger generation = new java.util.concurrent.atomic.AtomicInteger(0);

    TextView line, sub;
    View go, cancel;
    /** Written by the download thread and read by the screen: without volatile the screen could read a stale false. */
    volatile boolean running;
    /** Called when the book is whole: the reader opens on the pages that just arrived. */
    Runnable onDone;
    /** The sheet itself, so the run can close it before it hands the book over. */
    private android.app.AlertDialog dlg;
    /** The size the set occupies, measured: 101,853,588 bytes over the 604 pages. */
    static final long SET_BYTES = 101853588L;

    MushafInstall(MainActivity a, File dir, MushafFetch.Source src) {
        this.a = a;
        this.dir = dir;
        this.src = src;
    }

    /**
     * «١٠١ ميجا» from a byte count, in the app's own digits. Decimal megabytes, because that is the number the phone's
     * own storage screen and every download he has ever watched use: 101,853,588 bytes is 101 MB here and 97 MiB in
     * the other counting, and quoting the smaller one would be a number that does not match his phone.
     */
    static String size(long bytes) {
        double mb = bytes / 1000000.0;
        if (mb >= 1) return Loc.num(String.format(java.util.Locale.US, "%.0f", mb)) + " " + Loc.s(R.string.mushaf_mb);
        double kb = bytes / 1000.0;
        return Loc.num(String.format(java.util.Locale.US, "%.0f", kb)) + " " + Loc.s(R.string.mushaf_kb);
    }

    /** What is still to come down, worked out from the pages still missing and the measured size of the whole set. */
    static long leftBytes(int have) {
        int missing = Math.max(0, Mushaf.PAGES - have);
        return SET_BYTES * missing / Mushaf.PAGES;
    }

    /** How far along: pages in hand, and how much is left to come down. */
    static String progressLine(int have, int total, long bytesLeft) {
        return Loc.f(R.string.mushaf_progress, MainActivity.ar(have), MainActivity.ar(total), size(bytesLeft));
    }

    /** The screen itself. It is built once and then only its lines change while the pages arrive. */
    LinearLayout view() {
        LinearLayout box = a.dialogBox();
        Loc.applyDirection(box);
        TextView t = a.tv(Loc.s(R.string.mushaf_title), UiKit.T_TITLE, UiKit.skin().txt, true);
        box.addView(t);
        TextView what = a.tv(Loc.s(R.string.mushaf_what), UiKit.T_SMALL, UiKit.skin().txt, false);
        what.setPadding(0, a.dp(8), 0, 0);
        what.setLineSpacing(a.dp(3), 1f);
        box.addView(what);
        sub = a.tv(Loc.f(R.string.mushaf_size_once, size(SET_BYTES)), UiKit.T_SMALL, UiKit.skin().muted, false);
        sub.setPadding(0, a.dp(8), 0, 0);
        sub.setLineSpacing(a.dp(3), 1f);
        box.addView(sub);
        line = a.tv(progressLine(0, Mushaf.PAGES, leftBytes(0)), UiKit.T_SMALL, UiKit.skin().txt, true);
        line.setPadding(0, a.dp(12), 0, 0);
        box.addView(line);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, a.dp(12), 0, 0);
        go = a.pill(Loc.s(R.string.mushaf_start), UiKit.skin().acc, true);
        go.setOnClickListener(v -> start());
        row.addView(go, new LinearLayout.LayoutParams(0, -2, 1));
        cancel = a.pill(Loc.s(R.string.mushaf_cancel), UiKit.skin().acc, false);
        cancel.setOnClickListener(v -> {
            // stop this run only, and leave the sheet able to start again. onDone stays: the sheet is still open, so a
            // retry that finishes must still open the mushaf. The half pages are dropped by the fetch itself, once its
            // own threads have stopped writing them - deleting them here would race those writers on the UI thread.
            stop.set(true);
            running = false;
            go.setEnabled(true);
            line.setText(Loc.s(R.string.mushaf_cancelled));
        });
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1);
        cl.setMarginStart(a.dp(8));
        row.addView(cancel, cl);
        box.addView(row);
        return box;
    }

    /** The pins the app ships, or null when the table cannot be read: no table means no check, and that is a bug. */
    MushafPins pins() {
        try (java.io.InputStream in = a.getAssets().open(PINS_ASSET)) {
            return MushafPins.load(in);
        } catch (Exception e) {
            return null;
        }
    }

    /** The pinned sizes and hashes, one line per page, in the app's assets. */
    static final String PINS_ASSET = "mushaf-pages.txt";

    /**
     * Puts the screen up, and remembers what to do when the book is whole.
     *
     * The sheet keeps no reference to itself before this, so closing it left the download running, left `running`
     * true so a second start could not begin, and still fired what it was told to do when the book was whole: the
     * reader opened over whatever he had moved to. Dismissing now stops the run, clears the flag, and forgets the
     * follow-up.
     */
    void show(Runnable whenDone) { show(whenDone, null); }

    /**
     * @param whenClosed what to do when he backs out of the sheet without the pages - the book still opens, on the
     *                   text that ships with the app, instead of closing everything he tapped for
     */
    void show(Runnable whenDone, final Runnable whenClosed) {
        onDone = whenDone;
        finished = false;
        dlg = a.styled(view());
        dlg.setOnDismissListener(x -> {
            stop.set(true);     // the run drops its own parts once its threads stop
            running = false;
            onDone = null;
            line = null;
            go = null;
            cancel = null;
            // a sheet that closed because the pages were whole has already handed the book over: it must not open a
            // second reader over the first
            boolean done = finished;
            finished = false;
            if (!done && whenClosed != null) whenClosed.run();
        });
        dlg.show();
    }

    /** True once the pages are whole and the sheet is closing to hand them over. */
    private boolean finished;

    /**
     * A run begins: a new generation and a stop flag of its own. Cancel raises this run's flag and nothing else, so a
     * cancel followed by a start leaves the older run's threads stopped instead of reviving them on the new flag.
     */
    AtomicBoolean beginRun() {
        generation.incrementAndGet();
        AtomicBoolean halt = new AtomicBoolean(false);
        stop = halt;
        running = true;
        return halt;
    }

    /** Starts, or carries on from what is already there: the plan is worked out from the disk every time. */
    void start() {
        if (running) return;
        final AtomicBoolean halt = beginRun();
        // the button goes dead for the run: it stayed live while the fetch was running, so a second tap did nothing
        // visible and read as a broken button rather than as a download already under way
        go.setEnabled(false);
        final int mine = generation.get();
        int inHand = Mushaf.PAGES - MushafFetch.missing(dir).length;
        line.setText(progressLine(inHand, Mushaf.PAGES, leftBytes(inHand)));
        final MushafPins pins = pins();
        Thread th = new Thread(() -> MushafFetch.run(dir, src, pins, new MushafFetch.Watch() {
            @Override public void progress(final int have, final int total) {
                a.runOnUiThread(() -> {
                    // a thread of an older run, or one that was stopped, has nothing to write over the sheet
                    if (line == null || mine != generation.get() || halt.get()) return;
                    line.setText(progressLine(have, total, leftBytes(have)));
                });
            }
            @Override public void failed(final String why) {
                if (mine != generation.get()) return;
                running = false;
                a.runOnUiThread(() -> {
                    if (line == null || mine != generation.get()) return;
                    line.setText(why);
                    go.setEnabled(true);
                });
            }
            @Override public void done() {
                if (mine != generation.get()) return;
                running = false;
                a.runOnUiThread(() -> {
                    if (line == null || mine != generation.get()) return;
                    line.setText(Loc.s(R.string.mushaf_done));
                    go.setEnabled(true);
                    finished = true;
                    // the sheet is dismissed before the book opens: the reader used to come up with the install sheet
                    // still over it, and Back then landed on a sheet whose work was already finished
                    if (dlg != null) { try { dlg.dismiss(); } catch (Throwable ignored) {} }
                    if (onDone != null) onDone.run();
                });
            }
        }, halt), "mushaf-fetch");
        th.setDaemon(true);
        th.start();
    }
}
