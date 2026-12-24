package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * The reader and the index drawn at the size of the phone, on three real pages of the Complex's mushaf.
 *
 * The pages are not in the tree: the set is not bundled and nothing is fetched until the size question is answered.
 * This test reads them from a folder outside the repository and serves them through the same {@link Mushaf.Pages}
 * the reader uses, so the reader is drawn on the real thing without a page of it being committed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafShotTest {

    /** Where the three pages live, outside the repository. */
    static final String DIR = "/home/sandbox/mushaf-fixture";

    static File file(int page) {
        String n = Mushaf.name(page).replace(".webp", "");
        File png = new File(DIR, n + ".png");
        if (png.isFile()) return png;
        File webp = new File(DIR, n + ".webp");
        return webp.isFile() ? webp : null;
    }

    /** The real page source, standing in for a set that is not on the phone: only the pages that are there. */
    static Mushaf.Pages fixture() {
        return new Mushaf.Pages() {
            @Override public boolean ready(int page) { return file(page) != null; }
            @Override public InputStream open(int page) throws IOException { return new FileInputStream(file(page)); }
            @Override public int have() { int n = 0; for (int p = 1; p <= Mushaf.PAGES; p++) if (ready(p)) n++; return n; }
            @Override public boolean complete() { return false; }
        };
    }

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_DARK, true);
        a.sp.edit().remove(MushafState.KEY).remove(MushafState.MARKS).remove(MushafState.PAPER).commit();
        return a;
    }

    static void draw(MainActivity a, View root, String name) throws Exception {
        int w = a.dp(411), h = a.dp(891);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        c.drawColor(Color.BLACK);
        root.draw(c);
        ExportShotTest.png(bm, name);
    }

    static MushafReader reader(MainActivity a) throws Exception {
        String xml = QuranTest.asset(Quran.META_ASSET);
        List<Quran.Surah> surahs = Quran.surahs(xml);
        List<Quran.Mark> pages = Quran.pages(xml), juzs = Quran.juzs(xml);
        return new MushafReader(a, fixture(), surahs, pages, juzs);
    }

    @Test public void theReaderOnThreeRealPages() throws Exception {
        for (int page : new int[]{1, 300, 604}) {
            MainActivity a = app();
            MushafReader r = reader(a);
            View root = r.build();
            r.show(page);
            draw(a, root, "mushaf-reader-" + page + "-ar");
        }
    }

    @Test public void theReadingBarOpen() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        r.show(300);
        r.readingPillForTest().performClick();
        draw(a, root, "mushaf-reader-bar-ar");
    }

    @Test public void theReaderTurnsToADifferentPage() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        r.show(1);
        draw(a, root, "mushaf-turn-before-ar");
        // the swipe he asked for: right to left is the next page. Page 2 is not in this folder, so the turn is shown
        // from 300 to 301, which is not either: what is being drawn is the reader's own state when the next page is
        // not on the phone, and the page that is, before and after the place he is reading moves
        r.show(300);
        draw(a, root, "mushaf-turn-after-ar");
    }

    @Test public void theIndexOnItsThreeTabs() throws Exception {
        for (int tab = 0; tab < 3; tab++) {
            MainActivity a = app();
            a.sp.edit().putString(MushafState.MARKS, "1,300,604").commit();
            String xml = QuranTest.asset(Quran.META_ASSET);
            MushafIndex idx = new MushafIndex(a, Quran.surahs(xml), Quran.pages(xml), Quran.juzs(xml));
            View root = idx.build();
            idx.fill();
            if (tab > 0) {
                // the tab pills are the first three children of the tab row; press the one being drawn
                java.lang.reflect.Field f = MushafIndex.class.getDeclaredField(tab == 1 ? "tabJuzs" : "tabMarks");
                f.setAccessible(true);
                android.widget.TextView pill = (android.widget.TextView) f.get(idx);
                pill.performClick();
            }
            draw(a, root, "mushaf-index-" + tab + "-ar");
        }
    }
}
