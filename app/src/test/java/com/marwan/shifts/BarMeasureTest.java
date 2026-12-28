package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BarMeasureTest {
    @Test public void measure() throws Exception {
        MainActivity a = ShotTest.openLook("ar", 2, 0);
        ShotTest.seed(a);
        a.tab = MainActivity.TAB_STATS;
        a.render();
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        Glass.TabBar bar = TabBarModesTest.findBar(d);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) bar.getLayoutParams();
        System.out.println("MEASURE frame h=" + d.getHeight() + " bar top=" + bar.getTop() + " bar bottom=" + bar.getBottom()
                + " bar h=" + bar.getHeight() + " lp.h=" + lp.height + " lp.bottomMargin=" + lp.bottomMargin
                + " insetBottom=" + a.insetBottom + " rootBottomPad=" + (a.root == null ? -1 : a.root.getPaddingBottom())
                + " barSpace=" + a.barSpace());
        // the labels inside the bar
        // the bar draws its labels in onDraw, so measure what it needs: the label size and the icon
        System.out.println("MEASURE labelSize=" + bar.labelSize() + " navHeight dp=" + UiKit.skin().spec.navHeight
                + " navIcon dp=" + UiKit.skin().spec.navIcon);
    }
}
