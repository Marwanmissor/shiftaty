package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * The two frames he asked to see: the Quran as a full page rather than a card, and the azkar with a counter mid-count
 * and one that is finished.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FaithShotsTest {

    private void draw(View v, String name) throws Exception {
        int w = 1080, h = 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(UiKit.skin().bg);
        v.draw(c);
        FileOutputStream o = new FileOutputStream(new File(DlgShotsTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void theQuranAsAFullPage() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        // Al-Baqarah, the Ayat al-Kursi: a page in the middle of the longest surah
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 255)).commit();
        QuranReader r = new QuranReader(a);
        android.view.View v = r.build();
        if (v == null) return;
        // the phone's own size, so the page is cut for a screen and not for a card
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(2200, android.view.View.MeasureSpec.EXACTLY));
        v.layout(0, 0, 1080, 2200);
        // the page is cut again once the body knows its height; let that land before the frame is drawn
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        Bitmap b = Bitmap.createBitmap(1080, 2200, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(UiKit.skin().bg);
        v.draw(c);
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(DlgShotsTest.outDir(), "quran-fullpage-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    private static ListView listIn(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ListView found = listIn(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test public void theAzkarWithACounterMidCountAndOneDone() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        // chapter 27, the morning and evening adhkar: the chapter the book gives the most counted adhkar in
        a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(25, 0)).commit();
        AzkarReader reader = new AzkarReader(a);
        List<Azkar.Chapter> chapters = reader.chaptersForTest();
        Azkar.Chapter ch = null;
        for (Azkar.Chapter c : chapters) if (c.n == 25) ch = c;
        if (ch == null) return;
        // open on the first dhikr the book gives a number, with that one part-way through and the next one finished,
        // so the frame shows both states next to a dhikr that states no number at all
        int first = -1, second = -1;
        for (int i = 0; i < ch.items.size(); i++) {
            if (Azkar.repeats(ch.items.get(i)) <= 0) continue;
            if (first < 0) first = i; else { second = i; break; }
        }
        if (first < 0) return;
        a.sp.edit().putString(Azkar.POS_KEY, Azkar.store(25, first)).commit();
        int full1 = Azkar.repeats(ch.items.get(first));
        a.sp.edit().putInt(Azkar.repeatKey(25, ch.items.get(first)), Math.max(1, full1 - 2)).apply();
        if (second >= 0) a.sp.edit().putInt(Azkar.repeatKey(25, ch.items.get(second)), 0).apply();
        reader.open();
        android.app.AlertDialog d = reader.dialogForTest();
        if (d == null || d.getWindow() == null) return;
        View v = d.getWindow().getDecorView();
        // the dhikr cards are tall, so the counter part-way through and the finished one are drawn as two frames of
        // the same screen, scrolled so each sits under the chapter head
        draw(v, "azkar-counters-ar");
        if (second < 0) return;
        ListView lv = listIn(v);
        if (lv == null) return;
        lv.setSelection(second);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        draw(v, "azkar-done-ar");
    }
}
