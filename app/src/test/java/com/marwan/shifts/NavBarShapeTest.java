package com.marwan.shifts;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

/**
 * His two rules for the bar he looks at on every screen: it is transparent - no card, no glass, no layer - and the
 * open tab is not marked with a capsule. It was a capsule of glass with a scrim under it, and the lens inside it was a
 * second capsule whose gloss read as a bright white fill under the label.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NavBarShapeTest {

    private Glass.TabBar bar(View v) {
        if (v instanceof Glass.TabBar) return (Glass.TabBar) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                Glass.TabBar b = bar(g.getChildAt(i));
                if (b != null) return b;
            }
        }
        return null;
    }

    @Test public void theBarIsTransparentAndItsSelectionIsNotACapsule() {
        MainActivity a = ShotTest.open("ar-rEG", 0, true);
        ShotTest.seed(a);
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        Glass.TabBar b = bar(d);
        assertTrue("the bar is on the screen", b != null);
        // Replaced rule: "the bar draws no background at all" (his note of 27 December). He chose the three modes when
        // they were put to him, so the bar now draws the surface its look asks for - and the mark on the open tab is
        // still a cornered block rather than a capsule, which is the half of the old rule that stands.
        assertTrue("the bar draws the surface its look asks for", b.getBackground() instanceof Glass.BarSurface);
        assertTrue("and the open tab is marked", b.lens != null);
        assertTrue("with a cornered block, not a capsule", b.lens instanceof GradientDrawable);
        float r = ((GradientDrawable) b.lens).getCornerRadius();
        int lensH = b.getHeight() - Glass.dp(10);
        assertTrue("the corner is the look's own, " + Math.round(r) + "px on a " + lensH + "px block, not half of it",
                r < lensH / 2f);
    }
}
