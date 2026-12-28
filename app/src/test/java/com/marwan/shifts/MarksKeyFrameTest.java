package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The month's key row, as it stands and as a wrapping row, drawn for the eye before anything is built.
 *
 * The key is six entries in one line that neither wraps nor scrolls. At his font size the line runs past the edge and
 * the last entry is the one cut off, so the frame shows the same six entries in a FlowRow that puts a whole entry on
 * the next line instead of half of one past the edge.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MarksKeyFrameTest {

    @Test @Config(fontScale = 1.3f) public void theKeyRowNowAndWrapping() throws Exception {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(0xFFFFFFFF);
        page.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));

        // the row as it was: one line that neither wrapped nor scrolled
        page.addView(caption(a, "قبل - سطر واحد (خط ١.٣)"));
        LinearLayout before = new LinearLayout(a);
        before.setGravity(Gravity.CENTER);
        for (int i = 0; i < UiKit.ST_MARK.length; i++) before.addView(entry(a, UiKit.ST_MARK[i].trim() + " " + UiKit.ST_NAME[i], UiKit.ST_COL[i]));
        before.addView(entry(a, UiKit.ST_ON_MARK + " " + Loc.s(R.string.lead_on_time), 0xFF4DB38A));
        page.addView(before);

        page.addView(caption(a, "بعد - بيلف على سطرين (خط ١.٣)"));
        page.addView(new CalendarScreen(a).marksKey());

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        int w = 1080;
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        page.layout(0, 0, w, page.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(w, page.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFFFFFF);
        page.draw(new Canvas(b));
        File dir = new File(System.getProperty("shots.dir", "/tmp/shots"));
        dir.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(dir, "b3-marks-key.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT b3-marks-key " + w + "x" + page.getMeasuredHeight());
    }

    private static TextView caption(MainActivity a, String s) {
        TextView t = a.tv(s, 12, 0xFF8A8F98, false);
        t.setGravity(Gravity.START);
        t.setPadding(0, a.dp(14), 0, a.dp(6));
        return t;
    }

    private static TextView entry(MainActivity a, String s, int color) {
        TextView t = a.tv(s, 10, color, false);
        t.setPadding(a.dp(4), a.dp(8), a.dp(4), 0);
        return t;
    }
}
