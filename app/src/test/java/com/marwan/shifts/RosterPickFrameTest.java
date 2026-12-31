package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** The delete sheet as a picture: three hospitals, one box ticked and one left alone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterPickFrameTest {

    private static View rowFor(View v, String name) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            if (g.getChildCount() == 2 && g.getChildAt(0) instanceof UiKit.TickBox) return g;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = rowFor(g.getChildAt(i), name);
                if (hit != null) return hit;
            }
        }
        if (v instanceof TextView && name.contentEquals(((TextView) v).getText())) {
            View p = (View) v.getParent();
            while (p != null && !p.isClickable()) p = p.getParent() instanceof View ? (View) p.getParent() : null;
            return p;
        }
        return null;
    }

    @Test public void theSheetWithOneBoxTicked() throws Exception {
        TestClock.pin(TestClock.MID_MONTH);
        MainActivity a = ShotTest.open("ar-rEG", 0, true);
        ShotTest.seed(a);
        a.sp.edit().putString("hrs0", "2").putString("hrs1", "2").putString("hrs2", "2")
                .putInt("roster", 2).commit();
        a.hidsC = null;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        a.confirmDeleteRoster(2);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        View decor = dlg.getWindow().getDecorView();
        View row = rowFor(decor, a.hospName(1));
        row.performClick();                                  // one box ticked, the other two left alone
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        // the screen he came from, so the sheet is seen on the roster it is about
        int sw = a.getResources().getDisplayMetrics().widthPixels;
        int sh = a.getResources().getDisplayMetrics().heightPixels;
        View screen = a.getWindow().getDecorView();
        screen.measure(View.MeasureSpec.makeMeasureSpec(sw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(sh, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, sw, sh);
        Bitmap out = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        screen.draw(c);
        Paint dim = new Paint();
        dim.setColor(0xB3000000);                            // the dim behind a sheet
        c.drawRect(0, 0, sw, sh, dim);
        int sheetW = a.dialogWidth(0.94f);
        decor.measure(View.MeasureSpec.makeMeasureSpec(sheetW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        int sheetH = Math.min(decor.getMeasuredHeight(), sh - 2 * a.dp(14));
        c.save();
        c.translate((sw - sheetW) / 2f, sh - sheetH - a.dp(14));
        decor.draw(c);
        c.restore();

        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "roster-pick-ar.png"));
        out.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("PICKFRAME " + sw + "x" + sh + " sheet=" + sheetW + "x" + sheetH
                + " dir=" + decor.getLayoutDirection());
        List<View> rows = new ArrayList<>();
        for (int h = 0; h < 3; h++) { View rr = rowFor(decor, a.hospName(h)); if (rr != null) rows.add(rr); }
        for (View r : rows) {
            ViewGroup g = (ViewGroup) r;
            StringBuilder sb = new StringBuilder("ROW w=" + r.getWidth() + " h=" + r.getHeight());
            for (int i = 0; i < g.getChildCount(); i++) {
                View ch = g.getChildAt(i);
                sb.append(" | ").append(i).append(" [").append(ch.getLeft()).append(',').append(ch.getRight()).append(']');
                if (ch instanceof TextView) sb.append(" \"").append(((TextView) ch).getText()).append('"');
            }
            System.out.println(sb);
        }
        // one real assertion, and the one the picture exists to prove: a box for each hospital the sheet offers, and
        // exactly one of them ticked - the one he tapped. Counted on the sheet's own tree, because a row found by its
        // name can come from the screen behind the sheet and then the check cannot fail (his decision, 1 January)
        List<UiKit.TickBox> boxes = new ArrayList<>();
        tickBoxes(decor, boxes);
        assertEquals("a box for every hospital the sheet offers", 3, boxes.size());
        int on = 0;
        for (UiKit.TickBox b : boxes) if (b.on) on++;
        assertEquals("exactly one box is ticked: the row he tapped", 1, on);
        TestClock.real();
    }

    private static void tickBoxes(View v, List<UiKit.TickBox> out) {
        if (v instanceof UiKit.TickBox) { out.add((UiKit.TickBox) v); return; }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) tickBoxes(g.getChildAt(i), out);
        }
    }
}
