package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/**
 * The small line under a hospital's figures: no field-name prefix in front of it, and it never repeats the headline
 * above it. Both were in the frame of 27 December and he read them as a defect.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HospitalLineCopyTest {

    private void collect(View v, List<String> out) {
        if (v instanceof TextView) out.add(String.valueOf(((TextView) v).getText()));
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
    }

    private List<String> screen(String lang) throws Exception {
        MainActivity a = ShotTest.open(lang, 1, true);
        ShotTest.seed(a);
        a.tab = 0;
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        List<String> out = new ArrayList<>();
        collect(a.getWindow().getDecorView(), out);
        return out;
    }

    @Test public void englishHasNoPrefixAndDoesNotRepeatTheHeadline() throws Exception {
        List<String> texts = screen("en");
        for (String t : texts) {
            assertFalse("a field-name prefix in front of the line: «" + t + "»", t.startsWith("schedule"));
            assertFalse("the separator with nothing in front of it: «" + t + "»", t.startsWith("· "));
        }
        assertTrue("the empty hospital says what it has: " + texts, texts.contains("Nothing counted yet"));
        assertTrue("and its headline is still there", texts.contains("No shifts in the roster yet"));
    }

    @Test public void arabicHasNoPrefix() throws Exception {
        List<String> texts = screen("ar");
        for (String t : texts) {
            assertFalse("a field-name prefix in front of the line: «" + t + "»", t.startsWith("جدول"));
        }
    }
}
