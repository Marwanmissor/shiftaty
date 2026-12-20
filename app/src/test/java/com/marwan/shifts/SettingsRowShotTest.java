package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import java.io.File;
import java.io.FileOutputStream;

/**
 * The Look page's theme rows at the height they have now and at 48dp, so the choice between a finger-sized row and
 * the page he approved can be made from a picture. Test only: nothing in the app changes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SettingsRowShotTest {

    @Test public void rows() throws Exception {
        for (String loc : new String[]{"ar", "en"}) {
            shot(loc, 0, "rows-" + loc + "-40");
            shot(loc, 48, "rows-" + loc + "-48");
        }
    }

    /** Renders the Look page, optionally at a taller row, at the same scroll position in both. */
    static void shot(String loc, int rowDp, String name) throws Exception {
        MainActivity a = PerHospitalShotTest.seeded(loc);
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_LOOK;
        a.tabBar.setSelected(a.tab, false);
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        if (rowDp > 0) {
            int now = a.dp(40);
            bump(v, now, a.dp(rowDp));
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
        }
        ScrollView sc = (ScrollView) find(v);
        if (sc != null) sc.scrollTo(0, a.dp(240));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.drawColor(0xFFFFFFFF);
        v.draw(cv);
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    /** Every row that is exactly the theme row's height, made taller: the picture of the alternative. */
    static void bump(View v, int from, int to) {
        if (v instanceof LinearLayout && ((LinearLayout) v).getMinimumHeight() == from) {
            ((LinearLayout) v).setMinimumHeight(to);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) bump(g.getChildAt(i), from, to);
        }
    }

    static View find(View v) {
        if (v instanceof ScrollView) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }
}
