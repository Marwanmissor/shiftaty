package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The screenshots the README carries, rendered from the current code so they cannot drift from it again. Not a test
 * of behaviour: it writes the images and fails only if a screen cannot be drawn at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DocsShotsTest {

    @Test public void theScreens() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";

            MainActivity a = ShotTest.open(loc, UiKit.THEME_LIGHT, true);
            seedAll(a);
            a.tab = 0;
            ShotTest.shot(a, "docs-day-" + lang);
            a.tab = 1;
            ShotTest.shot(a, "docs-calendar-" + lang);
            calculator(a, "docs-calculator-" + lang);

            MainActivity s = ShotTest.open(loc, UiKit.THEME_LIGHT, true);
            ShotTest.seed(s);
            ShotTest.seedTargets(s);
            s.openSettings();
            ShotTest.shot(s, "docs-settings-" + lang);

            MainActivity m = ShotTest.open(loc, UiKit.THEME_AMOLED, true);
            seedAll(m);
            m.tab = 0;
            ShotTest.shot(m, "docs-amoled-" + lang);
        }
    }

    static void seedAll(MainActivity a) {
        ShotTest.seed(a);
        ShotTest.seedPrev(a);
        ShotTest.workToday(a);
        ShotTest.seedPrayer(a);
        ShotTest.nightToday(a, 0);
        ShotTest.seedTargets(a);
    }

    /**
     * The calculator over the day screen, the way the README shows it: the day screen drawn, dimmed, with the
     * calculator's own sheet over it. The dialog is its own window and the harness draws that blank, so the content
     * is rendered where the dialog would put it.
     */
    static void calculator(MainActivity a, String name) throws Exception {
        a.tab = 0;
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1233, h = v.getHeight() > 0 ? v.getHeight() : 2673;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        v.draw(c);
        Paint dim = new Paint();
        dim.setColor(Color.argb(150, 0, 0, 0));
        c.drawRect(0, 0, w, h, dim);
        LinearLayout box = a.dialogBox();
        new Extras(a).calcInto(box, null);
        int bw = a.dialogWidth(0.92f);
        box.measure(View.MeasureSpec.makeMeasureSpec(bw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        box.layout(0, 0, bw, box.getMeasuredHeight());
        c.save();
        c.translate((w - bw) / 2f, (h - box.getMeasuredHeight()) / 2f);
        box.draw(c);
        c.restore();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(ShotTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }
}
