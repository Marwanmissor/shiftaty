package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Intent;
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

/**
 * The azkar reader: the book's 132 chapters, the adhkar under each, and the last place he was reading.
 *
 * Every dhikr is shown exactly as the book prints it, inside its own «((...))», with the takhrij the book gives
 * under it. Nothing is shortened, reordered or reworded. The credit IslamHouse's terms ask for sits under the
 * list on both screens of the reader and again in the About sheet.
 */
final class AzkarReader {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    private static final int LIST_H = 400;   // dp: the height the list gets inside the sheet
    private static final String LINK = "https://islamhouse.com/ar/books/2522";

    private final MainActivity a;
    private LinearLayout root;
    private TextView title, sub, back;
    private ListView list;
    private List<Azkar.Chapter> chapters = new ArrayList<>();
    /** 0 while the chapter list is showing, otherwise the chapter whose adhkar are on screen. */
    private int open;
    private boolean restoring;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return open == 0 ? chapters.size() : shown().size(); }
        @Override public Object getItem(int p) { return open == 0 ? chapters.get(p) : shown().get(p); }
        @Override public long getItemId(int p) { return p; }
        @Override public View getView(int p, View reuse, ViewGroup parent) {
            return open == 0 ? chapterRow(p) : dhikrRow(p);
        }
    };

    AzkarReader(MainActivity a) { this.a = a; }

    private AlertDialog dlg;
    AlertDialog dialogForTest() { return dlg; }

    /** The book as the reader holds it, for a test that checks what the screen can say about it. */
    List<Azkar.Chapter> chaptersForTest() {
        try { if (chapters == null || chapters.isEmpty()) chapters = Azkar.chapters(asset()); } catch (Exception ignored) {}
        return chapters;
    }

    void open() {
        LinearLayout box = build();
        if (box == null) return;
        dlg = a.styled(box);
        dlg.show();
    }

    /** The whole reader as one view, so the render test can draw it without a window. */
    LinearLayout build() {
        try {
            chapters = Azkar.chapters(asset());
        } catch (Exception e) {
            LinearLayout err = a.dialogBox();
            err.addView(a.tv(Loc.s(R.string.azkar_missing), UiKit.T_SMALL, sk().txt, false));
            a.styled(err).show();
            return null;
        }

        root = a.dialogBox();
        root.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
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
        back = a.pill(Loc.s(R.string.azkar_back), sk().acc, false);
        back.setMinimumHeight(a.dp(36));
        back.setOnClickListener(v -> showChapters());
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

        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        // the foot is opaque: the list's last row is cut at its edge, and a half glyph under the credit reads
        // as a rendering fault rather than as a scroll boundary
        foot.setBackgroundColor(sk().card);
        foot.setPadding(0, a.dp(6), 0, 0);
        TextView credit = a.tv(Loc.s(R.string.azkar_credit), 10, sk().muted, false);
        foot.addView(credit, new LinearLayout.LayoutParams(0, -2, 1));
        TextView link = a.tv(Loc.s(R.string.azkar_link), 10, sk().acc, true);
        link.setPadding(a.dp(6), 0, a.dp(2), 0);
        link.setOnClickListener(v -> openLink());
        foot.addView(link);
        root.addView(foot);

        restoreOrList();
        return root;
    }

    private void restoreOrList() {
        String saved = a.sp.getString(Azkar.POS_KEY, null);
        if (saved != null) {
            int[] pos = Azkar.position(saved);
            showChapter(pos[0], pos[1]);
        } else {
            showChapters();
        }
    }

    private void showChapters() {
        open = 0;
        title.setText(Loc.s(R.string.azkar_title));
        sub.setText(Loc.s(R.string.azkar_sub));
        back.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
        if (list != null) list.setSelection(0);
    }

    private void showChapter(int chapter, int entry) {
        Azkar.Chapter c = null;
        for (Azkar.Chapter x : chapters) if (x.n == chapter) c = x;
        if (c == null || c.items.isEmpty()) { showChapters(); return; }
        open = chapter;
        title.setText(c.title);
        sub.setText(Loc.f(R.string.azkar_chapter, Loc.num(c.n)) + " \u00b7 " + count(c.items.size()));
        back.setVisibility(View.VISIBLE);
        adapter.notifyDataSetChanged();
        int at = Math.max(0, Math.min(c.items.size() - 1, entry));
        restoring = true;
        list.setSelection(at);
        list.post(() -> restoring = false);
        a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(chapter, at)).apply();
    }

    private void save() {
        if (open <= 0 || list == null) return;
        int first = list.getFirstVisiblePosition();
        if (first < 0) return;
        a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(open, Math.min(first, shown().size() - 1))).apply();
    }

    private List<Azkar.Entry> shown() {
        for (Azkar.Chapter c : chapters) if (c.n == open) return c.items;
        return Collections.emptyList();
    }

    private View chapterRow(int p) {
        final Azkar.Chapter c = chapters.get(p);
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(a.dp(6), a.dp(11), a.dp(6), a.dp(11));
        TextView n = a.tv(Loc.num(c.n), 12, sk().accInk, true);
        n.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(sk().accSoft);
        n.setBackground(g);
        r.addView(n, new LinearLayout.LayoutParams(a.dp(30), a.dp(30)));
        TextView name = a.tv(c.title, 15, sk().txt, true);
        name.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
        name.setPadding(a.dp(11), 0, a.dp(11), 0);
        r.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(a.tv(count(c.items.size()), 11, sk().muted, false));
        r.setOnClickListener(v -> showChapter(c.n, 0));
        a.pressFx(r);
        r.setContentDescription(c.title + Loc.s(R.string.s17) + count(c.items.size()));
        return r;
    }

    /** One dhikr in Scheherazade New, then the takhrij the book prints under it, smaller and muted. */
    private View dhikrRow(int p) {
        Azkar.Entry e = shown().get(p);
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(a.dp(6), a.dp(10), a.dp(6), a.dp(12));

        TextView t = a.tv("", 18, sk().txt, false);
        t.setTypeface(Fonts.basmala());
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.START);
        t.setLineSpacing(a.dp(6), 1f);
        SpannableStringBuilder sb = new SpannableStringBuilder(e.text);
        int from = sb.length();
        sb.append(' ').append('\uFD3F').append(Loc.num(e.n)).append('\uFD3E');
        sb.setSpan(new ForegroundColorSpan(sk().acc), from, sb.length(), SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(sb);
        r.addView(t);

        TextView ref = a.tv(e.ref, 11, sk().muted, false);
        ref.setPadding(0, a.dp(6), 0, 0);
        ref.setLineSpacing(a.dp(2), 1f);
        r.addView(ref);

        // the counter the book's own number gives, or a line saying the book states none: a number we made up would
        // be worse than no number at all
        final int full = Azkar.repeats(e);
        if (full <= 0) {
            TextView none = a.tv(Loc.s(R.string.azkar_repeat_not_stated), 11, sk().muted, false);
            none.setPadding(0, a.dp(8), 0, 0);
            r.addView(none);
            return r;
        }
        final String key = Azkar.repeatKey(open, e);
        final TextView pill = a.tv("", 14, sk().onAcc, true);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(a.dp(14), a.dp(6), a.dp(14), a.dp(6));
        final Runnable draw = () -> {
            int left = a.sp.getInt(key, full);
            boolean done = left <= 0;
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setCornerRadius(a.dp(14));
            g.setColor(done ? sk().accSoft : sk().acc);
            pill.setBackground(g);
            pill.setTextColor(done ? sk().accInk : sk().onAcc);
            pill.setText(done ? "\u2713 " + Loc.s(R.string.azkar_repeat_done)
                    : (full == 1 ? Loc.s(R.string.azkar_repeat_once) : Loc.num(left)));
            pill.setContentDescription(done ? Loc.s(R.string.azkar_repeat_done)
                    : Loc.f(R.string.azkar_repeat_left, Loc.num(left)));
        };
        draw.run();
        pill.setOnClickListener(v -> {
            int left = a.sp.getInt(key, full);
            if (left > 0) a.sp.edit().putInt(key, left - 1).apply();
            draw.run();
            a.pressFx(pill);
        });
        // a finished counter goes back to the book's number on a long press, so a mis-tap is not the end of it
        pill.setOnLongClickListener(v -> {
            a.sp.edit().remove(key).apply();
            draw.run();
            return true;
        });
        LinearLayout counter = new LinearLayout(a);
        counter.setGravity(Gravity.CENTER_VERTICAL);
        counter.setPadding(0, a.dp(8), 0, 0);
        counter.addView(pill);
        TextView hint = a.tv(Loc.s(R.string.azkar_repeat_tap), 10, sk().muted, false);
        hint.setPadding(a.dp(10), 0, 0, 0);
        counter.addView(hint, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(counter);
        return r;
    }

    /** Arabic count agreement, with the digit only where the plural takes one. */
    static String count(int n) {
        if (Loc.en) return Loc.f(R.string.azkar_count_many, Loc.num(n));
        int a = Math.abs(n) % 100;
        if (a == 1) return Loc.s(R.string.azkar_count_one);
        if (a == 2) return Loc.s(R.string.azkar_count_two);
        if (a >= 3 && a <= 10) return Loc.f(R.string.azkar_count_few, Loc.num(n));
        return Loc.f(R.string.azkar_count_many, Loc.num(n));
    }

    private void openLink() {
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LINK))); } catch (Exception ignored) {}
    }

    private String asset() throws Exception {
        InputStream in = a.getAssets().open(Azkar.ASSET);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return new String(o.toByteArray(), "UTF-8");
    }
}
