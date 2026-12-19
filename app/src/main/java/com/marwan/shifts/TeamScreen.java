package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

/**
 * The team roster: one dialog with the month grid, the staff and needs editors, the automatic proposal,
 * Excel import and the exports. Every write goes through TeamStore.apply, so one tap is one undo step.
 * MainActivity must pass results for REQ_LOGO and REQ_IMPORT to onResult().
 */
final class TeamScreen {
    static final int REQ_LOGO = 80;
    static final int REQ_IMPORT = 81;

    private static final int UNDO_MAX = 20;
    private static final int CELL = 40;      // dp
    private static final int NAME_W = 110;   // dp
    private static final int RED = 0xFFD9605E;
    private static final int PURPLE = 0xFF9B7CF0;
    private static final int INK = 0xFF1A1A1A;
    private static final String[] NEED_CODES = {"D", "N", "X", "A", "B"};
    private static final String XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final Pattern SPLIT = Pattern.compile("[\\s/,،]+");
    /** Remembered for this app run only; the choice is not written to any preference file. */
    private static long lastTeam = -1;

    /** A text answer from a small dialog. */
    interface Text { void ok(String s); }

    /** One imported cell: a named person's codes on one date. */
    private static final class ImportCell {
        final String name;
        final String date;
        final Set<String> codes;
        ImportCell(String name, String date, Set<String> codes) {
            this.name = name;
            this.date = date;
            this.codes = codes;
        }
    }

    private final MainActivity a;
    private final TeamRules rules = new TeamRules();
    private final TeamAuto auto = new TeamAuto();
    private final List<List<TeamStore.Change>> undo = new ArrayList<>();
    private final Set<String> changed = new HashSet<>();          // "staffId|date" written since opening
    private final Map<String, Set<String>> previewCodes = new HashMap<>();
    private final Map<String, TeamRules.Issue> issueAt = new HashMap<>();
    private final Set<HorizontalScrollView> strips = Collections.newSetFromMap(new WeakHashMap<HorizontalScrollView, Boolean>());

    private TeamStore store;
    private TeamStore.Team team;
    private String ym;
    private int dayCount;
    private List<TeamStore.Staff> staff = new ArrayList<>();
    private Map<Long, Map<String, Set<String>>> month = new HashMap<>();
    private Map<String, Integer> needs = new LinkedHashMap<>();
    private List<TeamRules.Issue> issues = new ArrayList<>();
    private List<TeamStore.Change> preview;                        // proposal waiting for "apply", null when none
    private int previewGaps;
    private int syncX;                                             // shared horizontal scroll of the grid
    private int hl = -1;                                           // row to highlight after a jump
    private AlertDialog dlg;
    private AlertDialog sub;                                       // the sheet on top, replaced by the next one
    private LinearLayout root;
    private ListView list;

    TeamScreen(MainActivity a) { this.a = a; }

    void open() {
        store = new TeamStore(a);
        List<TeamStore.Team> ts = store.teams();
        if (ts.isEmpty()) {
            store.addTeam(Loc.s(R.string.team_default_name), null);
            ts = store.teams();
        }
        team = ts.get(0);
        for (TeamStore.Team t : ts) if (t.id == lastTeam) team = t;
        ym = thisMonth();
        dayCount = TeamExport.days(ym);
        load();
        root = a.dialogBox();
        rebuild();
        dlg = a.styled(root);
        dlg.setOnDismissListener(d -> {
            if (sub != null) sub.dismiss();
            store.close();
        });
        dlg.show();
    }

    // ----- data -----

    /** Re-reads everything the grid shows from the database. */
    private void load() {
        staff = new ArrayList<>();
        for (TeamStore.Staff s : store.staff(team.id)) if (s.active) staff.add(s);
        month = store.month(team.id, ym);
        needs = store.needs(team.id);
        issues = rules.check(month, staff, needs, TeamRules.monthFirst(ym), TeamRules.monthLast(ym));
        issueAt.clear();
        for (TeamRules.Issue i : issues) issueAt.put(i.staff + "|" + i.date, i);
    }

    /** One write, as one undo step. The inverse list is what TeamStore.apply returns. */
    private void commit(List<TeamStore.Change> ch) {
        preview = null;
        previewCodes.clear();
        if (ch != null && !ch.isEmpty()) {
            try {
                List<TeamStore.Change> inv = store.apply(team.id, ch);
                if (!inv.isEmpty()) {
                    undo.add(inv);
                    if (undo.size() > UNDO_MAX) undo.remove(0);
                }
            } catch (RuntimeException e) {
                toast(R.string.team_save_failed);
                load();   // show what is really saved, not the grid as it was tapped
                rebuild();
                return;
            }
            for (TeamStore.Change c : ch) changed.add(c.staff + "|" + c.date);
        }
        load();
        rebuild();
    }

    private void undoStep() {
        if (undo.isEmpty()) { toast(R.string.team_undo_none); return; }
        List<TeamStore.Change> inv = undo.remove(undo.size() - 1);
        try {
            store.apply(team.id, inv);
        } catch (RuntimeException e) {
            toast(R.string.team_save_failed);
            load();   // show what is really saved
            rebuild();
            return;
        }
        load();
        rebuild();
        toast(R.string.team_undo_done);
    }

    // ----- main dialog -----

    private void rebuild() {
        if (root == null) return;
        int pos = list != null ? list.getFirstVisiblePosition() : 0;
        root.removeAllViews();
        header();
        buttons();
        if (preview != null) previewBar();
        issuesBar();
        grid();
        TextView note = a.tv(Loc.s(R.string.team_no_backup), 12, UiKit.MUTED, false);
        note.setPadding(0, a.dp(10), 0, 0);
        root.addView(note);
        if (hl >= 0 && list != null) {
            list.setSelection(hl);
        } else if (list != null) {
            list.setSelection(pos);
        }
    }

    private void header() {
        LinearLayout h = row();
        android.graphics.Bitmap lg = TeamExport.logo(a, team.id);
        if (lg != null) {
            ImageView iv = new ImageView(a);
            iv.setImageBitmap(lg);
            h.addView(iv, new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
        }
        TextView name = a.tv(team.name + "  ▾", 18, UiKit.TXT, true);
        name.setPadding(a.dp(8), a.dp(4), a.dp(8), a.dp(4));
        a.pressFx(name);
        name.setOnClickListener(v -> switchSheet());
        h.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        addNav(h, "‹", -1);
        TextView label = a.tv(monthLabel(), 15, UiKit.TXT, true);
        label.setPadding(a.dp(6), 0, a.dp(6), 0);
        h.addView(label);
        addNav(h, "›", 1);
        root.addView(h);
    }

    private void addNav(LinearLayout parent, String glyph, final int delta) {
        TextView t = a.tv(glyph, 22, UiKit.ACC, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(a.dp(10), 0, a.dp(10), 0);
        a.pressFx(t);
        t.setOnClickListener(v -> {
            ym = shiftMonth(ym, delta);
            dayCount = TeamExport.days(ym);
            hl = -1;
            // a proposal and an undo belong to the month they were made in: the bar stayed on the new month and
            // «طبّق» then wrote the other month's cells while he was looking at this one
            preview = null;
            previewCodes.clear();
            changed.clear();
            undo.clear();
            load();
            rebuild();
        });
        parent.addView(t);
    }

    private void buttons() {
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = row();
        addPill(r, R.string.team_btn_staff, v -> staffSheet());
        addPill(r, R.string.team_btn_needs, v -> needsSheet());
        addPill(r, R.string.team_btn_auto, v -> autoSheet());
        addPill(r, R.string.team_btn_undo, v -> undoStep());
        addPill(r, R.string.team_btn_export, v -> exportSheet());
        addPill(r, R.string.team_btn_import, v -> pickImport());
        addPill(r, R.string.team_btn_logo, v -> pickLogo());
        hs.addView(r);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = a.dp(8);
        root.addView(hs, lp);
    }

    private void addPill(LinearLayout parent, int labelRes, View.OnClickListener l) {
        TextView v = a.tv(Loc.s(labelRes), 14, UiKit.ACC_INK, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        v.setBackground(round(UiKit.ACC_SOFT, 14));
        v.setOnClickListener(l);
        a.pressFx(v);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(a.dp(3), 0, a.dp(3), 0);
        parent.addView(v, lp);
    }

    /**
     * A count the way Arabic says it: one and two are words of their own, three to ten take the plural and eleven
     * and up the singular, and only the last two forms carry the digit. The bare number in front of a plural read
     * «١ ملاحظات» and «٢ خانة».
     */
    String count(int n, int one, int two, int few, int many) {
        if (Loc.en) return Loc.f(n == 1 ? one : few, MainActivity.ar(n));
        int m = Math.abs(n) % 100;
        if (n == 1) return Loc.s(one);
        if (n == 2) return Loc.s(two);
        return Loc.f(m >= 3 && m <= 10 ? few : many, MainActivity.ar(n));
    }

    private void previewBar() {
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setBackground(round(0x1F9B7CF0, 12));
        b.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
        TextView info = a.tv(Loc.f(R.string.team_preview_info,
                count(preview.size(), R.string.team_cells_1, R.string.team_cells_2, R.string.team_cells_few, R.string.team_cells_many),
                MainActivity.ar(previewGaps)), 14, UiKit.TXT, false);
        b.addView(info);
        LinearLayout r = row();
        r.setGravity(Gravity.END);
        TextView no = textBtn(R.string.team_preview_drop, UiKit.MUTED);
        no.setOnClickListener(v -> { preview = null; previewCodes.clear(); rebuild(); });
        r.addView(no);
        TextView ok = actionBtn(R.string.team_preview_apply, UiKit.ACC);
        ok.setOnClickListener(v -> commit(new ArrayList<>(preview)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = a.dp(8);
        r.addView(ok, lp);
        b.addView(r);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = a.dp(8);
        root.addView(b, bl);
    }

    private void issuesBar() {
        boolean none = issues.isEmpty();
        TextView t = a.tv(none ? Loc.s(R.string.team_issues_none)
                : count(issues.size(), R.string.team_issues_1, R.string.team_issues_2, R.string.team_issues_few, R.string.team_issues_many), 14,
                none ? UiKit.MUTED : RED, true);
        t.setPadding(0, a.dp(8), 0, a.dp(4));
        if (!none) {
            a.pressFx(t);
            t.setOnClickListener(v -> issuesSheet());
        }
        root.addView(t);
    }

    /**
     * The grid: a fixed name column, a day header and a ListView of staff rows. Only visible rows are built,
     * and every horizontal strip scrolls together.
     */
    private void grid() {
        LinearLayout head = row();
        head.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        TextView corner = a.tv(Loc.s(R.string.team_col_name), 12, UiKit.MUTED, true);
        corner.setPadding(a.dp(6), 0, a.dp(6), 0);
        head.addView(corner, new LinearLayout.LayoutParams(a.dp(NAME_W), a.dp(24)));
        LinearLayout days = new LinearLayout(a);
        days.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for (int d = 1; d <= dayCount; d++) {
            TextView t = a.tv(MainActivity.ar(d), 12, UiKit.MUTED, false);
            t.setGravity(Gravity.CENTER);
            days.addView(t, new LinearLayout.LayoutParams(a.dp(CELL), a.dp(24)));
        }
        head.addView(strip(days), new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(head);

        if (staff.isEmpty()) {
            TextView empty = a.tv(Loc.s(R.string.team_staff_empty), 14, UiKit.MUTED, false);
            empty.setPadding(0, a.dp(16), 0, a.dp(16));
            root.addView(empty);
            return;
        }
        list = new ListView(a);
        list.setDividerHeight(0);
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return staff.size(); }
            @Override public Object getItem(int p) { return staff.get(p); }
            @Override public long getItemId(int p) { return staff.get(p).id; }
            @Override public View getView(int p, View convertView, ViewGroup parent) { return rowView(p); }
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, a.dp(340)));
    }

    private View rowView(int p) {
        final TeamStore.Staff s = staff.get(p);
        LinearLayout r = row();
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        if (p == hl) r.setBackgroundColor(UiKit.ACC_SOFT);
        TextView nm = a.tv(s.name, 14, UiKit.TXT, false);
        nm.setSingleLine(true);
        nm.setEllipsize(TextUtils.TruncateAt.END);
        nm.setPadding(a.dp(6), 0, a.dp(6), 0);
        r.addView(nm, new LinearLayout.LayoutParams(a.dp(NAME_W), a.dp(CELL)));
        LinearLayout cells = new LinearLayout(a);
        cells.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        Map<String, Set<String>> byDate = month.get(s.id);
        for (int d = 1; d <= dayCount; d++) cells.addView(cell(s, d, byDate));
        r.addView(strip(cells), new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    private View cell(final TeamStore.Staff s, final int d, Map<String, Set<String>> byDate) {
        String date = TeamExport.dateOf(ym, d);
        String key = s.id + "|" + date;
        Set<String> codes = byDate == null ? null : byDate.get(date);
        Set<String> pv = previewCodes.get(key);
        boolean has = codes != null && !codes.isEmpty();
        boolean isChanged = changed.contains(s.id + "|" + date);
        TextView t = new TextView(a);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(12);
        t.setTypeface(Fonts.ui(true));
        String label = has ? TeamExport.codeText(codes) : (pv != null ? TeamExport.codeText(pv) : "");
        t.setText(label);
        int fill = has ? TeamExport.colourOf(TeamExport.primary(codes)) : UiKit.CARD;
        t.setTextColor(has ? INK : (pv != null ? PURPLE : UiKit.MUTED));
        int stroke = UiKit.LINE;
        int strokeDp = 1;
        if (pv != null) { stroke = PURPLE; strokeDp = 2; }
        if (isChanged) { stroke = UiKit.ACC; strokeDp = 2; }
        if (issueAt.containsKey(key)) { stroke = RED; strokeDp = 2; }
        FrameLayout f = new FrameLayout(a);
        f.setBackground(box(fill, stroke, 6, strokeDp));
        f.addView(t, new FrameLayout.LayoutParams(-1, -1));
        if (issueAt.containsKey(key)) {
            View dot = new View(a);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(RED);
            dot.setBackground(g);
            FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(a.dp(7), a.dp(7), Gravity.TOP | Gravity.END);
            dl.setMargins(0, a.dp(1), a.dp(1), 0);
            f.addView(dot, dl);
        }
        f.setOnClickListener(v -> cellSheet(s, d));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(CELL), a.dp(CELL));
        lp.setMargins(a.dp(1), a.dp(1), a.dp(1), a.dp(1));
        f.setLayoutParams(lp);
        return f;
    }

    /** A horizontal strip whose scroll position is shared with every other strip in the grid. */
    private HorizontalScrollView strip(View content) {
        HorizontalScrollView hs = new HorizontalScrollView(a) {
            @Override protected void onScrollChanged(int l, int t, int ol, int ot) {
                super.onScrollChanged(l, t, ol, ot);
                if (l == syncX) return;
                syncX = l;
                for (HorizontalScrollView o : strips) {
                    if (o != this && o.getScrollX() != l) o.scrollTo(l, 0);
                }
            }
        };
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(content);
        strips.add(hs);
        final int at = syncX;
        hs.post(() -> hs.scrollTo(at, 0));
        return hs;
    }

    // ----- one cell -----

    private void cellSheet(final TeamStore.Staff s, final int d) {
        final String date = TeamExport.dateOf(ym, d);
        Map<String, Set<String>> byDate = month.get(s.id);
        Set<String> cur0 = byDate == null ? null : byDate.get(date);
        final Set<String> cur = cur0 == null ? new HashSet<String>() : new HashSet<>(cur0);
        final Set<String> pick = new HashSet<>(cur);
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.f(R.string.team_cell_title, s.name, MainActivity.ar(d)), 17, UiKit.TXT, true));
        LinearLayout codes = row();
        final List<TextView> chips = new ArrayList<>();
        for (final String c : TeamStore.CODES) {
            final TextView chip = a.tv(c, 14, UiKit.TXT, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, a.dp(12), 0, a.dp(12));
            chipStyle(chip, c, pick.contains(c));
            a.pressFx(chip);
            chip.setOnClickListener(v -> {
                if (pick.contains(c)) pick.remove(c); else pick.add(c);
                chipStyle(chip, c, pick.contains(c));
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(a.dp(2), 0, a.dp(2), 0);
            codes.addView(chip, lp);
            chips.add(chip);
        }
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = a.dp(10);
        box.addView(codes, cl);

        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        TextView clear = textBtn(R.string.team_clear, UiKit.MUTED);
        clear.setOnClickListener(v -> {
            pick.clear();
            for (int i = 0; i < chips.size(); i++) chipStyle(chips.get(i), TeamStore.CODES.get(i), false);
        });
        acts.addView(clear);
        TextView save = actionBtn(R.string.team_save, UiKit.ACC);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.leftMargin = a.dp(8);
        acts.addView(save, sl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);

        final AlertDialog[] h = new AlertDialog[1];
        save.setOnClickListener(v -> {
            List<TeamStore.Change> ch = new ArrayList<>();
            for (String c : cur) if (!pick.contains(c)) ch.add(new TeamStore.Change(s.id, date, c, false));
            for (String c : pick) if (!cur.contains(c)) ch.add(new TeamStore.Change(s.id, date, c, true));
            h[0].dismiss();
            commit(ch);
        });
        h[0] = sheet(box);
    }

    private void chipStyle(TextView chip, String code, boolean on) {
        chip.setBackground(box(on ? TeamExport.colourOf(code) : UiKit.CARD, UiKit.LINE, 12, 1));
        chip.setTextColor(on ? INK : UiKit.TXT);
    }

    // ----- issues -----

    private void issuesSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_issues_title), 17, UiKit.TXT, true));
        for (final TeamRules.Issue is : issues) {
            TextView t = a.tv(issueLine(is), 14, UiKit.TXT, false);
            t.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
            a.pressFx(t);
            final int idx = indexOfStaff(is.staff);
            final TeamStore.Staff s = idx >= 0 ? staff.get(idx) : null;
            final int day = is.date.length() >= 10 ? Integer.parseInt(is.date.substring(8)) : -1;
            t.setOnClickListener(v -> {
                if (s == null) return;
                if (sub != null) sub.dismiss();
                hl = idx;
                rebuild();
                if (day > 0) cellSheet(s, day);
            });
            box.addView(t);
        }
        sheet(box);
    }

    private String issueLine(TeamRules.Issue is) {
        // month-wide problems (OVER) carry no date: show the name and the problem, no day
        if (is.date == null || is.date.length() < 10) return nameOf(is.staff) + ": " + Loc.s(issueRes(is.type));
        return Loc.f(R.string.team_issue_line, nameOf(is.staff), is.date.substring(8), Loc.s(issueRes(is.type)));
    }

    private static int issueRes(String type) {
        if (TeamRules.DOUBLE.equals(type)) return R.string.team_issue_double;
        if (TeamRules.REST.equals(type)) return R.string.team_issue_rest;
        if (TeamRules.ON_OFF.equals(type)) return R.string.team_issue_onoff;
        if (TeamRules.GAP.equals(type)) return R.string.team_issue_gap;
        return R.string.team_issue_over;
    }

    private int indexOfStaff(long id) {
        for (int i = 0; i < staff.size(); i++) if (staff.get(i).id == id) return i;
        return -1;
    }

    private String nameOf(long id) {
        for (TeamStore.Staff s : staff) if (s.id == id) return s.name;
        return "";
    }

    // ----- staff editor -----

    private void staffSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_staff_title), 17, UiKit.TXT, true));
        for (final TeamStore.Staff s : store.staff(team.id)) {
            String role = s.role == null ? "" : s.role;
            String line = s.name + (role.isEmpty() ? "" : "  ·  " + role)
                    + (s.active ? "" : "  (" + Loc.s(R.string.team_staff_inactive) + ")");
            TextView t = a.tv(line, 15, s.active ? UiKit.TXT : UiKit.MUTED, false);
            t.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
            a.pressFx(t);
            t.setOnClickListener(v -> staffEdit(s));
            box.addView(t);
        }
        TextView add = a.tv("+ " + Loc.s(R.string.team_staff_add), 15, UiKit.ACC, true);
        add.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
        a.pressFx(add);
        add.setOnClickListener(v -> staffEdit(null));
        box.addView(add);
        final AlertDialog d = sheet(box);
        d.setOnDismissListener(x -> { load(); rebuild(); });
    }

    private void staffEdit(final TeamStore.Staff s) {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(s == null ? R.string.team_staff_add : R.string.team_staff_edit_title), 17, UiKit.TXT, true));
        final EditText name = field(Loc.s(R.string.team_staff_name), s == null ? "" : s.name, false);
        final EditText role = field(Loc.s(R.string.team_staff_role), s == null || s.role == null ? "" : s.role, false);
        final EditText max = field(Loc.s(R.string.team_staff_max), s == null ? "" : String.valueOf(s.maxShifts), true);
        box.addView(name);
        box.addView(role);
        box.addView(max);
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        if (s != null && s.active) {
            TextView off = textBtn(R.string.team_staff_deactivate, RED);
            off.setOnClickListener(v -> {
                h[0].dismiss();
                confirm(R.string.team_staff_deactivate_q, () -> {
                    try { store.setActive(s.id, false); } catch (RuntimeException e) { toast(R.string.team_save_failed); }
                    staffSheet();
                });
            });
            acts.addView(off);
        } else if (s != null) {
            // she keeps her history: the button that hid her is the one that brings her back
            TextView back = textBtn(R.string.team_staff_restore, UiKit.ACC);
            back.setOnClickListener(v -> {
                try { store.setActive(s.id, true); } catch (RuntimeException e) { toast(R.string.team_save_failed); }
                h[0].dismiss();
                staffSheet();
            });
            acts.addView(back);
        }
        TextView cancel = textBtn(R.string.team_cancel, UiKit.MUTED);
        cancel.setOnClickListener(v -> { h[0].dismiss(); staffSheet(); });
        acts.addView(cancel);
        TextView save = actionBtn(R.string.team_save, UiKit.ACC);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.leftMargin = a.dp(8);
        save.setOnClickListener(v -> {
            String nm = name.getText().toString().trim();
            if (nm.isEmpty()) { toast(R.string.team_name_required); return; }
            String rl = role.getText().toString().trim();
            int mx = parseCount(max.getText().toString());
            try {
                if (s == null) store.addStaff(team.id, nm, rl, mx);
                else store.editStaff(s.id, nm, rl, mx);
            } catch (RuntimeException e) {
                toast(R.string.team_save_failed);
                return;
            }
            h[0].dismiss();
            staffSheet();
        });
        acts.addView(save, sl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    /** The export file is named after the team, so a name long enough to break the file name is cut at the field. */
    private static final int NAME_MAX = 60;

    private EditText field(String hint, String value, boolean number) {
        EditText e = new EditText(a);
        if (!number) e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(NAME_MAX)});
        e.setHint(hint);
        e.setText(value);
        e.setSingleLine(true);
        e.setTextColor(UiKit.TXT);
        e.setHintTextColor(UiKit.MUTED);
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = a.dp(8);
        e.setLayoutParams(lp);
        return e;
    }

    /** A blank or bad number means no cap; 0 is written in that case. */
    private static int parseCount(String s) {
        try {
            return Math.max(0, Integer.parseInt(s.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ----- needs -----

    private void needsSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_needs_title), 17, UiKit.TXT, true));
        box.addView(a.tv(Loc.s(R.string.team_needs_hint), 13, UiKit.MUTED, false));
        final AlertDialog[] h = new AlertDialog[1];
        for (final String code : NEED_CODES) {
            LinearLayout r = row();
            TextView lab = a.tv(code, 16, UiKit.TXT, true);
            r.addView(lab, new LinearLayout.LayoutParams(0, -2, 1f));
            final TextView cnt = a.tv(String.valueOf(needOf(code)), 16, UiKit.TXT, true);
            cnt.setGravity(Gravity.CENTER);
            TextView minus = pill("−");
            TextView plus = pill("+");
            minus.setOnClickListener(v -> {
                int n = needOf(code);
                if (n <= 0) return;
                setNeed(code, n - 1);
                cnt.setText(String.valueOf(n - 1));
            });
            plus.setOnClickListener(v -> {
                int n = needOf(code);
                setNeed(code, n + 1);
                cnt.setText(String.valueOf(n + 1));
            });
            r.addView(minus);
            r.addView(cnt, new LinearLayout.LayoutParams(a.dp(40), -2));
            r.addView(plus);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.topMargin = a.dp(8);
            box.addView(r, rl);
        }
        h[0] = sheet(box);
        h[0].setOnDismissListener(x -> { load(); rebuild(); });
    }

    private int needOf(String code) {
        Integer v = needs.get(code);
        return v == null ? 0 : v;
    }

    private void setNeed(String code, int n) {
        try {
            store.setNeed(team.id, code, n);
            needs.put(code, n);
        } catch (RuntimeException e) {
            toast(R.string.team_save_failed);
        }
    }

    private TextView pill(String t) {
        TextView v = a.tv(t, 18, UiKit.ACC_INK, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(round(UiKit.ACC_SOFT, 12));
        v.setMinWidth(a.dp(44));
        v.setPadding(a.dp(8), a.dp(6), a.dp(8), a.dp(6));
        a.pressFx(v);
        return v;
    }

    // ----- automatic proposal -----

    private void autoSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_auto_title), 17, UiKit.TXT, true));
        box.addView(a.tv(Loc.s(R.string.team_auto_rules), 13, UiKit.MUTED, false));
        int[] checks = {R.string.team_issue_gap, R.string.team_issue_double, R.string.team_issue_rest,
                R.string.team_issue_onoff, R.string.team_issue_over};
        for (int c : checks) {
            TextView t = a.tv("• " + Loc.s(c), 14, UiKit.TXT, false);
            t.setPadding(0, a.dp(4), 0, 0);
            box.addView(t);
        }
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        TextView cancel = textBtn(R.string.team_cancel, UiKit.MUTED);
        cancel.setOnClickListener(v -> h[0].dismiss());
        acts.addView(cancel);
        TextView go = actionBtn(R.string.team_auto_go, UiKit.ACC);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2);
        gl.leftMargin = a.dp(8);
        go.setOnClickListener(v -> {
            h[0].dismiss();
            runAuto();
        });
        acts.addView(go, gl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    /** Builds the proposal and shows it in another colour. Nothing is written until "apply". */
    private void runAuto() {
        List<TeamStore.Change> plan;
        try {
            plan = auto.plan(month, staff, needs, rules, TeamRules.monthFirst(ym), TeamRules.monthLast(ym));
        } catch (RuntimeException e) {
            toast(R.string.team_save_failed);
            return;
        }
        if (plan == null || plan.isEmpty()) { toast(R.string.team_auto_none); return; }
        previewCodes.clear();
        for (TeamStore.Change c : plan) {
            String k = c.staff + "|" + c.date;
            Set<String> s = previewCodes.get(k);
            if (s == null) { s = new HashSet<>(); previewCodes.put(k, s); }
            s.add(c.code);
        }
        preview = plan;
        Map<Long, Map<String, Set<String>>> merged = withChanges(month, plan);
        previewGaps = 0;
        for (TeamRules.Issue i : rules.check(merged, staff, needs, TeamRules.monthFirst(ym), TeamRules.monthLast(ym))) {
            if (TeamRules.GAP.equals(i.type)) previewGaps++;
        }
        rebuild();
    }

    /** A deep copy of the month with the changes applied; the real month is left as it is. */
    static Map<Long, Map<String, Set<String>>> withChanges(Map<Long, Map<String, Set<String>>> src,
                                                          List<TeamStore.Change> ch) {
        Map<Long, Map<String, Set<String>>> out = new HashMap<>();
        for (Map.Entry<Long, Map<String, Set<String>>> e : src.entrySet()) {
            Map<String, Set<String>> days = new HashMap<>();
            for (Map.Entry<String, Set<String>> d : e.getValue().entrySet()) {
                days.put(d.getKey(), new HashSet<>(d.getValue()));
            }
            out.put(e.getKey(), days);
        }
        for (TeamStore.Change c : ch) {
            Map<String, Set<String>> days = out.get(c.staff);
            if (days == null) { days = new HashMap<>(); out.put(c.staff, days); }
            Set<String> cs = days.get(c.date);
            if (cs == null) { cs = new HashSet<>(); days.put(c.date, cs); }
            if (c.add) cs.add(c.code); else cs.remove(c.code);
        }
        return out;
    }

    // ----- Excel import -----

    private void pickImport() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(XLSX_MIME);
        try {
            a.startActivityForResult(i, REQ_IMPORT);
        } catch (RuntimeException e) {
            toast(R.string.team_export_failed);
        }
    }

    private void pickLogo() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            a.startActivityForResult(i, REQ_LOGO);
        } catch (RuntimeException e) {
            toast(R.string.team_export_failed);
        }
    }

    /** Called from MainActivity.onActivityResult for REQ_LOGO and REQ_IMPORT. */
    void onResult(int req, int code, Intent data) {
        if (code != Activity.RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (req == REQ_LOGO) {
            final long id = team.id;
            a.work(() -> {
                try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                    if (in == null) return Boolean.FALSE;
                    TeamExport.saveLogo(a, in, id);
                    return Boolean.TRUE;
                } catch (Exception e) {
                    return Boolean.FALSE;
                }
            }, r -> {
                toast(Boolean.TRUE.equals(r) ? R.string.team_logo_done : R.string.team_logo_failed);
                rebuild();
            });
        } else if (req == REQ_IMPORT) {
            a.work(() -> {
                try (InputStream in = a.getContentResolver().openInputStream(uri)) {
                    return in == null ? null : Xlsx.read(in);
                } catch (Exception e) {
                    return null;
                }
            }, r -> importSheet(r));
        }
    }

    private void importSheet(Object raw) {
        if (!(raw instanceof List)) { toast(R.string.team_import_failed); return; }
        @SuppressWarnings("unchecked")
        List<List<String>> rows = (List<List<String>>) raw;
        if (rows.size() < 2 || rows.get(0).size() < 2) { toast(R.string.team_import_failed); return; }
        List<String> head = rows.get(0);
        int[] dayAt = new int[head.size()];
        for (int c = 1; c < head.size(); c++) dayAt[c] = dayOf(head.get(c));

        Map<String, Long> byName = new HashMap<>();
        // a deactivated person is not in the grid, so a name that matches one is a new person, not a match
        for (TeamStore.Staff s : store.staff(team.id)) if (s.active) byName.put(s.name.trim(), s.id);
        List<ImportCell> cells = new ArrayList<>();
        List<String> newNames = new ArrayList<>();
        List<String> bad = new ArrayList<>();
        for (int r = 1; r < rows.size(); r++) {
            List<String> row = rows.get(r);
            String name = row.isEmpty() || row.get(0) == null ? "" : row.get(0).trim();
            if (name.isEmpty()) continue;
            if (!byName.containsKey(name) && !newNames.contains(name)) newNames.add(name);
            for (int c = 1; c < row.size() && c < head.size(); c++) {
                String v = row.get(c) == null ? "" : row.get(c).trim();
                if (v.isEmpty()) continue;
                Set<String> codes = new HashSet<>();
                boolean ok = dayAt[c] > 0;
                for (String t : SPLIT.split(v)) {
                    if (t.isEmpty()) continue;
                    String u = t.toUpperCase(Locale.US);
                    if (TeamStore.CODES.contains(u)) codes.add(u); else ok = false;
                }
                if (!ok || codes.isEmpty()) {
                    bad.add(name + " · " + head.get(c) + " · " + v);
                } else {
                    cells.add(new ImportCell(name, TeamExport.dateOf(ym, dayAt[c]), codes));
                }
            }
        }
        importPreview(cells, newNames, bad);
    }

    /** The day number of a header cell in the month, or 0. Handles "5", "5.0" and Arabic digits. */
    private int dayOf(String s) {
        if (s == null) return 0;
        StringBuilder sb = new StringBuilder();
        for (char ch : s.trim().toCharArray()) {
            if (ch >= '٠' && ch <= '٩') sb.append((char) ('0' + (ch - '٠')));
            else sb.append(ch);
        }
        try {
            double v = Double.parseDouble(sb.toString());
            int d = (int) v;
            return (v == d && d >= 1 && d <= dayCount) ? d : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void importPreview(final List<ImportCell> cells, final List<String> newNames, final List<String> bad) {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_import_title), 17, UiKit.TXT, true));
        // the month on the screen is the month the cells land in, so the preview has to name it: a December file
        // read while January is open writes into January
        box.addView(a.tv(Loc.f(R.string.team_import_info, monthLabel(), MainActivity.ar(cells.size()),
                MainActivity.ar(newNames.size()), MainActivity.ar(bad.size())), 14, UiKit.TXT, false));
        if (!newNames.isEmpty()) {
            box.addView(a.tv(Loc.s(R.string.team_import_new) + "\n" + TextUtils.join("، ", newNames),
                    13, UiKit.TXT, false));
        }
        if (!bad.isEmpty()) {
            StringBuilder sb = new StringBuilder(Loc.s(R.string.team_import_bad));
            for (int i = 0; i < bad.size() && i < 30; i++) sb.append('\n').append(bad.get(i));
            box.addView(a.tv(sb.toString(), 13, RED, false));
        }
        if (cells.isEmpty() && newNames.isEmpty()) {
            box.addView(a.tv(Loc.s(R.string.team_import_none), 14, UiKit.MUTED, false));
        }
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        TextView cancel = textBtn(R.string.team_import_cancel, UiKit.MUTED);
        cancel.setOnClickListener(v -> h[0].dismiss());
        acts.addView(cancel);
        if (!cells.isEmpty()) {
            TextView go = actionBtn(R.string.team_import_apply, UiKit.ACC);
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2);
            gl.leftMargin = a.dp(8);
            go.setOnClickListener(v -> { h[0].dismiss(); importApply(cells, newNames); });
            acts.addView(go, gl);
        }
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    /** New names become staff first; the cells are then one undo step. Replaced cells take the file's codes. */
    private void importApply(List<ImportCell> cells, List<String> newNames) {
        List<TeamStore.Change> all = new ArrayList<>();
        try {
            Map<String, Long> ids = new HashMap<>();
            for (TeamStore.Staff s : store.staff(team.id)) if (s.active) ids.put(s.name.trim(), s.id);
            for (String n : newNames) {
                if (!ids.containsKey(n)) ids.put(n, store.addStaff(team.id, n, "", 0));
            }
            Map<Long, Map<String, Set<String>>> mon = store.month(team.id, ym);
            for (ImportCell ce : cells) {
                Long id = ids.get(ce.name);
                if (id == null) continue;
                Map<String, Set<String>> days = mon.get(id);
                Set<String> cur = days == null || days.get(ce.date) == null ? new HashSet<String>() : days.get(ce.date);
                for (String c : cur) if (!ce.codes.contains(c)) all.add(new TeamStore.Change(id, ce.date, c, false));
                for (String c : ce.codes) if (!cur.contains(c)) all.add(new TeamStore.Change(id, ce.date, c, true));
            }
        } catch (RuntimeException e) {
            toast(R.string.team_save_failed);
            return;
        }
        commit(all);
        toast(R.string.team_import_done);
    }

    // ----- export and share -----

    private void exportSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_export_title), 17, UiKit.TXT, true));
        addAction(box, R.string.team_export_xlsx, () -> sharePreview(staffNames(), () -> exportFile("xlsx")));
        addAction(box, R.string.team_export_pdf, () -> sharePreview(staffNames(), () -> exportFile("pdf")));
        addAction(box, R.string.team_export_png, () -> sharePreview(staffNames(), () -> exportFile("png")));
        addAction(box, R.string.team_export_qr, () -> qrPick());
        box.addView(a.tv(Loc.s(R.string.team_no_backup), 12, UiKit.MUTED, false));
        sheet(box);
    }

    private void addAction(LinearLayout box, int labelRes, final Runnable go) {
        TextView t = a.tv(Loc.s(labelRes), 15, UiKit.ACC, true);
        t.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
        a.pressFx(t);
        t.setOnClickListener(v -> go.run());
        box.addView(t);
    }

    private List<String> staffNames() {
        List<String> out = new ArrayList<>();
        for (TeamStore.Staff s : staff) out.add(s.name);
        return out;
    }

    /** Shows what leaves the phone and waits for "send". Nothing is shared before that. */
    private void sharePreview(List<String> names, final Runnable go) {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_share_title), 17, UiKit.TXT, true));
        box.addView(a.tv(Loc.f(R.string.team_share_info, monthLabel(), MainActivity.ar(names.size())), 14, UiKit.TXT, false));
        box.addView(a.tv(Loc.s(R.string.team_share_leaves) + "\n" + TextUtils.join("، ", names), 13, UiKit.MUTED, false));
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        TextView cancel = textBtn(R.string.team_share_cancel, UiKit.MUTED);
        cancel.setOnClickListener(v -> h[0].dismiss());
        acts.addView(cancel);
        TextView send = actionBtn(R.string.team_share_send, UiKit.ACC);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.leftMargin = a.dp(8);
        send.setOnClickListener(v -> { h[0].dismiss(); go.run(); });
        acts.addView(send, sl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    /** Writes one file off the UI thread, then hands it to the share sheet. */
    private void exportFile(final String kind) {
        final String tn = team.name;
        final String month0 = ym;
        final List<TeamStore.Staff> st = new ArrayList<>(staff);
        final Map<Long, Map<String, Set<String>>> mon = month;
        final File dir = TeamExport.exportDir(a);
        final String base = "shifts_" + tn.replaceAll("[^\\p{L}\\p{N}]+", "_") + "_" + month0;
        a.work(() -> {
            File f = new File(dir, base + "." + kind + ".tmp");
            File out = new File(dir, base + "." + kind);
            try (OutputStream os = new FileOutputStream(f)) {
                if ("xlsx".equals(kind)) {
                    TeamExport.writeXlsx(os, tn, TeamExport.rows(month0, st, mon, Loc.s(R.string.team_col_name)));
                } else if ("pdf".equals(kind)) {
                    TeamExport.writePdf(os, tn, month0, st, mon, TeamExport.logo(a, team.id));
                } else {
                    TeamExport.writePng(os, tn, month0, st, mon, TeamExport.logo(a, team.id));
                }
            } catch (Exception e) {
                f.delete();
                return null;
            }
            out.delete();
            if (!f.renameTo(out)) { f.delete(); return null; }
            return out;
        }, r -> {
            if (!(r instanceof File)) { toast(R.string.team_export_failed); return; }
            shareFile((File) r, "xlsx".equals(kind) ? XLSX_MIME : "pdf".equals(kind) ? "application/pdf" : "image/png");
        });
    }

    private void shareFile(File f, String mime) {
        Uri u = Uri.parse("content://" + a.getPackageName() + ".files/" + f.getName());
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        a.chooser(i, R.string.team_share_chooser);
    }

    // ----- per-person QR -----

    private void qrPick() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_export_qr), 17, UiKit.TXT, true));
        for (final TeamStore.Staff s : staff) {
            TextView t = a.tv(s.name, 15, UiKit.TXT, false);
            t.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
            a.pressFx(t);
            t.setOnClickListener(v -> qrShow(s));
            box.addView(t);
        }
        sheet(box);
    }

    private void qrShow(final TeamStore.Staff s) {
        final String text = TeamExport.qrText(s.name, ym, month.get(s.id), dayCount);
        final Bitmap bm = TeamExport.qr(text, a.dp(260));
        if (bm == null) { toast(R.string.team_qr_too_big); return; }
        LinearLayout box = a.dialogBox();
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.addView(a.tv(Loc.f(R.string.team_qr_title, s.name), 17, UiKit.TXT, true));
        FrameLayout frame = new FrameLayout(a);
        frame.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
        frame.setBackground(box(0xFFFFFFFF, UiKit.ACC, 12, 3));
        ImageView iv = new ImageView(a);
        iv.setImageBitmap(bm);
        frame.addView(iv, new FrameLayout.LayoutParams(a.dp(260), a.dp(260)));
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-2, -2);
        fl.topMargin = a.dp(12);
        box.addView(frame, fl);
        TextView note = a.tv(Loc.s(R.string.team_qr_note), 14, RED, true);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, a.dp(10), 0, 0);
        box.addView(note);
        box.addView(a.tv(monthLabel(), 13, UiKit.MUTED, false));
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        TextView close = textBtn(R.string.team_cancel, UiKit.MUTED);
        close.setOnClickListener(v -> h[0].dismiss());
        acts.addView(close);
        TextView send = actionBtn(R.string.team_share_send, UiKit.ACC);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
        sl.leftMargin = a.dp(8);
        send.setOnClickListener(v -> sharePreview(java.util.Collections.singletonList(s.name), () -> shareQr(bm, s.name)));
        acts.addView(send, sl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    private void shareQr(final Bitmap bm, final String name) {
        final File dir = TeamExport.exportDir(a);
        final String base = "shifts_qr_" + name.replaceAll("[^\\p{L}\\p{N}]+", "_") + "_" + ym;
        a.work(() -> {
            File f = new File(dir, base + ".png");
            try (OutputStream os = new FileOutputStream(f)) {
                if (!bm.compress(Bitmap.CompressFormat.PNG, 100, os)) return null;
            } catch (IOException e) {
                return null;
            }
            return f;
        }, r -> {
            if (!(r instanceof File)) { toast(R.string.team_export_failed); return; }
            shareFile((File) r, "image/png");
        });
    }

    // ----- team switcher -----

    private void switchSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.team_switch_title), 17, UiKit.TXT, true));
        for (final TeamStore.Team t : store.teams()) {
            TextView row = a.tv((t.id == team.id ? "● " : "○ ") + t.name, 15,
                    t.id == team.id ? UiKit.ACC : UiKit.TXT, t.id == team.id);
            row.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
            a.pressFx(row);
            row.setOnClickListener(v -> select(t.id));
            box.addView(row);
        }
        addAction(box, R.string.team_new_team, () -> askText(R.string.team_new_team, "", n -> {
            long id = store.addTeam(n, null);
            select(id);
        }));
        addAction(box, R.string.team_rename, () -> askText(R.string.team_rename, team.name, n -> {
            store.renameTeam(team.id, n);
            select(team.id);
        }));
        addAction(box, R.string.team_delete, () -> confirm(R.string.team_delete_msg, () -> {
            long gone = team.id;
            store.deleteTeam(gone);
            TeamExport.logoFile(a, gone).delete();
            if (store.teams().isEmpty()) store.addTeam(Loc.s(R.string.team_default_name), null);
            select(store.teams().get(0).id);
        }));
        sheet(box);
    }

    private void select(long id) {
        for (TeamStore.Team t : store.teams()) if (t.id == id) team = t;
        lastTeam = team.id;
        undo.clear();
        changed.clear();
        preview = null;
        previewCodes.clear();
        hl = -1;
        load();
        rebuild();
    }

    private void askText(int titleRes, String initial, final Text cb) {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(titleRes), 17, UiKit.TXT, true));
        final EditText e = field(Loc.s(R.string.team_name_hint), initial, false);
        box.addView(e);
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        TextView cancel = textBtn(R.string.team_cancel, UiKit.MUTED);
        cancel.setOnClickListener(v -> h[0].dismiss());
        acts.addView(cancel);
        TextView ok = actionBtn(R.string.team_save, UiKit.ACC);
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, -2);
        ol.leftMargin = a.dp(8);
        ok.setOnClickListener(v -> {
            String s = e.getText().toString().trim();
            if (s.isEmpty()) { toast(R.string.team_name_required); return; }
            h[0].dismiss();
            cb.ok(s);
        });
        acts.addView(ok, ol);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    private void confirm(int msgRes, final Runnable yes) {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(msgRes), 15, UiKit.TXT, false));
        LinearLayout acts = row();
        acts.setGravity(Gravity.END);
        final AlertDialog[] h = new AlertDialog[1];
        TextView no = textBtn(R.string.team_cancel, UiKit.MUTED);
        no.setOnClickListener(v -> h[0].dismiss());
        acts.addView(no);
        TextView go = actionBtn(R.string.team_delete, RED);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2);
        gl.leftMargin = a.dp(8);
        go.setOnClickListener(v -> { h[0].dismiss(); yes.run(); });
        acts.addView(go, gl);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = a.dp(12);
        box.addView(acts, al);
        h[0] = sheet(box);
    }

    // ----- small helpers -----

    /** Shows a sheet and closes the one before it, so only one sheet is on top at a time. */
    private AlertDialog sheet(View box) {
        if (sub != null) sub.dismiss();
        AlertDialog d = a.styled(box);
        sub = d;
        d.show();
        return d;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private TextView textBtn(int labelRes, int color) {
        TextView t = a.tv(Loc.s(labelRes), 15, color, false);
        t.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
        a.pressFx(t);
        return t;
    }

    private TextView actionBtn(int labelRes, int color) {
        TextView t = a.tv(Loc.s(labelRes), 15, a.btnInk(color), true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(a.btn(color));
        t.setPadding(a.dp(14), a.dp(10), a.dp(14), a.dp(10));
        a.pressFx(t);
        return t;
    }

    private GradientDrawable round(int fill, int radiusDp) {
        return box(fill, fill, radiusDp, 0);
    }

    private GradientDrawable box(int fill, int stroke, int radiusDp, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(a.dp(radiusDp));
        if (strokeDp > 0) g.setStroke(a.dp(strokeDp), stroke);
        return g;
    }

    private void toast(int labelRes) {
        Toast.makeText(a, Loc.s(labelRes), Toast.LENGTH_LONG).show();
    }

    private String monthLabel() {
        int m = Integer.parseInt(ym.substring(4, 6));
        return UiKit.MONTHS[m - 1] + " " + MainActivity.ar(Integer.parseInt(ym.substring(0, 4)));
    }

    static String thisMonth() {
        Calendar c = Calendar.getInstance();
        return String.format(Locale.US, "%04d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }

    static String shiftMonth(String ym, int delta) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(Integer.parseInt(ym.substring(0, 4)), Integer.parseInt(ym.substring(4, 6)) - 1, 1);
        c.add(Calendar.MONTH, delta);
        return String.format(Locale.US, "%04d%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1);
    }
}
