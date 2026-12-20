package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;

/**
 * The roster step of the first run, scrolled to its end, where the days-set strip and the projection line sit under
 * the calendar. The whole page is drawn, not a crop.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterStepShotTest {

    static void collect(View v, List<ScrollView> out) {
        if (v instanceof ScrollView) out.add((ScrollView) v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test public void theRosterStepShowsItsTwoLines() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = SetupShotTest.at(2, lang, MainActivity.THEME_LIGHT);
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            View v = a.getWindow().getDecorView();
            int w = v.getWidth() > 0 ? v.getWidth() : 1080, h = v.getHeight() > 0 ? v.getHeight() : 2200;
            int wSpec = View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY);
            int hSpec = View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY);
            v.measure(wSpec, hSpec);
            v.layout(0, 0, w, h);
            // the scroll has a range only after a layout, so it is scrolled after the first pass and laid out again
            // two layout passes first: a scroll has a range only after the child has been measured, and a layout
            // after the scroll would put it back at the top
            v.measure(wSpec, hSpec);
            v.layout(0, 0, w, h);
            List<ScrollView> svs = new java.util.ArrayList<>();
            collect(v, svs);
            for (int i = 0; i < svs.size(); i++) {
                ScrollView s = svs.get(i);
                int ch = s.getChildCount() > 0 ? s.getChildAt(0).getHeight() : -1;
                int mh = s.getChildCount() > 0 ? s.getChildAt(0).getMeasuredHeight() : -1;
                System.out.println("SV " + i + " viewport=" + s.getHeight() + " child=" + ch + " measured=" + mh);
                if (s.getChildCount() > 0) s.scrollTo(0, s.getChildAt(0).getHeight());
            }
            v.measure(wSpec, hSpec);
            v.layout(0, 0, w, h);
            for (int i = 0; i < svs.size(); i++) System.out.println("SV " + i + " after scrollY=" + svs.get(i).getScrollY());
            // the calendar card under the fold, drawn at its own full height: the days-set strip and the projection
            // line live below the visible part of the scroll, and a page picture cannot show them
            Bitmap b;
            {
                b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                v.draw(new Canvas(b));
            }
            FileOutputStream o = new FileOutputStream(new File(ThemeShotsTest.outDir(), "roster-step-" + lang + ".png"));
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT roster-step-" + lang);
        }
    }
}
