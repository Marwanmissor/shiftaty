package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The window is edge to edge: the app draws under the status bar, the gesture bar and the display
 * cutout, and pads its own content by the insets it is given. This dispatches real insets into the
 * content view and checks where the title, the scrolling column and the floating tab bar end up.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class InsetsTest {

    static final int STATUS = 72;      // 24dp at xxhdpi, a normal status bar
    static final int GESTURE = 72;     // 24dp, the gesture handle
    static final int BUTTONS = 144;    // 48dp, three button navigation

    static void dispatch(MainActivity a, int top, int ime, int bottom, int left, int right) {
        WindowInsets in = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.statusBars(), Insets.of(left, top, right, 0))
                .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, bottom))
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, ime))
                .build();
        a.fl.dispatchApplyWindowInsets(in);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
    }

    static int tabBottom(MainActivity a) {
        return ((FrameLayout.LayoutParams) a.tabBar.getLayoutParams()).bottomMargin;
    }

    static int columnBottom(MainActivity a) {
        return ((FrameLayout.LayoutParams) a.sv.getLayoutParams()).bottomMargin;
    }

    /**
     * The tab bar floats over the page instead of sitting under it as a section of its own: the column runs to the
     * bottom of the window, and the page carries the room the capsule takes so the last card comes to rest above it.
     * A sub-page keeps the same floating bar rather than hiding it.
     */
    @Test public void theBarFloatsOverEveryPage() {
        MainActivity a = ShotTest.open("ar-rEG", 1);
        ShotTest.seed(a);
        dispatch(a, STATUS, 0, GESTURE, 0, 0);
        assertEquals("the column runs to the bottom of the window", GESTURE, columnBottom(a));
        assertEquals("and the page carries the room the capsule takes", a.barSpace() + a.barGap(), a.root.getPaddingBottom());

        a.openSettings();
        assertEquals("a sub-page keeps the floating bar", View.VISIBLE, a.tabBar.getVisibility());
        assertEquals("and it lights the section the page belongs to", MainActivity.TAB_TOOLS, a.tabBar.sel);
        assertEquals("its column still runs to the bottom", GESTURE, columnBottom(a));
        assertEquals("with the same room under its last card", a.barSpace() + a.barGap(), a.root.getPaddingBottom());

        a.handleBack();
        assertEquals("and a tab comes back to the same place", GESTURE, columnBottom(a));
    }

    @Test public void insetsShapeTheScreen() {
        MainActivity a = ShotTest.open("ar-rEG", 1);
        ShotTest.seed(a);
        dispatch(a, STATUS, 0, GESTURE, 0, 0);

        // the room for the status bar is the scrolling column's top margin now: as padding inside it, the content
        // scrolled up over the clock (his videos of build 83)
        assertEquals("title clears the status bar", STATUS, a.sv.getLayoutParams() instanceof android.widget.FrameLayout.LayoutParams
                ? ((android.widget.FrameLayout.LayoutParams) a.sv.getLayoutParams()).topMargin : -1);
        assertEquals("and the page keeps its own small inset", a.dp(8), a.root.getPaddingTop());
        // Replaced rule: "every bar stands 14dp above the gesture handle". The looks table gives each look a bar
        // mode, and only the floating tray stands off the edge; the docked and transparent bars run to it (work
        // order 90, section 4), so the stand-off is the mode's answer and this test asks for it.
        assertEquals("tab bar sits above the gesture handle", GESTURE + standOff(a), tabBottom(a));
        assertEquals("the scrolling column runs to the bottom of the window", GESTURE, columnBottom(a));

        // three button navigation is taller: everything must move up by the difference
        dispatch(a, STATUS, 0, BUTTONS, 0, 0);
        assertEquals(BUTTONS + standOff(a), tabBottom(a));
        assertEquals(BUTTONS, columnBottom(a));

        // a cutout in landscape pushes the content in from the sides
        dispatch(a, STATUS, 0, GESTURE, 60, 60);
        // the side padding is the theme's own gutter now that a theme carries its dimensions, so the cutout has to
        // add exactly its 60 on top of whatever that theme's gutter is
        assertEquals(a.dp(UiKit.M.gutter) + 60, a.root.getPaddingLeft());
        assertEquals(a.dp(UiKit.M.gutter) + 60, a.root.getPaddingRight());

        // the keyboard lifts the bar instead of covering it
        dispatch(a, STATUS, 900, GESTURE, 0, 0);
        assertEquals(900 + standOff(a), tabBottom(a));

        dispatch(a, STATUS, 0, GESTURE, 0, 0);
        assertEquals(GESTURE + standOff(a), tabBottom(a));
    }

    /** What this look's bar mode stands off the bottom edge by: the floating tray 14dp, the full-width bars nothing. */
    static int standOff(MainActivity a) {
        return UiKit.skin() != null && UiKit.skin().spec.nav == LayoutSpec.NavBarMode.FLOATING_FLAT ? a.dp(14) : 0;
    }

    /**
     * The bar keeps an edge on each side: it is not the full width of the glass, so the page shows past both its
     * ends and it reads as one thing lying over the screen (his note, 27 December: «اعمل حواف البار الي تحت»).
     */
    @Test public void theBarKeepsAnEdgeOnEachSide() {
        MainActivity a = ShotTest.open("ar-rEG", 1);
        ShotTest.seed(a);
        dispatch(a, STATUS, 0, GESTURE, 0, 0);
        int screen = a.getResources().getDisplayMetrics().widthPixels;
        android.widget.FrameLayout.LayoutParams tl =
                (android.widget.FrameLayout.LayoutParams) a.tabBar.getLayoutParams();
        // Replaced rule: "the bar always keeps an edge on each side". That is the floating tray's shape; a look whose
        // table row asks for DOCKED or TRANSPARENT draws the bar the full width of the screen (work order 90, 4).
        boolean floating = UiKit.skin() != null && UiKit.skin().spec.nav == LayoutSpec.NavBarMode.FLOATING_FLAT;
        assertEquals("the bar is the width its mode gives it",
                floating ? Math.min(a.dp(340), screen - a.dp(56))
                        : android.view.ViewGroup.LayoutParams.MATCH_PARENT, tl.width);
        assertTrue("and it is narrower than the glass, " + tl.width + " of " + screen, tl.width <= screen - a.dp(56));
        assertTrue("so there is an edge on each side, " + tl.width + " of " + screen, screen - tl.width >= a.dp(40));
    }

    @Test public void everyTabClearsTheBars() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = ShotTest.open(loc, 1);
            ShotTest.seed(a);
            ShotTest.workToday(a);
            for (int t = 0; t < 4; t++) {
                a.tab = t;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                dispatch(a, STATUS, 0, GESTURE, 0, 0);
                assertEquals("tab " + t + " keeps the title clear", STATUS,
                        ((android.widget.FrameLayout.LayoutParams) a.sv.getLayoutParams()).topMargin);
                assertEquals("tab " + t + " keeps the bar clear", GESTURE + standOff(a), tabBottom(a));
                ShotTest.shot(a, "insets-tab" + t + "-" + lang + "-light");
            }
        }
    }

    /** The day dialog is its own floating window: the system keeps it inside the safe area. */
    @Test public void dayDialogOverInsetScreen() throws Exception {
        for (int th : new int[]{0, 1}) {
            String mode = th == 1 ? "light" : "dark";
            MainActivity a = ShotTest.open("ar-rEG", th);
            ShotTest.seed(a);
            dispatch(a, STATUS, 0, GESTURE, 0, 0);
            Calendar d = (Calendar) a.today().clone();
            d.add(Calendar.DAY_OF_MONTH, -2);
            a.dayDialog(d);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
            android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            View screen = a.getWindow().getDecorView();
            int w = screen.getWidth() > 0 ? screen.getWidth() : 1080;
            int h = screen.getHeight() > 0 ? screen.getHeight() : 2200;
            screen.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            screen.layout(0, 0, w, h);
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            screen.draw(c);
            c.drawColor(0x88000000);
            View dv = dl.getWindow().getDecorView();
            int dw = (int) (w * 0.92);
            dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
            int dh = dv.getMeasuredHeight();
            dv.layout(0, 0, dw, dh);
            c.save();
            c.translate((w - dw) / 2f, (h - dh) / 2f);
            dv.draw(c);
            c.restore();
            FileOutputStream o = new FileOutputStream(new File(ShotTest.outDir(), "insets-daydialog-" + mode + ".png"));
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT insets-daydialog-" + mode + " dialogH=" + dh);
        }
    }
}
