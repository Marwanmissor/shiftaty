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

    /**
     * One still date. Both checks read «today» - the weekday to copy, and the height of the period's grid - so on a
     * real clock they answered differently from one day to the next: they were green on 30 December and red on the
     * 31st, with nothing changed in the app. The date is held here, as the other date-bound checks already hold it.
     */
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();
    @org.junit.Before public void stillClock() { TestClock.pin(TestClock.MID_MONTH); }
    @org.junit.After public void realClockAgain() { TestClock.real(); }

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

        // the «انسخ روستر الشهر اللي فات» row is a control, not a legend: it must come to rest clear of the bar
        // without scrolling. As the page's last row it sat at 2442..2507 against a bar top of 2427.
        java.util.List<View> all = new java.util.ArrayList<>();
        java.util.ArrayDeque<View> q3 = new java.util.ArrayDeque<>();
        q3.add(decor);
        while (!q3.isEmpty()) {
            View v = q3.poll();
            all.add(v);
            if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) q3.add(((ViewGroup) v).getChildAt(i));
        }
        int[] loc = new int[2];
        boolean seen = false;
        for (View v : all) {
            if (!(v instanceof TextView)) continue;
            String t = String.valueOf(((TextView) v).getText());
            if (!t.startsWith("\u0645\u0641\u064a\u0634 \u0631\u0648\u0633\u062a\u0631")) continue;
            v.getLocationInWindow(loc);
            int top = loc[1], bottom = loc[1] + v.getHeight();
            System.out.println("COPYROW top=" + top + " bottom=" + bottom + " barTop=" + bar.getTop());
            assertTrue("the copy row comes to rest above the floating bar: row " + top + ".." + bottom
                    + " against bar top " + bar.getTop(), bottom <= bar.getTop());
            seen = true;
        }
        assertTrue("the copy row is on the calendar page", seen);
    }
}
