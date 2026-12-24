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
    private TextView markBtn, paperBtn;
    private boolean bare;
    private int page;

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

    void open() {
        View v = build();
        if (v == null) return;
        dlg = a.fullScreen(v);
        dlg.show();
        // the page is being read: the glass stays awake while it is open, and only while it is open
        if (dlg.getWindow() != null) dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        show(page);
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
        idx.setOnClickListener(v -> { if (index != null) index.open(this); });
        top.addView(idx);
        title = a.tv("", 12, sk().txt, true);
        title.setGravity(Gravity.CENTER);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        markBtn = a.pill(Loc.s(R.string.mushaf_bookmark), sk().acc, false);
        markBtn.setOnClickListener(v -> { st.toggleMark(page); paintBars(); });
        top.addView(markBtn);
        paperBtn = a.pill(Loc.s(R.string.mushaf_paper), sk().acc, false);
        paperBtn.setOnClickListener(v -> { st.paper((st.paper() + 1) % PAPERS.length); paintPaper(); });
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, -2);
        pp.setMarginStart(a.dp(6));
        top.addView(paperBtn, pp);
        host.addView(top);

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
        TextView prev = a.pill(Loc.rtl ? "\u203a" : "\u2039", sk().acc, false);
        prev.setOnClickListener(v -> show(MushafTurn.previous(page)));
        pageLabel = a.tv("", 11, sk().muted, false);
        pageLabel.setGravity(Gravity.CENTER);
        TextView next = a.pill(Loc.rtl ? "\u2039" : "\u203a", sk().acc, false);
        next.setOnClickListener(v -> show(MushafTurn.next(page)));
        bottom.addView(prev, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
        bottom.addView(pageLabel, new LinearLayout.LayoutParams(0, -2, 1));
        bottom.addView(next, new LinearLayout.LayoutParams(a.dp(64), a.dp(40)));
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
        int paper = st.paper();
        int ink = paper == MushafState.PAPER_APP ? sk().txt : PAPERS[paper][1];
        if (title != null) title.setTextColor(ink);
        if (pageLabel != null) pageLabel.setTextColor(ink);
        if (markBtn != null) markBtn.setText(st.marked(page) ? Loc.s(R.string.mushaf_unbookmark) : Loc.s(R.string.mushaf_bookmark));
    }

    /** One page: the image if it is on the phone, and a plain word if it is not. */
    void show(int p) {
        page = MushafTurn.clamp(p);
        st.page(page);
        Bitmap bm = decode(page);
        if (bm == null) {
            image.setVisibility(View.GONE);
            note.setVisibility(View.VISIBLE);
        } else {
            note.setVisibility(View.GONE);
            image.setVisibility(View.VISIBLE);
            image.setImageBitmap(bm);
        }
        int[] at = Quran.pageStart(pageIndex, page);
        String name = Quran.name(surahs, at[0]);
        int juz = Quran.juzOf(juzs, at[0], at[1]);
        if (title != null)
            title.setText(name + " \u00b7 " + Loc.f(R.string.mushaf_juz, Loc.num(juz))
                    + " \u00b7 " + Loc.f(R.string.mushaf_page, Loc.num(page)));
        if (pageLabel != null) pageLabel.setText("");
        paintBars();
    }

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

    private UiKit.Skin sk() { return UiKit.skin(); }
}
