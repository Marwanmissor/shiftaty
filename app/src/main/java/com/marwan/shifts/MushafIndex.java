package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The index: where he goes when he is not turning pages.
 *
 * It opens on «كمّل القراءة», the page he stopped at, with a search field under it and three tabs: the 114 surahs
 * with their number, their name, Meccan or Medinan, their ayah count and the page they begin on; the 30 juzs with
 * the page each begins on; and the pages he marked. The search takes a surah's name in either language or a page
 * number, and the list answers as he types. Tanzil's credit and the link sit at the foot, as their terms ask.
 *
 * The list is built once from the text that is already in memory and its rows are recycled, so a 114-row list costs
 * one screen of views rather than 114.
 */
final class MushafIndex {

    private final MainActivity a;
    private final List<Quran.Surah> surahs;
    private final List<Quran.Mark> pageIndex, juzs;
    private final MushafState st;

    private AlertDialog dlg;
    private LinearLayout root;
    private ListView list;
    private EditText search;
    private TextView tabSurahs, tabJuzs, tabMarks;
    private int tab;
    private MushafReader reader;

    private final List<Object[]> rows = new ArrayList<>();
    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return rows.size(); }
        @Override public Object getItem(int i) { return rows.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View reuse, ViewGroup parent) {
            LinearLayout row;
            TextView lead, name, sub;
            if (reuse instanceof LinearLayout && reuse.getTag() instanceof TextView[]) {
                row = (LinearLayout) reuse;
                TextView[] t = (TextView[]) reuse.getTag();
                lead = t[0]; name = t[1]; sub = t[2];
            } else {
                row = new LinearLayout(a);
                // the surah's number sits at the reading edge, with the name, the way the index of a mushaf is set
                Loc.applyDirection(row);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
                lead = a.tv("", 13, sk().acc, true);
                lead.setMinWidth(a.dp(34));
                name = a.tv("", 14, sk().txt, true);
                sub = a.tv("", 11, sk().muted, false);
                LinearLayout mid = new LinearLayout(a);
                mid.setOrientation(LinearLayout.VERTICAL);
                mid.addView(name);
                mid.addView(sub);
                row.addView(lead);
                row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
                row.setTag(new TextView[]{lead, name, sub});
                row.setBackground(rowBg());
            }
            Object[] r = rows.get(i);
            lead.setText((String) r[0]);
            name.setText((String) r[1]);
            sub.setText((String) r[2]);
            final int page = (Integer) r[3];
            row.setOnClickListener(v -> pick(page));
            return row;
        }
    };

    MushafIndex(MainActivity a, List<Quran.Surah> surahs, List<Quran.Mark> pageIndex, List<Quran.Mark> juzs) {
        this.a = a;
        this.surahs = surahs;
        this.pageIndex = pageIndex;
        this.juzs = juzs;
        this.st = new MushafState(a.sp, pageIndex);
    }

    /** Opens the index from a reader, so a pick lands back on the reader's page. */
    void open(MushafReader from) {
        this.reader = from;
        from.index(this);       // and the reader knows which index it opens, so the pill opens this one, not a second
        LinearLayout v = build();
        if (v == null) return;
        dlg = a.fullScreen(v);
        dlg.show();
        fill();
    }

    /** The index as one view, ready to show, so a render test can draw it without a window. */
    LinearLayout build() {
        root = a.dialogBox();
        root.setBackgroundColor(sk().bg);
        root.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
        Loc.applyDirection(root);

        TextView title = a.tv(Loc.s(R.string.mushaf_index), 16, sk().txt, true);
        title.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
        title.setMinHeight(a.dp(36));
        root.addView(title);

        // the page he stopped at, one tap away
        LinearLayout keep = new LinearLayout(a);
        keep.setGravity(Gravity.CENTER_VERTICAL);
        keep.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        keep.setBackground(cardBg());
        TextView keepT = a.tv(Loc.s(R.string.mushaf_continue), 13, sk().acc, true);
        TextView keepSub = a.tv("", 11, sk().muted, false);
        LinearLayout mid = new LinearLayout(a);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(keepT);
        mid.addView(keepSub);
        keep.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
        keepSub.setText(Loc.f(R.string.mushaf_page, Loc.num(st.page())));
        keep.setOnClickListener(v -> pick(st.page()));
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1, -2);
        kp.bottomMargin = a.dp(10);
        root.addView(keep, kp);

        search = a.field("", false);
        search.setHint(Loc.s(R.string.mushaf_search));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int i, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int i, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { fill(); }
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.bottomMargin = a.dp(8);
        root.addView(search, sp);

        LinearLayout tabs = new LinearLayout(a);
        tabSurahs = tabPill(Loc.s(R.string.mushaf_surahs), 0);
        tabJuzs = tabPill(Loc.s(R.string.mushaf_juzs), 1);
        tabMarks = tabPill(Loc.s(R.string.mushaf_marks), 2);
        tabs.addView(tabSurahs, new LinearLayout.LayoutParams(0, -2, 1));
        tabs.addView(tabJuzs, new LinearLayout.LayoutParams(0, -2, 1));
        tabs.addView(tabMarks, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(tabs);

        list = new ListView(a);
        list.setDividerHeight(0);
        list.setAdapter(adapter);
        list.setPadding(0, a.dp(6), 0, a.dp(16));
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Tanzil's terms: the source named and a link, on the index as on every screen of the reader
        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        foot.setBackgroundColor(sk().card);
        foot.setPadding(0, a.dp(6), 0, 0);
        TextView credit = a.tv(Loc.s(R.string.mushaf_credit), 9, sk().muted, false);
        foot.addView(credit, new LinearLayout.LayoutParams(0, -2, 1));
        TextView link = a.tv(Loc.s(R.string.quran_link), 10, sk().acc, true);
        link.setOnClickListener(v -> { try { a.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://tanzil.net/"))); } catch (Exception ignored) {} });
        foot.addView(link);
        root.addView(foot);
        return root;
    }

    private TextView tabPill(String text, final int which) {
        TextView t = a.pill(text, sk().acc, which == 0);
        t.setOnClickListener(v -> { tab = which; fill(); });
        return t;
    }

    /** Fills the list for the tab he is on and whatever is in the search field. */
    void fill() {
        if (list == null) return;
        rows.clear();
        String q = search == null ? "" : search.getText().toString().trim();
        if (tab == 0) {
            List<Quran.Surah> found = Quran.search(surahs, q);
            for (Quran.Surah s : found) {
                int page = Quran.pageOf(pageIndex, s.index, 1);
                rows.add(new Object[]{Loc.num(s.index), s.name,
                        (s.meccan() ? Loc.s(R.string.mushaf_meccan) : Loc.s(R.string.mushaf_medinan))
                                + " \u00b7 " + QuranReader.count(s.ayas)
                                + " \u00b7 " + Loc.f(R.string.mushaf_page, Loc.num(page)), page});
            }
        } else if (tab == 1) {
            for (Quran.Mark j : juzs) {
                String sub = Quran.name(surahs, j.surah) + " \u00b7 " + Loc.f(R.string.mushaf_page,
                        Loc.num(Quran.pageOf(pageIndex, j.surah, j.ayah)));
                // the search field was only read on the surahs tab: typing a name and switching to the juzs left the
                // whole list, which reads as a search that found everything
                if (!hits(Loc.f(R.string.mushaf_juz, Loc.num(j.index)) + " " + sub, q)) continue;
                rows.add(new Object[]{Loc.num(j.index), Loc.f(R.string.mushaf_juz, Loc.num(j.index)), sub,
                        Quran.pageOf(pageIndex, j.surah, j.ayah)});
            }
        } else {
            for (Integer page : st.marks()) {
                int[] at = Quran.pageStart(pageIndex, page);
                String name = Quran.name(surahs, at[0]), sub = Loc.f(R.string.mushaf_page, Loc.num(page));
                if (!hits(name + " " + sub, q)) continue;
                rows.add(new Object[]{"\u2605", name, sub, page});
            }
            if (rows.isEmpty()) rows.add(new Object[]{"", Loc.s(R.string.mushaf_no_marks), "", st.page()});
        }
        if (tab == 0 && q.length() > 0) {
            // a page number typed in the field goes straight to that page
            int page = pageNumber(q);
            if (page > 0) rows.add(0, new Object[]{Loc.num(page), Loc.f(R.string.mushaf_page, Loc.num(page)), "", page});
        }
        adapter.notifyDataSetChanged();
        paintTabs();
    }

    /** Whether a row answers what is in the search field. An empty field answers everything. */
    static boolean hits(String text, String q) {
        if (q == null || q.trim().length() == 0) return true;
        return text != null && text.contains(q.trim());
    }

    private void paintTabs() {
        a.setPillOn(tabSurahs, sk().acc, tab == 0);
        a.setPillOn(tabJuzs, sk().acc, tab == 1);
        a.setPillOn(tabMarks, sk().acc, tab == 2);
    }

    /** A page number typed in either set of digits, or 0 when what he typed is not a page. */
    static int pageNumber(String typed) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < typed.length(); i++) {
            char c = typed.charAt(i);
            if (c >= 0x0660 && c <= 0x0669) b.append((char) ('0' + (c - 0x0660)));
            else if (c >= '0' && c <= '9') b.append(c);
            else if (c != ' ') return 0;
        }
        if (b.length() == 0) return 0;
        try {
            int p = Integer.parseInt(b.toString());
            return p >= 1 && p <= Mushaf.PAGES ? p : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** A page chosen: the index closes and the reader opens on it. */
    void pick(int page) {
        if (reader != null) reader.show(page);
        if (dlg != null) dlg.dismiss();
    }

    private GradientDrawable cardBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(sk().card);
        g.setCornerRadius(a.dp(16));
        return g;
    }

    private GradientDrawable rowBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0);
        g.setCornerRadius(a.dp(12));
        return g;
    }

    private UiKit.Skin sk() { return UiKit.skin(); }
}
