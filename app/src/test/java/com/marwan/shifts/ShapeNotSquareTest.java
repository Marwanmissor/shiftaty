package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The rule he gave on 27 December, at the largest font: a box that is not square must never carry a corner at half its
 * short side. At 1.3 a calendar day cell grows to about 70 wide and 110 tall, and the circle it draws at the default
 * size became a vertical pill - the shape he had just asked to be rid of, in the one place the sweep had exempted.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi", fontScale = 1.3f)
public class ShapeNotSquareTest {

    private static void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private static float radiusOf(Drawable d, View v) {
        // a Capped fill draws the corner it caps at the box, not the number it was handed: ask it for the drawn one
        if (d instanceof Glass.Capped) return ((Glass.Capped) d).cornerFor(v.getWidth(), v.getHeight());
        if (d instanceof GradientDrawable) {
            GradientDrawable g = (GradientDrawable) d;
            float[] rr = g.getCornerRadii();
            if (rr != null && rr.length > 0) return Math.max(rr[0], Math.max(rr[1], rr[2]));
            return g.getCornerRadius();
        }
        if (d instanceof Glass.Surface) return ((Glass.Surface) d).cornerFor(v.getWidth(), v.getHeight());
        if (d instanceof Glass.Accent) return ((Glass.Accent) d).cornerFor(v.getWidth(), v.getHeight());
        if (d instanceof Glass.Soft) return ((Glass.Soft) d).cornerFor(v.getWidth(), v.getHeight());
        return -1;
    }

    private void walk(String where, View v, List<String> bad) {
        Drawable bg = v.getBackground();
        float r = bg == null ? -1 : radiusOf(bg, v);
        int w = v.getWidth(), h = v.getHeight();
        boolean isSwitch = UiKit.TAG_SWITCH.equals(v.getTag());
        if (r > 0 && w > 2 && h > 2 && !isSwitch) {
            boolean square = Math.abs(w - h) <= 1;
            float half = Math.min(w, h) / 2f;
            if (!square && r >= half * 0.85f) {
                StringBuilder chain = new StringBuilder();
                for (View p = v; p != null && chain.length() < 60;
                     p = p.getParent() instanceof View ? (View) p.getParent() : null)
                    chain.append(chain.length() == 0 ? "" : " < ").append(p.getClass().getSimpleName());
                bad.add(where + ": " + w + "x" + h + " corner " + Math.round(r) + "px, half the short side is "
                        + Math.round(half) + " - a pill [" + chain + " tag=" + v.getTag() + "]");
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(where, g.getChildAt(i), bad);
        }
    }

    private void sweep(MainActivity a, String where, List<String> bad) {
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        idle();
        walk(where, d, bad);
    }

    /**
     * The rule itself, on the box he measured: 70 wide and 110 tall, where a corner at half the width is a vertical
     * pill. This is the assertion that fails when the shape only caps by the height.
     */
    @Test public void aTallBoxGetsACornerWellUnderHalfItsWidth() {
        MainActivity a = ShotTest.open("ar-rEG", 0, true);
        float soft = new Glass.Soft(0xFFFFFFFF, 0, 0).cornerFor(70, 110);
        float surface = new Glass.Surface(a.dp(16), 0xFF00A0A0, 0.5f).cornerFor(70, 110);
        float accent = new Glass.Accent(a.dp(16), 0xFF00A0A0).cornerFor(70, 110);
        assertTrue("the capped shape on a 70x110 box: " + soft + "px, half the width is 35", soft < 28f);
        assertTrue("the glass surface on the same box: " + surface, surface < 28f);
        assertTrue("the accent fill on the same box: " + accent, accent < 28f);
    }

    @Test public void noBoxIsAPillAtTheLargestFont() {
        List<String> bad = new ArrayList<>();
        MainActivity a = ShotTest.open("ar-rEG", 0, true);
        ShotTest.seed(a);
        for (int tab = 0; tab < 4; tab++) {
            a.tab = tab;
            a.render();
            idle();
            sweep(a, "tab " + tab, bad);
        }
        a.openSettings();
        idle();
        sweep(a, "settings board", bad);
        a.settings.page = SettingsScreen.PAGE_LOOK;
        a.render();
        idle();
        sweep(a, "settings look", bad);
        a.settingsOpen = false;
        a.selMode = true;
        a.selected.clear();
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 3; i++) { a.selected.add(a.key(c)); c.add(Calendar.DAY_OF_MONTH, 3); }
        a.tab = 1;
        a.render();
        idle();
        sweep(a, "calendar with a selection", bad);
        assertTrue("boxes that are not square and carry a corner at half their short side: " + bad, bad.isEmpty());
    }
}
