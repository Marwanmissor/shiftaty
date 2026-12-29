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
    private android.widget.FrameLayout page;
    private LinearLayout root;
    private TextView title, sub, back;
    private ListView list;
    private List<Quran.Surah> surahs = new ArrayList<>();
    private Map<Integer, List<Quran.Ayah>> ayahs = Collections.emptyMap();
    /** 0 while the surah list is showing, otherwise the surah whose ayahs are on screen. */
    private int open;
    /** True while a restored position is being applied, so the scroll it causes is not written back as a move. */
    private boolean restoring;
    /** The page view: one page of the open surah at a time, filling the screen, with the pages beside it. */
    private android.widget.FrameLayout holder;
    private LinearLayout pageBody;
    private android.widget.ScrollView pageScroll;
    private TextView pageLabel, prevPage, nextPage;
    private List<List<Quran.Ayah>> pages = new ArrayList<>();
    private int pageIndex;
    /** The pages already cut, and the size they were cut for, so one surah is measured once and not twice. */
    private int cachedSurah = -1, cachedH = -1, cachedW = -1;
    private List<List<Quran.Ayah>> cachedPages;
    /** How many ayah views this reader has built: the measure's own cost, read by its test (reviewer M15). */
    int ayahBuilds;
    private LinearLayout turnBar;
    /** Where the reader's own views go: the loading line and the reader share it, so the text can arrive later. */
    private LinearLayout host;

    private final BaseAdapter adapter = new BaseAdapter() {
        @Override public int getCount() { return open == 0 ? surahs.size() : shown().size(); }
        @Override public Object getItem(int p) { return open == 0 ? surahs.get(p) : shown().get(p); }
        @Override public long getItemId(int p) { return p; }
        @Override public View getView(int p, View reuse, ViewGroup parent) {
            return open == 0 ? surahRow(p, reuse) : ayahRow(p, reuse);
        }
    };

    /**
     * The text, read once and kept for the life of the process: the surah list and the split ayahs.
     *
     * A megabyte of assets and a split on every open is work the app never had to repeat, and it ran on the main
     * thread inside the tap (the fifth review, item 8). Volatile, because the loading thread writes them and the
     * main thread reads them.
     */
    static volatile List<Quran.Surah> CACHED_SURAHS;
    static volatile Map<Integer, List<Quran.Ayah>> CACHED_AYAHS;
    private static final Object LOAD = new Object();

    static boolean loaded() { return CACHED_SURAHS != null && CACHED_AYAHS != null; }

    /** Reads both assets and fills the caches. Safe to call from any thread, and only reads them once. */
    static boolean loadNow(android.content.res.AssetManager am) {
        synchronized (LOAD) {
            if (loaded()) return true;
            try {
                List<Quran.Surah> s = Quran.surahs(read(am, Quran.META_ASSET));
                Map<Integer, List<Quran.Ayah>> m = Quran.split(read(am, Quran.TEXT_ASSET));
                CACHED_SURAHS = s;
                CACHED_AYAHS = m;
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    static String read(android.content.res.AssetManager am, String name) throws Exception {
        InputStream in = am.open(name);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return new String(o.toByteArray(), "UTF-8");
    }

    /** Reads the text on one background thread and calls back on the main thread, whether it worked or not. */
    private void loadInBackground(final Runnable done) {
        final android.content.res.AssetManager am = a.getAssets();
        Thread t = new Thread(new Runnable() { @Override public void run() {
            loadNow(am);
            a.runOnUiThread(done);
        }}, "quran-load");
        t.setDaemon(true);
        t.start();
    }

    private void take() { surahs = CACHED_SURAHS; ayahs = CACHED_AYAHS; }

    /** Forgets the text, for a test that has to see the cold path. */
    static void clearCacheForTest() {
        synchronized (LOAD) { CACHED_SURAHS = null; CACHED_AYAHS = null; }
    }

    QuranReader(MainActivity a) { this.a = a; }

    void open() {
        LinearLayout box = build();
        if (box == null) return;
        // a page of the Quran is the screen, not a card floating over the calendar: no dim behind it, no rounded
        // card, and no sheet scroll around a list that scrolls itself (the fifth review, item 8)
        dlg = a.fullScreen(box);
        dlg.show();
    }

    /**
     * The whole reader as one view, ready to show: the head, the list and Tanzil's credit. Returns null, after
     * saying so on screen, when the bundled text cannot be read. Package-private so the render test can draw it
     * without a window.
     */
    LinearLayout build() {
        root = a.dialogBox();
        // a page fills the screen: the sheet's rounded card behind it would draw a window frame around the Quran
        root.setBackgroundColor(sk().bg);
        root.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
        // the sheet follows the app's language, not whatever direction the dialog window happens to resolve:
        // in Arabic the surah number sits on the reading edge and the credit starts from the right
        Loc.applyDirection(root);
        host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host, new LinearLayout.LayoutParams(-1, -1));
        if (loaded()) { take(); buildReader(); }
        else {
            // the text ships in the assets, but reading and splitting it is a megabyte of work: it used to happen
            // on the main thread inside the tap that opens the reader. It happens once, behind a line that says so
            showLoading();
            loadInBackground(new Runnable() { @Override public void run() {
                // the activity may be gone by the time the text is read (the beta4 work order, item 7)
                if (host == null || a.isFinishing() || a.isDestroyed()) return;
                if (!loaded()) { sayMissing(); return; }
                take();
                buildReader();
            }});
        }
        return root;
    }

    /** The reader itself: the head, the list and the credit. Built into the host once the text is in hand. */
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
        back = a.pill(Loc.s(R.string.quran_back), sk().acc, false);
        back.setMinimumHeight(a.dp(36));
        back.setOnClickListener(v -> showSurahs());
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
        pageBody = new LinearLayout(a);
        pageBody.setOrientation(LinearLayout.VERTICAL);
        pageBody.setPadding(a.dp(12), a.dp(6), a.dp(12), a.dp(6));
        Loc.applyDirection(pageBody);
        page = new android.widget.FrameLayout(a);
        // the body scrolls: an ayah taller than the screen (2:282 on a small phone at a large font) is taller than
        // any page can be, and before this its end was cut off with nothing to say so. A page that fits does not
        // move; a page that does not can be read to its end.
        pageScroll = new android.widget.ScrollView(a);
        pageScroll.setFillViewport(true);
        pageScroll.addView(pageBody, new android.widget.FrameLayout.LayoutParams(-1, -2));
        page.addView(pageScroll, new android.widget.FrameLayout.LayoutParams(-1, -1));
        page.setVisibility(View.GONE);
        holder = new android.widget.FrameLayout(a);
        holder.addView(list, new android.widget.FrameLayout.LayoutParams(-1, -1));
        holder.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        // the reader fills what is left of the screen: the surah list and the page share the same box
        host.addView(holder, new LinearLayout.LayoutParams(-1, 0, 1f));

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
        host.addView(foot);

        // turning the page: the arrows sit in their own row under the credit, and only while a surah is open
        LinearLayout turn = new LinearLayout(a);
        turn.setGravity(Gravity.CENTER_VERTICAL);
        turn.setPadding(0, a.dp(6), 0, 0);
        prevPage = a.pill(Loc.rtl ? "\u203a" : "\u2039", sk().acc, false);
        nextPage = a.pill(Loc.rtl ? "\u2039" : "\u203a", sk().acc, false);
        // a lone arrow inside an Arabic line is laid out either way round: each one is its own left-to-right run
        Loc.ltrRun(prevPage);
        Loc.ltrRun(nextPage);
        pageLabel = a.tv("", 11, sk().muted, false);
        pageLabel.setGravity(Gravity.CENTER);
        prevPage.setOnClickListener(v -> turnPage(-1));
        nextPage.setOnClickListener(v -> turnPage(1));
        turn.addView(prevPage, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
        turn.addView(pageLabel, new LinearLayout.LayoutParams(0, -2, 1));
        turn.addView(nextPage, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
        turn.setVisibility(View.GONE);
        host.addView(turn);
        this.turnBar = turn;

        restoreOrList();
    }

    /** One line while the text is being read, in the same place the reader will be. */
    private void showLoading() {
        host.removeAllViews();
        TextView t = a.tv(Loc.s(R.string.quran_loading), UiKit.T_SMALL, sk().muted, false);
        t.setPadding(0, a.dp(18), 0, a.dp(18));
        host.addView(t);
    }

    /** The text could not be read: this is a broken install, not a network problem, so say it plainly. */
    private void sayMissing() {
        host.removeAllViews();
        host.addView(a.tv(Loc.s(R.string.quran_missing), UiKit.T_SMALL, sk().txt, false));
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
        pages = new ArrayList<>();
        if (page != null) page.setVisibility(View.GONE);
        if (list != null) list.setVisibility(View.VISIBLE);
        if (turnBar != null) turnBar.setVisibility(View.GONE);
        title.setText(Loc.s(R.string.quran_title));
        sub.setText(Loc.s(R.string.quran_sub));
        back.setVisibility(View.GONE);
        adapter.notifyDataSetChanged();
        if (list != null) list.setSelection(0);
    }

    /** One surah, opened on the page that holds the ayah he was at. */
    private void showSurah(int surah, int ayah) {
        List<Quran.Ayah> as = ayahs.get(surah);
        if (as == null || as.isEmpty()) { showSurahs(); return; }
        open = surah;
        title.setText(Quran.name(surahs, surah));
        back.setVisibility(View.VISIBLE);
        adapter.notifyDataSetChanged();
        if (page != null) { page.setVisibility(View.VISIBLE); }
        if (list != null) list.setVisibility(View.GONE);
        if (turnBar != null) turnBar.setVisibility(View.VISIBLE);
        final int at = Math.max(0, Math.min(as.size() - 1, ayah - 1));
        // the pages need the height they will be drawn in. A body already on screen knows it, so the surah is cut in
        // the post below with the real numbers; a body drawn without a window - a frame in a test, a preview - is cut
        // now with the fallback height, and the post then finds the same size and does nothing (reviewer M15: every
        // ayah used to be built and measured twice on the main thread, which is Al-Baqarah twice over)
        if (pageBody != null) {
            if (!pageBody.isAttachedToWindow()) layOutPages(at);
            pageBody.post(new Runnable() {
                int tries = 0;
                @Override public void run() {
                    // a body that has not been laid out yet has no height to cut for, so the post waits for it - but
                    // only a few frames: a body that never gets a height is cut with the fallback rather than never
                    boolean sized = (pageScroll != null && pageScroll.getHeight() > 0) || pageBody.getHeight() > 0;
                    if (!sized && tries++ < 3 && pageBody.isAttachedToWindow()) { pageBody.post(this); return; }
                    layOutPages(at);
                }
            });
        }
    }

    /**
     * Cuts the open surah into pages that fit the body, then shows the page holding the ayah he was at. A page is
     * what the screen holds, not a mushaf page: the app has no page data from Tanzil, and claiming a page number
     * the mushaf does not agree with would be worse than saying what it is.
     */
    private void layOutPages(int at) {
        List<Quran.Ayah> as = shown();
        int h = pageScroll != null && pageScroll.getHeight() > 0 ? pageScroll.getHeight()
                : pageBody.getHeight() > 0 ? pageBody.getHeight() : a.dp(520);
        // the width an ayah is measured at is the width it will be drawn at, which is the body's own width less its
        // padding: measuring at the full width made every ayah shorter than it is drawn, so a full page came out
        // taller than the glass and its last line ran under the credit band (his frame, 24 December)
        int w = pageBody.getWidth() > 0
                ? pageBody.getWidth() - pageBody.getPaddingLeft() - pageBody.getPaddingRight() : a.dp(360);
        // the same surah at the same size is not measured again: the post that follows a page cut without a window
        // lands on the same numbers and takes what is already cut (reviewer M15)
        if (open == cachedSurah && h == cachedH && w == cachedW && cachedPages != null) {
            pages = cachedPages;
            pageIndex = 0;
            for (int i = 0; i < pages.size(); i++)
                for (Quran.Ayah ay : pages.get(i)) if (ay.number == at + 1) { pageIndex = i; break; }
            showPage(pageIndex);
            return;
        }
        pages = new ArrayList<>();
        List<Quran.Ayah> cur = new ArrayList<>();
        // each ayah is measured on its own and its height added up: the probe that held every ayah before it was
        // measured again for every ayah after it, which is Al-Baqarah squared (the beta4 work order, item 7)
        // and the page keeps a hair of room at its foot for the marks the face draws below the line box, so the last
        // line of a page never sits against the edge
        final int room = Math.max(1, h - pageBody.getPaddingTop() - pageBody.getPaddingBottom() - a.dp(4));
        int used = 0;
        for (Quran.Ayah ay : as) {
            View v = ayahView(ay);
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int tall = v.getMeasuredHeight();
            if (used + tall > room && !cur.isEmpty()) {
                pages.add(cur);
                cur = new ArrayList<>();
                used = 0;
            }
            cur.add(ay);
            used += tall;
        }
        if (!cur.isEmpty()) pages.add(cur);
        if (pages.isEmpty()) pages.add(as);
        pageIndex = 0;
        for (int i = 0; i < pages.size(); i++)
            for (Quran.Ayah ay : pages.get(i)) if (ay.number == at + 1) { pageIndex = i; break; }
        cachedSurah = open;
        cachedH = h;
        cachedW = w;
        cachedPages = pages;
        showPage(pageIndex);
    }

    /**
     * Cuts the open surah again for the height the body has now, for a test that lays the reader out without a
     * window: on the phone the post in showSurah does this once the body knows its height.
     */
    void cutForTest() {
        if (open > 0 && !pages.isEmpty())
            layOutPages(pages.get(Math.min(pageIndex, pages.size() - 1)).get(0).number - 1);
    }

    /** One page, filling the body, and the line that says which page of how many. */
    private void showPage(int i) {
        if (pages.isEmpty()) return;
        pageIndex = Math.max(0, Math.min(pages.size() - 1, i));
        pageBody.removeAllViews();
        for (Quran.Ayah ay : pages.get(pageIndex)) pageBody.addView(ayahView(ay));
        // a page opens at its first ayah: without this the next page inherited the last one's scroll offset
        if (pageScroll != null) pageScroll.scrollTo(0, 0);
        if (pageLabel != null) pageLabel.setText(Loc.f(R.string.quran_page, Loc.num(pageIndex + 1), Loc.num(pages.size())));
        if (prevPage != null) prevPage.setAlpha(pageIndex > 0 ? 1f : 0.35f);
        if (nextPage != null) nextPage.setAlpha(pageIndex < pages.size() - 1 ? 1f : 0.35f);
        // the ayah at the head of the page is the place he is reading
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(open, pages.get(pageIndex).get(0).number)).apply();
        if (sub != null) sub.setText(Loc.f(R.string.quran_surah, Loc.num(open)) + " \u00b7 " + count(shown().size()));
    }

    /** The window the page is drawn in and the body inside it, for the test that checks a long ayah can be read. */
    View pageWindowForTest() { return pageScroll; }
    /** The row that turns the page, for the test that checks it sits at the bottom of the phone. */
    View turnBarForTest() { return turnBar; }
    View pageBodyForTest() { return pageBody; }

    /** What the pages came out as, and which one is on screen, for the test that checks the turning. */
    List<List<Quran.Ayah>> pagesForTest() { return pages; }
    int pageForTest() { return pageIndex; }
    /** How many ayat the open surah holds, for the measure's own test. */
    int surahAyahsForTest() { return shown().size(); }

    /** How many pages this surah was cut into, for the measure's own test. */
    int pageCountForTest() { return pages.size(); }

    List<Quran.Ayah> pageForTest_ayahs() {
        return pages.isEmpty() ? Collections.<Quran.Ayah>emptyList() : pages.get(pageIndex);
    }
    AlertDialog dialogForTest() { return dlg; }

    /** Turns one page, if there is one that way. */
    void turnPage(int by) {
        if (pages.isEmpty()) return;
        int to = pageIndex + by;
        if (to < 0 || to >= pages.size()) return;
        showPage(to);
        a.pressFx(pageBody);
    }

    /** Writes the surah and the ayah at the top of the list. Only ever called with a surah open. */
    private void save() {
        if (open <= 0 || pages.isEmpty()) return;
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(open, pages.get(pageIndex).get(0).number)).apply();
    }

    private List<Quran.Ayah> shown() {
        List<Quran.Ayah> l = ayahs.get(open);
        return l == null ? Collections.<Quran.Ayah>emptyList() : l;
    }

    /** A row's own views, kept on the row so a scroll reuses them instead of building them again (item 8). */
    private static final class SurahRow {
        TextView n, name, cnt;
    }

    private View surahRow(int p, View reuse) {
        final Quran.Surah s = surahs.get(p);
        LinearLayout r;
        SurahRow h;
        if (reuse instanceof LinearLayout && reuse.getTag() instanceof SurahRow) {
            r = (LinearLayout) reuse;
            h = (SurahRow) r.getTag();
        } else {
            r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(a.dp(6), a.dp(11), a.dp(6), a.dp(11));
            h = new SurahRow();
            h.n = a.tv("", 12, sk().accInk, true);
            h.n.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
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
        h.n.setText(Loc.num(s.index));
        h.name.setText(s.name);
        h.cnt.setText(count(s.ayas));
        r.setOnClickListener(v -> showSurah(s.index, 1));
        r.setContentDescription(s.name + Loc.s(R.string.s17) + count(s.ayas));
        return r;
    }

    /** One ayah in Scheherazade New, which carries the full tashkeel, with its number in the app's accent. */
    private View ayahRow(int p, View reuse) {
        return ayahView(shown().get(p), reuse);
    }

    private View ayahView(Quran.Ayah ay) { return ayahView(ay, null); }

    private View ayahView(Quran.Ayah ay, View reuse) {
        LinearLayout r;
        TextView t;
        if (reuse instanceof LinearLayout && reuse.getTag() instanceof TextView) {
            r = (LinearLayout) reuse;
            t = (TextView) r.getTag();
        } else {
            ayahBuilds++;
            r = new LinearLayout(a);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setPadding(a.dp(6), a.dp(10), a.dp(6), a.dp(10));
            t = a.tv("", 19, sk().txt, false);
            // the ayah is set at its own size, not on the interface's scale (reviewer low list): the scale took 19
            // down to its body step, 15sp, and 15 is small for a line carrying the full tashkeel. The page is
            // scripture, not interface text, so it keeps the size it asks for; the phone's own font scale still
            // applies to it.
            t.setTextSize(19);
            t.setTypeface(Fonts.basmala());
            Loc.rtlRun(t);   // scripture: right to left in an English interface too
            t.setGravity(Gravity.START);
            t.setLineSpacing(a.dp(7), 1f);
            r.addView(t);
            r.setTag(t);
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(ay.text);
        int from = sb.length();
        // «﴿٧﴾» after the ayah: the same shape the printed mushaf uses to close an ayah
        sb.append(' ').append('\uFD3F').append(Loc.num(ay.number)).append('\uFD3E');
        sb.setSpan(new ForegroundColorSpan(sk().acc), from, sb.length(), SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(sb);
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

}
