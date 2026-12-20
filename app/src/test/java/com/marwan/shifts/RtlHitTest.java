package com.marwan.shifts;

import android.graphics.Rect;
import android.view.View;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The 48dp areas around two neighbours, in a right-to-left row. The split used to assume child 0 was the left one,
 * so in Arabic it cut the two rectangles the wrong way round: the right-hand control's area landed on the left side
 * and a tap just beside either control reached neither. The split follows the centres now.
 *
 * This drives Hit.split, which is the line that was wrong: the areas are built from the children's own bounds, and
 * a row laid out right to left gives child 0 the larger left edge.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RtlHitTest {

    @Test public void theAreasOfARightToLeftRowMeetInTheMiddle() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout row = new LinearLayout(a);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(a.dp(20), 0, a.dp(20), 0);
        View first = new View(a), second = new View(a);
        row.addView(first, new LinearLayout.LayoutParams(a.dp(24), a.dp(40)));
        row.addView(second, new LinearLayout.LayoutParams(a.dp(24), a.dp(40)));
        row.measure(View.MeasureSpec.makeMeasureSpec(a.dp(300), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(48), View.MeasureSpec.EXACTLY));
        row.layout(0, 0, a.dp(300), a.dp(48));
        assertTrue("the row really is right to left: child 0 sits on the right", first.getLeft() > second.getLeft());

        List<View> targets = new ArrayList<>();
        targets.add(first); targets.add(second);
        int want = a.dp(48);
        List<Rect> areas = new ArrayList<>();
        for (View c : targets) {
            int cx = (c.getLeft() + c.getRight()) / 2, cy = (c.getTop() + c.getBottom()) / 2;
            areas.add(new Rect(cx - want / 2, cy - want / 2, cx + want / 2, cy + want / 2));
        }
        Hit.split(targets, areas);

        int mid = ((first.getLeft() + first.getRight()) / 2 + (second.getLeft() + second.getRight()) / 2) / 2;
        Rect right = areas.get(0), left = areas.get(1);
        assertTrue("the right-hand control keeps the right of the middle", right.left >= mid);
        assertTrue("the left-hand control keeps the left of it", left.right <= mid);
        assertTrue("and neither rectangle came out inverted", right.left < right.right && left.left < left.right);
    }
}
