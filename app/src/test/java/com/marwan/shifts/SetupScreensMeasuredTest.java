package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/**
 * The four first-run screens, measured rather than reasoned about.
 *
 * They are the first thing a new phone meets, and he has never seen them on a clean install. The page states its own
 * height and its body takes the height of what is in it, but the steps page inside that body is still added with
 * height 0 and weight 1, which in a body that wraps its content has no space to share: the risk is a step that comes
 * out with nothing in it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SetupScreensMeasuredTest {

    private MainActivity a;

    @Before public void fresh() { RosterDb.reset(); }

    static void texts(View v, List<TextView> out) {
        if (v instanceof TextView && ((TextView) v).getVisibility() == View.VISIBLE
                && ((TextView) v).getText() != null && ((TextView) v).getText().length() > 0) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    /** A step that comes out empty is a blank screen in front of a man who has just installed the app. */
    @Test public void everyStepDrawsItsOwnContent() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 0).commit();
        a.hidsC = null;
        List<String> bad = new ArrayList<>();
        for (int step = 0; step < 4; step++) {
            a.sp.edit().putInt(SetupScreen.K_STEP, step).commit();
            a.render();
            View root = a.getWindow().getDecorView();
            root.measure(View.MeasureSpec.makeMeasureSpec(a.getResources().getDisplayMetrics().widthPixels, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(a.getResources().getDisplayMetrics().heightPixels, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
            List<TextView> t = new ArrayList<>();
            texts(root, t);
            assertTrue("step " + step + " says something", t.size() > 0);
            // and it is this step on the screen, not another one or the app behind it
            String own = step == 1 ? Loc.s(R.string.setup_hosp_title)
                    : step == 2 ? Loc.s(R.string.setup_roster_title)
                    : step == 3 ? Loc.s(R.string.setup_settings_title) : null;
            if (own != null) {
                boolean found = false;
                for (TextView v : t) if (own.contentEquals(v.getText())) found = true;
                assertTrue("step " + step + " is the screen it says it is: «" + own + "»", found);
            }
            int drawn = 0;
            for (TextView v : t) {
                if (v.getWidth() > 0 && v.getHeight() > 0) drawn++;
                else bad.add("step " + step + ": «" + v.getText() + "» measured " + v.getWidth() + "x" + v.getHeight());
            }
            assertTrue("step " + step + " draws its own words, not empty boxes: " + bad, drawn >= t.size() - 1);
            bad.addAll(HospitalsMatrixTest.problems(root, "step " + step));
        }
        assertEquals("nothing collapsed and nothing cut: " + bad, 0, bad.size());
    }

    /** The same four screens on a small phone: the words still have a height, even when the page has to scroll. */
    @Test public void everyStepStillDrawsOnASmallPhone() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 0).commit();
        a.hidsC = null;
        List<String> bad = new ArrayList<>();
        int w = a.dp(360), h = a.dp(640);
        for (int step = 0; step < 4; step++) {
            a.sp.edit().putInt(SetupScreen.K_STEP, step).commit();
            a.render();
            View root = a.getWindow().getDecorView();
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            List<TextView> t = new ArrayList<>();
            texts(root, t);
            assertTrue("step " + step + " says something", t.size() > 0);
            for (TextView v : t)
                if (v.getHeight() == 0) bad.add("step " + step + ": «" + v.getText() + "» has no height at 360x640");
        }
        assertEquals("nothing collapses on a small phone: " + bad, 0, bad.size());
    }
}
