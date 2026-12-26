package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Three candidate chip and button shapes, each drawn from the app's own controls: a row of chips, a filled action, an
 * outlined action, and the shift chip from Today. Same page, same theme, same sizes - only the corner changes, so what
 * he judges is the shape and nothing else.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ChipShapeFramesTest {

    static File dir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    /** control corner, chip corner, and the name of the candidate. */
    static final int[][] CANDIDATES = {{16, 12}, {12, 10}, {6, 6}};
    static final String[] NAME = {"A-squircle-16-12", "B-tight-12-10", "C-square-6-6"};

    static TextView label(MainActivity a, String text, int ink, boolean bold) {
        TextView t = a.tv(text, 14, ink, bold);
        t.setGravity(Gravity.CENTER);
        t.setPadding(a.dp(11), a.dp(6), a.dp(11), a.dp(6));
        return t;
    }

    @Test public void threeCandidates() throws Exception {
        for (int i = 0; i < CANDIDATES.length; i++) {
            Ctrl.RADIUS_CTL = CANDIDATES[i][0];
            Ctrl.RADIUS_CHIP = CANDIDATES[i][1];
            MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
            ShotTest.seed(a);
            UiKit sk = null;
            LinearLayout page = new LinearLayout(a);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setBackgroundColor(a.skin().bg);
            page.setPadding(a.dp(16), a.dp(16), a.dp(16), a.dp(16));

            // the chips: three, one selected
            LinearLayout chips = new LinearLayout(a);
            chips.setGravity(Gravity.CENTER);
            String[] words = {"النهاردة", "بكرة", "الروستر"};
            for (int c = 0; c < words.length; c++) {
                TextView chip = label(a, words[c],
                        c == 0 ? UiKit.inkOnSolid(UiKit.solid(a.skin().acc)) : a.skin().txt, c == 0);
                chip.setBackground(Ctrl.pillBg(a.skin().acc, c == 0));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                if (c > 0) lp.setMarginStart(a.dp(8));
                chips.addView(chip, lp);
            }
            page.addView(chips, new LinearLayout.LayoutParams(-1, -2));

            // a filled action
            TextView filled = label(a, "احفظ التغييرات", Ctrl.primaryInk(a.skin().acc), true);
            filled.setBackground(Ctrl.primary(a.skin().acc));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
            flp.topMargin = a.dp(18);
            page.addView(filled, flp);

            // an outlined action, drawn with the outline language so the outline is the shape's own
            // an outlined action: the same corner, a hairline edge instead of a fill
            TextView out = label(a, "غيّر الاسم", UiKit.solid(a.skin().acc), true);
            android.graphics.drawable.GradientDrawable og = new android.graphics.drawable.GradientDrawable();
            og.setColor(0);
            og.setCornerRadius((float) a.dp(Ctrl.radius()));
            og.setStroke(Math.max(1, a.dp(2)), UiKit.solid(a.skin().acc));
            out.setBackground(og);
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-1, -2);
            olp.topMargin = a.dp(12);
            page.addView(out, olp);

            // the shift chip from Today
            TextView shift = label(a, "شيفت النهاردة", UiKit.inkOnSolid(UiKit.solid(a.skin().acc)), true);
            // drawn at the candidate's own corner: Glass.solidBox floors every radius at SOFT_RADIUS (20dp), which is
            // why a chip asked for 6 came out a capsule in the app
            android.graphics.drawable.GradientDrawable sg = new android.graphics.drawable.GradientDrawable();
            sg.setColor(UiKit.solid(a.skin().acc));
            sg.setCornerRadius((float) a.dp(Ctrl.chipRadius()));
            shift.setBackground(sg);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
            slp.topMargin = a.dp(18);
            slp.gravity = Gravity.CENTER;
            page.addView(shift, slp);

            int w = Math.round(411 * a.getResources().getDisplayMetrics().density);
            page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            page.layout(0, 0, w, page.getMeasuredHeight());
            Bitmap b = Bitmap.createBitmap(w, page.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
            page.draw(new Canvas(b));
            FileOutputStream o = new FileOutputStream(new File(dir(), "chips-" + NAME[i] + ".png"));
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("CHIPS " + NAME[i] + " " + w + "x" + page.getMeasuredHeight());
        }
        Ctrl.RADIUS_CTL = -1;
        Ctrl.RADIUS_CHIP = -1;
    }
}
