package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Temporary: the set the owner decides on. Not part of the deliverable. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StageSetTest {

    static File out() { File d = new File("/tmp/set"); d.mkdirs(); return d; }

    @Test public void theSet() throws Exception {
        for (int th : new int[]{1, 0}) {
            String mode = th == 1 ? "light" : "dark";
            MainActivity a = ShotTest.open("ar-rEG", th, true);
            ShotTest.seed(a);
            ShotTest.seedTargets(a);
            a.tab = 0; ShotTest.shot(a, "set-today-ar-" + mode);
            a.tab = 1; ShotTest.shot(a, "set-calendar-ar-" + mode);
            a.tab = 2; ShotTest.shot(a, "set-stats-ar-" + mode);
            a.openSettings();
            a.settings.page = 1;
            ShotTest.shot(a, "set-roster-ar-" + mode);
        }
        MainActivity a = ShotTest.open("ar-rEG", 1, true);
        ShotTest.seed(a);
        ShotTest.seedTargets(a);
        RosterPaint.Model m = RosterPaint.of(a);
        System.out.println("LOCEN=" + Loc.en + " N11=" + DataLayer.unitNum(11) + " T15=" + DataLayer.unitNum(15));
        Bitmap b = Bitmap.createBitmap(1684, 1190, Bitmap.Config.ARGB_8888);
        RosterPaint.page(new Canvas(b), 1684, 1190, m, true);
        FileOutputStream o = new FileOutputStream(new File(out(), "set-export-card.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();

        Bitmap logo = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(logo);
        lc.drawColor(Color.WHITE);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.rgb(20, 90, 160)); lc.drawCircle(60, 40, 34, p);
        p.setColor(Color.WHITE); p.setTextSize(34); lc.drawText("H", 46, 54, p);
        List<TeamStore.Staff> staff = new ArrayList<>();
        staff.add(new TeamStore.Staff(1, 1, "سارة", "تمريض", 12, true, 0));
        staff.add(new TeamStore.Staff(2, 1, "منى", "تمريض", 12, true, 1));
        staff.add(new TeamStore.Staff(3, 1, "هدى", "تمريض", 12, true, 2));
        Map<Long, Map<String, Set<String>>> month = new HashMap<>();
        Map<String, Set<String>> one = new HashMap<>();
        Set<String> d = new HashSet<>(); d.add("D");
        Set<String> n = new HashSet<>(); n.add("N");
        Set<String> x = new HashSet<>(); x.add("X");
        one.put(TeamExport.dateOf("202612", 3), d);
        one.put(TeamExport.dateOf("202612", 4), n);
        one.put(TeamExport.dateOf("202612", 5), x);
        month.put(1L, one);
        FileOutputStream o2 = new FileOutputStream(new File(out(), "set-team.png"));
        TeamExport.writePng(o2, "فريق التمريض", "202612", staff, month, logo);
        o2.close();
    }
}
