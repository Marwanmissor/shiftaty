package com.marwan.shifts;

import android.view.View;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertTrue;

/** A row of chips measures each chip by what it needs, not by the height the row happens to be given. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class FlowRowTest {

    @Test public void aChipKeepsItsOwnHeightWhateverTheRowIsGiven() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        FlowRow row = new FlowRow(a, 8);
        TextView chip = new TextView(a);
        chip.setText("مستشفى صيدناوي");
        chip.setTextSize(28);
        chip.setPadding(0, 30, 0, 30);
        row.addView(chip);
        row.measure(View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(40, View.MeasureSpec.EXACTLY));
        assertTrue("the chip is taller than the row own height: " + chip.getMeasuredHeight(),
                chip.getMeasuredHeight() > 40);
    }
}
