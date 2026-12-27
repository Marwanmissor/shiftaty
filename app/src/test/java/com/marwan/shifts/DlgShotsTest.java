package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

/**
 * Renders the two dialogs that changed tonight, in both languages, so they can be looked at without a phone.
 * The render suites cannot run on this machine, so these pictures are the visual proof for these blocks.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DlgShotsTest {

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    /** The dialog whose message carries this text, newest first: other dialogs open on start as well. */
    static AlertDialog find(String needle) {
        java.util.List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) {
            android.app.Dialog d = all.get(i);
            if (!(d instanceof AlertDialog)) continue;
            if (carries(d.getWindow().getDecorView(), needle)) return (AlertDialog) d;
        }
        return null;
    }

    /** True when any text in this view, or in anything inside it, carries the needle. */
    static boolean carries(android.view.View v, String needle) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (carries(g.getChildAt(i), needle)) return true;
        }
        return false;
    }

    static void shotDialog(AlertDialog d, String name) throws Exception { shotDialog(d, name, false); }

    /** A sheet that fills the window: measured at the window's width instead of at what its content asks for. */
    static void shotDialog(AlertDialog d, String name, boolean fullWidth) throws Exception {
        assertNotNull("a dialog was shown: " + name, d);
        View v = d.getWindow().getDecorView();
        int w = 1080, h = 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, fullWidth ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int vw = Math.max(1, v.getMeasuredWidth()), vh = Math.max(1, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + vw + "x" + vh);
    }

    void run(String lang) throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().putString("lang", lang)
                .putString(RosterDb.K_CORRUPT_PATH, "/data/user/0/com.marwan.shifts/databases/roster-corrupt-20261220-024512.db")
                .putLong(RosterDb.K_CORRUPT_AT, 1766200000000L).apply();
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shotDialog(find("roster-corrupt"), "corrupt-" + lang);
        RosterDb.clearCorruption(b);

        // the restore message: the same strings the restore builds, through the same builder
        MainActivity c = Robolectric.buildActivity(MainActivity.class).setup().get();
        java.util.List<String> adjusted = new java.util.ArrayList<>();
        adjusted.add("hr2: 40 -> " + DataLayer.MAX_IDS);
        adjusted.add("htu_1: 20 -> 12");
        String msg = Loc.s(R.string.s99) + "\n\n" + Loc.s(R.string.s291)
                + "\n" + ExportLayer.adjustmentLines(adjusted);
        new Dlg.Builder(c).setMessage(msg).setPositiveButton(Loc.s(R.string.s23), null).show();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shotDialog(find(Loc.s(R.string.s292).substring(0, 6)), "restore-" + lang);
    }

    @Test public void arabic() throws Exception { run("ar"); }
    @Test public void english() throws Exception { run("en"); }
}
