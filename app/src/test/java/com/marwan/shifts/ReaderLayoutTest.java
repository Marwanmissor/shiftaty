package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The readers fill the screen they are given (the beta4 work order, item 7).
 *
 * The adhkar list was drawn at a fixed height inside a full-screen window, so the book sat in a band with empty space
 * under it on a tall phone; the Quran's page always took what was left. The window also carries the system bars'
 * insets, so the first line and the page arrows are not under the status bar or the gesture bar.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ReaderLayoutTest {

    private static MainActivity open() {
        Sync.OFF = true;
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static ListView listIn(View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                ListView l = listIn(((ViewGroup) v).getChildAt(i));
                if (l != null) return l;
            }
        return null;
    }

    @Test public void theAzkarListTakesWhatIsLeftOfTheScreen() {
        MainActivity a = open();
        AzkarReader.loadNow(a.getAssets());
        LinearLayout box = new AzkarReader(a).build();
        ListView list = listIn(box);
        assertNotNull("the reader has its list", list);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) list.getLayoutParams();
        assertEquals("the list is given no fixed height", 0, lp.height);
        assertEquals("and takes the room that is left", 1f, lp.weight, 1e-6);
    }

    @Test public void theFullScreenWindowKeepsTheContentClearOfTheBars() {
        MainActivity a = open();
        LinearLayout page = a.dialogBox();
        page.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
        assertNotNull("the window is built", (Object) a.fullScreen(page));
        int before = page.getPaddingTop();
        android.graphics.Insets bars = android.graphics.Insets.of(0, 100, 0, 40);
        android.view.WindowInsets insets = new android.view.WindowInsets.Builder()
                .setInsets(android.view.WindowInsets.Type.systemBars(), bars).build();
        page.dispatchApplyWindowInsets(insets);
        assertEquals("the status bar's height is added to the page's own padding", before + 100, page.getPaddingTop());
        assertEquals("and so is the gesture bar's", a.dp(10) + 40, page.getPaddingBottom());
        assertEquals("the page keeps its own side padding", a.dp(14), page.getPaddingLeft());
    }
}
