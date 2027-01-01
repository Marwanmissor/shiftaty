package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Context;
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
    private static final String LINK = "https://islamhouse.com/ar/books/2522";

    private final MainActivity a;
    private LinearLayout root;
    private TextView title, sub, back;
    private ListView list;
    private List<Azkar.Chapter> chapters = new ArrayList<>();
    /** 0 while the chapter list is showing, otherwise the chapter whose adhkar are on screen. */
    private int open;
    /** The reader on screen, so the phone's back button steps out of a chapter before it closes the book. */
    private static AzkarReader showing;

    /**
     * One step back inside the book: a chapter returns to the chapter list, and anything else lets the press through
     * to the app. The book is a screen of its own, so without this the back button closed the whole reader from
     * inside a chapter he had just opened.
     */
    static boolean backStep() {
        AzkarReader r = showing;
        if (r == null || r.open == 0) return false;
        r.showChapters();
        return true;
    }
    private boolean restoring;
    /** Where the reader's own views go: the loading line and the reader share it, so the book can arrive later. */
    private LinearLayout host;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return open == 0 ? chapters.size() : shown().size(); }
        @Override public Object getItem(int p) { return open == 0 ? chapters.get(p) : shown().get(p); }
        @Override public long getItemId(int p) { return p; }
        @Override public View getView(int p, View reuse, ViewGroup parent) {
            return open == 0 ? chapterRow(p, reuse) : dhikrRow(p, reuse);
        }
    };

    /**
     * The book, read once and kept for the life of the process (the fifth review, item 8). Volatile, because the
     * loading thread writes it and the main thread reads it.
     */
    static volatile List<Azkar.Chapter> CACHED_CHAPTERS;
    private static final Object LOAD = new Object();

    static boolean loaded() { return CACHED_CHAPTERS != null; }

    /** Reads the book into the cache. Safe to call from any thread, and only reads it once. */
    static boolean loadNow(android.content.res.AssetManager am) {
        synchronized (LOAD) {
            if (loaded()) return true;
            try {
                CACHED_CHAPTERS = Azkar.chapters(QuranReader.read(am, Azkar.ASSET));
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    /** The book, read if it has not been yet: the reminder needs it without a reader on screen. */
    static List<Azkar.Chapter> chaptersNow(Context c) {
        if (!loaded()) loadNow(c.getAssets());
        List<Azkar.Chapter> l = CACHED_CHAPTERS;
        return l == null ? new java.util.ArrayList<Azkar.Chapter>() : l;
    }

    /** Forgets the book, for a test that has to see the cold path. */
    static void clearCacheForTest() {
        synchronized (LOAD) { CACHED_CHAPTERS = null; }
    }

    AzkarReader(MainActivity a) { this.a = a; }

    private AlertDialog dlg;
    AlertDialog dialogForTest() { return dlg; }
    /** The chapter list, for the test that checks it takes the height of the phone. */
    View listForTest() { return list; }

    /** The book as the reader holds it, for a test that checks what the screen can say about it. */
    List<Azkar.Chapter> chaptersForTest() {
        if (chapters == null || chapters.isEmpty()) {
            loadNow(a.getAssets());
            chapters = CACHED_CHAPTERS == null ? new ArrayList<Azkar.Chapter>() : CACHED_CHAPTERS;
        }
        return chapters;
    }

    void open() {
        LinearLayout box = build();
        if (box == null) return;
        // the book is a screen of its own, not a card over the calendar: its list scrolls itself, and a sheet
        // scroll around it gave it a second one to fight (the fifth review, item 8)
        dlg = a.fullScreen(box);
        dlg.setOnDismissListener(d -> { if (showing == this) showing = null; });
        showing = this;
        dlg.show();
    }

    /** The whole reader as one view, so the render test can draw it without a window. */
    LinearLayout build() {
        root = a.dialogBox();
        root.setBackgroundColor(sk().bg);
        root.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
        Loc.applyDirection(root);
        host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host, new LinearLayout.LayoutParams(-1, -1));
        if (loaded()) { chapters = CACHED_CHAPTERS; buildReader(); }
        else {
            // the book ships in the assets and parsing it used to happen on the main thread inside the tap. It
            // happens once, on one background thread, behind a line that says so
            showLoading();
            loadInBackground(new Runnable() { @Override public void run() {
                // the activity may be gone by the time the book is read: building a page into a finished one is a
                // leak and a crash (the beta4 work order, item 7)
                if (host == null || a.isFinishing() || a.isDestroyed()) return;
                if (!loaded()) { sayMissing(); return; }
                chapters = CACHED_CHAPTERS;
                buildReader();
            }});
        }
        return root;
    }

    /** The reader itself: the head, the list and the credit. Built into the host once the book is in hand. */
    private void buildReader() {
        host.removeAllViews();
        // the title gets its own row: beside the pill its line box came out short and the marks under the
        // letters were cut off, which no padding inside the title could fix
        title = a.tv("", 16, sk().txt, true);
        title.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
        // the face draws its marks below the line box: the row is given the height they need
        title.setMinHeight(a.dp(36));
        host.addView(title);
        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        sub = a.tv("", 11, sk().muted, false);
        top.addView(sub, new LinearLayout.LayoutParams(0, -2, 1));
        back = a.pill(Loc.s(R.string.azkar_back), sk().acc, false);
        back.setMinimumHeight(a.dp(48));
        back.setOnClickListener(v -> showChapters());
        top.addView(back);
        host.addView(top);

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
        // the list takes what is left of the screen, the way the Quran's page does: a fixed height left the book in a
        // band with empty space under it on a tall phone (the beta4 work order, item 7)
        host.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));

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
        host.addView(foot);

        restoreOrList();
    }

    /** One line while the book is being read, in the same place the reader will be. */
    private void showLoading() {
        host.removeAllViews();
        TextView t = a.tv(Loc.s(R.string.azkar_loading), UiKit.T_SMALL, sk().muted, false);
        t.setPadding(0, a.dp(18), 0, a.dp(18));
        host.addView(t);
    }

    /** The book could not be read: a broken install, said plainly. */
    private void sayMissing() {
        host.removeAllViews();
        host.addView(a.tv(Loc.s(R.string.azkar_missing), UiKit.T_SMALL, sk().txt, false));
    }

    /** Reads the book on one background thread and calls back on the main thread, whether it worked or not. */
    private void loadInBackground(final Runnable done) {
        final android.content.res.AssetManager am = a.getAssets();
        Thread t = new Thread(new Runnable() { @Override public void run() {
            loadNow(am);
            a.runOnUiThread(done);
        }}, "azkar-load");
        t.setDaemon(true);
        t.start();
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

    void showChapter(int chapter, int entry) {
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

    /** A row's own views, kept on the row so a scroll reuses them instead of building them again (item 8). */
    private static final class ChapterRow {
        TextView n, name, cnt;
    }

    private View chapterRow(int p, View reuse) {
        final Azkar.Chapter c = chapters.get(p);
        LinearLayout r;
        ChapterRow h;
        if (reuse instanceof LinearLayout && reuse.getTag() instanceof ChapterRow) {
            r = (LinearLayout) reuse;
            h = (ChapterRow) r.getTag();
        } else {
            r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(a.dp(6), a.dp(11), a.dp(6), a.dp(11));
            h = new ChapterRow();
            h.n = a.tv("", 12, sk().accInk, true);
            h.n.setGravity(Gravity.CENTER);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            g.setColor(sk().accSoft);
            h.n.setBackground(g);
            r.addView(h.n, new LinearLayout.LayoutParams(a.dp(30), a.dp(30)));
            h.name = a.tv("", 15, sk().txt, true);
            h.name.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
            h.name.setPadding(a.dp(11), 0, a.dp(11), 0);
            r.addView(h.name, new LinearLayout.LayoutParams(0, -2, 1));
            h.cnt = a.tv("", 11, sk().muted, false);
            r.addView(h.cnt);
            a.pressFx(r);
            r.setTag(h);
        }
        h.n.setText(Loc.num(c.n));
        h.name.setText(c.title);
        h.cnt.setText(count(c.items.size()));
        r.setOnClickListener(v -> showChapter(c.n, 0));
        r.setContentDescription(c.title + Loc.s(R.string.s17) + count(c.items.size()));
        return r;
    }

    /** One dhikr in Scheherazade New, then the takhrij the book prints under it, smaller and muted. */
    private static final class DhikrRow {
        TextView t, ref;
    }

    private View dhikrRow(int p, View reuse) {
        Azkar.Entry e = shown().get(p);
        LinearLayout r;
        DhikrRow h;
        if (reuse instanceof LinearLayout && reuse.getTag() instanceof DhikrRow) {
            r = (LinearLayout) reuse;
            h = (DhikrRow) r.getTag();
        } else {
            r = new LinearLayout(a);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setPadding(a.dp(6), a.dp(10), a.dp(6), a.dp(12));
            h = new DhikrRow();
            h.t = a.tv("", 18, sk().txt, false);
            h.t.setTypeface(Fonts.basmala());
            Loc.rtlRun(h.t);   // scripture: right to left in an English interface too
            h.t.setGravity(Gravity.START);
            h.t.setLineSpacing(a.dp(6), 1f);
            r.addView(h.t);
            h.ref = a.tv("", 11, sk().muted, false);
            // the reference is scripture's own citation, Arabic in both languages, so it does not take the screen's
            // direction: in English it was laid out left to right and the citation came out reordered
            Loc.rtlRun(h.ref);
            h.ref.setPadding(0, a.dp(6), 0, 0);
            h.ref.setLineSpacing(a.dp(2), 1f);
            r.addView(h.ref);
            r.setTag(h);
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(e.text);
        int from = sb.length();
        sb.append(' ').append('\uFD3F').append(Loc.num(e.n)).append('\uFD3E');
        sb.setSpan(new ForegroundColorSpan(sk().acc), from, sb.length(), SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
        h.t.setText(sb);
        h.ref.setText(e.ref);

        // no counter (reviewer C2, his decision 24 Dec): the row is the book's text and its takhrij, and nothing
        // else. The counter is gone, not hidden: no tap count, no saved count, no finished state, no number.
        return r;
    }

    /** Arabic count agreement, with the digit only where the plural takes one. */
    static String count(int n) {
        // English has a singular: «1 adhkar» was what the reader printed for a single dhikr
        if (Loc.en) return Math.abs(n) == 1 ? Loc.s(R.string.azkar_count_one) : Loc.f(R.string.azkar_count_many, Loc.num(n));
        int a = Math.abs(n) % 100;
        if (a == 1) return Loc.s(R.string.azkar_count_one);
        if (a == 2) return Loc.s(R.string.azkar_count_two);
        if (a >= 3 && a <= 10) return Loc.f(R.string.azkar_count_few, Loc.num(n));
        return Loc.f(R.string.azkar_count_many, Loc.num(n));
    }

    private void openLink() {
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(LINK))); } catch (Exception ignored) {}
    }

}
