package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The month card on its own, at the smallest font and at the largest: the air above the header against the air below
 * the last row, and the height of a short last row against the rows above it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CardFrameTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private void cells(View v, List<View> out) {
        if (v instanceof ViewGroup && v.getClass().getSimpleName().equals("SquareCell")) { out.add(v); return; }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) cells(g.getChildAt(i), out);
        }
    }

    @Test @Config(fontScale = 1.3f) public void theCardAtTheLargestFont() throws Exception { shot(1.3f); }

    @Test @Config(fontScale = 0.85f) public void theCardAtTheSmallestFont() throws Exception { shot(0.85f); }

    @Test @Config(fontScale = 1.0f) public void theCardAtTheDefaultFont() throws Exception { shot(1.0f); }

    private void shot(float scale) throws Exception {
        {
            RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
            Sync.OFF = true;
            MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
            a.sp.edit().clear()
                    .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                    .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                    .putInt("roster", 1).commit();
            a.hidsC = null;
            ShotTest.seed(a);
            a.tab = 1;
            a.render();
            idle();
            View d = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            d.layout(0, 0, w, h);
            idle();
            List<View> cs = new ArrayList<>();
            cells(a.root, cs);
            ViewGroup card = (ViewGroup) cs.get(0).getParent();
            while (card.getParent() != null && card.getHeight() < cs.get(0).getHeight() * 3)
                card = (ViewGroup) card.getParent();
            Bitmap full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            d.draw(new Canvas(full));
            int[] loc = new int[2];
            card.getLocationInWindow(loc);
            int x = Math.max(0, loc[0]), y = Math.max(0, loc[1]);
            int cw = Math.min(card.getWidth(), w - x), ch = Math.min(card.getHeight(), h - y);
            Bitmap crop = Bitmap.createBitmap(full, x, y, cw, ch);
            File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
            dir.mkdirs();
            String name = "card-" + (scale == 1.3f ? "1.3" : scale == 0.85f ? "0.85" : "1.0") + ".png";
            FileOutputStream o = new FileOutputStream(new File(dir, name));
            crop.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("CARDFRAME scale=" + scale + " cell=" + cs.get(0).getWidth()
                    + " rows=" + (card.getChildCount() - 1) + " " + name + " " + cw + "x" + ch + " at " + x + "," + y
                    + " padTop=" + card.getPaddingTop() + " padBottom=" + card.getPaddingBottom());
        }
    }
}
