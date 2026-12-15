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
        if (startDay() == 1) return t + MONTHS[ps.get(Calendar.MONTH)] + " " + ps.get(Calendar.YEAR);
        return (reqMode ? Loc.s(com.marwan.shifts.R.string.s73) : Loc.s(com.marwan.shifts.R.string.s74)) + ps.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[ps.get(Calendar.MONTH)] + " - " + pe.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[pe.get(Calendar.MONTH)] + " " + pe.get(Calendar.YEAR);
    }
    void drawRoster(android.graphics.Canvas cv, float W, float H) {
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        cv.drawColor(Color.WHITE);
        float u = W / 842f;
        Calendar ps = periodStart(), pe = periodEnd();
        List<Calendar> days = new ArrayList<>();
        Calendar c = (Calendar) ps.clone();
        while (!c.after(pe)) { days.add((Calendar) c.clone()); c.add(Calendar.DAY_OF_MONTH, 1); }
        int n = days.size();
        List<Integer> hs = hids();
        float m = 28 * u;
        p.setTextAlign(android.graphics.Paint.Align.CENTER);
        p.setFakeBoldText(true); p.setColor(0xFF101828);
        fitText(cv, p, exportTitle(), W / 2, m + 14 * u, W - 2 * m, 24 * u);
        p.setFakeBoldText(false); p.setColor(0xFF6B7280);
        String sub = ar2(ps.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[ps.get(Calendar.MONTH)] + " - " + ar2(pe.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[pe.get(Calendar.MONTH)] + " " + pe.get(Calendar.YEAR) + (reqMode ? Loc.s(com.marwan.shifts.R.string.s75) : "");
        fitText(cv, p, sub, W / 2, m + 33 * u, W - 2 * m, 10 * u);
        p.setStyle(android.graphics.Paint.Style.FILL);
        float lw = 64 * u / hs.size();
        for (int q = 0; q < hs.size(); q++) { p.setColor(hospColor(hs.get(q))); cv.drawRect(W / 2 - 32 * u + q * lw, m + 41 * u, W / 2 - 32 * u + (q + 1) * lw, m + 44 * u, p); }
        float top = m + 56 * u;
        float footH = 84 * u;
        int blocks = n > 16 ? 2 : 1;
        int per = (n + blocks - 1) / blocks;
        float hdrH = 36 * u, totH = 0, gap = 14 * u;   // no totals row: a day's total was hours across hospitals
        float avail = H - top - m - footH;
        float rowH = Math.min(44 * u, (avail - blocks * (hdrH + totH) - (blocks - 1) * gap) / (hs.size() * blocks));
        float nameW = 112 * u, R = W - m, L = m;
        // The page runs the way the app's language runs: Arabic reads right to left, English left to right. The
        // geometry was right-to-left only, so an English export had its calendar running backwards: day 1 at the
        // right edge and the hospital names beyond it.
        boolean rtl = Loc.rtl;
        float colW = (W - 2 * m - nameW) / per;
        for (int bI = 0; bI < blocks; bI++) {
            int from = bI * per, to = Math.min(n, from + per);
            float y0 = top + bI * (hdrH + totH + hs.size() * rowH + gap);
            float yEnd = y0 + hdrH + hs.size() * rowH + totH;
            float xL = rtl ? R - nameW - (to - from) * colW : L;
            float xR = xL + nameW + (to - from) * colW;
            float nx0 = rtl ? xR - nameW : xL, nx1 = nx0 + nameW, ncx = (nx0 + nx1) / 2;
            float cL = rtl ? nx0 : nx1;                 // the edge the day columns run from
            float dir = rtl ? -1 : 1;
            // friday shading + header bg
            p.setStyle(android.graphics.Paint.Style.FILL);
            p.setColor(0xFFF3F5F8); cv.drawRect(xL, y0, xR, y0 + hdrH, p);
            for (int j = from; j < to; j++) {
                int wd = (days.get(j).get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                float a = cL + dir * (j - from) * colW;
                float x0 = Math.min(a, a + dir * colW), x1 = Math.max(a, a + dir * colW);
                if (wd == 6) { p.setColor(0xFFE5E7EB); cv.drawRect(x0, y0, x1, yEnd, p); }
            }
            // header text
            for (int j = from; j < to; j++) {
                Calendar d = days.get(j);
                int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                float a0 = cL + dir * (j - from) * colW, cx = a0 + dir * colW / 2;
                p.setFakeBoldText(wd == 6); p.setColor(wd == 6 ? 0xFF111827 : 0xFF6B7280);
                fitText(cv, p, DAYS[wd], cx, y0 + 10 * u, colW * 0.92f, 8 * u);
                p.setFakeBoldText(true); p.setColor(0xFF111827);
                fitText(cv, p, en(d.get(Calendar.DAY_OF_MONTH)), cx, y0 + 25 * u, colW * 0.9f, 14 * u);
            }
            p.setFakeBoldText(true); p.setColor(0xFF6B7280);
            fitText(cv, p,Loc.s(com.marwan.shifts.R.string.k12), ncx, y0 + hdrH / 2, nameW * 0.9f, 9 * u);
            // hospital rows
            for (int r = 0; r < hs.size(); r++) {
                int h = hs.get(r);
                float ry = y0 + hdrH + r * rowH;
                int hc = hospColor(h);
                p.setStyle(android.graphics.Paint.Style.FILL);
                p.setColor(mix(hc, 0.80f)); cv.drawRect(nx0, ry, nx1, ry + rowH, p);
                p.setColor(deep(hc));
                cv.drawRect(rtl ? nx1 - 5 * u : nx0, ry, rtl ? nx1 : nx0 + 5 * u, ry + rowH, p);
                p.setFakeBoldText(true); p.setColor(0xFF111827);
                fitText(cv, p, hospName(h), ncx, ry + rowH / 2, nameW - 16 * u, 11 * u);
                for (int j = from; j < to; j++) {
                    List<int[]> l = shiftsOn(key(days.get(j)));
                    float a = cL + dir * (j - from) * colW;
                    float x0 = Math.min(a, a + dir * colW), x1 = Math.max(a, a + dir * colW), cx = (x0 + x1) / 2;
                    String t = ""; boolean offd = false;
                    for (int[] x : l) {
                        if (off(x[0])) { t = ShiftStore.isLeave(x.length > 2 ? x[2] : 0) ? ST_NAME[3] : KIND_NAME[x[0]]; offd = true; }
                        else if (x[1] == h) {
                            // a shift taken as leave or marked absent says so in the cell, in both languages
                            int st = x.length > 2 ? x[2] : 0;
                            String k = KIND_NAME[x[0]];
                            if (ShiftStore.isLeave(st)) k += "(" + Loc.s(com.marwan.shifts.R.string.word_leave) + ")";
                            else if (ShiftStore.isAbsent(st)) k += "(" + Loc.s(com.marwan.shifts.R.string.word_absent) + ")";
                            t = t.length() > 0 ? t + "+" + k : k;
                        }
                    }
                    if (t.length() > 0) {
                        p.setStyle(android.graphics.Paint.Style.FILL);
                        p.setColor(offd ? 0xFFE5E7EB : mix(hc, 0.55f));
                        cv.drawRect(x0 + 1.5f * u, ry + 1.5f * u, x1 - 1.5f * u, ry + rowH - 1.5f * u, p);
                        p.setFakeBoldText(!offd); p.setColor(offd ? 0xFF6B7280 : 0xFF0B1020);
                        fitText(cv, p, t, cx, ry + rowH / 2, colW * 0.88f, offd ? 9 * u : 13 * u);
                    }
                }
            }
            // grid
            p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(0.6f * u); p.setColor(0xFFD1D5DB);
            for (int r = 0; r <= hs.size() + 1; r++) {
                float yy = r == 0 ? y0 : (r <= hs.size() ? y0 + hdrH + (r - 1) * rowH + rowH * (r > 0 ? 1 : 0) : yEnd);
                if (r == 0) yy = y0; else if (r == hs.size() + 1) yy = yEnd; else yy = y0 + hdrH + r * rowH;
                cv.drawLine(xL, yy, xR, yy, p);
            }
            cv.drawLine(xL, y0 + hdrH, xR, y0 + hdrH, p);
            for (int j = from; j <= to; j++) { float xx = cL + dir * (j - from) * colW; cv.drawLine(xx, y0, xx, yEnd, p); }
            p.setStrokeWidth(1.1f * u); p.setColor(0xFF4B5563);
            cv.drawRect(xL, y0, xR, yEnd, p);
        }
        // footer cards: one per hospital, each against its own target. There is no total card.
        float fy = top + blocks * (hdrH + totH + hs.size() * rowH) + (blocks - 1) * gap + 16 * u;
        // the period's totals as Today reads them, so the page and the screen cannot disagree (absence included
        // in the roster, never in attended: decision 2)
        PeriodAgg g = PeriodAgg.of((MainActivity) this, ps, pe, today());
        int k = hs.size();
        float cg = 8 * u, cwid = (W - 2 * m - (k - 1) * cg) / k, chh = 52 * u;
        for (int q = 0; q < k; q++) {
            float x0 = rtl ? R - q * (cwid + cg) - cwid : L + q * (cwid + cg), x1 = x0 + cwid;
            int hc = hospColor(hs.get(q));
            p.setStyle(android.graphics.Paint.Style.FILL); p.setColor(mix(hc, 0.88f));
            android.graphics.RectF rf = new android.graphics.RectF(x0, fy, x1, fy + chh);
            cv.drawRoundRect(rf, 8 * u, 8 * u, p);
            p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(1f * u); p.setColor(deep(hc));
            cv.drawRoundRect(rf, 8 * u, 8 * u, p);
            p.setStyle(android.graphics.Paint.Style.FILL);
            // the same two lines as Today, from the same period totals: what he attended of the roster, and the
            // roster against the target, coloured. Latin digits, as on every line of this page.
            Attendance at = Attendance.of(g, hs.get(q), target(hs.get(q)));
            p.setFakeBoldText(true); p.setColor(0xFF374151);
            fitText(cv, p, hospName(hs.get(q)), (x0 + x1) / 2, fy + 12 * u, cwid - 10 * u, 10 * u);
            p.setColor(0xFF111827);
            fitText(cv, p, Extras.latinDigits(DataLayer.attendedLine(at)), (x0 + x1) / 2, fy + 28 * u, cwid - 10 * u, 11 * u);
            p.setFakeBoldText(false);
            p.setColor(!at.target.isSet() ? 0xFF6B7280 : at.coverage() >= 0 ? 0xFF2F6B47 : 0xFFA3262A);
            fitText(cv, p, Extras.latinDigits(DataLayer.coverageLine(at)), (x0 + x1) / 2, fy + 42 * u, cwid - 10 * u, 9 * u);
        }
        p.setFakeBoldText(false); p.setColor(0xFF9CA3AF);
        fitText(cv, p, Extras.latinDigits(legend()), W / 2, H - m + 6 * u, W - 2 * m, 8 * u);
    }

    /**
     * The key under the sheet: each kind's own clock times as they are set in Settings, and AC and BC by what they
     * are made of. It used to be a fixed sentence with hour lengths in it, which went wrong the day he moved a
     * start time, and an hour length is not shown anywhere (decision 1).
     */
    static String legend() {
        StringBuilder b = new StringBuilder();
        for (int k : new int[]{0, 1, 5, 6}) {
            if (b.length() > 0) b.append("  •  ");
            b.append(KIND_NAME[k]).append(' ').append(ShiftWidget.clockMin(ShiftStore.START_MIN[k]))
             .append('–').append(ShiftWidget.clockMin(ShiftStore.END_MIN[k]));
        }
        b.append("  •  ").append(Loc.f(com.marwan.shifts.R.string.legend_x, KIND_NAME[2],
                ShiftWidget.clockMin(ShiftStore.START_MIN[2]), ShiftWidget.clockMin(ShiftStore.END_MIN[2])));
        b.append("  •  ").append(Loc.f(com.marwan.shifts.R.string.legend_then, KIND_NAME[8], KIND_NAME[5], KIND_NAME[1]));
        b.append("  •  ").append(Loc.f(com.marwan.shifts.R.string.legend_then, KIND_NAME[9], KIND_NAME[6], KIND_NAME[1]));
        return b.toString();
    }
    void exportDialog() {
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(com.marwan.shifts.R.string.s80) + exportTitle(), 17, CYAN, true));
        box.addView(tv(Loc.s(com.marwan.shifts.R.string.s81), 12, MUTED, false));
        TextView a = tv(Loc.s(com.marwan.shifts.R.string.s82), 17, btnInk(CYAN), true);
        a.setGravity(Gravity.CENTER); a.setBackground(btn(CYAN)); a.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = dp(12);
        a.setOnClickListener(v -> { dlg.dismiss(); doExport(true); });
        box.addView(a, al);
        TextView b = tv(Loc.s(com.marwan.shifts.R.string.s83), 17, btnInk(MAG), true);
        b.setGravity(Gravity.CENTER); b.setBackground(btn(MAG)); b.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(8);
        b.setOnClickListener(v -> { dlg.dismiss(); doExport(false); });
        box.addView(b, bl);
        TextView c = tv(Loc.s(com.marwan.shifts.R.string.s84), 17, btnInk(GREEN), true);
        c.setGravity(Gravity.CENTER); c.setBackground(btn(GREEN)); c.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = dp(8);
        c.setOnClickListener(v -> { dlg.dismiss(); shareRoster(); });
        box.addView(c, cl);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void doExport(final boolean pdf) {
        java.io.File dir = new java.io.File(getCacheDir(), "export"); dir.mkdirs();
        Calendar ps = periodStart();
        String base = (reqMode ? "raghabat-" : "roster-") + ps.get(Calendar.YEAR) + "-" + (ps.get(Calendar.MONTH) + 1);
        final java.io.File f = new java.io.File(dir, base + (pdf ? ".pdf" : ".png"));
        // drawn into a temporary file and moved into place only while the screen is still there, so an export that
        // finishes after the screen was destroyed leaves no half-shared file behind (item 5)
        final java.io.File tmp = new java.io.File(dir, f.getName() + ".tmp");
        work(() -> {
            if (pdf) {
                android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
                android.graphics.pdf.PdfDocument.Page pg = doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(842, 595, 1).create());
                drawRoster(pg.getCanvas(), 842, 595);
                doc.finishPage(pg);
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp); doc.writeTo(o); o.close(); doc.close();
            } else {
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(1754, 1240, android.graphics.Bitmap.Config.ARGB_8888);
                drawRoster(new android.graphics.Canvas(bm), 1754, 1240);
                java.io.FileOutputStream o = new java.io.FileOutputStream(tmp); bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); o.close();
                bm.recycle();
            }
            return f;
        }, r -> {
            if (!tmp.renameTo(f)) { tmp.delete(); Toast.makeText(this, Loc.s(com.marwan.shifts.R.string.share_failed), Toast.LENGTH_LONG).show(); return; }
            android.net.Uri u = android.net.Uri.parse("content://" + getPackageName() + ".files/" + f.getName());
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType(pdf ? "application/pdf" : "image/png");
            i.putExtra(android.content.Intent.EXTRA_STREAM, u);
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            chooser(i, com.marwan.shifts.R.string.s85);
        });
    }
    void shareRoster() {
        Calendar ps = periodStart(), pe = periodEnd(), c = (Calendar) ps.clone();
        StringBuilder sb = new StringBuilder((reqMode ? Loc.s(com.marwan.shifts.R.string.s86) : Loc.s(com.marwan.shifts.R.string.s87)) + ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[ps.get(Calendar.MONTH)] + Loc.s(com.marwan.shifts.R.string.s88) + ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[pe.get(Calendar.MONTH)] + "\n\n");
        double[] hh = new double[DataLayer.MAX_IDS];
        while (!c.after(pe)) {
            List<int[]> l = shiftsOn(key(c));
            if (!l.isEmpty()) {
                int dow = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                sb.append(DAYS[dow]).append(" ").append(ar(c.get(Calendar.DAY_OF_MONTH))).append(": ");
                for (int i = 0; i < l.size(); i++) {
                    if (i > 0) sb.append(" + ");
                    sb.append(exportLabel(l.get(i)).replace(" ● ", " - "));
                    if (!off(l.get(i)[0])) hh[l.get(i)[1]] += totalHoursOf(l.get(i));
                }
                sb.append("\n");
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        // one line per hospital, each against its own target: there is no combined total. This text keeps its
        // hours pair on purpose: the owner parked changing it (decision 11), so it prints what it always printed,
        // the target as the hours its count is worth at that hospital's unit.
        StringBuilder sl = new StringBuilder();
        for (int h : hids()) {
            TargetCount t = target(h);
            if (sl.length() > 0) sl.append("\n");
            sl.append("● ").append(hospName(h)).append(": ").append(hrs(hh[h]));
            if (t.isSet()) sl.append(" / ").append(hrs(t.value() * unitOf(h)));
        }
        if (sl.length() > 0) sb.append("\n").append(sl);
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType("text/plain"); i.putExtra(android.content.Intent.EXTRA_TEXT, sb.toString());
        chooser(i, com.marwan.shifts.R.string.s91);
    }
    // ---------- backup / restore ----------
    static char keyType(String k) { return BackupKeys.type(k); }
    static boolean allowedKey(String k) { return BackupKeys.allowed(k); }
    static int clampInt(String k, int v) { return BackupKeys.clamp(k, v); }
    /** The whole backup document as JSON text: settings plus the roster. */
    String backupJson() throws Exception { return backupJson(this); }

    /** Same document, built from a bare Context so the weekly job can run outside the activity. */
    static String backupJson(android.content.Context ctx) throws Exception {
        android.content.SharedPreferences sp = ctx.getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE);
        org.json.JSONObject o = new org.json.JSONObject(), d = new org.json.JSONObject();
        for (java.util.Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (!allowedKey(e.getKey())) continue;
            Object v = e.getValue(); String t;
            if (v instanceof String) t = "s"; else if (v instanceof Integer) t = "i"; else if (v instanceof Boolean) t = "b"; else continue;
            if (t.charAt(0) != keyType(e.getKey())) continue;
            d.put(e.getKey(), new org.json.JSONObject().put("t", t).put("v", v));
        }
        for (java.util.Map.Entry<String, String> e : RosterDb.get(ctx).exportAll().entrySet()) {
            if (allowedKey(e.getKey())) d.put(e.getKey(), new org.json.JSONObject().put("t", "s").put("v", e.getValue()));
        }
        o.put("app", "shifts-planner").put("v", 2).put("time", System.currentTimeMillis()).put("data", d);
        return o.toString();
    }

    /** True when a weekly backup is switched on, a folder is chosen and a week has passed. */
    static boolean autoBackupDue(android.content.SharedPreferences sp) {
        if (!sp.getBoolean("autoBackup", false)) return false;
        String tree = sp.getString("backupTree", "");
        if (tree.length() == 0) return false;
        return System.currentTimeMillis() - sp.getLong("lastAuto", 0L) > 6L * 24 * 3600 * 1000;
    }

    /** Writes the backup into the folder he picked (a Drive folder works through the system picker). */
    static boolean writeAutoBackup(android.content.Context ctx, android.content.SharedPreferences sp) {
        try {
            String json = backupJson(ctx);
            boolean zip = RosterPhoto.hasPhotos(ctx);
            String name = "shifts-backup-" + MainActivity.key(Calendar.getInstance()) + (zip ? ".zip" : ".json");
            // what he picked is a tree uri, and createDocument wants a document uri under that tree: handing it
            // the tree threw IllegalArgumentException and the catch below turned the weekly backup into a quiet no
            android.net.Uri tree = android.net.Uri.parse(sp.getString("backupTree", ""));
            String treeId = android.provider.DocumentsContract.getTreeDocumentId(tree);
            android.net.Uri parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, treeId);
            android.net.Uri doc = android.provider.DocumentsContract.createDocument(ctx.getContentResolver(), parent, zip ? "application/zip" : "application/json", name);
            // closed on every path: a write that threw used to leave the stream open and the file half written
            try (java.io.OutputStream os = ctx.getContentResolver().openOutputStream(doc)) {
                if (os == null) return false;
                if (zip) RosterPhoto.writeZip(ctx, os, json);
                else os.write(json.getBytes("UTF-8"));
            }
            sp.edit().putLong("lastAuto", System.currentTimeMillis()).apply();
            return true;
        } catch (Exception e) {
            // a weekly backup that fails is worth a line somewhere: it used to return false and leave nothing behind
            try { android.util.Log.w("shiftaty", "automatic backup could not be written", e); } catch (Throwable ignored) {}
            return false;
        }
    }

    void backup() {
        try {
            org.json.JSONObject o = new org.json.JSONObject(backupJson());
            java.io.File dir = new java.io.File(getCacheDir(), "export"); dir.mkdirs();
            Calendar c = Calendar.getInstance();
            boolean zip = RosterPhoto.hasPhotos(this);
            java.io.File f = new java.io.File(dir, "shifts-backup-" + key(c) + (zip ? ".zip" : ".json"));
            try (java.io.FileOutputStream os = new java.io.FileOutputStream(f)) {
                if (zip) RosterPhoto.writeZip(this, os, o.toString());
                else os.write(o.toString().getBytes("UTF-8"));
            }
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType(zip ? "application/zip" : "application/json");
            i.putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse("content://" + getPackageName() + ".files/" + f.getName()));
            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(android.content.Intent.createChooser(i, Loc.s(com.marwan.shifts.R.string.s92)));
            sp.edit().putLong("lastBackup", System.currentTimeMillis()).apply();
        } catch (Exception e) {
            new AlertDialog.Builder(this).setMessage(Loc.s(com.marwan.shifts.R.string.s22) + e.getMessage()).setPositiveButton(Loc.s(com.marwan.shifts.R.string.s23), null).show();
        }
    }
    void pickBackupFolder() {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION | android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            | android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, 78);
    }

    void pickBackup() {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, 77);
    }
    @Override
    protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 80 || req == 81) { new TeamScreen((MainActivity) this).onResult(req, res, data); return; }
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
        work(() -> RosterPhoto.readPicked(this, picked), r -> {
            final org.json.JSONObject d = (org.json.JSONObject) r;
            int cnt = d.length();
            new AlertDialog.Builder(this).setMessage(Loc.s(com.marwan.shifts.R.string.s95) + ar(cnt) + Loc.s(com.marwan.shifts.R.string.s96))
                .setPositiveButton(Loc.s(com.marwan.shifts.R.string.s97), (dd, w) -> applyBackup(d))
                .setNegativeButton(Loc.s(com.marwan.shifts.R.string.s8), (dd, w) -> RosterPhoto.discardStaged(this))
                .setOnCancelListener(dd -> RosterPhoto.discardStaged(this))
                .show();
        });
    }
    /**
     * Reads and checks a backup document into the values a restore would write, touching nothing. Pure on purpose:
     * a round trip through the real writer and this reader is what a test can hold on to, and its absence is why a
     * nap day and a real hour target could be lost on the way back in.
     */
    static void readBackup(org.json.JSONObject d, java.util.LinkedHashMap<String, Object> prefs,
                           java.util.LinkedHashMap<String, String> roster) throws Exception {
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
                    if (k.matches("[dr]_.*") && !v.matches("[0-9][0-9a-z][0-9]*(n[0-9]+)?(,[0-9][0-9a-z][0-9]*(n[0-9]+)?)*")) continue;
                    if (k.equals("hids") && !v.matches("[0-9a-z](,[0-9a-z])*")) continue;
                    if (k.equals("lang") && !v.matches("device|ar|en")) continue;
                    if ((k.startsWith("hs_") || k.startsWith("hsl_")) && !TargetCount.validStore(v)) continue;
                    if (k.startsWith("d_") || k.startsWith("r_") || k.startsWith("n_")) roster.put(k, v); else prefs.put(k, v);
                } else if (want == 'i') prefs.put(k, clampInt(k, x.getInt("v")));
                else prefs.put(k, x.getBoolean("v"));
            }
    }

    void applyBackup(org.json.JSONObject d) {
        // what is on the phone right now. The roster goes in first and the settings after it, so a failure between
        // the two used to leave him with the new roster and the old settings, and no way back.
        final String langBefore = sp.getString("lang", "device");
        final java.util.LinkedHashMap<String, Object> prefs = new java.util.LinkedHashMap<>();
        final java.util.LinkedHashMap<String, String> roster = new java.util.LinkedHashMap<>();
        final java.util.Map<String, String> rosterBefore;
        final java.util.Map<String, ?> prefsBefore;
        try {
            readBackup(d, prefs, roster);
            // the snapshot is the safety net. If it cannot be taken there is nothing to put back, so the file is not
            // applied at all - a restore that runs unprotected is worse than one that refuses and says so.
            rosterBefore = db().exportAll();
            prefsBefore = new java.util.HashMap<>(sp.getAll());
            // written to disk before anything changes: a restore cut off by a killed process or a dead battery is
            // undone on the next start, so the roster and the settings always come from the same side (item 5)
            writeJournal(rosterBefore, prefsBefore);
        } catch (Exception e) { RosterPhoto.discardStaged(this); restoreFailed(e, false); return; }
        try {
            // 2. the roster goes in first, in one transaction: if it fails nothing at all has changed
            db().replaceAll(roster); dbChanged();
            // 3. then the settings. Every setting a backup can carry is replaced; local ones (theme, backup folder, alarms) stay.
            SharedPreferences.Editor ed = sp.edit();
            for (String k : new ArrayList<>(sp.getAll().keySet()))
                if (allowedKey(k) && !k.equals("theme") && !k.startsWith("d_") && !k.startsWith("r_") && !k.startsWith("n_")) ed.remove(k);
            for (java.util.Map.Entry<String, Object> e : prefs.entrySet()) {
                Object v = e.getValue();
                if (v instanceof String) ed.putString(e.getKey(), (String) v);
                else if (v instanceof Integer) ed.putInt(e.getKey(), (Integer) v);
                else if (v instanceof Boolean) ed.putBoolean(e.getKey(), (Boolean) v);
            }
            // a settings write that did not land is a failed restore, not a successful one
            if (!ed.commit()) throw new java.io.IOException("settings were not written");
            // photos from a zip: the current set moves aside and the unpacked one takes its place (no-op for plain JSON)
            RosterPhoto.swapIn(this);
            hidsC = null; migrate();
            // only a backup from before 4.4.3 carries targets in shifts. A current one says so with ht_hours,
            // and forcing the migration on it multiplied real hour targets by twelve
            boolean shiftsInFile = !Boolean.TRUE.equals(prefs.get("ht_hours"));
            migrateTargets(shiftsInFile);
            migrateRates();
            applyTimes(sp);
            periodOffset = 0; animNext = true; reqMode = false; calReq = false; calOff = 0; stOff = 0;
            Reminder.schedule(this, sp.getBoolean("remind", false));
            syncNow();
            journal(this).delete();
            RosterPhoto.dropOld(this);
        } catch (Exception e) {
            // put back exactly what was there before this file was opened, roster first, then the settings, then the photos
            boolean back = true;
            try { db().replaceAll(rosterBefore); dbChanged(); } catch (Throwable t) { back = false; }
            try { restorePrefs(prefsBefore); } catch (Throwable t) { back = false; }
            if (!RosterPhoto.putBack(this)) back = false;
            if (back) journal(this).delete();
            restoreFailed(e, back);
            return;
        }
        // the data is in. Drawing it is a separate job: a screen that fails to draw must not roll a good restore back
        // and then tell him the restore failed.
        try {
            if (!langBefore.equals(sp.getString("lang", "device"))) { recreate(); return; }
            render();
            new AlertDialog.Builder(this).setMessage(Loc.s(com.marwan.shifts.R.string.s99)).setPositiveButton(Loc.s(com.marwan.shifts.R.string.s23), null).show();
        } catch (Throwable ignored) {}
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
        new AlertDialog.Builder(this).setMessage(msg).setPositiveButton(Loc.s(com.marwan.shifts.R.string.s23), null).show();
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
