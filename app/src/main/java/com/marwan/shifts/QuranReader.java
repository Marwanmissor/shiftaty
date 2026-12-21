package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * The reader: the surah list, the ayahs of the surah he opens, and the one place he stopped.
 *
 * The text is Tanzil's file, read straight out of the assets and never rewritten (see Quran); the reader only
 * splits it on the pipe Tanzil itself wrote. Opening the reader takes him back to the surah and the ayah he last
 * had on screen. The position is written to the "x_quran" preference as "surah|ayah" when he opens a surah and
 * when the list comes to rest, so closing the app, rotating the phone or killing the process all land in the same
 * place. Tanzil's terms ask for the source to be named and linked wherever the text is shown, so the credit and
 * the link sit under the list on every screen of the reader, and again in the About sheet.
 */
final class QuranReader {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    private static final int LIST_H = 400;          // dp: the height the list gets inside the sheet
    private static final String LINK = "https://tanzil.net/";

    private final MainActivity a;
    private AlertDialog dlg;
    private LinearLayout root;
    private TextView title, sub, back;
    private ListView list;
    private List<Quran.Surah> surahs = new ArrayList<>();
    private Map<Integer, List<Quran.Ayah>> ayahs = Collections.emptyMap();
    /** 0 while the surah list is showing, otherwise the surah whose ayahs are on screen. */
    private int open;
    /** True while a restored position is being applied, so the scroll it causes is not written back as a move. */
    private boolean restoring;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return open == 0 ? surahs.size() : shown().size(); }
        @Override public Object getItem(int p) { return open == 0 ? surahs.get(p) : shown().get(p); }
        @Override public long getItemId(int p) { return p; }
        @Override public View getView(int p, View reuse, ViewGroup parent) {
            return open == 0 ? surahRow(p) : ayahRow(p);
        }
    };

    QuranReader(MainActivity a) { this.a = a; }

    void open() {
        LinearLayout box = build();
        if (box == null) return;
        dlg = a.styled(box);
        dlg.show();
    }

    /**
     * The whole reader as one view, ready to show: the head, the list and Tanzil's credit. Returns null, after
     * saying so on screen, when the bundled text cannot be read. Package-private so the render test can draw it
     * without a window.
     */
    LinearLayout build() {
        try {
            surahs = Quran.surahs(asset(Quran.META_ASSET));
            ayahs = Quran.split(asset(Quran.TEXT_ASSET));
        } catch (Exception e) {
            // the text ships inside the app, so this is a broken install, not a network problem: say so plainly
            LinearLayout err = a.dialogBox();
            err.addView(a.tv(Loc.s(R.string.quran_missing), UiKit.T_SMALL, sk().txt, false));
            a.styled(err).show();
            return null;
        }

        root = a.dialogBox();
        root.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
        // the sheet follows the app's language, not whatever direction the dialog window happens to resolve:
        // in Arabic the surah number sits on the reading edge and the credit starts from the right
        root.setLayoutDirection(Loc.rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        // the title gets its own row: beside the pill its line box came out short and the marks under the
        // letters were cut off, which no padding inside the title could fix
        title = a.tv("", 16, sk().txt, true);
        title.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
        // the face draws its marks below the line box: the row is given the height they need
        title.setMinHeight(a.dp(36));
        root.addView(title);
        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        sub = a.tv("", 11, sk().muted, false);
        top.addView(sub, new LinearLayout.LayoutParams(0, -2, 1));
        back = a.pill(Loc.s(R.string.quran_back), sk().acc, false);
        back.setMinimumHeight(a.dp(36));
        back.setOnClickListener(v -> showSurahs());
        top.addView(back);
        root.addView(top);

        list = new ListView(a);
        list.setDividerHeight(0);
        // room at the end of the scroll for the credit under it: without it the last line of a long dhikr
        // comes to rest against the credit band and is cut in half
        list.setPadding(0, 0, 0, a.dp(16));
        list.setAdapter(adapter);
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int state) {
                if (state == AbsListView.OnScrollListener.SCROLL_STATE_IDLE && open > 0 && !restoring) save();
            }
            @Override public void onScroll(AbsListView v, int first, int visible, int total) {}
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, a.dp(LIST_H)));

        // Tanzil's terms, on every screen of the reader: the source named, and a link that opens tanzil.net
        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        // the foot is opaque: the list's last row is cut at its edge, and a half glyph under the credit reads
        // as a rendering fault rather than as a scroll boundary
        foot.setBackgroundColor(sk().card);
        foot.setPadding(0, a.dp(6), 0, 0);
        TextView credit = a.tv(Loc.s(R.string.quran_credit), 10, sk().muted, false);
        foot.addView(credit, new LinearLayout.LayoutParams(0, -2, 1));
        TextView link = a.tv(Loc.s(R.string.quran_link), 10, sk().acc, true);
        link.setPadding(a.dp(6), 0, a.dp(2), 0);
        link.setOnClickListener(v -> openLink());
        foot.addView(link);
        root.addView(foot);

        restoreOrList();
        return root;
    }

    /** Where he was, or the list on a first open. */
    private void restoreOrList() {
        String saved = a.sp.getString(Quran.POS_KEY, null);
        if (saved != null) {
            int[] pos = Quran.position(saved);
            showSurah(pos[0], pos[1]);
        } else {
            showSurahs();
        }
    }

    /** The surah list, in Tanzil's order, with the number and the ayah count of each. */
    private void showSurahs() {
        open = 0;
        title.setText(Loc.s(R.string.quran_title));
        sub.setText(Loc.s(R.string.quran_sub));
        back.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
        if (list != null) list.setSelection(0);
    }

    /** One surah's ayahs, scrolled to the ayah he was at. */
    private void showSurah(int surah, int ayah) {
        List<Quran.Ayah> as = ayahs.get(surah);
        if (as == null || as.isEmpty()) { showSurahs(); return; }
        open = surah;
        title.setText(Quran.name(surahs, surah));
        sub.setText(Loc.f(R.string.quran_surah, Loc.num(surah)) + " \u00b7 " + count(as.size()));
        back.setVisibility(View.VISIBLE);
        adapter.notifyDataSetChanged();
        int at = Math.max(0, Math.min(as.size() - 1, ayah - 1));
        restoring = true;
        list.setSelection(at);
        list.post(() -> restoring = false);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(surah, at + 1)).apply();
    }

    /** Writes the surah and the ayah at the top of the list. Only ever called with a surah open. */
    private void save() {
        if (open <= 0 || list == null) return;
        int first = list.getFirstVisiblePosition();
        if (first < 0) return;
        List<Quran.Ayah> as = shown();
        if (as.isEmpty()) return;
        int ayah = as.get(Math.min(first, as.size() - 1)).number;
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(open, ayah)).apply();
    }

    private List<Quran.Ayah> shown() {
        List<Quran.Ayah> l = ayahs.get(open);
        return l == null ? Collections.<Quran.Ayah>emptyList() : l;
    }

    private View surahRow(int p) {
        final Quran.Surah s = surahs.get(p);
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(a.dp(6), a.dp(11), a.dp(6), a.dp(11));
        TextView n = a.tv(Loc.num(s.index), 12, sk().accInk, true);
        n.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(sk().accSoft);
        n.setBackground(g);
        r.addView(n, new LinearLayout.LayoutParams(a.dp(30), a.dp(30)));
        TextView name = a.tv(s.name, 15, sk().txt, true);
        name.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
        name.setPadding(a.dp(11), 0, a.dp(11), 0);
        r.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(a.tv(count(s.ayas), 11, sk().muted, false));
        r.setOnClickListener(v -> showSurah(s.index, 1));
        a.pressFx(r);
        r.setContentDescription(s.name + Loc.s(R.string.s17) + count(s.ayas));
        return r;
    }

    /** One ayah in Scheherazade New, which carries the full tashkeel, with its number in the app's accent. */
    private View ayahRow(int p) {
        Quran.Ayah ay = shown().get(p);
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(a.dp(6), a.dp(10), a.dp(6), a.dp(10));
        SpannableStringBuilder sb = new SpannableStringBuilder(ay.text);
        int from = sb.length();
        // «﴿٧﴾» after the ayah: the same shape the printed mushaf uses to close an ayah
        sb.append(' ').append('\uFD3F').append(Loc.num(ay.number)).append('\uFD3E');
        sb.setSpan(new ForegroundColorSpan(sk().acc), from, sb.length(), SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView t = a.tv("", 19, sk().txt, false);
        t.setTypeface(Fonts.basmala());
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.START);
        t.setLineSpacing(a.dp(7), 1f);
        t.setText(sb);
        r.addView(t);
        return r;
    }

    /** Arabic count agreement, with the digit only where the plural takes one: «٣ آيات», «آية واحدة». */
    static String count(int n) {
        if (Loc.en) return Loc.f(R.string.quran_count_many, Loc.num(n));
        int a = Math.abs(n) % 100;
        if (a == 1) return Loc.s(R.string.quran_count_one);
        if (a == 2) return Loc.s(R.string.quran_count_two);
        if (a >= 3 && a <= 10) return Loc.f(R.string.quran_count_few, Loc.num(n));
        return Loc.f(R.string.quran_count_many, Loc.num(n));
    }

    private void openLink() {
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LINK))); } catch (Exception ignored) {}
    }

    private String asset(String name) throws Exception {
        InputStream in = a.getAssets().open(name);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return new String(o.toByteArray(), "UTF-8");
    }
}
