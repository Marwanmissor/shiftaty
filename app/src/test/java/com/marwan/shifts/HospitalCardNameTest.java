package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.res.Configuration;
import android.os.Looper;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The calendar's hospital card keeps the whole name at the largest font.
 *
 * His finding of 27 December, measured on 33fcd0f: the card read «المستشفى الجوي» and «التخصصي» was gone, with blank
 * card where the word should be. No ellipsis, because the name view allows one line and the layout had broken the name
 * into two: the second line fell outside the view and was clipped away.
 *
 * A hospital name is never cut, not even with an ellipsis: he reads which hospital a day belongs to from this card.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HospitalCardNameTest {

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
    }

    private MainActivity open(String locale) {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = ShotTest.open(locale, UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        Configuration cfg = new Configuration(a.getResources().getConfiguration());
        cfg.fontScale = 1.3f;
        a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
        return a;
    }

    @Test public void theWholeHospitalNameDrawsOnTheCalendarCard() {
        for (String locale : new String[]{"ar-rEG", "en"}) check(locale);
    }

    private void check(String locale) {
        MainActivity a = open(locale);
        a.tab = 1;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        View root = a.getWindow().getDecorView();
        int w = root.getWidth() > 0 ? root.getWidth() : 1080, h = root.getHeight() > 0 ? root.getHeight() : 2200;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        List<TextView> tvs = new ArrayList<>();
        collect(root, tvs);
        List<String> names = new ArrayList<>();
        List<String> registered = new ArrayList<>();
        for (int hid : a.records()) {
            names.add(a.displayName(hid));
            if (!a.hospName(hid).equals(a.displayName(hid))) registered.add(a.hospName(hid));
        }
        int checked = 0;
        List<String> cut = new ArrayList<>();
        List<String> longName = new ArrayList<>();
        for (TextView t : tvs) {
            if (t.getVisibility() != View.VISIBLE || t.getHeight() <= 0) continue;
            String s = String.valueOf(t.getText());
            if (registered.contains(s)) longName.add(s);
            if (!names.contains(s)) continue;
            checked++;
            // the card around this name: everything else it draws has to sit inside its own view too, or the view
            // that follows it in the card (the progress track) is drawn over the words. The English attended line lost
            // «roster» that way on the frame of 27 December: its second line was outside the line's own height
            View card = t;
            for (int up = 0; up < 3 && card.getParent() instanceof View; up++) card = (View) card.getParent();
            List<TextView> inCard = new ArrayList<>();
            collect(card, inCard);
            for (TextView cv : inCard) {
                if (cv.getVisibility() != View.VISIBLE || cv.getHeight() <= 0) continue;
                Layout cl = cv.getLayout();
                if (cl == null || cl.getLineCount() == 0) continue;
                if (cl.getLineBottom(cl.getLineCount() - 1) > cv.getHeight() + 1)
                    cut.add("in the card: \"" + cv.getText() + "\" needs " + cl.getLineBottom(cl.getLineCount() - 1)
                            + " in " + cv.getHeight() + " at " + Math.round(cv.getTextSize()) + "px, lines="
                            + cl.getLineCount() + " maxLines=" + cv.getMaxLines());
            }
            Layout l = t.getLayout();
            if (l == null) continue;
            if (l.getLineBottom(l.getLineCount() - 1) > t.getHeight() + 1)
                cut.add("\"" + s + "\" needs " + l.getLineBottom(l.getLineCount() - 1) + " in " + t.getHeight()
                        + " at " + Math.round(t.getTextSize()) + "px, lines=" + l.getLineCount()
                        + " maxLines=" + t.getMaxLines() + " w=" + t.getWidth());
        }
        // a line can also lose words without any ellipsis and without overflowing its view: the layout simply stops at
        // the width it was given. The English attended line lost «roster» that way on the frame of 27 December, so the
        // check reads the layout's last character, not only its height
        List<String> dropped = new ArrayList<>();
        for (TextView t : tvs) {
            if (t.getVisibility() != View.VISIBLE || t.getHeight() <= 0) continue;
            String s = String.valueOf(t.getText());
            Layout l = t.getLayout();
            if (l == null || s.length() == 0 || l.getLineCount() == 0) continue;
            if (l.getLineEnd(l.getLineCount() - 1) < s.length())
                dropped.add("\"" + s + "\" stops at " + l.getLineEnd(l.getLineCount() - 1) + " of " + s.length()
                        + " at " + Math.round(t.getTextSize()) + "px");
        }
        TestClock.real();
        assertTrue(locale + ": text dropped on the calendar: " + dropped, dropped.isEmpty());
        assertTrue(locale + ": no hospital card name was drawn on the calendar at all", checked > 0);
        assertTrue(locale + ": the calendar draws the registered name, not the name Today draws: " + longName,
                longName.isEmpty());
        assertTrue(locale + ": a hospital name is cut on the calendar card: " + cut, cut.isEmpty());
    }
}
