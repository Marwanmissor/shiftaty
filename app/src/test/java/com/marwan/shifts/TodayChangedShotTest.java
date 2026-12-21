package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;

/** Today with the last-seven-days line on it, so the line can be read where it sits. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodayChangedShotTest {

    @Test public void theLineOnToday() throws Exception {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", MainActivity.THEME_LIGHT, false);
        a.sp.edit().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        for (int back = 1; back <= 5; back++) {
            Calendar d = (Calendar) a.today().clone();
            d.add(Calendar.DAY_OF_MONTH, -back);
            String k = a.key(d);
            a.sp.edit().remove("d_" + k).remove("r_" + k).commit();
            List<int[]> l = a.shiftsOn(k);
            a.putShift(k, l, 0, 0);
            if (back <= 2) for (int i = 0; i < l.size(); i++) {
                int[] x = l.get(i);
                if (x[0] == 0) l.set(i, new int[]{0, 0, ShiftStore.ST_LEAVE, -1, 0});
            }
            a.saveShifts(k, l);
        }
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "today-changed-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT today-changed-ar " + w + "x" + h);
    }
}
