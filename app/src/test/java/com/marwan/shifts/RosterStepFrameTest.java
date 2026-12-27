package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.Calendar;

/**
 * The roster step at the largest font, with days picked: the selection bar, the hint line and the Back / Skip / Next
 * row, each in its own space. This is the state he was in when he circled the two bars riding on each other.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi", fontScale = 1.3f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterStepFrameTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private static void scrollTo(View v, View target) {
        if (!(v instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) v;
        for (int i = 0; i < g.getChildCount(); i++) {
            View ch = g.getChildAt(i);
            if (ch == target) { v.scrollTo(0, Math.max(0, ch.getTop() - 40)); return; }
            scrollTo(ch, target);
        }
    }

    private static boolean holds(View v, String prefix) {
        if (v instanceof TextView && String.valueOf(((TextView) v).getText()).startsWith(prefix)) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (holds(g.getChildAt(i), prefix)) return true;
        }
        return false;
    }

    @Test public void theRosterStepWithABarAndAFooter() throws Exception {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 2)
                .putInt(SetupScreen.K_HID, 0).commit();
        a.hidsC = null;
        a.selMode = true;
        a.selected.clear();
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 4; i++) { a.selected.add(a.key(c)); c.add(Calendar.DAY_OF_MONTH, 2); }
        a.render();
        idle();
        View d = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        d.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        d.layout(0, 0, w, h);
        idle();
        // bring the bottom of the page - the bar, the hint and the footer - into the frame
        View page = a.root.getChildAt(0);
        View footer = null;
        if (page instanceof ViewGroup) {
            ViewGroup pg = (ViewGroup) page;
            for (int i = 0; i < pg.getChildCount(); i++)
                if (holds(pg.getChildAt(i), Loc.s(R.string.setup_next))) footer = pg.getChildAt(i);
        }
        // to the end of the page, so the bar, the hint and the whole footer are in the frame together
        a.sv.scrollTo(0, 100000);
        idle();
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        d.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(dir, "roster-step-bars-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("ROSTERFRAME " + w + "x" + h + " scrollY=" + a.sv.getScrollY());
    }
}
