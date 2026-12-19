package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The ten shift tools, opened from one list. Each tool is one dialog; a change saves and reopens the dialog so
 * what is shown always comes from storage. Roster reads go through the same calls as the calendar.
 */
final class TenScreen {
    private final MainActivity a;
    private AlertDialog cur;
    private LinearLayout host;   // the content view of cur, kept so a new screen can be swapped into it

    TenScreen(MainActivity a) { this.a = a; }

    void open() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.ten_title), 18, UiKit.TXT, true));
        box.addView(a.tv(Loc.s(R.string.ten_sub), 13, UiKit.MUTED, false));
        final int[] t = {R.string.ten_1_t, R.string.ten_2_t, R.string.ten_3_t, R.string.ten_4_t, R.string.ten_5_t,
                R.string.ten_6_t, R.string.ten_7_t, R.string.ten_8_t, R.string.ten_9_t, R.string.ten_10_t};
        final int[] s = {R.string.ten_1_s, R.string.ten_2_s, R.string.ten_3_s, R.string.ten_4_s, R.string.ten_5_s,
                R.string.ten_6_s, R.string.ten_7_s, R.string.ten_8_s, R.string.ten_9_s, R.string.ten_10_s};
        final Runnable[] go = {this::handover, this::swap, this::rest, this::runs, this::fridays,
                this::papers, this::duty, this::travel, this::missions, this::review};
        for (int i = 0; i < t.length; i++) {
            final Runnable r = go[i];
            LinearLayout c = a.card(0);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(dp(14), dp(12), dp(14), dp(12));
            c.addView(a.tv(Loc.s(t[i]), 15, UiKit.TXT, true));
            c.addView(a.tv(Loc.s(s[i]), 12, UiKit.MUTED, false));
            c.setOnClickListener(v -> r.run());
            box.addView(c, gap(8));
        }
        show(box);
    }

    // ---- shared view and data helpers ----

    private int dp(int v) { return a.dp(v); }

    /** Shows the content. While the dialog is open its content is swapped in place, so scroll stays put. */
    private void show(LinearLayout box) {
        if (cur != null && cur.isShowing() && host != null) {
            host.removeAllViews();
            while (box.getChildCount() > 0) {
                View v = box.getChildAt(0);
                box.removeViewAt(0);
                host.addView(v);
            }
            return;
        }
        host = box;
        cur = a.styled(box);
        cur.show();
    }

    private LinearLayout.LayoutParams gap(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    private TextView head(String s) {
        TextView v = a.tv(s, 16, UiKit.TXT, true);
        v.setPadding(0, dp(14), 0, dp(4));
        return v;
    }

    private TextView text(String s) {
        TextView v = a.tv(s, 14, UiKit.TXT, false);
        v.setPadding(0, dp(5), 0, dp(5));
        return v;
    }

    private TextView muted(String s) {
        TextView v = a.tv(s, 12, UiKit.MUTED, false);
        v.setPadding(0, dp(4), 0, dp(4));
        return v;
    }

    private TextView button(String s, Runnable r) {
        TextView v = a.tv(s, 15, a.btnInk(UiKit.ACC), true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(a.btn(UiKit.ACC));
        v.setPadding(dp(8), dp(12), dp(8), dp(12));
        v.setOnClickListener(x -> r.run());
        return v;
    }

    private TextView removeMark(Runnable r) {
        TextView v = a.tv("✕", 14, UiKit.MUTED, true);
        v.setPadding(dp(10), dp(6), dp(6), dp(6));
        v.setOnClickListener(x -> r.run());
        return v;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private EditText field(String hint, int inputType) {
        EditText e = a.field("", false);   // the styled field the other screens use
        e.setHint(hint);
        e.setInputType(inputType);
        return e;
    }

    private void toast(int id) { toastText(Loc.s(id)); }

    private void toastText(String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }

    /** The cap was hit: say how many items are saved and that nothing more fits. */
    private void capped(int count) {
        toastText(Loc.f(R.string.ten_rev_line, MainActivity.ar(count), Loc.s(R.string.ten_full)));
    }

    private void share(String body) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, body);
        a.startActivity(Intent.createChooser(i, Loc.s(R.string.ten_share)));
    }

    private void dial(String raw) {
        String d = TenStore.dialable(raw);
        if (d.length() == 0) return;
        try {
            a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + d)));
        } catch (android.content.ActivityNotFoundException e) {
            // a device with no dialer: nothing to open, and the number stays on the screen to copy
        }
    }

    private android.content.SharedPreferences prefs() {
        return a.getSharedPreferences(TenStore.PREFS, Context.MODE_PRIVATE);
    }

    private JSONArray load(String key) {
        if (guard(key)) return new JSONArray();
        return TenStore.readArr(prefs().getString(key, null));
    }

    private JSONObject loadObj(String key) {
        if (guard(key)) return new JSONObject();
        return TenStore.readObj(prefs().getString(key, null));
    }

    /** A stored value that cannot be read: the user is told, and nothing is saved over it. True when damaged. */
    private boolean guard(String key) {
        String raw = prefs().getString(key, null);
        if (!TenStore.damaged(raw)) return false;
        toastText(Loc.f(R.string.ten_rev_line, MainActivity.ar(raw.length()), Loc.s(R.string.team_save_failed)));
        return true;
    }

    /** JSONArray.put(index, value) is checked; the index is always inside the array here. */
    private static void setAt(JSONArray arr, int i, Object v) {
        try {
            arr.put(i, v);
        } catch (JSONException e) {
            // unreachable for an index read from this array
        }
    }

    /** Saves an array; over the cap nothing is written and the user is told. */
    private void saveArr(String key, JSONArray arr) {
        if (guard(key)) return;
        String s = TenStore.writeArr(arr);
        if (s == null) capped(arr.length());
        else prefs().edit().putString(key, s).apply();
    }

    private void saveObj(String key, JSONObject o) {
        if (guard(key)) return;
        String s = TenStore.writeObj(o);
        if (s == null) capped(o.length());
        else prefs().edit().putString(key, s).apply();
    }

    /** Builds a JSON object from key, value pairs; a bad key cannot happen here, so the error is dropped. */
    static JSONObject obj(Object... kv) {
        JSONObject o = new JSONObject();
        try {
            for (int i = 0; i + 1 < kv.length; i += 2) o.put((String) kv[i], kv[i + 1]);
        } catch (JSONException e) {
            // keys are fixed strings, nothing to recover
        }
        return o;
    }

    private Map<String, List<int[]>> roster(Calendar from, Calendar to) {
        Map<String, String> raw = a.db().getDays("d", MainActivity.key(from), MainActivity.key(to));
        // every roster, the way the reminders read it: a rest day or a clash is a fact about him, not about the
        // roster that happens to be on screen
        boolean[] act = new boolean[ShiftStore.MAX_IDS];
        for (int h : a.allHids()) act[h] = true;
        Map<String, List<int[]>> m = new HashMap<>();
        for (Map.Entry<String, String> e : raw.entrySet()) m.put(e.getKey(), ShiftStore.parse(e.getValue(), act));
        return m;
    }

    /** The hospitals whose shifts that day, or the night running into it, are the ones that overlap. */
    private String clashHospitals(Map<String, List<int[]>> m, List<String> ks, int i) {
        java.util.LinkedHashSet<Integer> hs = new java.util.LinkedHashSet<>();
        List<int[]> l = m.get(ks.get(i));
        if (l != null) for (int[] s : l) if (!MainActivity.off(s[0])) hs.add(s[1]);
        if (i > 0) {
            List<int[]> p = m.get(ks.get(i - 1));
            if (p != null) for (int[] s : p) if (!MainActivity.off(s[0]) && ShiftStore.nightType(s[0])) hs.add(s[1]);
        }
        StringBuilder sb = new StringBuilder();
        for (int h : hs) { if (sb.length() > 0) sb.append(" / "); sb.append(a.hospNameShort(h)); }
        return sb.toString();
    }

    private List<String> keys(Calendar from, Calendar to) {
        List<String> out = new ArrayList<>();
        Calendar c = (Calendar) from.clone();
        while (!c.after(to)) {
            out.add(MainActivity.key(c));
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }

    /** Period k steps from the one that holds today (0 is this period): {first day, last day}. */
    private Calendar[] period(int k) {
        Calendar s = PeriodCalc.start(a.today(), a.startDay(), k);
        return new Calendar[]{s, PeriodCalc.end(s)};
    }

    private String dateText(String key) {
        int m = Integer.parseInt(key.substring(5, 7)), d = Integer.parseInt(key.substring(8, 10));
        return MainActivity.ar(d) + " " + UiKit.MONTHS[m - 1];
    }

    /** A minute of the day as a clock: ٧:١٥ص. */
    private String clock(int min) {
        int h = min / 60, m = min % 60;
        int h12 = h % 12 == 0 ? 12 : h % 12;
        return MainActivity.ar(h12) + ":" + (m < 10 ? MainActivity.ar(0) : "") + MainActivity.ar(m)
                + Loc.s(h < 12 ? R.string.ten_am : R.string.ten_pm);
    }

    // ---- 1: shift handover ----

    private void handover() {
        final JSONArray arr = load(TenStore.K_HANDOVER);
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_hand_title)));
        TextView rule = text(Loc.s(R.string.ten_hand_rule));
        rule.setTextColor(UiKit.AMBER);
        box.addView(rule);
        if (arr.length() == 0) box.addView(muted(Loc.s(R.string.ten_hand_empty)));
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final boolean done = o.optBoolean("d", false);
            final String t = o.optString("t", "");
            LinearLayout r = row();
            TextView line = text((done ? "✓ " : "○ ") + t);
            line.setOnClickListener(x -> {
                setAt(arr, idx, obj("t", t, "d", !done));
                saveArr(TenStore.K_HANDOVER, arr);
                handover();
            });
            r.addView(line, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(removeMark(() -> { arr.remove(idx); saveArr(TenStore.K_HANDOVER, arr); handover(); }));
            box.addView(r, gap(2));
        }
        final EditText in = field(Loc.s(R.string.ten_hand_hint), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        box.addView(in, gap(12));
        box.addView(button(Loc.s(R.string.ten_add), () -> {
            String t = in.getText().toString().trim();
            if (t.length() == 0) return;
            arr.put(obj("t", t, "d", false));
            saveArr(TenStore.K_HANDOVER, arr);
            handover();
        }), gap(6));
        box.addView(button(Loc.s(R.string.ten_share), () -> share(handoverText(arr))), gap(8));
        show(box);
    }

    private String handoverText(JSONArray arr) {
        StringBuilder sb = new StringBuilder(Loc.s(R.string.ten_hand_share_head)).append('\n')
                .append(Loc.s(R.string.ten_hand_rule)).append('\n');
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            sb.append(o.optBoolean("d", false) ? "✓ " : "○ ").append(o.optString("t", "")).append('\n');
        }
        return sb.toString();
    }

    // ---- 2: swap message ----

    private void swap() { swap(-1, ""); }

    private void swap(final int sel, String want) {
        Calendar today = a.today();
        Calendar to = (Calendar) today.clone();
        to.add(Calendar.DAY_OF_MONTH, 30);
        final List<String> labels = new ArrayList<>();
        Map<String, List<int[]>> m = roster(today, to);
        for (String k : keys(today, to)) {
            List<int[]> l = m.get(k);
            if (l == null) continue;
            for (int[] s : l) if (TenStore.working(s)) labels.add(dateText(k) + " · " + a.shiftLabel(s));
        }
        final EditText in = field(Loc.s(R.string.ten_swap_want), InputType.TYPE_CLASS_TEXT);
        in.setText(want);
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_swap_title)));
        if (labels.isEmpty()) box.addView(muted(Loc.s(R.string.ten_swap_none)));
        else box.addView(muted(Loc.s(R.string.ten_swap_pick)));
        for (int i = 0; i < labels.size(); i++) {
            final int ix = i;
            TextView r = text((i == sel ? "● " : "○ ") + labels.get(i));
            r.setOnClickListener(x -> swap(ix, in.getText().toString()));
            box.addView(r);
        }
        box.addView(in, gap(6));
        box.addView(button(Loc.s(R.string.ten_swap_build), () -> {
            if (sel < 0 || sel >= labels.size()) return;
            String w = in.getText().toString().trim();
            if (w.length() == 0) return;
            share(Loc.f(R.string.ten_swap_body, labels.get(sel), w));
        }), gap(10));
        show(box);
    }

    // ---- 3: longest rest ----

    private void rest() {
        Calendar[] p0 = period(0), p1 = period(1);
        List<String> ks = keys(p0[0], p1[1]);
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_3_t)));
        addRuns(box, ks, roster(p0[0], p1[1]), TenStore.MODE_FREE, 3);
        show(box);
    }

    private void addRuns(LinearLayout box, List<String> ks, Map<String, List<int[]>> m, int mode, int max) {
        List<int[]> r = TenStore.runs(ks, m, mode);
        if (r.isEmpty()) { box.addView(muted(Loc.s(R.string.ten_none))); return; }
        for (int i = 0; i < r.size() && i < max; i++) {
            int[] x = r.get(i);
            box.addView(text(Loc.f(R.string.ten_run_line, dateText(ks.get(x[0])),
                    dateText(ks.get(x[0] + x[1] - 1)), DataLayer.daysWord(x[1]))));
        }
    }

    // ---- 4: runs of working days and nights ----

    private void runs() {
        Calendar[] p = period(0);
        List<String> ks = keys(p[0], p[1]);
        Map<String, List<int[]>> m = roster(p[0], p[1]);
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_4_t)));
        box.addView(head(Loc.s(R.string.ten_work_head)));
        addRuns(box, ks, m, TenStore.MODE_WORK, 5);
        box.addView(head(Loc.s(R.string.ten_night_head)));
        addRuns(box, ks, m, TenStore.MODE_NIGHT, 5);
        show(box);
    }

    // ---- 5: Fridays and nights per hospital ----

    private void fridays() {
        int[][] tot = new int[ShiftStore.MAX_IDS][2];
        for (int k = 0; k < 4; k++) {
            Calendar[] p = period(-k);
            List<String> ks = keys(p[0], p[1]);
            int[][] r = TenStore.fridaysAndNights(ks, roster(p[0], p[1]));
            for (int h = 0; h < ShiftStore.MAX_IDS; h++) {
                tot[h][0] += r[h][0];
                tot[h][1] += r[h][1];
            }
        }
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_fri_title)));
        box.addView(muted(Loc.s(R.string.ten_fri_note)));
        boolean any = false;
        for (int h : a.hids()) {
            if (tot[h][0] == 0 && tot[h][1] == 0) continue;
            any = true;
            box.addView(text(a.hospName(h) + ": " + Loc.f(R.string.ten_fri_line,
                    MainActivity.ar(tot[h][0]), MainActivity.ar(tot[h][1]))));
        }
        if (!any) box.addView(muted(Loc.s(R.string.ten_none)));
        show(box);
    }

    // ---- 6: papers with an expiry date ----

    private void papers() {
        final JSONArray arr = load(TenStore.K_DOCS);
        final String today = MainActivity.key(a.today());
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_6_t)));
        List<String[]> docs = TenStore.sortDocs(arr);
        if (docs.isEmpty()) box.addView(muted(Loc.s(R.string.ten_empty)));
        for (String[] d : docs) {
            final String n = d[0], e = d[1];
            long left = TenStore.daysLeft(e, today);
            LinearLayout r = row();
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(text(n + " · " + dateText(e)));
            if (left < 0) {
                TextView st = muted(Loc.s(R.string.ten_doc_gone));
                st.setTextColor(UiKit.AMBER);
                col.addView(st);
            } else if (TenStore.flagged(left)) {
                TextView st = muted(Loc.s(R.string.ten_doc_soon) + " · "
                        + (left == 0 ? Loc.s(R.string.ten_doc_today) : Loc.f(R.string.ten_doc_left, DataLayer.daysWord((int) left))));
                st.setTextColor(UiKit.AMBER);
                col.addView(st);
            }
            r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(removeMark(() -> {
                for (int j = 0; j < arr.length(); j++) {
                    JSONObject o = arr.optJSONObject(j);
                    if (o != null && n.equals(o.optString("n", "")) && e.equals(o.optString("e", ""))) {
                        arr.remove(j);
                        break;
                    }
                }
                saveArr(TenStore.K_DOCS, arr);
                papers();
            }));
            box.addView(r, gap(4));
        }
        final EditText name = field(Loc.s(R.string.ten_doc_name), InputType.TYPE_CLASS_TEXT);
        final EditText exp = field(Loc.s(R.string.ten_doc_exp), InputType.TYPE_CLASS_TEXT);
        box.addView(name, gap(12));
        box.addView(exp, gap(4));
        box.addView(button(Loc.s(R.string.ten_add), () -> {
            String n = name.getText().toString().trim();
            String e = TenStore.asciiDate(exp.getText().toString());
            if (n.length() == 0) return;
            if (TenStore.epochDay(e) < 0) { toast(R.string.ten_bad_date); return; }
            arr.put(obj("n", n, "e", e));
            saveArr(TenStore.K_DOCS, arr);
            papers();
        }), gap(8));
        show(box);
    }

    // ---- 7: work phone numbers ----

    private void duty() { duty(-1, "", ""); }

    private void duty(int hp, final String nm0, final String num0) {
        final JSONArray arr = load(TenStore.K_DUTY);
        final List<Integer> hs = a.hids();
        final int sel = hp < 0 && !hs.isEmpty() ? hs.get(0) : hp;
        final EditText nameIn = field(Loc.s(R.string.ten_duty_name), InputType.TYPE_CLASS_TEXT);
        nameIn.setText(nm0);
        final EditText numIn = field(Loc.s(R.string.ten_duty_num), InputType.TYPE_CLASS_PHONE);
        numIn.setText(num0);
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_duty_title)));
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String num = o.optString("p", "");
            int h = o.optInt("h", -1);
            String where = h >= 0 && h < ShiftStore.MAX_IDS ? a.hospName(h) : "";
            LinearLayout r = row();
            TextView t = text(o.optString("n", "") + " · " + where + " · " + num);
            t.setOnClickListener(x -> dial(num));
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(removeMark(() -> {
                arr.remove(idx);
                saveArr(TenStore.K_DUTY, arr);
                duty(sel, nameIn.getText().toString(), numIn.getText().toString());
            }));
            box.addView(r, gap(2));
        }
        box.addView(nameIn, gap(12));
        box.addView(numIn, gap(4));
        box.addView(muted(Loc.s(R.string.ten_duty_hosp)));
        for (int h : hs) {
            final int hid = h;
            TextView chip = a.tv(a.hospName(h), 14, h == sel ? a.btnInk(UiKit.ACC) : UiKit.TXT, true);
            chip.setPadding(dp(10), dp(10), dp(10), dp(10));
            chip.setBackground(h == sel ? a.btn(UiKit.ACC) : null);
            chip.setOnClickListener(x -> duty(hid, nameIn.getText().toString(), numIn.getText().toString()));
            box.addView(chip, gap(4));
        }
        box.addView(button(Loc.s(R.string.ten_add), () -> {
            String n = nameIn.getText().toString().trim();
            String p = TenStore.dialable(numIn.getText().toString());
            if (n.length() == 0 || p.length() == 0 || sel < 0) return;
            arr.put(obj("h", sel, "n", n, "p", p));
            saveArr(TenStore.K_DUTY, arr);
            duty(sel, "", "");
        }), gap(8));
        show(box);
    }

    // ---- 8: when to leave ----

    private void travel() {
        final JSONObject saved = loadObj(TenStore.K_TRAVEL);
        Calendar today = a.today();
        Calendar to = (Calendar) today.clone();
        to.add(Calendar.DAY_OF_MONTH, 14);
        List<String> ks = keys(today, to);
        Map<String, List<int[]>> m = roster(today, to);
        final List<Integer> hs = a.hids();
        final List<EditText> ins = new ArrayList<>();
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_trav_title)));
        for (int h : hs) {
            int mins = saved.optInt(String.valueOf(h), 0);
            LinearLayout r = row();
            r.addView(text(a.hospName(h)), new LinearLayout.LayoutParams(0, -2, 1f));
            EditText e = field(Loc.s(R.string.ten_trav_min), InputType.TYPE_CLASS_NUMBER);
            if (mins > 0) e.setText(String.valueOf(mins));
            r.addView(e, new LinearLayout.LayoutParams(dp(96), -2));
            box.addView(r, gap(6));
            ins.add(e);
            if (mins > 0) {
                int[] nx = TenStore.nextShift(ks, m, h, 0);
                // a shift that already started today is not a departure he can still make: skip it the way the
                // Today screen's next-shift line does, and print the day so the time is never read as today's
                Calendar nw = a.today();
                int nowMin = nw.get(Calendar.HOUR_OF_DAY) * 60 + nw.get(Calendar.MINUTE);
                while (nx != null && nx[0] == 0 && ShiftStore.START_MIN[nx[1]] <= nowMin) nx = TenStore.nextShift(ks, m, h, 1);
                String line = nx == null ? Loc.s(R.string.ten_trav_none)
                        : Loc.f(R.string.ten_leave_at, clock(TenStore.departMin(ShiftStore.START_MIN[nx[1]], mins)),
                                dateText(ks.get(nx[0])));
                box.addView(muted(line));
            }
        }
        box.addView(button(Loc.s(R.string.ten_save), () -> {
            JSONObject out = new JSONObject();
            for (int i = 0; i < hs.size(); i++) {
                int v;
                try { v = Integer.parseInt(ins.get(i).getText().toString().trim()); } catch (NumberFormatException ex) { v = 0; }
                if (v <= 0 || v >= 1440) continue;
                try { out.put(String.valueOf(hs.get(i)), v); } catch (JSONException ex) { /* fixed key */ }
            }
            saveObj(TenStore.K_TRAVEL, out);
            travel();
        }), gap(10));
        show(box);
    }

    // ---- 9: missions and permits ----

    private int[] typeNames() {
        return new int[]{R.string.ten_mis_t0, R.string.ten_mis_t1, R.string.ten_mis_t2, R.string.ten_mis_t3};
    }

    private String typeLabel(int t) {
        int[] n = typeNames();
        return Loc.s(n[t < 0 || t >= n.length ? 3 : t]);
    }

    private void missions() {
        missions(0, MainActivity.key(a.today()), "");
    }

    private void missions(final int type, String date, String note) {
        final JSONArray arr = load(TenStore.K_MISSIONS);
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_mis_title)));
        List<String[]> rows = TenStore.missionsIn(arr, "0001-01-01", "9999-12-31");
        for (String[] x : rows) {
            final String d = x[0], n = x[2];
            final int t = Integer.parseInt(x[1]);
            String line = dateText(d) + " · " + typeLabel(t) + (n.length() > 0 ? " · " + n : "");
            LinearLayout r = row();
            r.addView(text(line), new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(removeMark(() -> {
                for (int j = 0; j < arr.length(); j++) {
                    JSONObject o = arr.optJSONObject(j);
                    if (o != null && d.equals(o.optString("d", "")) && n.equals(o.optString("n", ""))
                            && t == o.optInt("t", -1)) {
                        arr.remove(j);
                        break;
                    }
                }
                saveArr(TenStore.K_MISSIONS, arr);
                missions(type, date, note);
            }));
            box.addView(r, gap(2));
        }
        final EditText dateIn = field(Loc.s(R.string.ten_date), InputType.TYPE_CLASS_TEXT);
        dateIn.setText(date);
        final EditText noteIn = field(Loc.s(R.string.ten_mis_note), InputType.TYPE_CLASS_TEXT);
        noteIn.setText(note);
        LinearLayout chips = row();
        for (int i = 0; i < typeNames().length; i++) {
            final int ti = i;
            TextView c = a.tv(typeLabel(i), 13, ti == type ? a.btnInk(UiKit.ACC) : UiKit.TXT, true);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(6), dp(10), dp(6), dp(10));
            c.setBackground(ti == type ? a.btn(UiKit.ACC) : null);
            c.setOnClickListener(x -> missions(ti, dateIn.getText().toString(), noteIn.getText().toString()));
            chips.addView(c, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        box.addView(chips, gap(12));
        box.addView(dateIn, gap(8));
        box.addView(noteIn, gap(4));
        box.addView(button(Loc.s(R.string.ten_add), () -> {
            String d = TenStore.asciiDate(dateIn.getText().toString());
            if (TenStore.epochDay(d) < 0) { toast(R.string.ten_bad_date); return; }
            arr.put(obj("d", d, "t", type, "n", noteIn.getText().toString().trim()));
            saveArr(TenStore.K_MISSIONS, arr);
            missions(type, d, "");
        }), gap(8));
        box.addView(button(Loc.s(R.string.ten_share), () -> {
            Calendar[] p = period(0);
            List<String[]> inPeriod = TenStore.missionsIn(arr, MainActivity.key(p[0]), MainActivity.key(p[1]));
            StringBuilder sb = new StringBuilder(Loc.f(R.string.ten_mis_share_head,
                    dateText(MainActivity.key(p[0])) + " - " + dateText(MainActivity.key(p[1]))));
            for (String[] x : inPeriod) {
                sb.append('\n').append(Loc.f(R.string.ten_mis_line, dateText(x[0]),
                        typeLabel(Integer.parseInt(x[1])), x[2]));
            }
            share(sb.toString());
        }), gap(6));
        show(box);
    }

    // ---- 10: review before month end ----

    private void review() {
        Calendar[] p = period(0);
        Calendar before = (Calendar) p[0].clone();
        before.add(Calendar.DAY_OF_MONTH, -1);
        List<String> ks = keys(before, p[1]);
        Map<String, List<int[]>> m = roster(before, p[1]);
        Map<String, String> notes = a.db().getNotesBetween(MainActivity.key(p[0]), MainActivity.key(p[1]));
        Set<String> withNote = new HashSet<>();
        for (Map.Entry<String, String> e : notes.entrySet()) {
            if (e.getValue() != null && e.getValue().trim().length() > 0) withNote.add(e.getKey());
        }
        LinearLayout box = a.dialogBox();
        box.addView(head(Loc.s(R.string.ten_rev_title)));
        int shown = 0;
        // index 0 is the day before the period, read only so the first day can see a night that runs in
        for (int[] x : TenStore.review(ks, m, withNote)) {
            if (x[0] == 0) continue;
            String why = x[1] == TenStore.R_DEDUCT ? Loc.s(R.string.ten_rev_deduct)
                    : x[1] == TenStore.R_CLASH ? Loc.f(R.string.ten_rev_clash_at, clashHospitals(m, ks, x[0]))
                    : Loc.s(R.string.ten_rev_absent);
            box.addView(text(Loc.f(R.string.ten_rev_line, dateText(ks.get(x[0])), why)));
            shown++;
        }
        if (shown == 0) box.addView(muted(Loc.s(R.string.ten_rev_none)));
        show(box);
    }
}
