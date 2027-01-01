package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Toast;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

abstract class ExportLayer extends DataLayer {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    static UiKit.Skin sk() { return UiKit.skin(); }
    /**
     * Hours one saved shift counts in the PDF/PNG and in the shared text. A shift marked إجازة counts the hours
     * of the shift it replaced, so an X taken as leave counts its 24 and AC / BC their 18; a leave day with no
     * shift counts one shift at the hospital it names, which is that hospital's unit.
     * غياب keeps its scheduled hours, the same as PeriodAgg.planned.
     */
    static int hoursOf(int[] x, int unit) {
        if (!ShiftStore.countsAsLeave(x[0], x.length > 2 ? x[2] : 0)) return KIND_HOURS[x[0]];
        return ShiftStore.off(x[0]) ? unit : KIND_HOURS[x[0]];
    }

    /**
     * The same shift in hours actually worked. An absence stays in the plan - it was scheduled, and the month's
     * planned total still carries it - but nobody worked those hours, so it adds none here. Counting it at the full
     * length was the export disagreeing with the rest of the app about the same month.
     */
    static int workedHoursOf(int[] x, int unit) {
        return ShiftStore.isAbsent(x.length > 2 ? x[2] : 0) ? 0 : hoursOf(x, unit);
    }

    /**
     * The hours a shift adds to the roster being exported, which is the figure the total line carries: the plan
     * counts a scheduled absence at its own length, the actual roster counts what was worked and an absence adds
     * nothing. Both the story and the per-hospital lines read this one rule, so the picture he forwards and the
     * sheet he sends say the same number for the same month.
     */
    static int totalHoursOf(int[] x, boolean plan, int unit) {
        return plan ? hoursOf(x, unit) : workedHoursOf(x, unit);
    }

    /** The same rule for the roster on screen, which is the one the export and the story are both drawn from. */
    int totalHoursOf(int[] x) { return totalHoursOf(x, reqMode, unitOf(x.length > 1 ? x[1] : -1)); }

    String exportTitle() {
        Calendar ps = periodStart(), pe = periodEnd();
        String t = (reqMode ? Loc.s(com.marwan.shifts.R.string.s71) : Loc.s(com.marwan.shifts.R.string.s72));
        // the year in the app's own numerals, so the exported card reads like the screen it came from
        if (startDay() == 1) return t + MONTHS[ps.get(Calendar.MONTH)] + " " + DataLayer.unitNum(ps.get(Calendar.YEAR));
        return (reqMode ? Loc.s(com.marwan.shifts.R.string.s73) : Loc.s(com.marwan.shifts.R.string.s74)) + DataLayer.unitNum(ps.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[ps.get(Calendar.MONTH)] + " - " + DataLayer.unitNum(pe.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[pe.get(Calendar.MONTH)] + " " + DataLayer.unitNum(pe.get(Calendar.YEAR));
    }
    /** The roster page is drawn by RosterPaint, the one layout the export and the screen share. PDF keeps the cards column. */
    void drawRoster(android.graphics.Canvas cv, float W, float H) { drawRoster(cv, W, H, true); }

    void drawRoster(android.graphics.Canvas cv, float W, float H, boolean cards) {
        // the file is the selection he made in the export sheet, never the whole app
        // once the sheet has been opened the selection decides, even when it is empty: an empty pick used to fall
        // back to the whole app, which would print hospitals from every roster he never ticked
        RosterPaint.page(cv, W, H, exportModel(), cards);
    }

    /**
     * The key under the sheet: each kind's own clock times as they are set in Settings, and AC and BC by what they
     * are made of. It used to be a fixed sentence with hour lengths in it, which went wrong the day he moved a
     * start time, and an hour length is not shown anywhere (decision 1).
     */
    static String legend() {
        StringBuilder b = new StringBuilder();
        for (String part : legendParts()) { if (b.length() > 0) b.append("  •  "); b.append(part); }
        return b.toString();
    }

    /**
     * The legend as separate segments. The page draws them one at a time so each code keeps its own run; a single
     * line let bidi reorder the codes against the words between them.
     */
    /**
     * The legend as lines: the hour codes on one, the combinations on another, so a definition can be found at a
     * glance instead of being read out of one run-on line.
     */
    static String[][] legendLines() {
        java.util.List<String> hours = new java.util.ArrayList<>();
        for (int k : new int[]{0, 1, 5, 6}) hours.add(clock(KIND_NAME[k], ShiftStore.START_MIN[k], ShiftStore.END_MIN[k]));
        hours.add(Loc.f(com.marwan.shifts.R.string.legend_x, KIND_NAME[2],
                ShiftWidget.clockMin(ShiftStore.START_MIN[2]), ShiftWidget.clockMin(ShiftStore.END_MIN[2])));
        java.util.List<String> combos = new java.util.ArrayList<>();
        combos.add(Loc.f(com.marwan.shifts.R.string.legend_then, KIND_NAME[8], KIND_NAME[5], KIND_NAME[1]));
        combos.add(Loc.f(com.marwan.shifts.R.string.legend_then, KIND_NAME[9], KIND_NAME[6], KIND_NAME[1]));
        return new String[][]{hours.toArray(new String[0]), combos.toArray(new String[0])};
    }

    static String[] legendParts() {
        String[][] lines = legendLines();
        String[] out = new String[lines[0].length + lines[1].length];
        System.arraycopy(lines[0], 0, out, 0, lines[0].length);
        System.arraycopy(lines[1], 0, out, lines[0].length, lines[1].length);
        return out;
    }

    /** A code and its clock range; the range is read left to right even inside an Arabic line. */
    private static String clock(String name, int from, int to) {
        return name + " " + "\u202A" + ShiftWidget.clockMin(from) + "–" + ShiftWidget.clockMin(to) + "\u202C";
    }
    /** The roster this export is about: the one he came from, and the switcher can change it from inside. */
    int expRoster = -1;
    /** The one model of this selection. Built once and read by the preview, the PDF, the PNG and the shared text. */
    private RosterPaint.Model expModel;
    private String expModelKey;

    /**
     * The model every reader of the export draws from. It is built from the roster and the ticks alone, so the sheet,
     * the file and the text cannot describe different pages, and it is kept until the selection changes.
     */
    RosterPaint.Model exportModel() {
        // the month on screen, the roster's own start day and the edit counter are part of what the pages are: the
        // cache key left them out, so after an edit - or after turning to another month - the sheet, the file and the
        // text kept describing the pages that were built before it
        String key = expRoster + ":" + new java.util.TreeSet<Integer>(expPick) + ":" + reqMode
                + ":" + periodOffset + ":" + startDay() + ":" + DataLayer.dataVer;
        if (expModel == null || !key.equals(expModelKey)) {
            expModel = RosterPaint.of((MainActivity) this, expRoster >= 0 ? expPick : null);
            expModelKey = key;
        }
        return expModel;
    }
    /** The hospitals of that roster that print. All of them until he takes one out. */
    final java.util.Set<Integer> expPick = new java.util.HashSet<>();

    void exportDialog() {
        // the sheet exports the roster he came from: it used to keep the first one it ever opened on, so after he
        // switched rosters on the main screen the sheet still exported the previous one
        int now = activeRoster();
        if (expRoster != now) { expRoster = now; resetPick(); }
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        buildExport(box, dlg);
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }

    /** The hospitals of the roster on screen, all ticked: the export starts as the whole roster, as it always was. */
    void resetPick() {
        expPick.clear();
        for (int h : allHids()) if (!isTrack(h) && inRoster(h, expRoster)) expPick.add(h);
    }

    /** The export sheet, drawn again on every tap so the ticks and the roster are what he sees. */
    void buildExport(final LinearLayout box, final AlertDialog dlg) {
        box.removeAllViews();
        expModel = null;
        box.addView(tv(Loc.s(com.marwan.shifts.R.string.s80) + exportTitle(), 17, sk().txt, true));
        box.addView(tv(Loc.s(com.marwan.shifts.R.string.s81), 12, sk().muted, false));
        // white on every one of the three: the green fill was light enough that the ink flipped to black, which put one
        // dark label between two white ones. The fills are taken down until white holds on all three.
        // the roster he is on, by name, and the hospitals of it under it: the switcher sits here so a roster can be
        // changed without leaving the sheet, and the ticks decide what prints
        LinearLayout rr = new LinearLayout(this);
        rr.setGravity(Gravity.CENTER_VERTICAL);
        rr.setPadding(0, dp(12), 0, 0);
        TextView rl = tv(Loc.s(com.marwan.shifts.R.string.export_roster), T_MICRO, sk().muted, true);
        rr.addView(rl, new LinearLayout.LayoutParams(0, -2, 1));
        TextView rv = tv(rosterName(expRoster) + "  \u25BE", 15, sk().acc, true);
        rv.setPaddingRelative(dp(10), dp(8), dp(4), dp(8));
        rv.setOnClickListener(v -> rosterPick(dlg));
        rr.addView(rv);
        box.addView(rr);
        // the header counts what is ticked: «المستشفيات اللي هتتصدر · ٣ من ٤», so the sheet says how many will print
        final TextView hdr = tv("", T_MICRO, sk().muted, true);
        box.addView(hdr);
        // the tick rows are the input, one per hospital of this roster, and an unticked one steps back rather than
        // disappearing: it stays where it was so it can be put back
        final java.util.List<Runnable> paints = new java.util.ArrayList<>();
        final Runnable[] refresh = new Runnable[1];
        for (final int h : allHids()) {
            if (isTrack(h) || !inRoster(h, expRoster)) continue;
            final LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(4), 0, dp(4));
            // the tick is its own control at the leading edge; the hospital's colour dot stays a colour, so the
            // mark that decides what prints is never the same signal as the colour that names the hospital
            final TextView tick = tv("", T_MICRO, sk().acc, true);
            tick.setGravity(Gravity.CENTER);
            tick.setWidth(dp(26)); tick.setHeight(dp(26));
            tick.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(tick);
            TextView dot = tv("\u25CF", T_MICRO, hospColor(h), false);
            dot.setPaddingRelative(dp(8), 0, dp(4), 0);
            dot.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(dot);
            TextView name = tv(hospName(h), T_SMALL, sk().txt, false);
            name.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            final Runnable paint = () -> {
                boolean on = expPick.contains(Integer.valueOf(h));
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setCornerRadius(dp(sk().m.radiusSmall));
                // the box reads as a box from its surface: with the flag off a ring of its own would be the only
                // thing there, and a tick box with nothing in it is not a tick box
                g.setColor(on ? sk().acc : sk().s2);
                edge(g, 1, on ? sk().acc : sk().line);
                tick.setBackground(g);
                tick.setText(on ? "\u2713" : "");
                tick.setTextColor(btnInk(sk().acc));
                row.setAlpha(on ? 1f : 0.45f);
                // one node for a screen reader, name and state together, instead of a bare name beside an empty box
                row.setContentDescription(hospName(h) + ", " + Loc.s(on
                        ? com.marwan.shifts.R.string.export_ticked : com.marwan.shifts.R.string.export_unticked));
            };
            row.setOnClickListener(v -> { if (!expPick.remove(Integer.valueOf(h))) expPick.add(Integer.valueOf(h)); refresh[0].run(); });
            paints.add(paint);
            box.addView(row);
        }
        TextView hint = tv(Loc.s(com.marwan.shifts.R.string.export_pick_hint), T_MICRO, sk().muted, false);
        hint.setPadding(0, dp(2), 0, dp(2));
        box.addView(hint);
        // the preview: below the ticks, because the ticks are the input and this is the output. It is the same model
        // and the same drawing the file is made from, so there is no second path that could disagree with the file
        final android.widget.ImageView pv = new android.widget.ImageView(this);
        pvView = pv;
        int pw = (int) (getResources().getDisplayMetrics().widthPixels * 0.86f);
        int ph = Math.max(1, pw * 595 / 842);
        pv.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, ph);
        plp.topMargin = dp(10);
        box.addView(pv, plp);

        // one action family: PDF is the single primary in the app's accent, PNG and the text share are secondary
        final TextView a = tv(Loc.s(com.marwan.shifts.R.string.s82), 16, btnInk(sk().acc), true);
        a.setGravity(Gravity.CENTER); a.setBackground(btn(sk().acc)); a.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = dp(12);
        a.setOnClickListener(v -> { if (expPick.isEmpty()) return; dlg.dismiss(); doExport(true); });
        box.addView(a, al);
        final TextView b = tv(Loc.s(com.marwan.shifts.R.string.s83), 16, sk().txt, false);
        b.setGravity(Gravity.CENTER); b.setBackground(outline()); b.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(8);
        b.setOnClickListener(v -> { if (expPick.isEmpty()) return; dlg.dismiss(); doExport(false); });
        box.addView(b, bl);
        final TextView c = tv(Loc.s(com.marwan.shifts.R.string.s84), 16, sk().txt, false);
        c.setGravity(Gravity.CENTER); c.setBackground(outline()); c.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = dp(8);
        c.setOnClickListener(v -> { if (expPick.isEmpty()) return; dlg.dismiss(); shareRoster(); });
        box.addView(c, cl);
        // why the three are dimmed, in words under them, instead of a toast that comes and goes on the tap
        final TextView reason = tv(Loc.s(com.marwan.shifts.R.string.export_none), T_MICRO, UiKit.legible(sk().stCol[2]), false);
        reason.setPadding(0, dp(8), 0, 0);
        reason.setVisibility(android.view.View.GONE);
        box.addView(reason);

        refresh[0] = () -> {
            for (Runnable r : paints) r.run();
            int on = 0, total = 0;
            for (int h : allHids()) {
                if (isTrack(h) || !inRoster(h, expRoster)) continue;
                total++;
                if (expPick.contains(Integer.valueOf(h))) on++;
            }
            hdr.setText(Loc.s(com.marwan.shifts.R.string.export_hospitals) + "  \u00B7  "
                    + Loc.f(com.marwan.shifts.R.string.export_pick_count, unitNum(on), unitNum(total)));
            boolean any = on > 0;
            a.setAlpha(any ? 1f : 0.45f);
            b.setAlpha(any ? 1f : 0.45f);
            c.setAlpha(any ? 1f : 0.45f);
            reason.setVisibility(any ? android.view.View.GONE : android.view.View.VISIBLE);
            // the ticks changed, so the model is stale and the preview is drawn again from the new one
            expModel = null;
            pv.setImageBitmap(previewPage(pw));
        };
        refresh[0].run();
    }

    /** The last page the sheet drew, so the one before it can be let go instead of waiting for the collector. */
    private android.graphics.Bitmap pvBmp;
    /** The view the preview is drawn into, so the page it is leaving can be taken off it before it is released. */
    private android.widget.ImageView pvView;

    /** The page the sheet shows: the same model and the same drawing the file is made from, scaled to the sheet. */
    android.graphics.Bitmap previewPage(int pw) {
        android.graphics.Bitmap page = android.graphics.Bitmap.createBitmap(842, 595, android.graphics.Bitmap.Config.ARGB_8888);
        RosterPaint.page(new android.graphics.Canvas(page), 842, 595, exportModel(), true);
        int ph = Math.max(1, pw * 595 / 842);
        android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(page, pw, ph, true);
        page.recycle();
        // the previous page is let go here: the sheet sets the new one on the next line, and a preview redrawn on
        // every tick of the size left a full-page bitmap behind each time
        android.graphics.Bitmap old = pvBmp;
        pvBmp = small;
        // the view lets go of the page before the page is released: it was recycled while pv still held it, and the
        // next draw of the sheet is «Canvas: trying to use a recycled bitmap»
        if (old != null && old != small && !old.isRecycled()) {
            if (pvView != null) pvView.setImageDrawable(null);
            old.recycle();
        }
        return small;
    }

    /** The secondary action's surface: the sheet's own line colour, transparent inside. */
    android.graphics.drawable.Drawable outline() {
        return new Glass.Soft(sk().s2, sk().line, UiKit.guardBorderDp() > 0 ? dp(UiKit.guardBorderDp()) : 0);
    }

    /** The roster list, opened from the export sheet: choosing one redraws the sheet on that roster, all ticked. */
    void rosterPick(final AlertDialog sheet) {
        final LinearLayout box = dialogBox();
        final AlertDialog pick = styled(box);
        box.addView(tv(Loc.s(com.marwan.shifts.R.string.roster_pick), 17, sk().txt, true));
        for (final int r : rosters()) {
            TextView row = tv((r == expRoster ? "\u25CF " : "\u25CB ") + rosterName(r), 15,
                    r == expRoster ? sk().acc : sk().txt, r == expRoster);
            row.setPadding(dp(4), dp(12), dp(4), dp(12));
            row.setOnClickListener(v -> {
                expRoster = r;
                resetPick();
                pick.dismiss();
                final LinearLayout again = dialogBox();
                final AlertDialog next = styled(again);
                buildExport(again, next);
                next.show();
                next.getWindow().setLayout(dialogWidth(0.92f), -2);
                sheet.dismiss();
            });
            box.addView(row);
        }
        pick.show();
        pick.getWindow().setLayout(dialogWidth(0.92f), -2);
    }
    void doExport(final boolean pdf) {
        java.io.File dir = new java.io.File(getCacheDir(), "export"); dir.mkdirs();
        Calendar ps = periodStart();
        // the name says which roster and which month: two files from two rosters used to arrive with the same name
        int r = expRoster > 0 ? expRoster : activeRoster();
        String base = (reqMode ? "raghabat-" : "roster-") + "r" + r + "-" + ps.get(Calendar.YEAR) + "-" + (ps.get(Calendar.MONTH) + 1);
        final java.io.File f = new java.io.File(dir, base + (pdf ? ".pdf" : ".png"));
        // drawn into a temporary file and moved into place only while the screen is still there, so an export that
        // finishes after the screen was destroyed leaves no half-shared file behind (item 5)
        final java.io.File tmp = new java.io.File(dir, f.getName() + ".tmp");
        work(() -> {
            if (pdf) {
                android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
                android.graphics.pdf.PdfDocument.Page pg = doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(842, 595, 1).create());
                drawRoster(pg.getCanvas(), 842, 595, true);
                doc.finishPage(pg);
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp); doc.writeTo(o); o.close(); doc.close();
            } else {
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(1754, 1240, android.graphics.Bitmap.Config.ARGB_8888);
                // the wishes export carries each hospital's name and its target line; the roster image keeps the
                // grid alone and takes its names from the colour key under it
                drawRoster(new android.graphics.Canvas(bm), 1754, 1240, reqMode);
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp); bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); o.close();
                bm.recycle();
            }
            return f;
        }, done -> {
            if (!tmp.renameTo(f)) { tmp.delete(); Toast.makeText(this, Loc.s(com.marwan.shifts.R.string.share_failed), Toast.LENGTH_LONG).show(); return; }
            exportDone(f, pdf);
        });
    }

    /**
     * What happens when the file is written: it says the file is ready and offers the two things he does next, open it
     * or send it. The share sheet used to open by itself, which gave him no chance to look at the page first.
     */
    void exportDone(final java.io.File f, final boolean pdf) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(com.marwan.shifts.R.string.export_ready), 17, sk().txt, true));
        TextView name = tv(f.getName(), T_MICRO, sk().muted, false);
        name.setPadding(0, dp(4), 0, dp(4));
        box.addView(name);
        final android.net.Uri u = android.net.Uri.parse("content://" + getPackageName() + ".files/" + f.getName());
        final String type = pdf ? "application/pdf" : "image/png";
        TextView open = tv(Loc.s(com.marwan.shifts.R.string.export_open), 16, btnInk(sk().acc), true);
        open.setGravity(Gravity.CENTER); open.setBackground(btn(sk().acc)); open.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2); ol.topMargin = dp(12);
        open.setOnClickListener(v -> {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW);
            i.setDataAndType(u, type);
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try { startActivity(i); } catch (Exception e) { Toast.makeText(this, Loc.s(com.marwan.shifts.R.string.share_failed), Toast.LENGTH_LONG).show(); }
            dlg.dismiss();
        });
        box.addView(open, ol);
        TextView share = tv(Loc.s(com.marwan.shifts.R.string.export_share), 16, sk().txt, false);
        share.setGravity(Gravity.CENTER); share.setBackground(outline()); share.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams sl2 = new LinearLayout.LayoutParams(-1, -2); sl2.topMargin = dp(8);
        share.setOnClickListener(v -> {
            dlg.dismiss();
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType(type);
            i.putExtra(android.content.Intent.EXTRA_STREAM, u);
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            chooser(i, com.marwan.shifts.R.string.s85);
        });
        box.addView(share, sl2);
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }
    void shareRoster() {
        // the text is the same page as the file: it walks the one model, so the ticks decide the days and the
        // hospitals here exactly as they decide the picture
        RosterPaint.Model m = exportModel();
        Calendar ps = periodStart(), pe = periodEnd();
        StringBuilder sb = new StringBuilder((reqMode ? Loc.s(com.marwan.shifts.R.string.s86) : Loc.s(com.marwan.shifts.R.string.s87)) + ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[ps.get(Calendar.MONTH)] + Loc.s(com.marwan.shifts.R.string.s88) + ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[pe.get(Calendar.MONTH)] + "\n\n");
        int di = 0;
        for (RosterPaint.Day d : m.days) {
            int col = di++ % 7;
            if (!d.inPeriod || d.shifts.isEmpty()) continue;
            sb.append(DAYS[col]).append(" ").append(ar(d.dom)).append(": ");
            for (int i = 0; i < d.shifts.size(); i++) {
                if (i > 0) sb.append(" + ");
                sb.append(exportLabel(d.shifts.get(i)).replace(" \u25CF ", " - "));
            }
            sb.append("\n");
        }
        String sl = cardsText(m.cards);
        if (sl.length() > 0) sb.append("\n").append(sl);
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType("text/plain"); i.putExtra(android.content.Intent.EXTRA_TEXT, sb.toString());
        chooser(i, com.marwan.shifts.R.string.s91);
    }
    /**
     * One line per ticked hospital, each against its own target: there is no combined total. The figure is the one the
     * card's own big figure prints, so the text and the picture beside it cannot disagree.
     */
    String cardsText(java.util.List<RosterPaint.Card> cards) {
        StringBuilder sl = new StringBuilder();
        for (RosterPaint.Card c : cards) {
            if (sl.length() > 0) sl.append("\n");
            sl.append("\u25CF ").append(c.name).append(": ")
              .append(shareLine(c.at.effectiveRoster(), c.at.target.value(), c.at.target.isSet()));
        }
        return sl.toString();
    }

    /** Share a block of text through the app's own chooser, the way every other share in the app goes. */
    void shareText(String body) {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(android.content.Intent.EXTRA_TEXT, body);
        chooser(i, com.marwan.shifts.R.string.s91);
    }

    /**
     * One hospital's line in the shared text: what he has and what the target is, both counted in shifts. The count
     * arrives already in that hospital's units, the same number the screen shows.
     */
    /**
     * The units a hospital's line stands for: its own and its tracks'. The day lines above print a track's shifts
     * under the track's name, so a hospital line that summed only the hospital contradicted them and lost the shifts
     * he filed under a second track.
     */
    /**
     * The units a hospital holds in this period, its tracks included. It is the roster figure Attendance already
     * works out, so it asks Attendance instead of adding the same columns a second way: two sums of the same thing
     * drift apart the day one of them learns something the other does not.
     */
    double unitsAt(PeriodAgg g, int h) { return Attendance.of(this, g, h).roster; }
    String shareLine(double units, double target, boolean targetSet) {
        String line = shiftsCount(units);
        if (targetSet) line += " / " + shiftsCount(target);
        return line;
    }

    // ---------- backup / restore ----------
    /** A roster day, as opposed to a note or a setting: the days the restore floor counts. */
    static boolean isDayKey(String k) {
        return k != null && (k.startsWith("d_") || k.startsWith("r_")) && k.length() == 12;
    }

    static char keyType(String k) { return BackupKeys.type(k); }
    static boolean allowedKey(String k) { return BackupKeys.allowed(k); }

    /**
     * The hospital a setting belongs to, or -1 when it belongs to none. Only the keys that carry one hospital's own
     * name, unit, price, arrangement, target, weekly limit, hours or Beta-1 record: a key that merely starts with an
     * h (hids, hfilt, ht_hours, hp with no digit) names no hospital and is left alone.
     */
    static int hospitalKeyId(String k) {
        if (k == null) return -1;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(?:h|he|hc|hr|hrs|hk|hp|htu_|htl_|wlh_|rate_|htype_|hsl_|tn)(\\d{1,2})$").matcher(k);
        if (m.matches()) return Integer.parseInt(m.group(1));
        m = java.util.regex.Pattern.compile("^(?:ht_|hs_)(\\d{1,2})_\\d{4}-\\d{2}-\\d{2}$").matcher(k);
        if (m.matches()) return Integer.parseInt(m.group(1));
        return -1;
    }
    static int clampInt(String k, int v) { return BackupKeys.clamp(k, v); }
    /** The whole backup document as JSON text: settings plus the roster. */
    String backupJson() throws Exception { return backupJson(this); }

    /**
     * The rosters a hospital belongs to, read from the FILE rather than from the phone: a restore is deciding what
     * to keep before anything is written. The same two keys the app uses, hrs{id} and the older single hr{id}.
     */
    static java.util.List<Integer> rostersInFile(java.util.Map<String, Object> prefs, int h) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        Object rs = prefs.get("hrs" + h);
        if (rs instanceof String) for (String t : ((String) rs).split(",")) {
            if (t.trim().length() == 0) continue;
            try { int r = Integer.parseInt(t.trim()); if (r >= 1 && !out.contains(r)) out.add(r); } catch (Exception ignored) {}
        }
        if (out.isEmpty()) {
            Object one = prefs.get("hr" + h);
            out.add(one instanceof Integer ? (Integer) one : 1);
        }
        return out;
    }

    /** Same document, built from a bare Context so the weekly job can run outside the activity. */
    static String backupJson(android.content.Context ctx) throws Exception { return backupJson(ctx, BackupScope.all()); }

    /**
     * The same document, carrying what the scope says. A file that carries one roster holds that roster's shifts and
     * its hospitals; a shifts-only file holds the hospitals too, because a shift without the hospital it was worked
     * at is not a shift. Everything else - the alert lead, the theme, the targets, the prices - goes only when the
     * scope carries the settings.
     */
    static String backupJson(android.content.Context ctx, BackupScope scope) throws Exception {
        android.content.SharedPreferences sp = ctx.getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE);
        org.json.JSONObject o = new org.json.JSONObject(), d = new org.json.JSONObject();
        for (java.util.Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            String k = e.getKey();
            if (!allowedKey(k)) continue;
            // what counts as one hospital's own setting is the same list the restore cleans up by (hospitalKeyId),
            // not a guess from the last digits in the key: hc (colour), hs_ (a target as a count), hsl_, wlh_ and
            // rate_ were missing here, so a file for one roster carried every hospital's colour and target and
            // restoring it painted over the hospitals it had promised to leave alone. hs_0_2026-01-05 read its
            // hospital from the DAY at the end of the key, which is a different hospital entirely.
            int hidOfKey = hospitalKeyId(k);
            boolean hospitalKey = k.equals("hids") || hidOfKey >= 0 || k.matches("tn\\d{1,2}");
            // the hospital list itself names only what this file carries, or a restore would believe in hospitals it has no details for
            if (!scope.allRosters && k.equals("hids") && e.getValue() instanceof String) {
                java.util.List<String> kept = new java.util.ArrayList<>();
                for (String x : ((String) e.getValue()).split(",")) {
                    x = x.trim();
                    if (x.length() == 0) continue;
                    // the id is one character, and a record from the tenth up is a letter: parseInt threw on it and
                    // the catch kept every such hospital whatever roster it was in (the third review, item 2a)
                    int hid = x.length() == 1 ? ShiftStore.idOf(x.charAt(0)) : -1;
                    if (hid >= 0 && !DataLayer.inRoster(sp, hid, scope.roster)) continue;
                    kept.add(x);
                }
                d.put(k, new org.json.JSONObject().put("t", "s").put("v", android.text.TextUtils.join(",", kept)));
                continue;
            }
            // a hospital of another roster is not in this file, and a shifts-only file carries no settings at all
            // a hospital can sit in more than one roster, and hr holds only the first of them: asking hr dropped a
            // shared hospital from the file of the roster it is also in (the third review, item 2b)
            if (hospitalKey && !scope.allRosters && hidOfKey >= 0 && !DataLayer.inRoster(sp, hidOfKey, scope.roster)) continue;
            if (!hospitalKey && !scope.settings) continue;
            Object v = e.getValue(); String t;
            if (v instanceof String) t = "s"; else if (v instanceof Integer) t = "i"; else if (v instanceof Boolean) t = "b"; else continue;
            if (t.charAt(0) != keyType(k)) continue;
            d.put(k, new org.json.JSONObject().put("t", t).put("v", v));
        }
        for (java.util.Map.Entry<String, String> e : RosterDb.get(ctx).exportAll().entrySet()) {
            String k = e.getKey();
            if (!allowedKey(k)) continue;
            String v = e.getValue();
            if (!scope.allRosters && isDayKey(k)) {
                v = onlyScope(sp, scope, v);
                if (v.length() == 0) continue;                 // a day with nothing of this roster in it is not carried
            } else if (!scope.allRosters && k.startsWith("n_")) {
                int hid = hospitalOfNote(k);
                if (hid >= 0 && !inScope(sp, scope, hid)) continue;
            }
            d.put(k, new org.json.JSONObject().put("t", "s").put("v", v));
        }
        if (scope.partial()) {
            // the manifest lives inside the data, under a key the reader keeps: a restore reads only this object
            d.put("_scope", new org.json.JSONObject().put("t", "s").put("v", scope.toJson().toString()));
            o.put("v", BackupScope.FORMAT);
        } else {
            o.put("v", 2);
        }
        o.put("app", "shifts-planner").put("time", System.currentTimeMillis()).put("data", d);
        return o.toString();
    }

    /** The hospital a per-hospital setting names, or -1 when the key names none. */
    static int hospitalOfKey(String k) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{1,2})").matcher(k);
        int last = -1;
        while (m.find()) last = Integer.parseInt(m.group(1));
        return last >= 0 && last < ShiftStore.MAX_IDS ? last : -1;
    }

    /** The hospital a note belongs to: its key ends with the hospital's own character. */
    static int hospitalOfNote(String k) {
        if (k == null || k.length() < 4) return -1;
        char c = k.charAt(k.length() - 1);
        for (int h = 0; h < ShiftStore.MAX_IDS; h++) if (ShiftStore.idChar(h) == c) return h;
        return -1;
    }

    /** The first roster a hospital sits in: the key a scoped file is cut by. */
    static int rosterOf(android.content.SharedPreferences sp, int h) {
        try {
            // the key is written as an int by some paths and as a csv string by others, so neither may be assumed
            Object v = sp.getAll().get("hr" + h);
            if (v instanceof Integer) return (Integer) v;
            if (v instanceof String) {
                String first = ((String) v).split(",")[0].trim();
                return first.length() == 0 ? 1 : Integer.parseInt(first);
            }
        } catch (Throwable t) { }
        return 1;
    }

    /**
     * Whether a hospital is inside the scope of a partial backup (the beta4 work order, item 6).
     *
     * A hospital can be in more than one roster, and a scope is a roster, not the first one a hospital was written
     * into: the four places below read the hospital's single «hr» entry and ignored «hrs», so a hospital shared by
     * two rosters was left out of a backup of the second one.
     */
    static boolean inScope(android.content.SharedPreferences sp, BackupScope scope, int h) {
        return scope.allRosters || DataLayer.inRoster(sp, h, scope.roster);
    }

    /** One day string, keeping only the shifts at hospitals this scope carries. */
    static String onlyScope(android.content.SharedPreferences sp, BackupScope scope, String day) {
        try {
            java.util.List<int[]> keep = new java.util.ArrayList<>();
            for (int[] s : ShiftStore.parseAll(day)) if (s.length > 1 && inScope(sp, scope, s[1])) keep.add(s);
            return keep.isEmpty() ? "" : ShiftStore.encode(keep);
        } catch (Throwable t) { return day; }
    }

    /** True when a weekly backup is switched on, a folder is chosen and a week has passed. */
    static boolean autoBackupDue(android.content.SharedPreferences sp) {
        if (!sp.getBoolean("autoBackup", false)) return false;
        String tree = sp.getString("backupTree", "");
        if (tree.length() == 0) return false;
        return System.currentTimeMillis() - sp.getLong("lastAuto", 0L) > 6L * 24 * 3600 * 1000;
    }

    /**
     * The ids to delete, given the folder's own listing: a name of ours that is stale, and the id the provider gave
     * for that same name. A stale name whose id is missing is skipped rather than guessed at.
     */
    static java.util.List<String> idsToDelete(java.util.Map<String, String> byName) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (byName == null) return out;
        for (String n : BackupRotation.stale(new java.util.ArrayList<String>(byName.keySet()), BackupRotation.KEEP)) {
            String id = byName.get(n);
            if (id != null) out.add(id);
        }
        return out;
    }

    /**
     * Keeps the last three backups in the folder he picked and deletes the older ones this app wrote there.
     *
     * The folder is listed once, and every id comes from that same listing, next to the name the provider itself
     * reported for it. It used to look each stale name up again with a display-name selection, and a provider is not
     * obliged to honour a selection: one that ignores it hands back the folder's first child instead, and the delete
     * then fell on whatever file that was - his own file, not a backup. One listing cannot name a document it did not
     * list. A deletion that fails is left for the next weekly run rather than failing the backup that just succeeded.
     */
    static void rotate(android.content.Context ctx, android.net.Uri parent) {
        try {
            android.net.Uri kids = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(parent,
                    android.provider.DocumentsContract.getDocumentId(parent));
            String[] cols = {android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID};
            java.util.LinkedHashMap<String, String> byName = new java.util.LinkedHashMap<String, String>();
            android.database.Cursor c = ctx.getContentResolver().query(kids, cols, null, null, null);
            if (c == null) return;
            try {
                while (c.moveToNext()) {
                    String n = c.getString(0), id = c.getString(1);
                    if (n == null || id == null) continue;
                    if (!byName.containsKey(n)) byName.put(n, id);
                }
            } finally { c.close(); }
            for (String id : idsToDelete(byName)) {
                try {
                    android.provider.DocumentsContract.deleteDocument(ctx.getContentResolver(),
                            android.provider.DocumentsContract.buildDocumentUriUsingTree(parent, id));
                } catch (Exception ignored) { }
            }
        } catch (Exception ignored) { }
    }

    /** The same three-file limit for the copies kept in the app's own export folder. */
    static void rotateDir(java.io.File dir) {
        java.util.List<String> names = new java.util.ArrayList<String>();
        java.io.File[] all = dir == null ? null : dir.listFiles();
        if (all == null) return;
        for (java.io.File f : all) names.add(f.getName());
        for (String n : BackupRotation.stale(names, BackupRotation.KEEP)) new java.io.File(dir, n).delete();
    }

    /**
     * The folder a backup is written into, as four operations and nothing else. It is an interface so the rule below -
     * write, read back, keep only a copy that came back whole - can be driven by a test without a real provider: a
     * Drive folder is reached through the system picker and cannot be stood up in a unit test.
     */
    interface Folder {
        android.net.Uri create(String mime, String name) throws Exception;
        java.io.OutputStream write(android.net.Uri doc) throws Exception;
        java.io.InputStream read(android.net.Uri doc) throws Exception;
        void delete(android.net.Uri doc);
        /** Keeps the last three copies and drops the older ones this app wrote there. */
        void rotate();
    }

    /** The folder he picked: a tree uri, reached through the content resolver. */
    static final class PickerFolder implements Folder {
        private final android.content.Context ctx;
        private final android.net.Uri parent;

        PickerFolder(android.content.Context ctx, String treeUri) {
            this.ctx = ctx;
            // what he picked is a tree uri, and createDocument wants a document uri under that tree: handing it
            // the tree threw IllegalArgumentException and the catch in writeAutoBackup turned the weekly backup into
            // a quiet no
            android.net.Uri tree = android.net.Uri.parse(treeUri);
            String treeId = android.provider.DocumentsContract.getTreeDocumentId(tree);
            this.parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, treeId);
        }

        @Override public android.net.Uri create(String mime, String name) throws Exception {
            return android.provider.DocumentsContract.createDocument(ctx.getContentResolver(), parent, mime, name);
        }
        @Override public java.io.OutputStream write(android.net.Uri doc) throws Exception {
            return ctx.getContentResolver().openOutputStream(doc);
        }
        @Override public java.io.InputStream read(android.net.Uri doc) throws Exception {
            return ctx.getContentResolver().openInputStream(doc);
        }
        @Override public void delete(android.net.Uri doc) {
            if (doc == null) return;
            try {
                android.provider.DocumentsContract.deleteDocument(ctx.getContentResolver(), doc);
            } catch (Exception ignored) { }
        }
        @Override public void rotate() { ExportLayer.rotate(ctx, parent); }
    }

    /** Writes the backup into the folder he picked (a Drive folder works through the system picker). */
    static boolean writeAutoBackup(android.content.Context ctx, android.content.SharedPreferences sp) {
        final Folder folder;
        try {
            // reading the tree is part of the work: a folder that is not a tree (or nothing picked at all) is a run
            // that cannot happen, and it answers false like any other failure rather than throwing out of here
            folder = new PickerFolder(ctx, sp.getString("backupTree", ""));
        } catch (Exception e) {
            try { android.util.Log.w("shiftaty", "automatic backup could not be written", e); } catch (Throwable ignored) {}
            return false;
        }
        return writeAutoBackup(ctx, sp, folder);
    }

    /**
     * Writes one backup and proves it is there before it counts. The folder keeps the last three copies by name, so a
     * document that was created and then failed part way through kept its place as if it were a good backup: three bad
     * weeks and every good copy had been rotated out. A copy that does not read back the length that went into it is
     * deleted here, and the run counts as failed.
     */
    static boolean writeAutoBackup(android.content.Context ctx, android.content.SharedPreferences sp, Folder folder) {
        android.net.Uri doc = null;
        try {
            String json = backupJson(ctx);
            boolean zip = RosterPhoto.hasPhotos(ctx);
            String name = "shifts-backup-" + MainActivity.key(Calendar.getInstance()) + (zip ? ".zip" : ".json");
            doc = folder.create(zip ? "application/zip" : "application/json", name);
            // closed on every path: a write that threw used to leave the stream open and the file half written
            final long[] wrote = {0};
            try (java.io.OutputStream raw = folder.write(doc)) {
                if (raw == null) { folder.delete(doc); return false; }
                java.io.OutputStream os = new java.io.FilterOutputStream(raw) {
                    @Override public void write(int b) throws java.io.IOException { out.write(b); wrote[0]++; }
                    @Override public void write(byte[] b, int off, int len) throws java.io.IOException {
                        out.write(b, off, len); wrote[0] += len;
                    }
                };
                if (zip) RosterPhoto.writeZip(ctx, os, json);
                else os.write(json.getBytes("UTF-8"));
                os.flush();
            }
            long back = count(folder.read(doc));
            if (back < 0 || back != wrote[0]) { folder.delete(doc); return false; }
            sp.edit().putLong("lastAuto", System.currentTimeMillis()).apply();
            folder.rotate();
            return true;
        } catch (Exception e) {
            // a document that was created and then failed is removed, so nothing half written is left to be rotated
            if (doc != null) folder.delete(doc);
            // a weekly backup that fails is worth a line somewhere: it used to return false and leave nothing behind
            try { android.util.Log.w("shiftaty", "automatic backup could not be written", e); } catch (Throwable ignored) {}
            return false;
        }
    }

    /** How many bytes a written document actually holds, or -1 when it cannot be read at all. */
    static long count(java.io.InputStream in) {
        if (in == null) return -1;
        try (java.io.InputStream s = in) {
            byte[] buf = new byte[8192];
            long n = 0;
            int k;
            while ((k = s.read(buf)) > 0) n += k;
            return n;
        } catch (Exception e) { return -1; }
    }

    /** The folder the app keeps its own backups in: the one that survives a cache clear. */
    static java.io.File keepDir(android.content.Context c) { return Store.backup(c); }

    /**
     * The newest backup in the app's own folder, or null when there is none. Newest by the file's own time, not by
     * its name, and a zip wins a tie: the zip is the one that carries the photos, and a phone that added a photo
     * after the morning's copy has both for the same day.
     */
    static java.io.File newest(android.content.Context c) {
        java.io.File[] all = keepDir(c).listFiles();
        if (all == null) return null;
        java.io.File best = null;
        for (java.io.File f : all) {
            if (!f.isFile() || f.length() == 0) continue;
            if (!BackupRotation.ours(f.getName())) continue;
            if (best == null) { best = f; continue; }
            if (f.lastModified() > best.lastModified()) { best = f; continue; }
            if (f.lastModified() == best.lastModified() && f.getName().endsWith(".zip") && !best.getName().endsWith(".zip")) best = f;
        }
        return best;
    }

    /**
     * Writes one backup into the app's own folder and proves it is whole before it counts.
     *
     * The copy is written under a .tmp name, flushed to the disk, read back to the length that went in, and only then
     * given its real name: a write that stopped half way leaves a .tmp that nothing offers to restore, rather than a
     * backup that looks good until the day it is needed.
     */
    static java.io.File writeKept(android.content.Context ctx, android.content.SharedPreferences sp) {
        java.io.File tmp = null;
        try {
            String json = backupJson(ctx);
            boolean zip = RosterPhoto.hasPhotos(ctx);
            Calendar c = Calendar.getInstance();
            String name = BackupRotation.PREFIX_OWN + key(c) + "-" + two(c.get(Calendar.HOUR_OF_DAY))
                    + two(c.get(Calendar.MINUTE)) + two(c.get(Calendar.SECOND)) + (zip ? ".zip" : ".json");
            java.io.File dir = keepDir(ctx);
            tmp = new java.io.File(dir, name + ".tmp");
            final long[] wrote = {0};
            java.io.FileOutputStream raw = new java.io.FileOutputStream(tmp);
            try (java.io.OutputStream os = new java.io.FilterOutputStream(raw) {
                @Override public void write(int b) throws java.io.IOException { out.write(b); wrote[0]++; }
                @Override public void write(byte[] b, int off, int len) throws java.io.IOException {
                    out.write(b, off, len); wrote[0] += len;
                }
            }) {
                if (zip) RosterPhoto.writeZip(ctx, os, json);
                else os.write(json.getBytes("UTF-8"));
                os.flush();
                try { raw.getFD().sync(); } catch (Throwable ignored) {}
            }
            long back = count(new java.io.FileInputStream(tmp));
            if (back < 0 || back != wrote[0]) { tmp.delete(); return null; }
            java.io.File out = new java.io.File(dir, name);
            if (!tmp.renameTo(out)) { tmp.delete(); return null; }
            sp.edit().putLong("lastBackup", System.currentTimeMillis()).apply();
            rotateDir(dir);
            return out;
        } catch (Exception e) {
            if (tmp != null) tmp.delete();
            try { android.util.Log.w("shiftaty", "the backup could not be written", e); } catch (Throwable ignored) {}
            return null;
        }
    }

    private static String two(int v) { return (v < 10 ? "0" : "") + v; }

    /** «نسخ احتياطي»: one tap, the copy goes into the app's own folder, and the answer says where. */
    void saveToFolder() {
        work(() -> writeKept(this, sp), r -> {
            java.io.File f = (java.io.File) r;
            if (f == null) {
                new Dlg.Builder(this).setMessage(Loc.s(R.string.backup_failed))
                        .setPositiveButton(Loc.s(R.string.s23), null).show();
                return;
            }
            MotionFx.confirm(getWindow().getDecorView());
            new Dlg.Builder(this).setMessage(Loc.f(R.string.backup_done, f.getName()))
                    .setPositiveButton(Loc.s(R.string.s23), null).show();
            render();
        });
    }

    /** «استرجاع»: finds the newest copy in the app's own folder by itself, and asks once before it writes. */
    void restoreNewest() {
        work(() -> {
            java.io.File f = newest(this);
            if (f == null) return null;
            try (java.io.InputStream in = new java.io.FileInputStream(f)) {
                return RosterPhoto.readStream(this, in);
            }
        }, r -> {
            org.json.JSONObject d = (org.json.JSONObject) r;
            if (d == null) {
                MotionFx.reject(getWindow().getDecorView());
                new Dlg.Builder(this).setMessage(Loc.s(R.string.restore_none))
                        .setPositiveButton(Loc.s(R.string.s23), null).show();
                return;
            }
            MotionFx.confirm(getWindow().getDecorView());
            offerRestore(d);
        });
    }

    void backup() {
        // The copy is written off the screen thread. A roster with photos is a zip of the roster plus every page photo
        // he took, and writing it on the thread that draws froze the screen for the whole of it - the progress sheet
        // that `work` shows is the one place that says a long job is running.
        work(() -> {
            java.io.File made = null;
            try {
                org.json.JSONObject o = new org.json.JSONObject(backupJson());
                java.io.File dir = new java.io.File(getCacheDir(), "export");
                dir.mkdirs();
                boolean zip = RosterPhoto.hasPhotos(this);
                java.io.File f = made = new java.io.File(dir, "shifts-backup-" + key(Calendar.getInstance()) + (zip ? ".zip" : ".json"));
                try (java.io.FileOutputStream os = new java.io.FileOutputStream(f)) {
                    if (zip) RosterPhoto.writeZip(this, os, o.toString());
                    else os.write(o.toString().getBytes("UTF-8"));
                }
                return f;
            } catch (Exception e) {
                // a copy that failed part way is deleted here too (reviewer M8): rotation counts the files in this
                // folder by name, and a half written one used to keep a place as if it were a good backup
                if (made != null) made.delete();
                throw e;
            }
        }, result -> {
            java.io.File f = (java.io.File) result;
            boolean zip = f.getName().endsWith(".zip");
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType(zip ? "application/zip" : "application/json");
            i.putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse("content://" + getPackageName() + ".files/" + f.getName()));
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(android.content.Intent.createChooser(i, Loc.s(com.marwan.shifts.R.string.s92)));
            rotateDir(f.getParentFile());
            sp.edit().putLong("lastBackup", System.currentTimeMillis()).apply();
        });
    }

    void pickBackupFolder() {
        // the chooser is the system's window over the app, not a visit ending: the lock stays down for it
        ((MainActivity) this).lock.suppressNextPause = true;
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            | android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, 78);
    }

    void pickBackup() {
        // the chooser is the system's window over the app, not a visit ending: the lock stays down for it
        ((MainActivity) this).lock.suppressNextPause = true;
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, 77);
    }
    @Override
    protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        // a chooser's answer is what says the pause it caused was this visit and not the end of it
        AppLock lk0 = ((MainActivity) this).lock;
        if (lk0 != null) lk0.pickerReturned();
        if (req == AppLock.REQ_CREDENTIAL) {
            AppLock lk = ((MainActivity) this).lock;
            if (lk != null) lk.onCredentialResult(res);
            return;
        }
        if (req == RosterPhoto.REQ_PICK) { RosterPhoto.onPicked((MainActivity) this, res, data); return; }
        if (req == 78) {
            if (res != RESULT_OK || data == null || data.getData() == null) return;
            try {
                android.net.Uri tree = data.getData();
                getContentResolver().takePersistableUriPermission(tree,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                sp.edit().putString("backupTree", tree.toString()).putBoolean("autoBackup", true).apply();
                Toast.makeText(this, Loc.s(R.string.folder_ok), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, Loc.s(R.string.folder_bad), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (req != 77 || res != RESULT_OK || data == null || data.getData() == null) return;
        final android.net.Uri picked = data.getData();
        // a zip's photos are unpacked into photos.new here, off the main thread; a failure there is shown by work()
        work(() -> RosterPhoto.readPicked(this, picked), r -> offerRestore((org.json.JSONObject) r));
    }
    /**
     * The one confirm a restore gives, whether the file came from the folder the app keeps or from a picker: what
     * this restore will write, what it will replace, and nothing written until he taps.
     */
    void offerRestore(org.json.JSONObject d) {
        // the count is what this restore will actually write, read by the same reader that will write it: the
        // file's own key count included entries the reader skips, so the number he agreed to was never the
        // number that landed on the phone
        java.util.LinkedHashMap<String, Object> willPrefs = new java.util.LinkedHashMap<>();
        java.util.LinkedHashMap<String, String> willRoster = new java.util.LinkedHashMap<>();
        try {
            readBackup(d, willPrefs, willRoster);
        } catch (Exception ignored) {
            willPrefs.clear(); willRoster.clear();
        }
        int cnt = willPrefs.size() + willRoster.size();
        // photos a zip brought with it are part of what this restore writes, so the count says so
        int photos = 0;
        java.io.File[] staged = RosterPhoto.staging(this).listFiles();
        if (staged != null) for (java.io.File f : staged) if (f.getName().endsWith(".jpg")) photos++;
        if (cnt == 0 && photos == 0) {
            // nothing this app can read: offering Restore here promised a restore that would fail the moment he
            // tapped it, after he had already agreed to replace everything
            RosterPhoto.discardStaged(this);
            new Dlg.Builder(this).setMessage(Loc.s(com.marwan.shifts.R.string.s300))
                .setPositiveButton(Loc.s(com.marwan.shifts.R.string.s27), null)
                .show();
            return;
        }
        // a file that carries only photos has nothing to count in items: "0 items + 3 photos" read as a restore
        // that brought nothing, when the three photos were the whole of what it brought
        String msg = cnt > 0
                ? Loc.s(com.marwan.shifts.R.string.s95) + ar(cnt) + Loc.s(com.marwan.shifts.R.string.s96)
                : ar(photos) + Loc.s(com.marwan.shifts.R.string.s301);
        if (photos > 0 && cnt > 0) msg = msg + " + " + ar(photos) + Loc.s(com.marwan.shifts.R.string.s301);
        // a file that carries part of the app lands on what is here instead of over it, and the list of what it
        // will replace and what it will leave alone is read from the file itself before he taps restore
        BackupScope sc = BackupScope.fromFile(d);
        if (sc != null && sc.partial()) {
            try {
                java.util.List<String> prev = restorePreview(d);
                if (!prev.isEmpty()) msg = msg + "\n\n" + android.text.TextUtils.join("\n", prev);
            } catch (Exception ignored) { }
        }
        new Dlg.Builder(this).setMessage(msg)
            .setPositiveButton(Loc.s(com.marwan.shifts.R.string.s97), (dd, w) -> restoreBehindTheScreen(d, false))
            .setNegativeButton(Loc.s(com.marwan.shifts.R.string.s8), (dd, w) -> RosterPhoto.discardStaged(this))
            .setOnCancelListener(dd -> RosterPhoto.discardStaged(this))
            .show();
    }

    /**
     * Reads and checks a backup document into the values a restore would write, touching nothing. Pure on purpose:
     * a round trip through the real writer and this reader is what a test can hold on to, and its absence is why a
     * nap day and a real hour target could be lost on the way back in.
     */
    static void readBackup(org.json.JSONObject d, java.util.LinkedHashMap<String, Object> prefs,
                           java.util.LinkedHashMap<String, String> roster) throws Exception {
        readBackup(d, prefs, roster, null);
    }

    /** As above, and every number the file asked for outside its range is recorded in {@code adjusted} as
     *  "key: from -> to", so the restore can say what it changed instead of quietly writing another value. */
    static void readBackup(org.json.JSONObject d, java.util.LinkedHashMap<String, Object> prefs,
                           java.util.LinkedHashMap<String, String> roster, java.util.List<String> adjusted)
            throws Exception {
        readBackup(d, prefs, roster, adjusted, null);
    }

    /**
     * As above, and every entry the file could not give a usable value for is named in {@code skipped} instead of
     * aborting the whole restore: one bad number in a file of five hundred entries used to restore nothing at all.
     */
    static void readBackup(org.json.JSONObject d, java.util.LinkedHashMap<String, Object> prefs,
                           java.util.LinkedHashMap<String, String> roster, java.util.List<String> adjusted,
                           java.util.List<String> skipped) throws Exception {
            // 1. read and check the whole file first; nothing is touched until all of it is valid
            java.util.Iterator<String> it = d.keys();
            while (it.hasNext()) {
                String k = it.next();
                char want = keyType(k);
                if (want == 0 || k.equals("theme")) continue;   // the look of the app stays what it is on this phone
                org.json.JSONObject x = d.optJSONObject(k);
                if (x == null || !x.optString("t").equals(String.valueOf(want))) continue;
                if (want == 's') {
                    String v = x.optString("v", null);
                    if (v == null || v.length() > (k.equals("swaps") ? 60000 : k.startsWith("x_") ? 20000 : 4000)) continue;
                    // A day value is a list of shifts, each two or more digits with its own optional nap token:
                    // "10n1,00" is a night with a nap plus a second shift. The pattern before this one allowed a
                    // single token at the very end, so it dropped every day that held two shifts and a nap.
                    // the leave make-up flag rides at the end of a shift ("0016x", "10n1x"), and this pattern left
                    // it out, so a restore dropped every deducted-leave day as if the file were corrupt
                    if (k.matches("[dr]_.*") && !v.matches("[0-9][0-9a-z][0-9]*(n[0-9]+)?x?a?(,[0-9][0-9a-z][0-9]*(n[0-9]+)?x?a?)*")) continue;
                    if (k.equals("hids") && !v.matches("[0-9a-z](,[0-9a-z])*")) continue;
                    if (k.equals("leadList") && !v.matches("[0-9]{1,4}(,[0-9]{1,4}){0,3}")) continue;
                    if (k.equals("lang") && !v.matches("device|ar|en")) continue;
                    if ((k.startsWith("hs_") || k.startsWith("hsl_")) && !TargetCount.validStore(v)) continue;
                    if (k.startsWith("d_") || k.startsWith("r_") || k.startsWith("n_")) roster.put(k, v); else prefs.put(k, v);
                } else if (want == 'i') {
                    int raw;
                    // one unreadable entry skips itself and the rest of the file still restores
                    try { raw = x.getInt("v"); } catch (org.json.JSONException bad) { skip(skipped, k); continue; }
                    int kept = clampInt(k, raw);
                    if (adjusted != null && kept != raw) adjusted.add(k + ": " + raw + " -> " + kept);
                    prefs.put(k, kept);
                }
                else {
                    boolean b;
                    try { b = x.getBoolean("v"); } catch (org.json.JSONException bad) { skip(skipped, k); continue; }
                    prefs.put(k, b);
                }
            }
            // a file from before the list carries one lead under leadMin. Without this the phone's own list would win
            // over the file's and a restore would leave an alert the file never had, or lose the one it did
            if (prefs.get("leadMin") instanceof Integer) {
                int m = (Integer) prefs.get("leadMin");
                if (!prefs.containsKey("leadList"))
                    prefs.put("leadList", m > 0 ? DataLayer.joinLeads(new int[]{Math.min(m, 24 * 60)}) : "");
            } else if (prefs.get("leadList") instanceof String) {
                int[] l = DataLayer.parseLeads((String) prefs.get("leadList"));
                prefs.put("leadMin", l.length == 0 ? -1 : l[0]);
            }
            // The same rules the sheet enforces, applied to what comes back from a file: two hospitals in one roster
            // cannot carry one name, and a note cannot be longer than the box that types it. Both are repaired or
            // dropped here and said out loud in the restore's own report, never loaded as they are.
            String hidsFile = prefs.get("hids") instanceof String ? (String) prefs.get("hids") : "";
            java.util.Set<String> names = new java.util.HashSet<>();
            for (String x : hidsFile.split(",")) {
                if (x.isEmpty()) continue;
                int id = ShiftStore.idOf(x.charAt(0));
                if (id < 0 || prefs.containsKey("hp" + id)) continue;      // a track is named by its type, not a name
                Object nm = prefs.get("h" + id);
                String name = nm instanceof String ? ((String) nm).trim() : "";
                if (name.isEmpty()) continue;                                // blank reads as the hospital's number
                Object ro = prefs.get("hr" + id);
                int rosterNo = ro instanceof Integer ? (Integer) ro : 1;
                if (names.add(rosterNo + "|" + name)) continue;
                prefs.remove("h" + id);                                      // the later one falls back to its number
                if (adjusted != null) adjusted.add("h" + id + ": " + Loc.s(com.marwan.shifts.R.string.adjust_name));
            }
            // a roster holds four hospitals, and a file that carries a fifth is a file from another rule: the first
            // four in the order it lists them come in, and the rest are named in the report instead of disappearing
            // The cap is four per ROSTER, not four in the whole file: the file's hospital list is the union of every
            // roster's, so counting it as one list kept the first four ids and dropped hospitals that belonged to
            // other rosters. A work track is not a hospital and never takes one of the four places.
            java.util.List<String> kept = new java.util.ArrayList<>();
            java.util.List<Integer> droppedIds = new java.util.ArrayList<>();
            java.util.Map<Integer, Integer> perRoster = new java.util.HashMap<>();
            for (String x : hidsFile.split(",")) {
                if (x.isEmpty()) continue;
                int id = ShiftStore.idOf(x.charAt(0));
                if (id < 0) continue;
                if (prefs.containsKey("hp" + id)) { kept.add(x); continue; }   // a work track: it comes in, but it is not a hospital and takes no place among the four
                boolean fits = true;
                for (int r : rostersInFile(prefs, id)) {
                    Integer n = perRoster.get(r);
                    if (n != null && n >= DataLayer.MAX_PER_ROSTER) fits = false;
                }
                if (!fits) { droppedIds.add(id); continue; }
                for (int r : rostersInFile(prefs, id)) {
                    Integer n = perRoster.get(r);
                    perRoster.put(r, n == null ? 1 : n + 1);
                }
                kept.add(x);
            }
            // the dropped hospitals' shift rows and notes go with them: a row whose hospital is no longer in the
            // file would be counted by a screen that never names it
            if (!droppedIds.isEmpty()) {
                // a track of a dropped hospital goes with it, and its rows with it: a track hanging under a record
                // the file no longer names is a record no screen can show, and the app refuses to make one
                java.util.List<Integer> gone = new java.util.ArrayList<>(droppedIds);
                for (String x : new java.util.ArrayList<>(kept)) {
                    int id = ShiftStore.idOf(x.charAt(0));
                    Object parent = prefs.get("hp" + id);
                    if (parent instanceof Integer && gone.contains((Integer) parent)) { kept.remove(x); gone.add(id); }
                }
                // the day strings are in the roster map, not the settings map: this loop read the settings map and so
                // never ran, and a dropped hospital's rows came in on a day no screen would ever name
                for (String k : new java.util.ArrayList<>(roster.keySet())) {
                    if (!k.startsWith("d_") && !k.startsWith("r_")) continue;
                    java.util.List<int[]> rows = ShiftStore.parseAll(roster.get(k));
                    java.util.List<int[]> stay = new java.util.ArrayList<>();
                    for (int[] row : rows) if (!gone.contains(row[1])) stay.add(row);
                    if (stay.size() != rows.size()) roster.put(k, ShiftStore.encode(stay));
                }
                // the notes live in the roster map, not the settings map, and a note on a hospital the file no
                // longer names would be shown on a day whose row it no longer has
                for (String k : new java.util.ArrayList<>(roster.keySet())) {
                    // a note is n_<date>_<kind><hosp>, fifteen characters, and a wish note is the same with an r_
                    // after the n_, seventeen. Only the roster note was read here, so a wish note on a hospital the
                    // file no longer names came through on a day no screen would ever show it
                    boolean dayNote = k.length() == 15, wishNote = k.startsWith("n_r_") && k.length() == 17;
                    if (!k.startsWith("n_") || !(dayNote || wishNote)) continue;
                    if (gone.contains(ShiftStore.idOf(k.charAt(k.length() - 1)))) roster.remove(k);
                }
            }
            // only a file that carries a hospital list can have too many: an empty list used to fall through here
            // and write hids="" back, so restoring a settings-only file would have wiped the hospitals off the phone
            if (!hidsFile.isEmpty() && kept.size() < hidsFile.split(",").length) {
                StringBuilder dropped = new StringBuilder();
                for (String x : hidsFile.split(",")) {
                    if (x.isEmpty() || kept.contains(x)) continue;
                    int id = ShiftStore.idOf(x.charAt(0));
                    Object nm = id < 0 ? null : prefs.get("h" + id);
                    if (dropped.length() > 0) dropped.append(Loc.listSep());
                    dropped.append(nm instanceof String && ((String) nm).trim().length() > 0 ? ((String) nm).trim()
                            : String.valueOf(x));
                }
                prefs.put("hids", android.text.TextUtils.join(",", kept));
                if (adjusted != null) adjusted.add(Loc.f(com.marwan.shifts.R.string.adjust_hosp_cap, dropped.toString()));
            }
            // a hospital whose unit the file does not carry keeps 12 hours, which is what the app uses when it has
            // none - but it is said in the report, because the unit is what turns hours into shifts
            for (String x : hidsFile.split(",")) {
                if (x.isEmpty()) continue;
                int id = ShiftStore.idOf(x.charAt(0));
                if (id < 0 || prefs.containsKey("hp" + id) || prefs.containsKey("htu_" + id)) continue;
                if (adjusted != null) adjusted.add("htu_" + id + ": " + Loc.s(com.marwan.shifts.R.string.adjust_unit_default));
            }
            for (String k : new java.util.ArrayList<>(roster.keySet())) {
                if (!k.startsWith("n_")) continue;
                String v = roster.get(k);
                if (v != null && v.length() <= DialogLayer.NOTE_MAX) continue;
                roster.remove(k);
                if (adjusted != null) adjusted.add("note: " + Loc.s(com.marwan.shifts.R.string.adjust_note));
            }
            // a track's parent must be a hospital, not another track: drop a link that points at a track
            for (String k : new java.util.ArrayList<>(prefs.keySet())) {
                if (!k.matches("hp\\d{1,2}") || !(prefs.get(k) instanceof Integer)) continue;
                if (prefs.containsKey("hp" + prefs.get(k))) prefs.remove(k);
            }
    }

    /**
     * Folds a file that carries part of the app into what this phone holds instead of replacing it.
     *
     * <p>Days are merged a shift at a time: a day string holds every hospital's shifts on that date, so replacing it
     * with the file's version of the same day would erase the shifts of the roster the file never spoke about. The
     * file's rows for its own roster replace the phone's rows for that roster; every other row on that day stays.
     * The hospital list is the phone's own plus whatever the file brings, so a hospital outside the file is never
     * unnamed, and no hospital outside the file loses a setting because the cleanup after a whole restore never runs.
     */
    private void mergePartial(java.util.LinkedHashMap<String, Object> prefs,
                              java.util.LinkedHashMap<String, String> roster, BackupScope scope)
            throws java.io.IOException {
        // D5: the ids in a file are the numbering of the phone it came from, and a merge goes by id. A file that names
        // a record differently from this phone would rename it here - and, because a record is one thing for every
        // roster, it would rename it in a roster the file never spoke about and move that roster's shifts onto a
        // stranger. Refused before anything is written, and the message names both sides.
        if (!scope.allRosters) {
            for (String part : String.valueOf(prefs.get("hids") == null ? "" : prefs.get("hids")).split(",")) {
                String t = part.trim();
                if (t.length() == 0) continue;
                int id = ShiftStore.idOf(t.charAt(0));
                if (id < 0) continue;
                Object fromFile = prefs.get("h" + id);
                if (!(fromFile instanceof String)) continue;
                String theirs = ((String) fromFile).trim(), here = sp.getString("h" + id, "");
                if (theirs.length() == 0 || here == null || here.trim().length() == 0) continue;
                if (theirs.equals(here.trim())) continue;
                // the file is about this hospital only if the record it names sits in a roster the file carries. A
                // record that sits in one of the file's rosters is the same hospital, and the file's name for it is
                // the name it is meant to bring back (BackupParseTest holds that). A record that sits in none of
                // them is a different hospital wearing the same number on another phone - that is the clash.
                boolean ours = false;
                for (int r : rostersOf(id)) if (scope.takes(r)) ours = true;
                if (!ours) throw new java.io.IOException(Loc.f(R.string.restore_name_clash, here.trim(), theirs));
            }
        }
        java.util.Map<String, String> now = db().exportAll();
        // the days the file carries: its own rows in, the rows of every other roster on that date kept
        for (java.util.Map.Entry<String, String> e : new java.util.ArrayList<>(roster.entrySet())) {
            String k = e.getKey();
            if (!isDayKey(k)) continue;
            java.util.List<int[]> rows = new java.util.ArrayList<>();
            for (int[] row : ShiftStore.parseAll(now.containsKey(k) ? now.get(k) : ""))
                if (!inScope(sp, scope, row[1])) rows.add(row);
            rows.addAll(ShiftStore.parseAll(e.getValue()));
            e.setValue(ShiftStore.encode(rows));
        }
        // every other day on the phone is written back exactly as it is, so replaceAll keeps the whole calendar
        for (java.util.Map.Entry<String, String> e : now.entrySet())
            if (!roster.containsKey(e.getKey())) roster.put(e.getKey(), e.getValue());
        // a note the file does not carry is not a note to delete: the phone's own notes come along untouched
        // the hospital list: the phone's first, in its order, and whatever the file adds after it
        if (prefs.containsKey("hids")) {
            java.util.LinkedHashSet<String> all = new java.util.LinkedHashSet<>();
            for (String x : String.valueOf(sp.getString("hids", "")).split(",")) if (x.trim().length() > 0) all.add(x.trim());
            for (String x : String.valueOf(prefs.get("hids")).split(",")) if (x.trim().length() > 0) all.add(x.trim());
            prefs.put("hids", android.text.TextUtils.join(",", all));
        }
    }

    /**
     * What this file will do to this phone, read from the file and from what is here now: the days it replaces, the
     * hospitals it names, and what it leaves alone. Built from the actual file rather than from its scope line, so the
     * list he reads is the list that will happen. A file that carries part of the app is never applied without it.
     */
    java.util.List<String> restorePreview(org.json.JSONObject d) throws Exception {
        java.util.LinkedHashMap<String, Object> prefs = new java.util.LinkedHashMap<>();
        java.util.LinkedHashMap<String, String> roster = new java.util.LinkedHashMap<>();
        readBackup(d, prefs, roster, null, null);
        BackupScope scope = BackupScope.fromFile(d);
        if (scope == null) scope = BackupScope.all();
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add(scope.describe());
        java.util.Map<String, String> now = db().exportAll();
        int replaced = 0, kept = 0;
        for (java.util.Map.Entry<String, String> e : roster.entrySet())
            if (isDayKey(e.getKey()) && e.getValue() != null && e.getValue().length() > 0) replaced++;
        for (java.util.Map.Entry<String, String> e : now.entrySet())
            if (isDayKey(e.getKey()) && !roster.containsKey(e.getKey()) && e.getValue() != null && e.getValue().length() > 0) kept++;
        if (replaced > 0) out.add(Loc.f(R.string.prev_days, UiKit.ar(replaced)));
        if (kept > 0) out.add(Loc.f(R.string.prev_keep_days, UiKit.ar(kept)));
        // the hospitals by name, as the file calls them, and how many of the phone's own it never mentions
        java.util.List<String> names = new java.util.ArrayList<>();
        java.util.Set<Integer> inFile = new java.util.HashSet<>();
        Object hids = prefs.get("hids");
        if (hids instanceof String) {
            for (String part : ((String) hids).split(",")) {
                String t = part.trim();
                if (t.length() == 0) continue;
                int id = ShiftStore.idOf(t.charAt(0));
                if (id < 0 || inFile.contains(id)) continue;
                inFile.add(id);
                Object nm = prefs.get("h" + id);
                names.add(nm instanceof String && ((String) nm).trim().length() > 0 ? ((String) nm).trim() : UiKit.ar(id));
            }
        }
        if (!names.isEmpty()) out.add(Loc.f(R.string.prev_hospitals, android.text.TextUtils.join(Loc.listSep(), names)));
        int own = 0;
        for (String part : String.valueOf(sp.getString("hids", "")).split(",")) {
            String t = part.trim();
            if (t.length() == 0) continue;
            int id = ShiftStore.idOf(t.charAt(0));
            if (id >= 0 && !inFile.contains(id)) own++;
        }
        if (own > 0) out.add(Loc.f(R.string.prev_keep_hospitals, UiKit.ar(own)));
        if (scope.settings) out.add(Loc.s(R.string.prev_settings));
        return out;
    }

    /** Whether a ZIP restore has already put photos in the staging folder, which is data even with no prefs in it. */
    static boolean hasStagedPhotos(android.content.Context ctx) {
        try {
            java.io.File[] f = RosterPhoto.staging(ctx).listFiles();
            return f != null && f.length > 0;
        } catch (Throwable t) { return false; }
    }

    void applyBackup(org.json.JSONObject d) { applyBackup(d, false); }

    /**
     * Applies a backup document. {@code smallConfirmed} means the question about a file that carries fewer than half
     * the phone's days has been asked and answered yes: without it, that file is asked about instead of refused.
     */
    void applyBackup(org.json.JSONObject d, boolean smallConfirmed) { showRestore(writeRestore(d, smallConfirmed)); }

    /** True while a restore is writing: a screen built again in the middle must not read its journal as a crash. */
    static volatile boolean restoring;

    /** The same restore with the writing off the thread that draws: years of shifts on a slow phone froze the screen. */
    void restoreBehindTheScreen(org.json.JSONObject d, boolean smallConfirmed) {
        // a turn of the phone builds the screen again, and the answer would have no screen to arrive on
        try { setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED); } catch (Throwable ignored) {}
        work(() -> writeRestore(d, smallConfirmed), r -> {
            try { setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED); } catch (Throwable ignored) {}
            showRestore((Restore) r);
        });
    }

    /** What came of a restore, for the screen to say. */
    static final class Restore {
        org.json.JSONObject file;
        String langBefore;
        /** Nothing was written: the file holds far fewer days than the phone, and he is asked first. */
        boolean ask;
        int fileDays, phoneDays;
        Exception failed;
        boolean putBack;
        final java.util.List<String> adjusted = new java.util.ArrayList<>(), skipped = new java.util.ArrayList<>();
    }

    private Restore writeRestore(org.json.JSONObject d, boolean smallConfirmed) {
        restoring = true;
        try { return writeRestoreNow(d, smallConfirmed); } finally { restoring = false; }
    }

    /** Reads, checks and writes. Shows nothing, so it can run on any thread. */
    private Restore writeRestoreNow(org.json.JSONObject d, boolean smallConfirmed) {
        final Restore out = new Restore();
        out.file = d;
        // what is on the phone right now. The roster goes in first and the settings after it, so a failure between
        // the two used to leave him with the new roster and the old settings, and no way back.
        out.langBefore = sp.getString("lang", "device");
        final java.util.LinkedHashMap<String, Object> prefs = new java.util.LinkedHashMap<>();
        final java.util.LinkedHashMap<String, String> roster = new java.util.LinkedHashMap<>();
        final java.util.Map<String, String> rosterBefore;
        final java.util.Map<String, ?> prefsBefore;
        final java.util.List<String> adjusted = out.adjusted, skipped = out.skipped;
        // read from the file before anything is decided: a whole file replaces the phone, a file that carries part
        // of it is merged into it, and the rest of this method has to know which one it is holding
        BackupScope scope = null;
        boolean partial = false;
        try {
            readBackup(d, prefs, roster, adjusted, skipped);
            // a file that carries nothing usable must never empty the phone: readBackup skips every entry it cannot
            // read, so an empty result here means the file was junk, not that he has no data
            // a file that carries nothing usable must never empty the phone. A file of photos only is the exception:
            // the ZIP restore recovered the images and had nothing else to read, and it threw before they could land
            // (the third review, item 10)
            if (prefs.isEmpty() && roster.isEmpty() && !hasStagedPhotos(getApplicationContext()))
                throw new java.io.IOException("no usable data in the file");
            // what the file says it carries decides how it lands. A whole file replaces the phone; a file that
            // carries one roster is merged into it, because the rosters it never spoke about must come out of the
            // restore exactly as they went in - every hospital outside its scope keeps its name, unit, price,
            // target, colour and photo.
            scope = BackupScope.fromFile(d);
            partial = scope != null && scope.partial();
            if (partial) mergePartial(prefs, roster, scope);
            // a file that would drop almost everything he has is refused, and the message carries both counts. A
            // backup holding one valid day restored over a full month, and the month became that one day: an empty
            // file was refused and an almost empty one was not.
            int phoneDays = 0, fileDays = 0;
            for (java.util.Map.Entry<String, String> e : db().exportAll().entrySet())
                if (isDayKey(e.getKey()) && e.getValue() != null && e.getValue().length() > 0) phoneDays++;
            for (java.util.Map.Entry<String, String> e : roster.entrySet())
                if (isDayKey(e.getKey()) && e.getValue() != null && e.getValue().length() > 0) fileDays++;
            if (!partial && phoneDays >= 7 && fileDays * 2 < phoneDays && !smallConfirmed) {
                // both counts, then the question (reviewer M9): the floor refused a valid older backup outright, so a
                // file he knew was old could not be restored at all and the sheet only told him to pick a newer one.
                // The floor still stands - nothing is written until he answers - but the answer can be yes.
                out.ask = true;
                out.fileDays = fileDays;
                out.phoneDays = phoneDays;
                return out;
            }
            // the snapshot is the safety net. If it cannot be taken there is nothing to put back, so the file is not
            // applied at all - a restore that runs unprotected is worse than one that refuses and says so.
            rosterBefore = db().exportAll();
            prefsBefore = new java.util.HashMap<>(sp.getAll());
            // written to disk before anything changes: a restore cut off by a killed process or a dead battery is
            // undone on the next start, so the roster and the settings always come from the same side (item 5)
            writeJournal(rosterBefore, prefsBefore);
        } catch (Throwable e) {
            RosterPhoto.discardStaged(this);
            out.failed = plain(e);
            return out;
        }
        try {
            // 2. the roster goes in first, in one transaction: if it fails nothing at all has changed. A file with
            // settings and no roster leaves his roster alone instead of replacing it with nothing
            if (!roster.isEmpty()) {
                // a file is folded to one shift per hospital on the way in: the rows are indexed by kind as well, so
                // a file naming a day shift and a night at one place on one date would land 24 hours at that place
                for (java.util.Map.Entry<String, String> e : roster.entrySet())
                    if (isDayKey(e.getKey())) e.setValue(RosterDb.oneShiftPerHospital(e.getValue()));
                db().replaceAll(roster); dbChanged();
            }
            // 3. then the settings. Every setting a backup can carry is replaced; local ones (theme, backup folder, alarms) stay.
            SharedPreferences.Editor ed = sp.edit();
            // only the keys this file will actually write are cleared. It used to clear every key a backup may carry,
            // so a key the reader had skipped (a value past its cap, a broken number) lost the value on the phone
            // without being replaced by anything: he kept a backup and lost a setting by restoring it.
            java.util.Set<String> written = new java.util.HashSet<>(prefs.keySet());
            for (String k : new ArrayList<>(sp.getAll().keySet()))
                if (written.contains(k) && allowedKey(k) && !k.equals("theme") && !k.startsWith("d_") && !k.startsWith("r_") && !k.startsWith("n_")) ed.remove(k);
            for (java.util.Map.Entry<String, Object> e : prefs.entrySet()) {
                Object v = e.getValue();
                if (v instanceof String) ed.putString(e.getKey(), (String) v);
                else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
            }
            // a settings write that did not land is a failed restore, not a successful one
            if (!ed.commit()) throw new java.io.IOException("settings were not written");
            // a file that brings fewer hospitals than the phone holds must not leave the missing ones behind. Their
            // names, units, prices and targets used to survive the restore, and the next hospital to take that id -
            // he adds one, he restores again - was born with a stranger's name and a price he never set. Only the
            // keys of hospitals the file does not name go; every setting of the hospitals it does name stays.
            if (prefs.containsKey("hids") && !partial) {
                // the file names hospitals by their id CHARACTER ("a" is record 10), and hospitalKeyId answers in
                // the decimal id, so both sides are read into the same form here: compared as strings, "a" never
                // met "10" and every hospital from the eleventh on lost its name, colour, unit, price and targets
                java.util.Set<Integer> keep = new java.util.HashSet<>();
                for (String part : String.valueOf(prefs.get("hids")).split(",")) {
                    String t = part.trim();
                    if (t.length() == 1 && ShiftStore.idOf(t.charAt(0)) >= 0) keep.add(ShiftStore.idOf(t.charAt(0)));
                }
                SharedPreferences.Editor gone = sp.edit();
                boolean any = false;
                for (String k : new ArrayList<>(sp.getAll().keySet())) {
                    int id = hospitalKeyId(k);
                    if (id < 0) continue;
                    // what a record is - a track of another, its name as a track, the rosters it sits in - is the
                    // file's to say. Silent about it, the file means a plain hospital, and the phone's own answer left
                    // in place turned that hospital into a track. A value the reader could not use stays as it was.
                    boolean leftover = k.matches("(hp|tn|hrs)\\d{1,2}") && !d.has(k);
                    if (keep.contains(id) && !leftover) continue;
                    gone.remove(k); any = true;
                }
                if (any && !gone.commit()) throw new java.io.IOException("a hospital's old settings were not cleared");
            }
            // photos from a zip: the current set moves aside and the unpacked one takes its place (no-op for plain JSON).
            // A scoped file speaks only for its own roster, so the photos of the hospitals outside it are carried
            // into the new set instead of being left behind in the old one
            if (partial) {
                java.util.Set<Integer> keep = new java.util.HashSet<>();
                for (String part : String.valueOf(sp.getString("hids", "")).split(",")) {
                    String t = part.trim();
                    if (t.length() == 0) continue;
                    int id = ShiftStore.idOf(t.charAt(0));
                    if (id >= 0 && !inScope(sp, scope, id)) keep.add(id);
                }
                RosterPhoto.mergeIn(this, keep);
            }
            RosterPhoto.swapIn(this);
            hidsC = null; migrate();
            // only a backup from before 4.4.3 carries targets in shifts. A current one says so with ht_hours,
            // and forcing the migration on it multiplied real hour targets by twelve
            // a file that carries no settings at all says nothing about the targets, so the phone's own answer stands:
            // asking only the file made a shifts-only restore re-read real hour targets as counts of shifts, and a
            // 24-hour target came out of it as 288
            boolean shiftsInFile = (!partial || (scope != null && scope.settings))
                    && !Boolean.TRUE.equals(prefs.get("ht_hours"));
            migrateTargets(shiftsInFile);
            migrateRates();
            applyTimes(sp);
            periodOffset = 0; animNext = true; reqMode = false; calReq = false; calOff = 0; stOff = 0;
            Reminder.schedule(this, sp.getBoolean("remind", false));
            // the prayer alarms are booked from the settings this file has just written: without this they stayed as
            // they were before the restore - the old times, or none at all on a phone that had never booked them
            Reminder.schedulePrayers(this);
            syncNow();
            journal(this).delete();
            RosterPhoto.dropOld(this);
        } catch (Throwable e) {
            // put back exactly what was there before this file was opened, roster first, then the settings, then the photos
            boolean back = true;
            try { db().replaceAll(rosterBefore); dbChanged(); } catch (Throwable t) { back = false; }
            try { restorePrefs(prefsBefore); } catch (Throwable t) { back = false; }
            if (!RosterPhoto.putBack(this)) back = false;
            if (back) journal(this).delete();
            out.failed = plain(e);
            out.putBack = back;
        }
        return out;
    }

    private static Exception plain(Throwable t) {
        if (t instanceof Exception) return (Exception) t;
        return new Exception(t instanceof OutOfMemoryError ? Loc.s(R.string.k5) : t.getClass().getSimpleName());
    }

    private void showRestore(Restore r) {
        if (r.ask) {
            new Dlg.Builder(this)
                    .setMessage(Loc.f(R.string.restore_too_little,
                            DataLayer.unitNum(r.fileDays), DataLayer.unitNum(r.phoneDays)))
                    .setPositiveButton(Loc.s(R.string.s97), (dd, w) -> restoreBehindTheScreen(r.file, true))
                    .setNegativeButton(Loc.s(R.string.s8), (dd, w) -> RosterPhoto.discardStaged(this))
                    .setOnCancelListener(dd -> RosterPhoto.discardStaged(this))
                    .show();
            return;
        }
        if (r.failed != null) { restoreFailed(r.failed, r.putBack); return; }
        // the data is in. Drawing it is a separate job: a screen that fails to draw must not roll a good restore back
        // and then tell him the restore failed.
        try {
            if (!r.langBefore.equals(sp.getString("lang", "device"))) { recreate(); return; }
            render();
            String done = Loc.s(com.marwan.shifts.R.string.s99);
            if (!r.adjusted.isEmpty()) done += "\n\n" + Loc.s(com.marwan.shifts.R.string.s291)
                    + "\n" + adjustmentLines(r.adjusted);
            // what the file could not give a usable value for is named, not hidden: the rest of the file still came in
            if (!r.skipped.isEmpty()) done += "\n\n" + Loc.s(com.marwan.shifts.R.string.s306)
                    + "\n" + skippedLines(r.skipped);
            new Dlg.Builder(this).setMessage(done).setPositiveButton(Loc.s(com.marwan.shifts.R.string.s23), null).show();
        } catch (Throwable ignored) {}
    }

    /** What each adjusted value was, in words rather than in the key the file stores it under. */
    static String adjustmentLine(String row) {
        int cut = row.indexOf(':');
        if (cut < 0) return row;
        String k = row.substring(0, cut).trim(), rest = row.substring(cut + 1).trim();
        String what;
        if (k.matches("h\\d{1,2}")) what = Loc.f(com.marwan.shifts.R.string.adjust_hospital, digits(k.substring(1)));
        else if (k.equals("note")) what = Loc.s(com.marwan.shifts.R.string.adjust_note);
        else if (k.startsWith("hr")) what = Loc.f(com.marwan.shifts.R.string.s292, digits(k.substring(2)));
        else if (k.startsWith("hp")) what = Loc.f(com.marwan.shifts.R.string.s293, digits(k.substring(2)));
        else if (k.startsWith("htu_")) what = Loc.f(com.marwan.shifts.R.string.s294, digits(k.substring(4)));
        else if (k.equals("lasthosp")) what = Loc.s(com.marwan.shifts.R.string.s295);
        else what = k;
        // the numbers go through the same digits as every other number in the app: Arabic-Indic in Arabic, and the
        // two values are joined with words rather than an arrow, whose meaning flips with the reading direction
        String[] parts = rest.split("->");
        String nums = rest;
        if (parts.length == 2) {
            nums = Loc.f(com.marwan.shifts.R.string.s296, digits(parts[0].trim()), digits(parts[1].trim()));
        }
        return what + ": " + nums;
    }

    /** A number as the app prints numbers, without throwing on anything that is not one. */
    static String digits(String n) {
        try { return Loc.num(Integer.parseInt(n.trim())); } catch (Throwable t) { return n; }
    }

    /** One entry the file could not give a usable value for: the restore names it instead of failing whole. */
    private static void skip(java.util.List<String> skipped, String k) {
        if (skipped != null && !skipped.contains(k)) skipped.add(k);
    }

    static String skippedLines(java.util.List<String> skipped) {
        StringBuilder b = new StringBuilder();
        int shown = 0;
        for (String k : skipped) {
            if (shown == 8) { b.append("…"); break; }
            if (b.length() > 0) b.append("\n");
            b.append(k);
            shown++;
        }
        return b.toString();
    }

    static String adjustmentLines(java.util.List<String> adjusted) {
        StringBuilder b = new StringBuilder();
        int shown = 0;
        for (String row : adjusted) {
            if (shown == 8) { b.append("…"); break; }
            if (b.length() > 0) b.append("\n");
            b.append(adjustmentLine(row));
            shown++;
        }
        return b.toString();
    }

    static java.io.File journal(android.content.Context c) { return new java.io.File(c.getFilesDir(), "restore-journal.json"); }

    /** What was on the phone before a restore, written whole (a temporary file renamed over) before anything changes. */
    void writeJournal(java.util.Map<String, String> roster, java.util.Map<String, ?> prefs) throws Exception {
        org.json.JSONObject r = new org.json.JSONObject();
        for (java.util.Map.Entry<String, String> e : roster.entrySet()) r.put(e.getKey(), e.getValue());
        org.json.JSONObject p = new org.json.JSONObject();
        for (java.util.Map.Entry<String, ?> e : prefs.entrySet()) {
            Object v = e.getValue();
            String t = v instanceof String ? "s" : v instanceof Integer ? "i" : v instanceof Boolean ? "b"
                    : v instanceof Long ? "l" : v instanceof Float ? "f" : v instanceof java.util.Set ? "S" : null;
            if (t == null) continue;
            Object val = v instanceof java.util.Set ? new org.json.JSONArray((java.util.Set<?>) v) : v instanceof Float ? (double) (Float) v : v;
            p.put(e.getKey(), new org.json.JSONObject().put("t", t).put("v", val));
        }
        java.io.File f = journal(this), tmp = new java.io.File(f.getPath() + ".tmp");
        try (java.io.FileOutputStream o = new java.io.FileOutputStream(tmp)) {
            o.write(new org.json.JSONObject().put("roster", r).put("prefs", p).toString().getBytes("UTF-8"));
            o.getFD().sync();
        }
        if (!tmp.renameTo(f)) throw new java.io.IOException("restore journal was not written");
    }

    /**
     * Runs at start-up. A journal left on disk means a restore never finished: the roster and the settings are put
     * back from it, both, and the journal goes. Returns true when something was put back.
     */
    boolean undoInterruptedRestore() {
        if (restoring) return false;   // it has not been interrupted, it is still writing
        java.io.File f = journal(this);
        if (!f.exists()) { RosterPhoto.tidy(this); return false; }
        try {
            byte[] b = new byte[(int) f.length()];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) { int n = 0; while (n < b.length) { int k = in.read(b, n, b.length - n); if (k < 0) break; n += k; } }
            org.json.JSONObject j = new org.json.JSONObject(new String(b, "UTF-8"));
            java.util.LinkedHashMap<String, String> roster = new java.util.LinkedHashMap<>();
            org.json.JSONObject r = j.getJSONObject("roster");
            for (java.util.Iterator<String> it = r.keys(); it.hasNext(); ) { String k = it.next(); roster.put(k, r.getString(k)); }
            java.util.HashMap<String, Object> prefs = new java.util.HashMap<>();
            org.json.JSONObject p = j.getJSONObject("prefs");
            for (java.util.Iterator<String> it = p.keys(); it.hasNext(); ) {
                String k = it.next();
                org.json.JSONObject e = p.getJSONObject(k);
                String t = e.getString("t");
                switch (t) {
                    case "s": prefs.put(k, e.getString("v")); break;
                    case "i": prefs.put(k, e.getInt("v")); break;
                    case "b": prefs.put(k, e.getBoolean("v")); break;
                    case "l": prefs.put(k, e.getLong("v")); break;
                    case "f": prefs.put(k, (float) e.getDouble("v")); break;
                    case "S": {
                        java.util.HashSet<String> s = new java.util.HashSet<>();
                        org.json.JSONArray arr = e.getJSONArray("v");
                        for (int i = 0; i < arr.length(); i++) s.add(arr.getString(i));
                        prefs.put(k, s);
                        break;
                    }
                }
            }
            db().replaceAll(roster); dbChanged();
            restorePrefs(prefs);
            if (!RosterPhoto.putBack(this)) return false;
        } catch (Exception e) {
            // a journal that cannot be read is kept for a later start rather than dropped with the data it holds
            return false;
        }
        f.delete();
        return true;
    }

    /** One failure dialog for a restore: the message, and whether what was there before is back in place. */
    void restoreFailed(Exception e, boolean putBack) {
        String why = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        String msg = Loc.s(com.marwan.shifts.R.string.s22) + why
                + (putBack ? "" : "\n" + Loc.s(com.marwan.shifts.R.string.restore_not_back));
        new Dlg.Builder(this).setMessage(msg).setPositiveButton(Loc.s(com.marwan.shifts.R.string.s23), null).show();
    }

    /** Writes a settings map back the way it was, which is what a restore that failed half way through needs. */
    void restorePrefs(java.util.Map<String, ?> before) {
        SharedPreferences.Editor ed = sp.edit();
        ed.clear();
        for (java.util.Map.Entry<String, ?> e : before.entrySet()) {
            Object v = e.getValue();
            if (v instanceof String) ed.putString(e.getKey(), (String) v);
            else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
            else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
            else if (v instanceof Long) ed.putLong(e.getKey(), (Long) v);
            else if (v instanceof Float) ed.putFloat(e.getKey(), (Float) v);
            else if (v instanceof java.util.Set) ed.putStringSet(e.getKey(), (java.util.Set<String>) v);
        }
        if (!ed.commit()) throw new IllegalStateException("settings were not put back");
        applyTimes(sp);
        hidsC = null;
    }
}
