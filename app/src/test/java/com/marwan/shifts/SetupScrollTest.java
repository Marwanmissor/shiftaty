package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Insets;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

/**
 * His video of the hospital step: standing on a field, he scrolls, and the whole page goes blank - not clipped, not
 * half off, empty, with only the scroll indicator left on the glass.
 *
 * The page is the first child of the column, and the column's first child is what the app drifts down and fades out
 * as it scrolls, because on every other screen that first child is the big title. On the first run it is the whole
 * form, so a scroll of 130dp faded the entire page to nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SetupScrollTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private void layout(View v, int w, int h) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
    }

    private void fit(MainActivity a) {
        layout(a.getWindow().getDecorView(), a.getResources().getDisplayMetrics().widthPixels,
                a.getResources().getDisplayMetrics().heightPixels);
        idle();
    }

    /** The keyboard, as the system delivers it: the ime inset at the bottom, over the system bars. */
    private void keyboard(MainActivity a, int h) {
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, a.dp(30), 0, a.dp(24)))
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, h))
                .build();
        a.fl.dispatchApplyWindowInsets(ins);
        fit(a);
    }

    private MainActivity openAtHospitalStep() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 1).commit();
        a.hidsC = null;
        a.render();
        idle();
        fit(a);
        return a;
    }

    private static View page(MainActivity a) { return a.root.getChildAt(0); }

    private static EditText arabicField(View v) {
        if (v instanceof EditText && "الاسم بالعربي".contentEquals(String.valueOf(((EditText) v).getHint())))
            return (EditText) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                EditText e = arabicField(g.getChildAt(i));
                if (e != null) return e;
            }
        }
        return null;
    }

    private static int yIn(View v, View stop) {
        int y = 0;
        View p = v;
        while (p != null && p != stop) { y += p.getTop(); p = p.getParent() instanceof View ? (View) p.getParent() : null; }
        return y;
    }

    /** Scrolling the hospital step with the keyboard up never takes the form off the glass. */
    @Test public void theFormStaysOnTheGlassWhileScrollingWithTheKeyboardUp() {
        MainActivity a = openAtHospitalStep();
        assertNotNull("the hospital step is on the page", arabicField(page(a)));
        keyboard(a, a.dp(300));
        assertEquals("the page is not faded", 1f, page(a).getAlpha(), 0.001f);
        assertEquals("and not pushed down", 0f, page(a).getTranslationY(), 0.001f);
        a.driftFor(a.dp(200));
        assertEquals("scrolling does not fade the form", 1f, page(a).getAlpha(), 0.001f);
        assertEquals("nor push it down the glass", 0f, page(a).getTranslationY(), 0.001f);
        a.sv.scrollTo(0, 0);
        idle();
        EditText ar = arabicField(page(a));
        assertNotNull("the Arabic field is still there", ar);
        int top = yIn(ar, a.sv), bottom = top + ar.getHeight();
        assertTrue("the field is inside the glass at the top: " + top + ".." + bottom + " of " + a.sv.getHeight(),
                top >= 0 && bottom <= a.sv.getHeight());
        a.sv.scrollTo(0, 100000);
        idle();
        View pageNow = page(a);
        assertTrue("the page is taller than nothing", pageNow.getHeight() > 0);
        assertEquals("still not faded at the bottom", 1f, pageNow.getAlpha(), 0.001f);
        View last = ((ViewGroup) pageNow).getChildAt(((ViewGroup) pageNow).getChildCount() - 1);
        assertTrue("the last row of the page comes to rest on the glass: " + last.getBottom() + " vs "
                + (a.sv.getScrollY() + a.sv.getHeight()),
                last.getBottom() <= a.sv.getScrollY() + a.sv.getHeight());
    }

    /** The title still drifts and fades on the screens it was made for, so the fix does not take that away. */
    @Test public void theBigTitleStillDriftsOnTheTabs() {
        MainActivity a = openAtHospitalStep();
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, false).commit();
        a.render();
        idle();
        fit(a);
        a.driftFor(a.dp(200));
        View head = a.root.getChildAt(0);
        assertTrue("the header faded as it scrolled: " + head.getAlpha(), head.getAlpha() < 1f);
        assertTrue("and drifted down", head.getTranslationY() > 0f);
    }
}
