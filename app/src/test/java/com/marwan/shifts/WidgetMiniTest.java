package com.marwan.shifts;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.os.Bundle;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The widget's rows and its smallest size.
 *
 * A row is a shortcut to its own day, not to the app: a tap has to land on that day's sheet. And the smallest cell a
 * launcher offers gets the smallest layout, which still shows today and still opens it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetMiniTest {

    @Before public void fresh() { RosterDb.reset(); }

    @Test public void theSmallestCellGetsTheSmallestLayout() {
        Context ctx = RuntimeEnvironment.getApplication();
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        android.widget.RemoteViews rv = ShiftWidget.render(ctx, ShiftWidget.load(ctx), R.layout.widget_xs);
        assertTrue("the smallest layout renders", rv != null);
        assertEquals("and it is the one the renderer uses for a 70dp cell", "widget_xs", layoutName(70));
        assertEquals("the normal layout above that", "widget", layoutName(120));
        assertEquals("the medium one above 150", "widget_m", layoutName(160));
        assertEquals("and the large one above 220", "widget_l", layoutName(230));
    }

    @Test public void theMiniIsReachableOnAHomeScreen() throws Exception {
        // a size the launcher cannot resize to is a layout nobody ever sees: the mini has to be inside the range
        android.content.res.XmlResourceParser x = RuntimeEnvironment.getApplication().getResources().getXml(R.xml.widget_info);
        int minH = 0, minW = 0;
        for (int e = x.next(); e != android.content.res.XmlResourceParser.END_DOCUMENT; e = x.next()) {
            if (e != android.content.res.XmlResourceParser.START_TAG) continue;
            String ns = "http://schemas.android.com/apk/res/android";
            minH = dp(x.getAttributeValue(ns, "minResizeHeight"));
            minW = dp(x.getAttributeValue(ns, "minResizeWidth"));
        }
        assertTrue("the widget can be dragged down to the mini, height " + minH, minH > 0 && minH < 110);
        assertTrue("and narrow enough to be a two-cell widget, width " + minW, minW > 0 && minW <= 130);
        assertEquals("which is the smallest layout", "widget_xs", layoutName(minH));
    }

    /** "70dp" as 70: the provider file is written in dp, and the launcher compares dp. */
    static int dp(String v) {
        if (v == null) return 0;
        v = v.trim();
        if (v.endsWith("dip")) v = v.substring(0, v.length() - 3);
        else if (v.endsWith("dp")) v = v.substring(0, v.length() - 2);
        return (int) Float.parseFloat(v);
    }

    static String layoutName(int heightDp) {
        Context ctx = RuntimeEnvironment.getApplication();
        return ctx.getResources().getResourceEntryName(layoutFor(heightDp));
    }

    /** A height on a four-cell-wide widget, the shape the four layouts were drawn for. */
    static int layoutFor(int heightDp) { return ShiftWidget.pick(heightDp, 250); }
}
