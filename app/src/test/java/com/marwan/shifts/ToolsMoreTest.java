package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Six tools first, the rest behind «المزيد»: nothing removed, the second half one tap away. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ToolsMoreTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    private List<String> tools() {
        a.tab = 3;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<String> t = new ArrayList<>();
        texts(a.getWindow().getDecorView(), t);
        return t;
    }

    @Test public void theSecondHalfWaitsBehindMore() {
        List<String> before = tools();
        assertTrue("the first six are there", before.contains(Loc.s(R.string.k84)));
        assertTrue("and the way to the rest says so", before.contains(Loc.s(R.string.tools_more)));
        assertFalse("the Quran tool is not on the first page: " + before, before.contains(Loc.s(R.string.tools_quran)));
        ((ToolsScreen) a.screens[3]).more = true;
        List<String> after = tools();
        assertTrue("one tap and it is there", after.contains(Loc.s(R.string.tools_quran)));
        assertTrue("with the tasbih", after.contains(Loc.s(R.string.tools_tasbih)));
    }
}
