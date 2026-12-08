package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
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

abstract class DialogLayer extends ExportLayer {
    /**
     * Per-hospital target: shifts, hours and the hours a target shift counts, all three linked.
     * Whichever he touches last is the input; the other two follow. Halves are allowed (204 h at 24 = 8.5 shifts).
     */
    void targetDialog(final int h) {
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s25) + hospName(h), 19, hospText(h), true));
        box.addView(tv(Loc.s(R.string.s26), 12, MUTED, false));
        final int[] unit = {sp.getInt("htu_" + h, 12)};
        final double[] hours = {Math.max(0, hTarget(h))};
        final double[] shifts = {unit[0] > 0 ? hours[0] / unit[0] : hours[0] / 12.0};
        final boolean[] busy = {false};
        final EditText es = field(shifts[0] > 0 ? num(shifts[0]) : "", true);
        final EditText ehE = field(hours[0] > 0 ? num(hours[0]) : "", true);
        box.addView(tv(Loc.s(R.string.target_shifts), 12, MUTED, false));
        box.addView(es, gap());
        box.addView(tv(Loc.s(R.string.target_unit), 12, MUTED, false));
        LinearLayout ur = new LinearLayout(this);
        final TextView[] ps = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int fu = new int[]{12, 18, 24}[i];
            final TextView p = pill(MainActivity.ar(fu) + Loc.s(R.string.target_unit_h), GREEN, unit[0] == fu);
            ps[i] = p;
            p.setOnClickListener(v -> {
                unit[0] = fu;
                for (int q = 0; q < 3; q++) setPillOn(ps[q], GREEN, ps[q] == v);
                busy[0] = true;
                shifts[0] = fu > 0 ? hours[0] / fu : 0;          // the hours stay, the shift count follows
                es.setText(num(shifts[0]));
                busy[0] = false;
            });
            ur.addView(p, weight());
        }
        box.addView(ur);
        box.addView(tv(Loc.s(R.string.target_hours_field), 12, MUTED, false));
        box.addView(ehE, gap());
        es.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void afterTextChanged(android.text.Editable ed0) {
                if (busy[0]) return;
                double v = 0;
                try { v = Double.parseDouble(ed0.toString().trim()); } catch (Exception ignored) {}
                shifts[0] = Math.max(0, v);
                hours[0] = shifts[0] * unit[0];
                busy[0] = true;
                ehE.setText(hours[0] > 0 ? num(hours[0]) : "");
                busy[0] = false;
            }
        });
        ehE.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void afterTextChanged(android.text.Editable ed0) {
                if (busy[0]) return;
                double v = 0;
                try { v = Double.parseDouble(ed0.toString().trim()); } catch (Exception ignored) {}
                hours[0] = Math.max(0, v);
                shifts[0] = unit[0] > 0 ? hours[0] / unit[0] : hours[0] / 12.0;
                busy[0] = true;
                es.setText(shifts[0] > 0 ? num(shifts[0]) : "");
                busy[0] = false;
            }
        });
        TextView save = tv(Loc.s(R.string.s27), 15, Color.BLACK, true);
        save.setGravity(Gravity.CENTER); save.setBackground(btn(hospColor(h))); save.setPadding(dp(8), dp(12), dp(8), dp(12));
        save.setOnClickListener(v -> {
            int t = (int) Math.round(hours[0]);
            sp.edit().putInt("ht_" + h + "_" + key(periodStart()), t).putInt("htl_" + h, t).putInt("htu_" + h, unit[0]).apply();
            dlg.dismiss(); render();
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    int selKind = 0, selHosp = 0;
    // snapshot the day before something replaces its shifts (which also drops their attendance status and notes),
    // so the dialog can offer undo for 5 seconds
    void armUndo(String k) { undoSnap = snapDays(java.util.Collections.singletonList(k)); undoDay = k; undoAt = android.os.SystemClock.uptimeMillis(); }
    void putGuarded(String k, List<int[]> l, int kind, int hosp) {
        if (ShiftStore.replaces(l, kind, hosp)) armUndo(k); else undoSnap = null;
        putShift(k, l, kind, hosp);
    }
    void dayDialog(final Calendar d) {
        final String k = key(d);
        selKind = 0; selHosp = sp.getInt("lasthosp", 0); picked = false;
        // open on the shift that is already on that day, so opening a day and pressing Save changes nothing
        List<int[]> ex = shiftsOn(k);
        if (!ex.isEmpty()) { selKind = ex.get(0)[0]; selHosp = off(selKind) ? 0 : ex.get(0)[1]; }
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styledZoom(box, k);
        buildDay(box, d, k, dlg);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void buildDay(final LinearLayout box, final Calendar d, final String k, final AlertDialog dlg) {
        box.removeAllViews();
        int dow = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        box.addView(tv(DAYS[dow] + " " + ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[d.get(Calendar.MONTH)], 19, CYAN, true));
        final List<int[]> l = shiftsOn(k);
        if (clashOn(k)) {
            TextView cw = tv("\u26a0 " + Loc.s(R.string.clash), 13, 0xFFFF5470, true);
            cw.setPadding(0, dp(6), 0, dp(2));
            box.addView(cw);
        }
        if (undoSnap != null && k.equals(undoDay) && android.os.SystemClock.uptimeMillis() - undoAt < 5000) {
            TextView ub = pill(Loc.s(R.string.s28), CYAN, true);
            ub.setMinimumHeight(dp(48));
            final long stamp0 = undoAt;
            box.postDelayed(() -> { if (undoAt == stamp0 && undoSnap != null && dlg.isShowing()) { undoSnap = null; buildDay(box, d, k, dlg); } },
                Math.max(100, 5100 - (android.os.SystemClock.uptimeMillis() - undoAt)));
            ub.setOnClickListener(v -> { java.util.Map<String, String> sn = undoSnap; undoSnap = null; restoreSnap(sn, java.util.Collections.singletonList(k)); buildDay(box, d, k, dlg); });
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-1, -2); ulp.topMargin = dp(8);
            box.addView(ub, ulp);
        }
        if (l.isEmpty()) {
            TextView e = tv(Loc.s(R.string.s29), 14, MUTED, false);
            e.setPadding(0, dp(8), 0, dp(4)); box.addView(e);
        }
        for (int i = 0; i < l.size(); i++) {
            final int fi = i; final int[] s = l.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(8), 0, 0);
            TextView t = tv("● " + (off(s[0]) ? KIND_NAME[s[0]] : KIND_NAME[s[0]] + " (" + ar(KIND_HOURS[s[0]]) + Loc.s(R.string.s30) + hospName(s[1])), 15, scText(s), true);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            TextView del = tv(Loc.s(R.string.s31), 13, 0xFFFF5470, true);
            del.setPadding(dp(12), dp(6), dp(12), dp(6));
            del.setMinimumHeight(dp(48)); del.setGravity(Gravity.CENTER);
            del.setOnClickListener(v -> {
                undoSnap = snapDays(java.util.Collections.singletonList(k)); undoDay = k; undoAt = android.os.SystemClock.uptimeMillis();
                delNote(k, s); l.remove(fi); saveShifts(k, l); render(); buildDay(box, d, k, dlg);
            });
            row.addView(del);
            box.addView(row);
            if (!reqMode && !off(s[0])) {
                final int cur = s.length > 2 ? s[2] : 0;
                if (ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) {
                    String nt1 = note(k, s);
                    TextView nv = tv(Loc.s(R.string.s32) + (nt1.length() > 0 ? nt1 : Loc.s(R.string.s33)), 12, 0xFFFF5470, false);
                    box.addView(nv);
                }
                // two rows of three: the four attendance marks, then إجازة and غياب
                for (int rowI = 0; rowI < 2; rowI++) {
                    LinearLayout sr = new LinearLayout(this);
                    int from = rowI * 3, to = Math.min(MainActivity.ST_NAME.length, from + 3);
                    for (int q = from; q < to; q++) {
                        final int fq = q;
                        TextView sb3 = pill(ST_NAME[q], ST_COL[q], ShiftStore.has(cur, ShiftStore.ST_BIT[q]));
                        sb3.setTextSize(12); sb3.setPadding(dp(2), dp(6), dp(2), dp(6)); sb3.setMinimumHeight(dp(44));
                        sb3.setContentDescription(ST_NAME[q]);
                        sb3.setOnClickListener(v -> {
                            int nq = ShiftStore.toggle(cur, ShiftStore.ST_BIT[fq]);
                            l.set(fi, new int[]{s[0], s[1], nq});
                            saveShifts(k, l);
                            render();
                            if (ShiftStore.has(nq, ShiftStore.ST_DEDUCT) && !ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) { dlg.dismiss(); noteDialog(d, k, new int[]{s[0], s[1], nq}); }
                            else buildDay(box, d, k, dlg);
                        });
                        sr.addView(sb3, weight());
                    }
                    box.addView(sr);
                }
            }
        }
        View sep = new View(this); sep.setBackgroundColor(LINE);
        LinearLayout.LayoutParams sp1 = new LinearLayout.LayoutParams(-1, dp(1)); sp1.topMargin = dp(12); sp1.bottomMargin = dp(8);
        box.addView(sep, sp1);
        box.addView(tv(Loc.s(R.string.s34), 13, MUTED, false));
        String rc = sp.getString("recent", "");
        if (rc.length() > 0) {
            LinearLayout qr = new LinearLayout(this);
            int qn = 0;
            for (String it : rc.split(",")) {
                if (it.length() < 3 || qn >= 3) continue;
                final int qk, qh;
                try { qk = it.charAt(0) - '0'; qh = it.charAt(2) - '0'; } catch (Exception ex2) { continue; }
                if (qk < 0 || qk >= KIND_NAME.length || (!off(qk) && !hids().contains(qh))) continue;
                TextView qc = pill(off(qk) ? KIND_NAME[qk] : KIND_NAME[qk] + " " + hospName(qh), off(qk) ? AMBER : hospColor(qh), false);
                qc.setTextSize(12); qc.setSingleLine(true); qc.setEllipsize(android.text.TextUtils.TruncateAt.END); qc.setMinimumHeight(dp(48));
                qc.setOnClickListener(v -> {
                    putGuarded(k, l, qk, off(qk) ? 0 : qh);
                    noteRecent(qk, off(qk) ? 0 : qh);
                    saveShifts(k, l); render(); buildDay(box, d, k, dlg);
                });
                qr.addView(qc, weight()); qn++;
            }
            if (qn > 0) { box.addView(tv(Loc.s(R.string.s35), 11, MUTED, false)); box.addView(qr); }
        }
        pickers(box, new Runnable() { public void run() { buildDay(box, d, k, dlg); } }, hids().size() == 1 ? new Runnable() { public void run() {
            putGuarded(k, l, selKind, off(selKind) ? 0 : selHosp);
            noteRecent(selKind, off(selKind) ? 0 : selHosp);
            picked = false;
            saveShifts(k, l); render(); buildDay(box, d, k, dlg);
        } } : null);
        LinearLayout fr = new LinearLayout(this);
        fr.setPadding(0, dp(6), 0, 0);
        TextView rpb = pill(Loc.s(R.string.s37), CYAN, false);
        rpb.setOnClickListener(v -> { dlg.dismiss(); repeatDialog(d); });
        // one save action: it writes exactly the hospital and shift type selected on screen
        TextView close = pill(Loc.s(R.string.saveonly), GREEN, true);
        close.setOnClickListener(v -> saveDay(k, l, dlg));
        fr.addView(rpb, weight()); fr.addView(close, weight());
        box.addView(fr);
    }
    /** Save: write the selected hospital and shift type, and change nothing when that is already on the day. */
    void saveDay(String k, List<int[]> l, AlertDialog dlg) {
        final int ak = selKind, ah = off(selKind) ? 0 : selHosp;
        boolean same = false;
        for (int[] x : l) if (x[0] == ak && (off(ak) || x[1] == ah)) same = true;
        if (!same) {
            final boolean rep = ShiftStore.replaces(l, ak, ah);
            final java.util.LinkedHashMap<String, String> sn = rep ? snapDays(java.util.Collections.singletonList(k)) : null;
            putShift(k, l, ak, ah);
            noteRecent(ak, ah);
            sp.edit().putInt("lasthosp", selHosp).apply();
            saveShifts(k, l);
            picked = false;
            render();
            bumpDay(k);
            if (sn != null) showUndo(Loc.s(R.string.s39), () -> restoreSnap(sn, java.util.Collections.singletonList(k)));
        }
        dlg.dismiss();
    }
    void pickers(LinearLayout box, final Runnable refresh) { pickers(box, refresh, null); }
    void pickers(LinearLayout box, final Runnable refresh, final Runnable instant) {
        if (!off(selKind)) {
            box.addView(tv(Loc.s(R.string.s40), 12, MUTED, false));
            LinearLayout hr = new LinearLayout(this);
            if (!hids().contains(selHosp)) selHosp = hids().get(0);
            List<Integer> hs1 = hids();
            LinearLayout hr2 = null;
            for (int q = 0; q < hs1.size(); q++) {
                final int fi = hs1.get(q);
                if (q % 2 == 0) { hr2 = new LinearLayout(this); box.addView(hr2); }
                TextView p = pill(hospName(fi), hospColor(fi), selHosp == fi);
                p.setOnClickListener(v -> { selHosp = fi; picked = true; refresh.run(); });
                hr2.addView(p, weight());
                if (q == hs1.size() - 1 && hs1.size() % 2 == 1 && hs1.size() > 1) hr2.addView(new View(this), weight());
            }
        }
        box.addView(tv(Loc.s(R.string.s41), 12, MUTED, false));
        for (int g = 0; g < 3; g++) {
            LinearLayout kr = new LinearLayout(this);
            for (int q = g * 4; q < g * 4 + 4; q++) {
                if (q >= ORDER.length) { kr.addView(new View(this), weight()); continue; }
                final int fi = ORDER[q];
                TextView p = pill(KIND_NAME[fi], off(fi) ? (fi == 3 ? MUTED : AMBER) : GREEN, selKind == fi);
                p.setPadding(dp(4), dp(8), dp(4), dp(8)); p.setMinimumHeight(dp(48));
                p.setOnClickListener(v -> { selKind = fi; picked = true; if (instant != null) instant.run(); else refresh.run(); });
                kr.addView(p, weight());
            }
            box.addView(kr);
        }
    }
    void noteDialog(final Calendar d, final String k, final int[] s) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s42), 19, 0xFFFF5470, true));
        final EditText e = field(note(k, s), false);
        box.addView(e, gap());
        TextView save = tv(Loc.s(R.string.s27), 17, Color.BLACK, true);
        save.setGravity(Gravity.CENTER); save.setBackground(btn(0xFFFF5470)); save.setPadding(dp(8), dp(14), dp(8), dp(14));
        save.setOnClickListener(v -> {
            String t = e.getText().toString().replace(",", " ").replace("~", " ").trim();
            setNote(k, s, t);
            dlg.dismiss(); render(); dayDialog(d);
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void repeatDialog(final Calendar d) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s43), 19, CYAN, true));
        pickers(box, new Runnable() { public void run() { dlg.dismiss(); repeatDialog(d); } });
        LinearLayout rp = new LinearLayout(this);
        rp.setGravity(Gravity.CENTER_VERTICAL);
        rp.setPadding(0, dp(10), 0, 0);
        rp.addView(tv(Loc.s(R.string.s44), 14, TXT, false));
        final EditText nEt = field("3", true);
        nEt.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(dp(60), -2); nl.setMargins(dp(8), 0, dp(8), 0);
        rp.addView(nEt, nl);
        rp.addView(tv(Loc.s(R.string.s45), 14, TXT, false));
        box.addView(rp);
        TextView go = tv(Loc.s(R.string.s46), 15, Color.BLACK, true);
        go.setGravity(Gravity.CENTER); go.setBackground(btn(CYAN)); go.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = dp(10);
        go.setOnClickListener(v -> {
            int n = 3;
            try { n = Integer.parseInt(nEt.getText().toString().trim()); } catch (Exception ignored) {}
            if (n < 1) n = 1;
            int kind = selKind, hosp = off(selKind) ? 0 : selHosp;
            Calendar e = periodEnd();
            final List<String> tk = new ArrayList<>();
            for (Calendar c2 = (Calendar) d.clone(); !c2.after(e); c2.add(Calendar.DAY_OF_MONTH, n)) tk.add(key(c2));
            final java.util.LinkedHashMap<String, String> snap = snapDays(tk);
            beginBatch(); try {
            for (String kk : tk) {
                List<int[]> ll = shiftsOn(kk);
                putShift(kk, ll, kind, hosp); saveShifts(kk, ll, false);
            }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            syncOut();
            render(); dlg.dismiss();
            showUndo(Loc.s(R.string.s47) + ar(tk.size()) + Loc.s(R.string.s10), () -> restoreSnap(snap, tk));
        });
        box.addView(go, gl);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void bulkDialog() {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        buildBulk(box, dlg);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void buildBulk(final LinearLayout box, final AlertDialog dlg) {
        box.removeAllViews();
        box.addView(tv(Loc.s(R.string.s48) + ar(selected.size()) + Loc.s(R.string.s10), 19, CYAN, true));
        pickers(box, new Runnable() { public void run() { buildBulk(box, dlg); } });
        TextView add = tv(Loc.s(R.string.s49) + ar(selected.size()) + Loc.s(R.string.s10), 17, Color.BLACK, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(btn(CYAN));
        add.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2); ap.topMargin = dp(12);
        add.setOnClickListener(v -> {
            int kind = selKind, hosp = off(selKind) ? 0 : selHosp;
            final List<String> tk = new ArrayList<>(selected);
            final java.util.LinkedHashMap<String, String> snap = snapDays(tk);
            beginBatch(); try {
            for (String kk : tk) {
                List<int[]> ll = shiftsOn(kk);
                putShift(kk, ll, kind, hosp); saveShifts(kk, ll, false);
            }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            syncOut();
            selected.clear(); selMode = false; dlg.dismiss(); render();
            showUndo(Loc.s(R.string.s50) + ar(tk.size()) + Loc.s(R.string.s10), () -> restoreSnap(snap, tk));
        });
        box.addView(add, ap);
    }
    java.util.Map<Integer, String> tName = new java.util.HashMap<>();
    java.util.Map<Integer, String> tNameEn = new java.util.HashMap<>();
    java.util.Map<Integer, Integer> tColor = new java.util.HashMap<>();
    /** A collapsible block inside a dialog: tap the header to open or close; returns the body to add views to. */
    /** Only the render tests set this, so a screenshot can show every section at once. */
    static boolean openAll = false;

    LinearLayout section(LinearLayout box, int icon, int color, final String title, boolean open) {
        open = open || openAll;
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(open ? View.VISIBLE : View.GONE);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setMinimumHeight(dp(50));
        View ic = new Glyphs.Icon(this, icon, color);
        head.addView(ic, new LinearLayout.LayoutParams(dp(20), dp(20)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1); tl.setMarginStart(dp(12));
        TextView hd = tv(title, 15, TXT, true);
        head.addView(hd, tl);
        final TextView ch = tv("", 12, MUTED, false);
        head.addView(ch);
        head.setOnClickListener(v -> {
            boolean o = body.getVisibility() != View.VISIBLE;
            body.setVisibility(o ? View.VISIBLE : View.GONE);
            ch.setText(o ? "▴" : "▾");
        });
        View sep = new View(this); sep.setBackgroundColor(LINE);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, dp(1)); sl.topMargin = dp(4);
        box.addView(sep, sl);
        box.addView(head);
        box.addView(body);
        return body;
    }
    void settingsDialog() {
        LinearLayout box = dialogBox();
        box.setBackground(sheet(32));
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s51), 19, CYAN, true));
        final LinearLayout sHosp = section(box, Glyphs.BUILDING, CYAN, Loc.s(R.string.k6), true);
        sHosp.addView(tv(Loc.s(R.string.s52), 12, MUTED, false));
        final List<Integer> ids = new ArrayList<>(hids());
        final List<Integer> removed = new ArrayList<>();
        tName.clear(); tNameEn.clear(); tColor.clear();
        for (int h : ids) { tName.put(h, sp.getString("h" + h, "")); tNameEn.put(h, sp.getString("he" + h, "")); tColor.put(h, hospColor(h)); }
        final LinearLayout hbox = new LinearLayout(this);
        hbox.setOrientation(LinearLayout.VERTICAL);
        sHosp.addView(hbox);
        final Runnable[] rb = new Runnable[1];
        final EditText[] eds = new EditText[10];
        final EditText[] ens = new EditText[10];
        rb[0] = () -> {
            for (int h : ids) if (eds[h] != null) { tName.put(h, eds[h].getText().toString()); if (ens[h] != null) tNameEn.put(h, ens[h].getText().toString()); }
            hbox.removeAllViews();
            for (final int h : ids) {
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                final EditText e = field(tName.get(h), false);
                e.setHint(Loc.s(R.string.s53));
                e.setHintTextColor(MUTED);
                eds[h] = e;
                row.addView(e, new LinearLayout.LayoutParams(0, -2, 1));
                if (ids.size() > 1) {
                    TextView x = tv("✕", 18, 0xFFFF5470, true);
                    x.setPadding(dp(12), dp(6), dp(6), dp(6));
                    x.setOnClickListener(v -> new AlertDialog.Builder(this).setMessage(Loc.s(R.string.s54))
                        .setPositiveButton(Loc.s(R.string.s55), (dd, w) -> { tName.put(h, eds[h].getText().toString()); tNameEn.put(h, ens[h] == null ? "" : ens[h].getText().toString()); ids.remove((Integer) h); removed.add(h); eds[h] = null; ens[h] = null; rb[0].run(); })
                        .setNegativeButton(Loc.s(R.string.s8), null).show());
                    row.addView(x);
                }
                hbox.addView(row);
                // the same hospital in English: shown when the phone is English, empty falls back to the Arabic name
                final EditText e2 = field(tNameEn.get(h) == null ? "" : tNameEn.get(h), false);
                e2.setHint(Loc.s(R.string.ename));
                e2.setHintTextColor(MUTED);
                ens[h] = e2;
                LinearLayout rowEn = new LinearLayout(this);
                rowEn.addView(e2, new LinearLayout.LayoutParams(0, -2, 1));
                if (ids.size() > 1) { View pad0 = new View(this); rowEn.addView(pad0, new LinearLayout.LayoutParams(dp(40), 1)); }
                hbox.addView(rowEn);
                // while the English field is empty, say what the app will actually show
                String arNow = tName.get(h) == null ? "" : tName.get(h).trim();
                String enNow = tNameEn.get(h) == null ? "" : tNameEn.get(h).trim();
                if (arNow.length() > 0 && enNow.length() == 0) {
                    String auto = HospName.en(getResources(), arNow);
                    if (auto.length() > 0) {
                        TextView pv = tv(Loc.s(R.string.autoname) + auto, 12, MUTED, false);
                        pv.setPadding(dp(4), 0, dp(4), 0);
                        hbox.addView(pv);
                    }
                }
                LinearLayout pal = new LinearLayout(this);
                pal.setPadding(0, dp(2), 0, dp(10));
                for (final int col : PALETTE) {
                    View dot = new View(this);
                    GradientDrawable g = new GradientDrawable();
                    g.setShape(GradientDrawable.OVAL); g.setColor(col);
                    if (tColor.get(h) == col) g.setStroke(dp(3), Color.WHITE);
                    dot.setBackground(g);
                    LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(0, dp(26), 1);
                    dl.setMargins(dp(2), 0, dp(2), 0);
                    dot.setOnClickListener(v -> { tColor.put(h, col); for (int q : ids) if (eds[q] != null) { tName.put(q, eds[q].getText().toString()); if (ens[q] != null) tNameEn.put(q, ens[q].getText().toString()); } rb[0].run(); });
                    pal.addView(dot, dl);
                }
                hbox.addView(pal);
            }
            if (ids.size() < 8) {
                TextView addh = pill(Loc.s(R.string.s56), CYAN, false);
                addh.setOnClickListener(v -> {
                    for (int q : ids) if (eds[q] != null) { tName.put(q, eds[q].getText().toString()); if (ens[q] != null) tNameEn.put(q, ens[q].getText().toString()); }
                    int nid = 0; while (nid < 9 && (ids.contains(nid) || removed.contains(nid))) nid++;
                    if (ids.contains(nid)) return;
                    ids.add(nid);
                    tName.put(nid, ""); tNameEn.put(nid, ""); tColor.put(nid, PALETTE[nid % PALETTE.length]);
                    rb[0].run();
                });
                hbox.addView(addh);
            }
        };
        rb[0].run();
        // when each shift type starts, and how many hours it counts: this is what the conflict check uses
        final LinearLayout sTimes = section(box, Glyphs.CYCLE, MAG, Loc.s(R.string.shift_times), false);
        sTimes.addView(tv(Loc.s(R.string.shift_times_hint), 12, MUTED, false));
        final EditText[] stE = new EditText[10];
        final EditText[] shE = new EditText[10];
        LinearLayout thdr = new LinearLayout(this);
        thdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView ch1 = tv(Loc.s(R.string.col_start), 11, MUTED, false);
        ch1.setGravity(Gravity.CENTER);
        TextView ch2 = tv(Loc.s(R.string.col_hours), 11, MUTED, false);
        ch2.setGravity(Gravity.CENTER);
        thdr.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(58), -2); hlp.setMarginEnd(dp(6));
        thdr.addView(ch1, hlp);
        thdr.addView(ch2, new LinearLayout.LayoutParams(dp(58), -2));
        sTimes.addView(thdr);
        for (int k = 0; k < 10; k++) {
            if (!ShiftTimes.timed(k)) continue;
            LinearLayout rowT = new LinearLayout(this);
            rowT.setGravity(Gravity.CENTER_VERTICAL);
            TextView nm = tv(KIND_NAME[k], 14, TXT, true);
            // absolute gravity so Arabic and Latin names line up in the same column
            nm.setGravity((Loc.rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
            rowT.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
            boolean combo = (k == ShiftTimes.AC || k == ShiftTimes.BC);   // starts with A / B, so no start field
            EditText e1 = combo ? null : field(String.valueOf(ShiftTimes.start(k) / 60), true);
            EditText e2 = field(String.valueOf(ShiftTimes.hours(k)), true);
            e2.setContentDescription(KIND_NAME[k]);
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(dp(58), -2); lp1.setMarginEnd(dp(6));
            if (e1 != null) { e1.setContentDescription(KIND_NAME[k]); rowT.addView(e1, lp1); }
            else { View pad = new View(this); LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(58), 1); plp.setMarginEnd(dp(6)); rowT.addView(pad, plp); }
            rowT.addView(e2, new LinearLayout.LayoutParams(dp(58), -2));
            sTimes.addView(rowT);
            stE[k] = e1; shE[k] = e2;
        }
        final LinearLayout sCycle = section(box, Glyphs.COMPARE, GREEN, Loc.s(R.string.k7), false);
        final int[] tUnit = {sp.getInt("tgtUnit", 12)};
        final double[] tHours = {Math.max(12, target())};
        final double[] tShifts = {tUnit[0] > 0 ? tHours[0] / tUnit[0] : tHours[0] / 12.0};
        final boolean[] tBusy = {false};
        final EditText tg = field(num(tShifts[0]), true);
        sCycle.addView(valueRow(Loc.s(R.string.s57), tg));
        sCycle.addView(tv(Loc.s(R.string.target_unit), 12, MUTED, false));
        final TextView tgH = tv(Loc.f(R.string.target_hours, ar((int) Math.round(tHours[0]))), 12, MUTED, false);
        LinearLayout tur = new LinearLayout(this);
        final TextView[] tps = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int fu = new int[]{12, 18, 24}[i];
            final TextView p = pill(MainActivity.ar(fu) + Loc.s(R.string.target_unit_h), GREEN, tUnit[0] == fu);
            tps[i] = p;
            p.setOnClickListener(v -> {
                tUnit[0] = fu;
                for (int q = 0; q < 3; q++) setPillOn(tps[q], GREEN, tps[q] == v);
                tBusy[0] = true;
                tShifts[0] = fu > 0 ? tHours[0] / fu : 0;
                tg.setText(num(tShifts[0]));
                tgH.setText(Loc.f(R.string.target_hours, ar((int) Math.round(tHours[0]))));
                tBusy[0] = false;
            });
            tur.addView(p, weight());
        }
        sCycle.addView(tur);
        final EditText tgHrs = field(num(tHours[0]), true);
        sCycle.addView(valueRow(Loc.s(R.string.target_hours_field), tgHrs));
        tgH.setPadding(0, dp(2), 0, dp(8));
        sCycle.addView(tgH);
        tg.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void afterTextChanged(android.text.Editable ed0) {
                if (tBusy[0]) return;
                double v = 0;
                try { v = Double.parseDouble(ed0.toString().trim()); } catch (Exception ignored) {}
                tShifts[0] = Math.max(0, v);
                tHours[0] = tShifts[0] * tUnit[0];
                tBusy[0] = true;
                tgHrs.setText(tHours[0] > 0 ? num(tHours[0]) : "");
                tgH.setText(Loc.f(R.string.target_hours, ar((int) Math.round(tHours[0]))));
                tBusy[0] = false;
            }
        });
        tgHrs.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void afterTextChanged(android.text.Editable ed0) {
                if (tBusy[0]) return;
                double v = 0;
                try { v = Double.parseDouble(ed0.toString().trim()); } catch (Exception ignored) {}
                tHours[0] = Math.max(0, v);
                tShifts[0] = tUnit[0] > 0 ? tHours[0] / tUnit[0] : 0;
                tBusy[0] = true;
                tg.setText(tShifts[0] > 0 ? num(tShifts[0]) : "");
                tgH.setText(Loc.f(R.string.target_hours, ar((int) Math.round(tHours[0]))));
                tBusy[0] = false;
            }
        });
        final EditText sd = field(String.valueOf(startDay()), true); sCycle.addView(valueRow(Loc.s(R.string.s58s), sd));
        sCycle.addView(note(Loc.s(R.string.s58h)));
        final EditText wlE = field(String.valueOf(sp.getInt("weekLimit", 0)), true); sCycle.addView(valueRow(Loc.s(R.string.s59s), wlE));
        final LinearLayout sNotif = section(box, Glyphs.PHONE, AMBER, Loc.s(R.string.k8), false);
        final boolean[] rem = {sp.getBoolean("remind", false)};
        sNotif.addView(switchRow(Loc.s(R.string.s60s), rem));
        final boolean[] pre = {sp.getBoolean("remindPre", false)};
        sNotif.addView(switchRow(Loc.s(R.string.s62), pre));
        final boolean[] p1 = {sp.getBoolean("remind1h", true)};
        sNotif.addView(switchRow(Loc.s(R.string.pre_1h_toggle), p1));
        final boolean[] rq = {sp.getBoolean("remindReq", false)};
        sNotif.addView(switchRow(Loc.s(R.string.s63), rq));
        final EditText rdE = field(String.valueOf(sp.getInt("reqDay", 15)), true); sNotif.addView(valueRow(Loc.s(R.string.s64s), rdE));
        final LinearLayout sLook = section(box, Glyphs.PALETTE, AUR3, Loc.s(R.string.k9), false);
        final boolean[] inSh = {sp.getBoolean("inShifts", true)};
        sLook.addView(switchRow(Loc.s(R.string.in_shifts), inSh));
        sLook.addView(tv(Loc.s(R.string.lang_label), 12, MUTED, false));
        final String[] lang = {sp.getString("lang", "device")};
        LinearLayout lr = new LinearLayout(this);
        final String[] modes = {"ar", "en", "device"};
        final int[] names = {R.string.lang_ar, R.string.lang_en, R.string.lang_dev};
        final TextView[] lps = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int fi = i;
            TextView p = pill(Loc.s(names[i]), CYAN, lang[0].equals(modes[i]));
            lps[i] = p;
            p.setOnClickListener(v -> {
                lang[0] = modes[fi];
                for (int q = 0; q < 3; q++) setPillOn(lps[q], CYAN, q == fi);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            lr.addView(p, lp);
        }
        sLook.addView(lr, rtl2());
        final boolean[] sbg = {sp.getBoolean("staticBg", false)};
        sLook.addView(switchRow(Loc.s(R.string.s65), sbg));
        TextView thb = pill(Loc.s(R.string.s66), CYAN, false); thb.setOnClickListener(v -> ex.themeDialog());
        sLook.addView(thb, rtl2());
        final LinearLayout sData = section(box, Glyphs.SAVE, CYAN, Loc.s(R.string.k10), false);
        LinearLayout br = new LinearLayout(this);
        TextView bk = pill(Loc.s(R.string.s67), CYAN, false); bk.setOnClickListener(v -> backup());
        TextView rs = pill(Loc.s(R.string.s68), AMBER, false); rs.setOnClickListener(v -> { dlg.dismiss(); pickBackup(); });
        br.addView(bk, weight()); br.addView(rs, weight());
        sData.addView(br);
        final boolean[] ab = {sp.getBoolean("autoBackup", false)};
        sData.addView(switchRow(Loc.s(R.string.auto_backup), ab));
        TextView pf = pill(Loc.s(R.string.pick_folder), CYAN, false);
        pf.setOnClickListener(v -> { sp.edit().putBoolean("autoBackup", ab[0]).putString("lang", lang[0]).apply(); dlg.dismiss(); pickBackupFolder(); });
        sData.addView(pf, rtl2());
        sData.addView(note(Loc.s(R.string.folder_note)));
        String ver = "";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) {}
        final LinearLayout sAbout = section(box, Glyphs.DOC, MUTED, Loc.s(R.string.k11), false);
        TextView ab1 = tv(Loc.s(R.string.s69) + ver, 14, TXT, true); ab1.setPadding(0, dp(4), 0, 0); sAbout.addView(ab1);
        TextView ab2 = tv(Loc.s(R.string.s70), 14, CYAN, true); ab2.setPadding(0, dp(2), 0, dp(6)); sAbout.addView(ab2);
        View sep0 = new View(this); sep0.setBackgroundColor(LINE);
        LinearLayout.LayoutParams sl0 = new LinearLayout.LayoutParams(-1, dp(1)); sl0.topMargin = dp(6); sl0.bottomMargin = dp(10);
        box.addView(sep0, sl0);
        TextView save = tv(Loc.s(R.string.s27), 15, Color.BLACK, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(btn(CYAN));
        save.setPadding(dp(8), dp(12), dp(8), dp(12));
        save.setOnClickListener(v -> {
            int t = 204, st = 1;
            try { t = (int) Math.round(tHours[0]); } catch (Exception ignored) {}
            if (t < 12) t = 12;
            try { st = Integer.parseInt(sd.getText().toString().trim()); } catch (Exception ignored) {}
            if (t < 1) t = 204;
            if (st < 1) st = 1; if (st > 28) st = 28;
            SharedPreferences.Editor ed = sp.edit();
            StringBuilder sb = new StringBuilder();
            for (int h : ids) {
                if (eds[h] != null) tName.put(h, eds[h].getText().toString());
                if (ens[h] != null) tNameEn.put(h, ens[h].getText().toString());
                if (sb.length() > 0) sb.append(',');
                sb.append(h);
                ed.putString("h" + h, tName.get(h).trim()).putInt("hc" + h, tColor.get(h));
                ed.putString("he" + h, tNameEn.get(h) == null ? "" : tNameEn.get(h).trim());
            }
            ed.putString("hids", sb.toString());
            String hf0 = sp.getString("hfilt", "");
            for (int h : removed) {
                if (!ids.contains(h)) ed.remove("h" + h).remove("hc" + h).remove("he" + h);
                ed.remove("htl_" + h).remove("rate_" + h);
                hf0 = hf0.replace(String.valueOf((char) ('0' + h)), "");
                for (String kk : new ArrayList<>(sp.getAll().keySet())) if (kk.startsWith("ht_" + h + "_")) ed.remove(kk);
                db().removeHospital(h); dbChanged();
            }
            if (!removed.isEmpty()) ed.putString("hfilt", hf0);
            int wlv = 0;
            try { wlv = Integer.parseInt(wlE.getText().toString().trim()); } catch (Exception ignored) {}
            if (wlv < 0) wlv = 0;
            int rd = 15;
            try { rd = Integer.parseInt(rdE.getText().toString().trim()); } catch (Exception ignored) {}
            if (rd < 1) rd = 1; if (rd > 28) rd = 28;
            ed.putInt("target", t).putInt("tgtUnit", tUnit[0]).putBoolean("inShifts", inSh[0]).putInt("startday", st).putBoolean("remind", rem[0]).putBoolean("remindPre", pre[0]).putBoolean("remind1h", p1[0]).putBoolean("remindReq", rq[0]).putInt("reqDay", rd).putBoolean("staticBg", sbg[0]).putBoolean("autoBackup", ab[0]).putString("lang", lang[0]).putInt("weekLimit", wlv).apply();
            SharedPreferences.Editor te = sp.edit();
            for (int k = 0; k < 10; k++) {
                if (shE[k] == null) continue;   // off / leave have no times; AC and BC have hours but no start of their own
                int h0 = ShiftTimes.start(k) / 60, h1 = ShiftTimes.hours(k);
                if (stE[k] != null) try { h0 = Integer.parseInt(stE[k].getText().toString().trim()); } catch (Exception ignored) {}
                try { h1 = Integer.parseInt(shE[k].getText().toString().trim()); } catch (Exception ignored) {}
                if (h0 < 0) h0 = 0; if (h0 > 23) h0 = 23;
                if (h1 < 1) h1 = 1; if (h1 > 24) h1 = 24;
                if (stE[k] != null) te.putInt("st_" + k, h0 * 60);
                te.putInt("sh_" + k, h1);
            }
            te.apply();
            applyTimes(sp);
            if (aurora != null) { aurora.stop(); aurora.start(); }
            hidsC = null;
            periodOffset = reqMode ? 1 : 0; animNext = true;
            if ((rem[0] || pre[0] || rq[0]) && android.os.Build.VERSION.SDK_INT >= 33)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            Reminder.schedule(this, rem[0]);
            syncNow();
            boolean langChanged = !sp.getString("lang", "device").equals(lang[0]);
            dlg.dismiss();
            if (langChanged) recreate(); else render();
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
        dlg.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }
}
