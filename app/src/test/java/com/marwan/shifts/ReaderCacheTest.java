package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The readers read their text once, off the main thread, and reuse their rows (the fifth review, item 8).
 *
 * Both books ship in the assets, and both were read and parsed on the main thread inside the tap that opens the
 * reader. The text is kept for the process now, the cold open says it is loading instead of freezing, and a row
 * that scrolls off is handed back to the list and filled again rather than built from scratch.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReaderCacheTest {

    private static MainActivity open() {
        Sync.OFF = true;
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    private static ListView listIn(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                ListView l = listIn(((ViewGroup) v).getChildAt(i));
                if (l != null) return l;
            }
        return null;
    }

    /** Waits for the loading thread, then lets the main thread run what it posted. */
    private static void settle(MainActivity a, java.util.concurrent.Callable<Boolean> done) throws Exception {
        for (int i = 0; i < 200; i++) {
            if (Boolean.TRUE.equals(done.call())) break;
            Thread.sleep(25);
        }
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofMillis(50));
        a.render();
    }

    @Test public void theColdOpenSaysItIsLoading() {
        QuranReader.clearCacheForTest();
        assertFalse("the cache starts empty for this test", QuranReader.loaded());
        MainActivity a = open();
        LinearLayout box = new QuranReader(a).build();
        List<String> shown = new ArrayList<>();
        texts(box, shown);
        assertTrue("the cold open says it is loading: " + shown, shown.contains(Loc.s(R.string.quran_loading)));
        assertFalse("and it does not claim to be the list yet", shown.contains(Loc.s(R.string.quran_sub)));
    }

    @Test public void theTextIsReadOnceAndTheSecondOpenHasIt() throws Exception {
        QuranReader.clearCacheForTest();
        MainActivity a = open();
        new QuranReader(a).build();
        settle(a, () -> QuranReader.loaded());
        assertTrue("the background load filled the cache", QuranReader.loaded());
        final List<Quran.Surah> first = QuranReader.CACHED_SURAHS;
        // the second reader is not given a loading line: the text is already in hand
        LinearLayout box = new QuranReader(a).build();
        List<String> shown = new ArrayList<>();
        texts(box, shown);
        assertFalse("the warm open does not load: " + shown, shown.contains(Loc.s(R.string.quran_loading)));
        assertTrue("it is the surah list", shown.contains(Loc.s(R.string.quran_title)));
        assertSame("and it is the same text, not a second read", first, QuranReader.CACHED_SURAHS);
    }

    @Test public void aSurahRowIsFilledAgainNotBuiltAgain() throws Exception {
        QuranReader.clearCacheForTest();
        MainActivity a = open();
        QuranReader r = new QuranReader(a);
        LinearLayout box = r.build();
        settle(a, () -> QuranReader.loaded());
        ListView list = listIn(box);
        assertNotNull("the reader has its list", list);
        BaseAdapter ad = (BaseAdapter) list.getAdapter();
        View first = ad.getView(0, null, list);
        View second = ad.getView(1, first, list);
        assertSame("the row he scrolled off is filled again", first, second);
        List<String> shown = new ArrayList<>();
        texts(second, shown);
        assertTrue("with the second surah's name: " + shown,
                shown.contains(QuranReader.CACHED_SURAHS.get(1).name));
    }

    @Test public void aChapterRowIsFilledAgainNotBuiltAgain() throws Exception {
        AzkarReader.clearCacheForTest();
        MainActivity a = open();
        AzkarReader r = new AzkarReader(a);
        LinearLayout box = r.build();
        settle(a, () -> AzkarReader.loaded());
        ListView list = listIn(box);
        assertNotNull("the reader has its list", list);
        BaseAdapter ad = (BaseAdapter) list.getAdapter();
        View first = ad.getView(0, null, list);
        View second = ad.getView(1, first, list);
        assertSame("the chapter row is filled again", first, second);
        List<String> shown = new ArrayList<>();
        texts(second, shown);
        assertTrue("with the second chapter's title: " + shown,
                shown.contains(AzkarReader.CACHED_CHAPTERS.get(1).title));
    }
}
