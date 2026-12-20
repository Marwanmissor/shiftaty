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
 * What it does differently from the mockup it came from: the step he is on is filled with the accent and the two
 * ahead of it are outlined, so one leads; each step is a verb and two or three words, not a sentence; and the one
 * action is the strongest thing on the page rather than a pale button on a dark ground. The accent is carried by the
 * eyebrow, the live step and the action, so the page reads as a welcome rather than a settings list.
 */
class StepsScreen extends Screen {
    StepsScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        root.addView(head());
        root.addView(new View(a), new LinearLayout.LayoutParams(-1, 0, 1));

        // the eyebrow, the headline and the line under it all start on the reading edge, so the block reads as one
        // column in both languages instead of a centred headline between two right-aligned lines
        TextView eyebrow = a.tv(Loc.s(R.string.steps_eyebrow), UiKit.T_MICRO, MainActivity.CYAN, true);
        edge(eyebrow);
        eyebrow.setPadding(0, dp(4), 0, 0);
        root.addView(eyebrow);
        TextView head = a.tv(Loc.s(R.string.steps_headline), UiKit.T_DISPLAY, MainActivity.TXT, true);
        edge(head);
        root.addView(head, top(dp(8)));
        TextView sub = a.tv(Loc.s(R.string.steps_sub), UiKit.T_BODY, MainActivity.MUTED, false);
        edge(sub);
        sub.setPadding(0, dp(8), 0, 0);
        Loc.direction(sub);
        root.addView(sub);

        LinearLayout steps = new LinearLayout(a);
        steps.setOrientation(LinearLayout.VERTICAL);
        steps.addView(step(1, R.string.steps_one, R.string.steps_one_sub, true));
        steps.addView(link());
        steps.addView(step(2, R.string.steps_two, R.string.steps_two_sub, false));
        steps.addView(link());
        steps.addView(step(3, R.string.steps_three, R.string.steps_three_sub, false));
        root.addView(steps, top(dp(22)));

        TextView foot = a.tv(Loc.s(R.string.steps_foot), UiKit.T_MICRO, MainActivity.MUTED, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(18), 0, dp(10));
        root.addView(foot);
        root.addView(primary());
        root.addView(new View(a), new LinearLayout.LayoutParams(-1, 0, 1));
    }

    /** The app's own mark and name on the reading edge, the language pill on the other. */
    LinearLayout head() {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout mark = new LinearLayout(a);
        mark.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(a);
        logo.setImageResource(R.mipmap.ic_launcher);
        mark.addView(logo, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView name = a.tv(Loc.s(R.string.app_name), UiKit.T_TITLE, MainActivity.TXT, true);
        name.setPadding(dp(8), 0, 0, 0);
        mark.addView(name);
        row.addView(mark, new LinearLayout.LayoutParams(0, -2, 1));
        TextView lang = a.tv(Loc.en ? "العربية" : "English", UiKit.T_MICRO, MainActivity.MUTED, true);
        lang.setGravity(Gravity.CENTER);
        lang.setPadding(dp(12), dp(8), dp(12), dp(8));
        lang.setBackground(Glass.surface(14, MainActivity.CYAN, 0.35f));
        lang.setContentDescription(Loc.s(R.string.st_row_look));
        lang.setOnClickListener(v -> a.switchLang(Loc.en ? "ar" : "en"));
        a.pressFx(lang);
        Hit.fatFinger(a, row, 48);
        row.addView(lang);
        return row;
    }

    /** One step: a numbered disc, a verb and a few words. The one he is on is filled and tinted. */
    LinearLayout step(int n, int label, int subId, boolean here) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // the disc goes on the reading edge in both languages: the column above is laid out by the activity, and a
        // row built here takes its direction from its own view rather than inheriting one
        row.setLayoutDirection(Loc.rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        // only the step he is on is tinted: three tinted cards read as a settings list, one does not
        if (here) row.setBackground(Glass.surface(16, MainActivity.CYAN, 0.55f));

        FrameLayout disc = new FrameLayout(a);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        if (here) d.setColor(UiKit.solid(MainActivity.CYAN));
        else d.setStroke(dp(2), UiKit.LINE);
        disc.setBackground(d);
        TextView num = a.tv(MainActivity.ar(n), UiKit.T_SMALL,
                here ? UiKit.inkOnSolid(UiKit.solid(MainActivity.CYAN)) : MainActivity.MUTED, true);
        num.setGravity(Gravity.CENTER);
        disc.addView(num, new FrameLayout.LayoutParams(-1, -1));
        row.addView(disc, new LinearLayout.LayoutParams(dp(30), dp(30)));

        LinearLayout text = new LinearLayout(a);
        text.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.setMarginStart(dp(12));
        TextView title = a.tv(Loc.s(label), UiKit.T_BODY, MainActivity.TXT, here);
        text.addView(title);
        TextView line = a.tv(Loc.s(subId), UiKit.T_MICRO, MainActivity.MUTED, false);
        line.setPadding(0, dp(2), 0, 0);
        Loc.direction(line);
        text.addView(line);
        row.addView(text, tp);
        return row;
    }

    /** The thread between two steps, under the discs rather than between the words. */
    View link() {
        View v = new View(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.LINE);
        g.setCornerRadius(dp(1));
        v.setBackground(g);
        v.setLayoutDirection(Loc.rtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(2), dp(14));
        p.setMarginStart(dp(24));
        v.setLayoutParams(p);
        return v;
    }

    /** The one action, in the accent, heavier than anything else on the page. */
    TextView primary() {
        TextView b = a.tv(Loc.s(R.string.steps_cta) + (Loc.en ? "  \u2192" : "  \u2190"),
                UiKit.T_BODY, UiKit.inkOnSolid(UiKit.solid(MainActivity.CYAN)), true);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(52));
        b.setBackground(Glass.accent(18, MainActivity.CYAN));
        b.setContentDescription(Loc.s(R.string.steps_cta));
        b.setOnClickListener(v -> a.addHospital());
        a.pressFx(b);
        return b;
    }

    /** A line that starts on the reading edge: gravity alone left the Arabic headline centred between two right-aligned lines. */
    void edge(TextView v) {
        v.setGravity((Loc.rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        v.setTextDirection(Loc.rtl ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
        v.setTextAlignment(View.TEXT_ALIGNMENT_GRAVITY);
    }

    LinearLayout.LayoutParams top(int px) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = px;
        return p;
    }
}
