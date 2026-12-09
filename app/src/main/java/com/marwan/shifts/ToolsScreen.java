package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tab 4: everything else, as a grid of glass tiles with plain line icons. */
class ToolsScreen extends Screen {
    ToolsScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        root.addView(header(Loc.s(R.string.s280), Loc.s(R.string.k83),
                iconBtnGlyph(Glyphs.GEAR, Loc.s(R.string.k76), v -> a.openSettings())));
        int delay = 0;
        root.addView(sectionLabel(Loc.s(R.string.s281)));
        delay = row(root, delay, tile(Glyphs.CYCLE,Loc.s(R.string.k84),Loc.s(R.string.k85), UiKit.ACC, () -> a.qk.patternDialog()),
                  tile(Glyphs.COPY,Loc.s(R.string.k86),Loc.s(R.string.k87), UiKit.ACC, () -> a.ex.copyDialog()));
        delay = row(root, delay, tile(Glyphs.COMPARE,Loc.s(R.string.k88),Loc.s(R.string.k89), UiKit.ACC, () -> a.ex.compareDialog()),
                  tile(Glyphs.SWAP,Loc.s(R.string.k90),Loc.s(R.string.k91), UiKit.ACC, () -> a.ex.swapsDialog()));
        root.addView(sectionLabel(Loc.s(R.string.s282)));
        delay = row(root, delay, tile(Glyphs.WALLET,Loc.s(R.string.k92),Loc.s(R.string.k93), UiKit.ACC, () -> a.ex.earningsDialog()),
                  tile(Glyphs.UMBRELLA,Loc.s(R.string.k94),Loc.s(R.string.k95), UiKit.ACC, () -> a.ex.leaveDialog()));
        root.addView(sectionLabel(Loc.s(R.string.s283)));
        delay = row(root, delay, tile(Glyphs.DOC,Loc.s(R.string.k96),Loc.s(R.string.k97), UiKit.ACC, () -> a.ex.reportPdf()),
                  tile(Glyphs.PHONE,Loc.s(R.string.k98),Loc.s(R.string.k99), UiKit.ACC, () -> a.ex.storyDialog()));
        delay = row(root, delay, tile(Glyphs.SHARE,Loc.s(R.string.k100),Loc.s(R.string.k101), UiKit.ACC, () -> a.exportDialog()),
                  tile(Glyphs.CALENDAR,Loc.s(R.string.ics_title),Loc.s(R.string.ics_sub), UiKit.ACC, () -> a.ex.icsExport()));
        delay = row(root, delay, tile(Glyphs.QR,Loc.s(R.string.sh_tile),Loc.s(R.string.sh_tile_sub), UiKit.ACC, () -> new ShareApp(a).open()),
                  tile(Glyphs.GEAR,Loc.s(R.string.k76),Loc.s(R.string.sb_tile_sub), UiKit.ACC, () -> a.openSettings()));
        root.addView(sectionLabel(Loc.s(R.string.s284)));
        row(root, delay, tile(Glyphs.SAVE,Loc.s(R.string.k102),Loc.s(R.string.k103), UiKit.ACC, () -> a.backup()),
                  tile(Glyphs.PALETTE,Loc.s(R.string.k104),Loc.s(R.string.k105), UiKit.ACC, () -> a.ex.themeDialog()));
    }

    int row(LinearLayout root, int delay, View l, View r) {
        LinearLayout row = new LinearLayout(a);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -1, 1), p2 = new LinearLayout.LayoutParams(0, -1, 1);
        p1.setMargins(dp(4), dp(4), dp(4), dp(4)); p2.setMargins(dp(4), dp(4), dp(4), dp(4));
        row.addView(l, p1); row.addView(r, p2);
        root.addView(row);
        if (a.curAnim) { Glass.enter(l, delay); Glass.enter(r, delay + 55); }
        return delay + 110;
    }

    /** One tool: a calm tinted square holding a single line icon, a title and a one-line hint. */
    View tile(int glyph, String title, String sub, int color, final Runnable run) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        // the sheet's tool is a flat card with a hairline, not a floating pane
        t.setBackground(UiKit.M.flat ? a.box(UiKit.CARD, MainActivity.LINE, UiKit.M.radius)
                                     : Glass.surface(26, color, 0.55f));
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        // start, not centre: the sheet puts the icon and the title on the reading edge in both languages
        t.setGravity(Gravity.START);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(MainActivity.al(UiKit.M.flat ? 0x1E : (MainActivity.LIGHT ? 0x14 : 0x1F), color));
        g.setCornerRadius(dp(UiKit.M.flat ? UiKit.M.radiusSmall : 14));
        g.setStroke(dp(1), MainActivity.al(UiKit.M.flat ? 0x59 : 0x40, color));
        box.setBackground(g);
        Glyphs.Icon ic = new Glyphs.Icon(a, glyph, MainActivity.LIGHT ? a.txtOn(color) : color);
        android.widget.FrameLayout.LayoutParams il = new android.widget.FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER);
        box.addView(ic, il);
        t.addView(box, new LinearLayout.LayoutParams(dp(46), dp(46)));
        TextView ti = a.tv(title, UiKit.T_BODY, MainActivity.TXT, true);
        ti.setPadding(0, dp(12), 0, 0);
        t.addView(ti);
        TextView su = a.tv(sub, UiKit.T_MICRO, MainActivity.MUTED, false);
        su.setPadding(0, dp(2), 0, 0);
        t.addView(su);
        t.setOnClickListener(v -> run.run());
        t.setContentDescription(title + Loc.s(R.string.s17) + sub);
        a.pressFx(t);
        return t;
    }
}
