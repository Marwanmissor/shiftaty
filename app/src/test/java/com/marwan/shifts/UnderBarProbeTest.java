package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

/** Which text on the calendar sits under the floating bar: named, so the fix is aimed rather than guessed. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UnderBarProbeTest {

    static void walk(View v, int[] origin, java.util.List<String> out, int barTop) {
        int top = origin[1] + v.getTop();
        if (v instanceof TextView && v.getVisibility() == View.VISIBLE && v.getHeight() > 0 && top + v.getHeight() > barTop)
            out.add("'" + ((TextView) v).getText() + "' at " + top + ".." + (top + v.getHeight()));
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View c = ((ViewGroup) v).getChildAt(i);
                walk(c, new int[]{origin[0] + v.getLeft(), origin[1] + v.getTop()}, out, barTop);
            }
    }

    @Test public void whatSitsUnderTheBar() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        Loc.attach(a);
        ShotTest.seed(a);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080, h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        // the floating bar: the lowest view whose class name carries "TabBar"
        View bar = null;
        java.util.ArrayDeque<View> q = new java.util.ArrayDeque<>();
        q.add(decor);
        while (!q.isEmpty()) {
            View v = q.poll();
            if (v.getClass().getName().contains("TabBar")) bar = v;
            if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) q.add(((ViewGroup) v).getChildAt(i));
        }
        assertTrue("the floating bar was found", bar != null);
        java.util.List<String> out = new java.util.ArrayList<>();
        walk(decor, new int[]{0, 0}, out, bar.getTop());
        System.out.println("UNDERBAR barTop=" + bar.getTop() + " page=" + h + " count=" + out.size());
        for (String s : out) System.out.println("UNDERBAR " + s);

        // the page must be able to scroll its last line clear of the bar: the room below it is the bar's height
        android.widget.ScrollView sc = null;
        java.util.ArrayDeque<View> q2 = new java.util.ArrayDeque<>();
        q2.add(decor);
        while (!q2.isEmpty()) {
            View v = q2.poll();
            if (v instanceof android.widget.ScrollView) sc = (android.widget.ScrollView) v;
            if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) q2.add(((ViewGroup) v).getChildAt(i));
        }
        assertTrue("the calendar page scrolls", sc != null);
        View content = sc.getChildAt(0);
        int room = content.getHeight() - (content.getHeight() - 1);
        int barH = bar.getHeight();
        System.out.println("UNDERBAR content=" + content.getHeight() + " viewport=" + sc.getHeight() + " bar=" + barH
                + " extraRoom=" + (content.getHeight() - sc.getHeight()));
        assertTrue("the page can scroll its last line above the bar: extra room " + (content.getHeight() - sc.getHeight())
                + "px against a bar of " + barH + "px", content.getHeight() - sc.getHeight() >= barH);
    }
}
