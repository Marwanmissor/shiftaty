package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;


/**
 * A widget is as wide as the launcher drags it, and the layout it gets has to answer for its width as well as its
 * height. The choice read only OPTION_APPWIDGET_MIN_HEIGHT, so a widget dragged down to two cells wide and kept four
 * tall was still drawn with a row built for four cells: the day, the shift code and the shift's own text share one
 * line there, and at 110dp the text has nothing left to be printed in.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetWidthTest {

    /** Two cells wide is the narrowest the widget can be dragged: widget_info's minResizeWidth. */
    static final int NARROW = 110;
    static final int WIDE = 250;

    static View draw(MainActivity a, int layout, int wDp, int hDp) {
        android.widget.RemoteViews rv = ShiftWidget.render(a, ShiftWidget.load(a), layout);
        FrameLayout host = new FrameLayout(a);
        View v = rv.apply(a, host);
        host.addView(v, new FrameLayout.LayoutParams(a.dp(wDp), a.dp(hDp)));
        a.setContentView(host);
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(a.dp(wDp), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(hDp), View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, a.dp(wDp), a.dp(hDp));
        return decor;
    }

    static String name(int layout) {
        return org.robolectric.RuntimeEnvironment.getApplication().getResources().getResourceEntryName(layout);
    }

    @Test public void theWidthChoosesTheLayoutBeforeTheHeightDoes() {
        assertEquals("two cells wide, four tall: the row layout would cut its own text",
                "widget_xs", name(ShiftWidget.pick(250, NARROW)));
        assertEquals("the same height on four cells keeps the large layout",
                "widget_l", name(ShiftWidget.pick(250, WIDE)));
        assertEquals("and at the width a row needs it is a row again",
                "widget_l", name(ShiftWidget.pick(250, ShiftWidget.ROW_MIN_W)));
        assertEquals("one dp under it, and the widget shows today alone",
                "widget_xs", name(ShiftWidget.pick(250, ShiftWidget.ROW_MIN_W - 1)));
        assertEquals("a narrow short cell is still the mini",
                "widget_xs", name(ShiftWidget.pick(70, NARROW)));
        assertEquals("a launcher that reports no width keeps the height-only choice",
                "widget_l", name(ShiftWidget.pick(250, 0)));
    }

    /**
     * The reason the width has to win, measured on the drawn widget: at two cells wide the row layout's text column
     * collapses to a couple of dp and drops the shift's whole text, while the one-row layout still prints the shift
     * code and its times.
     */
    @Test public void theRowLayoutLosesItsTextAtTwoCellsAndTheMiniKeepsTheShift() {
        MainActivity a = HospitalsMatrixTest.open(1, "ar", 0);
        String today = a.key(a.today());
        java.util.List<int[]> l = new java.util.ArrayList<int[]>();
        l.add(new int[]{0, 0, 0, 0});
        a.db().putRaw("d_" + today, ShiftStore.encode(l));
        a.hidsC = null;
        a.render();

        View row = draw(a, R.layout.widget_l, NARROW, WIDE);
        android.widget.TextView info = row.findViewById(R.id.w_info0);
        assertTrue("the row layout's text column collapses at two cells wide: " + info.getWidth() + "px",
                info.getWidth() <= a.dp(2));
        assertTrue("and it drops its whole text",
                info.getLayout() != null && info.getLayout().getEllipsisCount(0) > 0);

        View mini = draw(a, R.layout.widget_xs, NARROW, WIDE);
        android.widget.TextView code = mini.findViewById(R.id.w_code0);
        android.widget.TextView minfo = mini.findViewById(R.id.w_info0);
        assertTrue("the mini still prints the shift code whole",
                code.getWidth() > a.dp(5) && code.getLayout() != null && code.getLayout().getEllipsisCount(0) == 0);
        assertTrue("and the times beside it", minfo.getWidth() > a.dp(40));
    }
}
