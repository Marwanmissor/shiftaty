package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The tools page ends with the gap the floating bar needs.
 *
 * The bar floats over the page, and the tools page ended on its last card: the card's bottom sat under the bar and
 * could not be tapped or read. The today screen already left this gap; the tools page did not.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ToolsFootTest {

    @Test public void thePageEndsWithRoomForTheBar() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        ToolsScreen t = new ToolsScreen(a);
        t.build(root);

        ViewGroup.LayoutParams lp = root.getChildAt(root.getChildCount() - 1).getLayoutParams();
        assertEquals("the last child is the gap under the bar", a.barSpace() + a.dp(12), lp.height);
        assertTrue("and it is a real gap", lp.height > a.barSpace());
    }
}
