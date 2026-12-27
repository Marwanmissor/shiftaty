package com.marwan.shifts;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The second first-run page: what the first three steps are, numbered, before he starts. The page he asked to see
 * beside the direct one, not instead of it.
 *
 * What it does differently from the mockup it came from: the step he is on is filled with the accent and tinted, the
 * two ahead are outlined, so one leads; each step is a verb and two or three words, not a sentence; the three discs
 * are joined by one thread that runs disc to disc; and the one action carries the accent rather than sitting pale on a
 * dark ground. The block is centred in the page the way the direct page is.
 */
class StepsScreen extends Screen {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    StepsScreen(MainActivity a) { super(a); }

    /** What the one button does. The first run points it at its next screen; on its own page it adds a hospital. */
    Runnable onStart;

    @Override void build(LinearLayout root) {
        root.addView(head());
        // one container takes the height the head leaves and centres what is in it, so the block sits in the middle
        // of the page instead of ending three quarters down with a void under it
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        // the eyebrow, the headline and the line under it all start on the reading edge, so the block reads as one
        // column in both languages instead of a centred headline between two right-aligned lines
        TextView eyebrow = a.tv(Loc.s(R.string.steps_eyebrow), UiKit.T_MICRO, sk().cyan, true);
        edge(eyebrow);
        eyebrow.setPadding(0, dp(4), 0, 0);
        body.addView(eyebrow);
        TextView head = a.tv(Loc.s(R.string.steps_headline), UiKit.T_DISPLAY, sk().txt, true);
        edge(head);
        body.addView(head, top(dp(8)));
        TextView sub = a.tv(Loc.s(R.string.steps_sub), UiKit.T_BODY, sk().muted, false);
        edge(sub);
        sub.setPadding(0, dp(8), 0, 0);
        Loc.direction(sub);
        body.addView(sub);

        // the rows size to their content and the thread is drawn behind them, from the first disc's centre to the
        // last one's: a fixed row height held the thread together at the default scale and broke the page at any
        // larger one, where the second line of each step spilled into the row below it
        Column steps = new Column();
        steps.setTag("steps");
        steps.setOrientation(LinearLayout.VERTICAL);
        steps.addView(step(1, R.string.steps_one, R.string.steps_one_sub, true, steps.discs));
        steps.addView(step(2, R.string.steps_two, R.string.steps_two_sub, false, steps.discs));
        steps.addView(step(3, R.string.steps_three, R.string.steps_three_sub, false, steps.discs));
        // the fourth step is the alerts screen, and it is not optional: a flow that lists three and then shows four
        // told him the count was wrong before he had typed anything
        steps.addView(step(4, R.string.steps_four, R.string.steps_four_sub, false, steps.discs));
        body.addView(steps, top(dp(22)));

        TextView foot = a.tv(Loc.s(R.string.steps_foot), UiKit.T_MICRO, sk().muted, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(18), 0, dp(10));
        body.addView(foot);
        body.addView(primary());
    }

    /** The app's own mark and name on the reading edge, the language pill on the other. */
    LinearLayout head() {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout mark = new LinearLayout(a);
        mark.setGravity(Gravity.CENTER_VERTICAL);
        // no mark beside the name: the wordmark alone is cleaner than an icon that is not right, and the icon he
        // sees on his home screen is a different question from the one at the top of a page
        TextView name = a.tv(Loc.s(R.string.app_name), UiKit.T_TITLE, sk().txt, true);
        name.setPadding(dp(8), 0, 0, 0);
        mark.addView(name);
        row.addView(mark, new LinearLayout.LayoutParams(0, -2, 1));
        TextView lang = a.tv(Loc.en ? "العربية" : "English", UiKit.T_MICRO, sk().muted, true);
        lang.setGravity(Gravity.CENTER);
        lang.setPadding(dp(12), dp(8), dp(12), dp(8));
        lang.setBackground(Glass.surface(14, sk().cyan, 0.35f));
        lang.setContentDescription(Loc.s(R.string.st_row_look));
        lang.setOnClickListener(v -> a.switchLang(Loc.en ? "ar" : "en"));
        a.pressFx(lang);
        Hit.fatFinger(a, row, 48);
        row.addView(lang);
        return row;
    }

    /**
     * One step: a numbered disc, a verb and a few words. The row is as tall as its words, so a larger text scale
     * makes it taller rather than spilling into the next step, and the disc sits in the middle of whatever height
     * that turns out to be. The thread between the discs is drawn behind the rows by {@link Thread}.
     */
    LinearLayout step(int n, int label, int subId, boolean here, java.util.List<View> discs) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // the disc goes on the reading edge in both languages: the column above is laid out by the activity, and a
        // row built here takes its direction from its own view rather than inheriting one
        Loc.applyDirection(row);
        row.setPadding(dp(10), dp(9), dp(10), dp(9));
        row.setMinimumHeight(dp(52));
        // only the step he is on is tinted: three tinted cards read as a settings list, one does not
        if (here) row.setBackground(Glass.surface(16, sk().cyan, 0.55f));

        FrameLayout disc = new FrameLayout(a);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        // an unfilled disc takes the page's own colour, not a hole: the thread runs behind it and must not show
        // through the ring and across the digit
        d.setColor(here ? UiKit.solid(sk().cyan) : sk().bg);
        if (!here) d.setStroke(dp(2), sk().line);
        disc.setBackground(d);
        TextView num = a.tv(MainActivity.ar(n), UiKit.T_SMALL,
                here ? UiKit.inkOnSolid(UiKit.solid(sk().cyan)) : sk().muted, true);
        UiKit.centreInk(num);
        disc.addView(num, new FrameLayout.LayoutParams(-1, -1));
        row.addView(disc, new LinearLayout.LayoutParams(dp(30), dp(30)));
        discs.add(disc);

        LinearLayout text = new LinearLayout(a);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.setMarginStart(dp(12));
        TextView title = a.tv(Loc.s(label), UiKit.T_BODY, sk().txt, here);
        text.addView(title);
        TextView sub = a.tv(Loc.s(subId), UiKit.T_MICRO, sk().muted, false);
        sub.setPadding(0, dp(2), 0, 0);
        Loc.direction(sub);
        text.addView(sub);
        row.addView(text, tp);
        return row;
    }

    /**
     * The three rows, and the thread behind them: one line from the bottom of the first disc to the top of the last.
     * It reads the discs' own positions when it draws, so it meets each disc wherever a larger text scale puts it.
     */
    class Column extends LinearLayout {
        final java.util.List<View> discs = new java.util.ArrayList<>();
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        Column() {
            super(a);
            setWillNotDraw(false);
            // the thread sits on a page gradient whose two ends are far apart in luminance, and a rule-coloured line
            // had no contrast against the warmer end: measured 27 December, the line read 214,222,232 against a
            // background of 218,221,230 in the Arabic column - the same colour twice. A third of the ink colour keeps
            // it separated from both ends without becoming a second border
            paint.setColor(UiKit.al(0x80, sk().txt));
            paint.setStrokeWidth(dp(2));
        }

        @Override protected void onDraw(android.graphics.Canvas c) {
            if (discs.size() < 2) return;
            View first = discs.get(0);
            View last = discs.get(discs.size() - 1);
            float x = xIn(first) + first.getWidth() / 2f;
            c.drawLine(x, yIn(first) + first.getHeight(), x, yIn(last), paint);
        }

        private float xIn(View v) {
            float x = v.getLeft();
            android.view.ViewParent p = v.getParent();
            while (p instanceof View && p != this) { x += ((View) p).getLeft(); p = p.getParent(); }
            return x;
        }

        private float yIn(View v) {
            float y = v.getTop();
            android.view.ViewParent p = v.getParent();
            while (p instanceof View && p != this) { y += ((View) p).getTop(); p = p.getParent(); }
            return y;
        }
    }

    /** The one action, in the accent, heavier than anything else on the page. */
    TextView primary() {
        TextView b = a.tv(Loc.s(R.string.steps_cta) + (Loc.en ? "  \u2192" : "  \u2190"),
                UiKit.T_BODY, UiKit.inkOnSolid(UiKit.solid(sk().cyan)), true);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(52));
        b.setBackground(Glass.accent(18, sk().cyan));
        b.setContentDescription(Loc.s(R.string.steps_cta));
        b.setOnClickListener(v -> { if (onStart != null) onStart.run(); else a.addHospital(); });
        a.pressFx(b);
        return b;
    }

    /** A line that starts on the reading edge: gravity alone left the Arabic headline centred between two right-aligned lines. */
    void edge(TextView v) {
        v.setGravity((Loc.rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        Loc.applyTextDirection(v);
        v.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
    }

    LinearLayout.LayoutParams top(int px) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = px;
        return p;
    }
}
