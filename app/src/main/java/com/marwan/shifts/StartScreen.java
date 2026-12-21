package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The page a fresh install opens on. One headline, one supporting line, one action, and a workplace card that holds
 * the slot for his first hospital and says plainly that a second one can be added later: he works at two, so the
 * page must not read as if one is the end of it.
 *
 * The action is the only way in, and it goes to the same add the rest of the app uses (MainActivity.addHospital), so
 * the name, the colour and the monthly target are asked for in one place and the 12 / 18 / 24 unit is part of that
 * same step rather than a setting he has to find later.
 */
class StartScreen extends Screen {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    StartScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        root.addView(head());
        // the group from the headline to the action sits in the middle of what the head leaves, so the empty space
        // reads as air above and below it. When the content is taller than the screen both weights collapse and the
        // page stays top-aligned and scrolls, which is what a small screen needs.
        root.addView(new View(a), new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(a.tv(Loc.s(R.string.start_headline), UiKit.T_DISPLAY, sk().txt, true), top(dp(4)));
        TextView sub = a.tv(Loc.s(R.string.start_sub), UiKit.T_BODY, sk().muted, false);
        sub.setPadding(0, dp(8), 0, 0);
        root.addView(sub);
        root.addView(workplaces(), top(dp(20)));
        // the action follows the card: pinned to the bottom of an otherwise empty screen it read as a missing block
        TextView foot = a.tv(Loc.s(R.string.start_foot), UiKit.T_MICRO, sk().muted, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(18), 0, dp(10));
        root.addView(foot);
        root.addView(primary());
        View filler = new View(a);
        root.addView(filler, new LinearLayout.LayoutParams(-1, 0, 1));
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

    /** The workplace card: the first hospital's slot, and the honest line that a second one can follow. */
    LinearLayout workplaces() {
        LinearLayout card = a.card(0);
        LinearLayout eyebrow = new LinearLayout(a);
        eyebrow.setGravity(Gravity.CENTER_VERTICAL);
        eyebrow.addView(a.tv(Loc.s(R.string.start_places), UiKit.T_MICRO, sk().muted, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(eyebrow);

        LinearLayout slot = new LinearLayout(a);
        slot.setGravity(Gravity.CENTER_VERTICAL);
        slot.setPadding(dp(10), dp(12), dp(10), dp(12));
        slot.setBackground(Glass.faint(16));
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(MainActivity.al(0x1E, sk().cyan));
        g.setCornerRadius(dp(12));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, Glyphs.BUILDING, sk().cyan),
                new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(38), dp(38));
        bl.setMarginEnd(dp(10));
        slot.addView(box, bl);
        LinearLayout text = new LinearLayout(a);
        text.setOrientation(LinearLayout.VERTICAL);
        text.addView(a.tv(Loc.s(R.string.start_first), UiKit.T_BODY, sk().txt, true));
        text.addView(a.tv(Loc.s(R.string.start_first_sub), UiKit.T_MICRO, sk().muted, false));
        slot.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        // no bare plus on the far side of the row: the boxed mark at its start already reads as "add", and two
        // plus marks in one row made the row look like two different actions
        slot.setOnClickListener(v -> a.addHospital());
        a.pressFx(slot);
        slot.setContentDescription(Loc.s(R.string.start_cta));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(12);
        card.addView(slot, sl);
        Hit.fatFinger(a, slot, 48);

        // a second hospital is part of the design, not an afterthought: the line is a real control, and it opens
        // the same add the first slot does
        TextView later = a.tv("+ " + Loc.s(R.string.start_add_later), UiKit.T_MICRO, sk().cyan, false);
        later.setPadding(dp(12), dp(10), dp(12), dp(10));
        later.setOnClickListener(v -> a.addHospital());
        a.pressFx(later);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2);
        ll.topMargin = dp(6);
        card.addView(later, ll);
        Hit.fatFinger(a, card, 48);
        return card;
    }

    /** The one action: it says what it will ask for, so nothing on the next step is a surprise. */
    TextView primary() {
        TextView b = a.tv(Loc.s(R.string.start_cta) + (Loc.en ? "  \u2192" : "  \u2190"),
                UiKit.T_BODY, UiKit.inkOnSolid(UiKit.solid(sk().cyan)), true);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(52));
        b.setBackground(Glass.accent(18, sk().cyan));
        b.setContentDescription(Loc.s(R.string.start_cta));
        b.setOnClickListener(v -> a.addHospital());
        a.pressFx(b);
        return b;
    }

    LinearLayout.LayoutParams top(int px) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = px;
        return p;
    }
}
