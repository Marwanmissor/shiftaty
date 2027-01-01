package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;
import java.util.List;

/**
 * The reader: one printed page of the mushaf at a time, turned like a page, with the page's own words untouched
 * because the page is the Complex's own image and the app draws nothing on it.
 *
 * The top bar carries the index, where he is (surah, juz, page), the bookmark and the paper. The bottom bar carries
 * the two arrows. A drag turns the page - right to left is forward, left to right is back, as he asked - and a tap
 * empties the screen of both bars so the page is the whole of it. The screen stays awake while the reader is open,
 * and the reading place, the paper and the marks are kept where the backup can carry them.
 */
final class MushafReader {

    private final MainActivity a;
    private final Mushaf.Pages pages;
    private final List<Quran.Surah> surahs;
    private final List<Quran.Mark> pageIndex, juzs;
    private final MushafState st;
    private MushafIndex index;

    private AlertDialog dlg;
    private FrameLayout root, box;
    private LinearLayout top, bottom;
    private ImageView image;
    private TextView title, pageLabel, note;
    private TextView markBtn, paperBtn, prevBtn, nextBtn;
    private LinearLayout bar;
    private boolean bare;
    private volatile int page;
    /** The reader is shut: a page still decoding when he pressed back must not be drawn onto a dismissed reader. */
    private volatile boolean closed;   // read by the decode thread as well as the screen: a turn is seen as soon as it happens
    /** One thread for every page, not one per turn: fast turning used to start a thread a page and never join it. */
    private static final java.util.concurrent.ExecutorService DECODE =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "mushaf-page");
                t.setDaemon(true);
                return t;
            });

    /** The papers he can read on, in the order the button walks them: the app's own, warm paper, night, AMOLED. */
    static final int[][] PAPERS = {
            {0, 0}, {0xFFF7F1E3, 0xFF1F1B16}, {0xFF121214, 0xFFE8E3D9}, {0xFF000000, 0xFFE8E3D9}
    };

    MushafReader(MainActivity a, Mushaf.Pages pages, List<Quran.Surah> surahs,
                 List<Quran.Mark> pageIndex, List<Quran.Mark> juzs) {
        this.a = a;
        this.pages = pages;
        this.surahs = surahs;
        this.pageIndex = pageIndex;
        this.juzs = juzs;
        this.st = new MushafState(a.sp, pageIndex);
    }

    /** Where the index screen is opened from, so the reader does not build a second copy of it. */
    void index(MushafIndex i) { this.index = i; }

    /** The index this reader opens, or null while it has not been opened. For the tests. */
    MushafIndex indexScreen() { return index; }

    void open() {
        View v = build();
        if (v == null) return;
        dlg = a.fullScreen(v);
        closed = false;
        // the page he was on is released with the reader: a megabyte held for a screen that is gone is the leak the
        // recycle rule exists to stop
        dlg.setOnDismissListener(d -> releaseShown());
        dlg.show();
        firstCredit();
        // the page is being read: the glass stays awake while it is open, and only while it is open
        if (dlg.getWindow() != null) dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        show(page);
    }

    /**
     * The first time he opens the reader, one line saying where the pages and the text come from, with a pill that
     * puts it away. It is said once: the credit itself stays in the index and in About.
     */
    void firstCredit() {
        if (st.creditSeen() || root == null) return;
        st.creditSeen(true);
        LinearLayout band = new LinearLayout(a);
        band.setGravity(Gravity.CENTER_VERTICAL);
        band.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        band.setBackgroundColor(sk().card);
        TextView t = a.tv(Loc.s(R.string.mushaf_credit), 10, sk().muted, false);
        band.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        // the app's own word for it, in the language he reads: a literal "OK" was the one English word on an
        // Arabic sheet
        TextView ok = a.pill(Loc.s(R.string.s23), sk().acc, false);
        ok.setOnClickListener(v -> ((android.view.ViewGroup) band.getParent()).removeView(band));
        band.addView(ok);
        if (root.getChildCount() > 0 && root.getChildAt(0) instanceof LinearLayout) {
            ((LinearLayout) root.getChildAt(0)).addView(band, 1);
        }
    }

    /** The whole reader as one view, ready to show, so a render test can draw it without a window. */
    FrameLayout build() {
        page = st.page();
        root = new FrameLayout(a);
        LinearLayout host = new LinearLayout(a);
        host.setOrientation(LinearLayout.VERTICAL);
        root.addView(host, new FrameLayout.LayoutParams(-1, -1));

        top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(a.dp(10), a.dp(8), a.dp(10), a.dp(8));
        TextView idx = a.pill(Loc.s(R.string.mushaf_index), sk().acc, false);
        // the index was only ever opened when something else had handed the reader one, and nothing ever did: the
        // pill did nothing at all. The reader builds it on the first tap, and the index hands itself back to the
        // reader so a pick lands on the page he was reading (Gemini raised it, 25 December).
        idx.setOnClickListener(v -> {
            if (index == null) index = new MushafIndex(a, surahs, pageIndex, juzs);
            index.open(this);
        });
        top.addView(idx);
        title = a.tv("", 12, sk().txt, true);
        title.setGravity(Gravity.CENTER);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        // one pill for the reading itself: the paper he reads on and the page's mark live in the bar it opens,
        // instead of two pills standing in the top bar with nothing binding them
        paperBtn = a.pill(Loc.s(R.string.mushaf_reading), sk().acc, false);
        paperBtn.setOnClickListener(v -> { bar.setVisibility(bar.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE); });
        top.addView(paperBtn);
        host.addView(top);

        // the reading bar: four papers, and the mark for this page
        bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(a.dp(10), a.dp(6), a.dp(10), a.dp(6));
        bar.setVisibility(View.GONE);
        for (int i = 0; i < PAPERS.length; i++) {
            final int which = i;
            TextView sw = a.pill(paperName(i), sk().acc, i == st.paper());
            sw.setOnClickListener(v -> { st.paper(which); paintPaper(); paintBars(); });
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -2, 1);
            sl.setMarginEnd(a.dp(4));
            bar.addView(sw, sl);
        }
        markBtn = a.pill(Loc.s(R.string.mushaf_bookmark), sk().acc, false);
        markBtn.setOnClickListener(v -> { st.toggleMark(page); paintBars(); });
        bar.addView(markBtn);
        host.addView(bar);

        box = new FrameLayout(a);
        image = MushafPage.view(a);
        box.addView(image, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        note = a.tv(Loc.s(R.string.mushaf_no_page), 13, sk().muted, false);
        note.setGravity(Gravity.CENTER);
        note.setVisibility(View.GONE);
        box.addView(note, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        box.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); moved = false; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(e.getX() - downX) > a.dp(8)) moved = true;
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    float dx = e.getX() - downX;
                    if (!moved && Math.abs(e.getY() - downY) < a.dp(8)) { bare = !bare; paintBars(); return true; }
                    int next = MushafTurn.afterSwipe(page, dx, Math.max(1, v.getWidth()));
                    if (next != page) show(next);
                    return true;
                }
                return false;
            }
        });
        host.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));

        bottom = new LinearLayout(a);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(a.dp(10), a.dp(6), a.dp(10), a.dp(8));
        final TextView prev = a.pill(Loc.rtl ? "\u203a" : "\u2039", sk().acc, false);
        prevBtn = prev;
        prev.setOnClickListener(v -> show(MushafTurn.previous(page)));
        pageLabel = a.tv("", 11, sk().muted, false);
        pageLabel.setGravity(Gravity.CENTER);
        final TextView next = a.pill(Loc.rtl ? "\u2039" : "\u203a", sk().acc, false);
        nextBtn = next;
        next.setOnClickListener(v -> show(MushafTurn.next(page)));
        // the page he is going to is the one on the left in an Arabic mushaf, so the left-hand control is the one that
        // moves him forward and its arrow points that way; the right-hand one takes him back. In English the two swap
        // sides, and the arrow always points the way the page moves.
        if (Loc.rtl) {
            bottom.addView(next, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
            bottom.addView(pageLabel, new LinearLayout.LayoutParams(0, -2, 1));
            bottom.addView(prev, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
        } else {
            bottom.addView(prev, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
            bottom.addView(pageLabel, new LinearLayout.LayoutParams(0, -2, 1));
            bottom.addView(next, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
        }
        host.addView(bottom);

        paintPaper();
        return root;
    }

    /** The paper he reads on: the app's own, warm, night or AMOLED. The image is not tinted: it is the printed page. */
    void paintPaper() {
        int paper = st.paper();
        int bg = PAPERS[paper][0] == 0 ? sk().bg : PAPERS[paper][0];
        int ink = PAPERS[paper][0] == 0 ? sk().txt : PAPERS[paper][1];
        if (root != null) root.setBackgroundColor(bg);
        if (box != null) box.setBackgroundColor(bg);
        if (note != null) note.setTextColor(ink);
        paintBars();
    }

    /** The two bars, or neither of them when the page has the screen to itself. */
    private void paintBars() {
        if (top == null || bottom == null) return;
        int vis = bare ? View.GONE : View.VISIBLE;
        top.setVisibility(vis);
        bottom.setVisibility(vis);
        if (bare && bar != null) bar.setVisibility(View.GONE);
        int paper = st.paper();
        int ink = paper == MushafState.PAPER_APP ? sk().txt : PAPERS[paper][1];
        if (title != null) title.setTextColor(ink);
        if (pageLabel != null) pageLabel.setTextColor(ink);
        if (markBtn != null) markBtn.setText(st.marked(page) ? Loc.s(R.string.mushaf_unbookmark) : Loc.s(R.string.mushaf_bookmark));
        if (bar != null) for (int i = 0; i < bar.getChildCount() - 1; i++)
            if (bar.getChildAt(i) instanceof TextView) a.setPillOn((TextView) bar.getChildAt(i), sk().acc, i == st.paper());
    }

    /** One page: the image if it is on the phone, and a plain word if it is not. */
    void show(int p) {
        page = MushafTurn.clamp(p);
        st.page(page);
        // the page is decoded off the thread that draws: its only caller is a tap in the index, and a whole page of
        // the Complex on the UI thread is a visible stall on every turn. What lands late, after he has turned again,
        // is thrown away instead of drawn over the page he is looking at.
        final int want = page;
        DECODE.execute(() -> {
            // he has turned on, or the reader is gone: nothing is decoded for a page nobody is waiting for
            if (closed || page != want || a.isFinishing() || a.isDestroyed()) return;
            final Bitmap bm = decode(want);
            a.runOnUiThread(() -> apply(want, bm));
        });
        int[] at = Quran.pageStart(pageIndex, page);
        String name = Quran.name(surahs, at[0]);
        int juz = Quran.juzOf(juzs, at[0], at[1]);
        if (title != null)
            title.setText(name + " \u00b7 " + Loc.f(R.string.mushaf_juz, Loc.num(juz))
                    + " \u00b7 " + Loc.f(R.string.mushaf_page, Loc.num(page)));
        if (pageLabel != null) pageLabel.setText("");
        paintBars();
    }

    /** The page on screen, so the one it replaces can be released. */
    private Bitmap shown;

    /**
     * Puts a decoded page on the screen: the bitmap it replaces is recycled, and a page he has already turned past is
     * dropped. Both halves matter - recycling the bitmap that is still being drawn is a crash, and keeping every page
     * he has ever turned to is a megabyte a page.
     */
    void apply(int forPage, Bitmap bm) {
        // a page that lands after the reader is gone touches nothing: the views are detached, and on some devices
        // that is a crash rather than a no-op
        if (closed || a.isFinishing() || a.isDestroyed() || page != forPage || image == null) {
            if (bm != null && !bm.isRecycled()) bm.recycle();
            return;
        }
        Bitmap old = shown;
        shown = bm;
        if (bm == null) {
            // the drawable is cleared before the bitmap behind it is released: recycling a bitmap the view still
            // holds is «Canvas: trying to use a recycled bitmap» on the next draw
            image.setImageDrawable(null);
            image.setVisibility(View.GONE);
            note.setVisibility(View.VISIBLE);
        } else {
            note.setVisibility(View.GONE);
            image.setVisibility(View.VISIBLE);
            image.setImageBitmap(bm);
        }
        if (old != null && old != bm && !old.isRecycled()) old.recycle();
    }

    /** Lets go of the page on screen: the reader is closing, so nothing is going to draw it again. */
    void releaseShown() {
        closed = true;
        Bitmap old = shown;
        shown = null;
        if (image != null) image.setImageDrawable(null);
        if (old != null && !old.isRecycled()) old.recycle();
    }

    /** The page bitmap on screen, for the test that holds the release rule. */
    Bitmap shownPage() { return shown; }

    /** The page on screen, for the same test. */
    int pageNow() { return page; }

    /** The page's bytes, or nothing when the set is not whole or the page is not in it. */
    private Bitmap decode(int p) {
        if (pages == null || !pages.ready(p)) return null;
        try (InputStream in = pages.open(p)) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            // the page is 654 wide and is drawn at the width of the phone: it is read at that size, not at twice it
            o.inScaled = true;
            return BitmapFactory.decodeStream(in, null, o);
        } catch (Exception e) {
            return null;
        }
    }

    /** The page on screen, for the test that turns it. */
    int pageForTest() { return page; }
    /** The box the page is drawn in, for the test that drags across it. */
    View boxForTest() { return box; }

    /** The paper's name in the reading bar: the app's own, warm, night, AMOLED. */
    private String paperName(int paper) {
        switch (paper) {
            case MushafState.PAPER_WARM: return Loc.rtl ? "\u0648\u0631\u0642" : "Paper";
            case MushafState.PAPER_NIGHT: return Loc.rtl ? "\u0644\u064a\u0644" : "Night";
            case MushafState.PAPER_AMOLED: return "AMOLED";
            default: return Loc.rtl ? "\u0627\u0644\u062a\u0637\u0628\u064a\u0642" : "App";
        }
    }

    /** The bottom bar's two controls, left and right, for the test that checks they go the way they point. */
    /** The pill that opens the reading bar, for the frame that shows the bar open. */
    View readingPillForTest() { return paperBtn; }
    View prevForTest() { return prevBtn; }
    View nextForTest() { return nextBtn; }

    private UiKit.Skin sk() { return UiKit.skin(); }
}
