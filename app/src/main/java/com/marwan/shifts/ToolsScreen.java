package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tab 4: every tool in the app, in four groups, in the layout the theme gives a list. */
class ToolsScreen extends Screen {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    ToolsScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        root.addView(header(Loc.s(R.string.s280), Loc.s(R.string.k83),
                iconBtnGlyph(Glyphs.GEAR, Loc.s(R.string.k76), v -> a.openSettings())));
        delay = 0;
        // Every tool is on the page, in four groups by what he came for. The page used to hide half of them behind
        // «المزيد», and to list again what Today and the gear already open: the Quran, the adhkar and the tasbih are on
        // Today, the settings are the gear above, and the copy of his data is the card at the foot of this page.
        group(root, R.string.tools_g_roster,
                new Tool(Glyphs.CYCLE, R.string.k84, R.string.k85, () -> a.qk.patternDialog()),
                new Tool(Glyphs.COPY, R.string.k86, R.string.k87, () -> a.ex.copyDialog()),
                new Tool(Glyphs.COMPARE, R.string.k88, R.string.k89, () -> a.ex.compareDialog()),
                new Tool(Glyphs.SWAP, R.string.k90, R.string.k91, () -> a.ex.swapsDialog()));
        group(root, R.string.tools_g_money,
                new Tool(Glyphs.WALLET, R.string.k92, R.string.k93, () -> a.ex.earningsDialog()),
                new Tool(Glyphs.UMBRELLA, R.string.k94, R.string.k95, () -> a.ex.leaveDialog()),
                new Tool(Glyphs.CHECK, R.string.review_title, R.string.review_tile_sub, () -> a.monthReview()));
        group(root, R.string.tools_g_share,
                new Tool(Glyphs.SHARE, R.string.k100, R.string.k101, () -> a.exportDialog()),
                new Tool(Glyphs.DOC, R.string.k96, R.string.k97, () -> a.ex.reportPdf()),
                new Tool(Glyphs.PHONE, R.string.k98, R.string.k99, () -> a.ex.storyDialog()));
        group(root, R.string.tools_g_app,
                new Tool(Glyphs.PALETTE, R.string.k104, R.string.k105, () -> a.openPage(SettingsScreen.PAGE_LOOK)),
                new Tool(Glyphs.DATABASE, R.string.check_title, R.string.check_tile_sub, () -> a.dataCheck()),
                new Tool(Glyphs.QR, R.string.sh_tile, R.string.sh_tile_sub, () -> new ShareApp(a).open()));
        root.addView(lastBackupCard());
        foot(root);
    }

    /**
     * The gap under the page. The floating bar sits over the last card, so the last card is short of the room the bar
     * takes: the same gap the today screen leaves, so the two pages end the same way.
     */
    void foot(LinearLayout root) {
        root.addView(new View(a), new LinearLayout.LayoutParams(-1, a.barSpace() + dp(12)));
    }

    private int delay;

    /** One tool: its icon, its name, the line under it, and what it opens. */
    static final class Tool {
        final int glyph; final String title, sub; final Runnable run;
        Tool(int glyph, int title, int sub, Runnable run) {
            this.glyph = glyph; this.title = Loc.s(title); this.sub = Loc.s(sub); this.run = run;
        }
    }

    /**
     * One group under its name, laid out the way the theme lays out a list: two tiles to a row on glass and emerald,
     * three small ones on sandstone, ruled lines on the printed page, one panel of rows on black, and a full-width
     * button each in high contrast. A tool is the same tool with the same words in all of them.
     */
    void group(LinearLayout root, int name, Tool... tools) {
        TextView head = a.label(Loc.s(name));
        head.setPadding(dp(6), dp(18), dp(6), dp(4));
        root.addView(head);
        int face = Face.now();
        boolean wide = a.getResources().getConfiguration().fontScale >= 1.3f;
        if (face == Face.INK || face == Face.AMOLED) {
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            if (face == Face.AMOLED) {
                box.setBackground(a.box(sk().card, UiKit.guardBorderDp() > 0 ? sk().line : 0, sk().m.radius));
                box.setPadding(dp(12), 0, dp(12), 0);
            }
            for (int i = 0; i < tools.length; i++) {
                if (i > 0 || face == Face.INK) box.addView(line(i == 0));
                box.addView(rowTool(tools[i], face == Face.AMOLED), new LinearLayout.LayoutParams(-1, -2));
            }
            place(root, box);
            return;
        }
        if (face == Face.CONTRAST) {
            for (Tool t : tools) {
                View v = rowTool(t, false);
                v.setBackground(a.box(sk().card, sk().line, sk().m.radius));
                v.setPadding(dp(14), dp(10), dp(14), dp(10));
                place(root, v);
            }
            return;
        }
        int per = face == Face.SAND && !wide ? 3 : 2;
        for (int i = 0; i < tools.length; i += per) {
            LinearLayout row = new LinearLayout(a);
            int left = Math.min(per, tools.length - i);
            for (int q = i; q < i + left; q++) {
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
                p.setMargins(dp(4), dp(4), dp(4), dp(4));
                // a tile left alone on its row takes the row: it lies down instead of stretching an empty square
                row.addView(left == 1 ? flatTool(tools[q]) : tile(tools[q], face == Face.SAND), p);
            }
            // three short tiles and then one: the sandstone row keeps its own column width
            if (face == Face.SAND && left == 2) row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
            root.addView(row);
            if (a.curAnim) Glass.enter(row, delay);
            delay += MotionFx.STAGGER;
        }
    }

    private void place(LinearLayout root, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        root.addView(v, lp);
        if (a.curAnim) Glass.enter(v, delay);
        delay += MotionFx.STAGGER;
    }

    /** The rule between two lines of the list; the first one of a printed group is the heavier line under its name. */
    private View line(boolean heavy) {
        View v = new View(a);
        v.setBackgroundColor(heavy ? sk().txt : sk().line);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(heavy ? 2 : 1))));
        return v;
    }

    /** A tool as a line of a list: icon, name over its hint, and the chevron that says it opens. */
    private View rowTool(Tool t, boolean boxed) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(60));
        r.setPadding(dp(2), dp(9), dp(2), dp(9));
        r.addView(boxed ? iconBox(t.glyph, 38, 20) : new Glyphs.Icon(a, t.glyph, sk().acc),
                new LinearLayout.LayoutParams(dp(boxed ? 38 : 24), dp(boxed ? 38 : 24)));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(a.tv(t.title, UiKit.T_BODY, sk().txt, true));
        col.addView(a.tv(t.sub, UiKit.T_SMALL, sk().muted, false));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
        cp.setMarginStart(dp(12));
        r.addView(col, cp);
        r.addView(a.tv(Loc.en ? "\u203a" : "\u2039", UiKit.T_TITLE, sk().muted, false));
        return tap(r, t);
    }

    private View flatTool(Tool t) {
        View v = rowTool(t, true);
        v.setBackground(tileGround());
        v.setPadding(dp(14), dp(10), dp(14), dp(10));
        return v;
    }

    private android.graphics.drawable.Drawable tileGround() {
        return sk().m.flat ? a.box(sk().card, UiKit.guardBorderDp() > 0 ? sk().line : 0, sk().m.radius)
                : Glass.surface(sk().m.radius, sk().acc, 0.55f);
    }

    private View tap(View v, Tool t) {
        v.setOnClickListener(x -> t.run.run());
        v.setContentDescription(t.title + Loc.s(R.string.s17) + t.sub);
        a.pressFx(v);
        return v;
    }

    /** The foot of the page: when the last copy of the data was made, and the one action that makes another. */
    View lastBackupCard() {
        LinearLayout c = a.card(0);
        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(a.label(Loc.s(R.string.tools_last_backup)), new LinearLayout.LayoutParams(0, -2, 1));
        TextView go = a.tv(Loc.s(R.string.tools_backup_now), UiKit.T_MICRO,
                UiKit.inkOnSolid(UiKit.solid(sk().cyan)), true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(14), dp(7), dp(14), dp(7));
        go.setMinHeight(dp(48));
        go.setBackground(sk().m.flat ? a.box(UiKit.solid(sk().cyan), 0, Ctrl.CORNER) : Glass.accent(12, sk().cyan));
        go.setOnClickListener(v -> a.backup());
        a.pressFx(go);
        top.addView(go);
        c.addView(top);
        long last = a.lastBackupAt();
        TextView w = a.tv(last > 0 ? whenMs(last) : Loc.s(R.string.upd_never), UiKit.T_MICRO, sk().muted, false);
        w.setPadding(0, dp(6), 0, 0);
        c.addView(w);
        // a move the app did to his data says what it moved, once, and then stops saying it
        if (!a.sp.getBoolean("migShown", true)) {
            int days = a.sp.getInt("migDays", 0), notes = a.sp.getInt("migNotes", 0);
            if (days + notes > 0) {
                TextView mig = a.tv(Loc.f(R.string.mig_line, a.numLoc(days), a.numLoc(notes)), UiKit.T_MICRO, sk().muted, false);
                mig.setPadding(0, dp(4), 0, 0);
                c.addView(mig);
            }
            a.sp.edit().putBoolean("migShown", true).apply();
        }
        return c;
    }

    /** The tinted square an icon sits in. On emerald it is filled with the accent, which is that theme's own mark. */
    private View iconBox(int glyph, int size, int icon) {
        boolean solid = Face.now() == Face.EMERALD;
        int fill = UiKit.solid(sk().acc);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(solid ? fill : MainActivity.al(MainActivity.LIGHT ? 0x14 : 0x1F, sk().acc));
        g.setCornerRadius(dp(Math.round(size * 0.3f)));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, glyph, solid ? UiKit.inkOnSolid(fill) : MainActivity.LIGHT ? a.txtOn(sk().acc) : sk().acc),
                new android.widget.FrameLayout.LayoutParams(dp(icon), dp(icon), Gravity.CENTER));
        return box;
    }

    /** A tool as a tile. The small one is the sandstone tile: centred, its icon and its name, three to a row. */
    private View tile(Tool tool, boolean small) {
        LinearLayout t = new LinearLayout(a);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setBackground(tileGround());
        int pad = dp(small ? 8 : 14);
        t.setPadding(pad, dp(small ? 12 : 14), pad, dp(small ? 12 : 14));
        // start, not centre: the sheet puts the icon and the title on the reading edge in both languages
        t.setGravity(small ? Gravity.CENTER_HORIZONTAL : Gravity.START);
        int size = small ? 40 : 46;
        t.addView(iconBox(tool.glyph, size, small ? 22 : 26), new LinearLayout.LayoutParams(dp(size), dp(size)));
        TextView ti = a.tv(tool.title, small ? UiKit.T_SMALL : UiKit.T_BODY, sk().txt, true);
        ti.setPadding(0, dp(small ? 8 : 12), 0, 0);
        if (small) ti.setGravity(Gravity.CENTER);
        t.addView(ti);
        if (!small) {
            TextView su = a.tv(tool.sub, UiKit.T_MICRO, sk().muted, false);
            su.setPadding(0, dp(2), 0, 0);
            t.addView(su);
        }
        return tap(t, tool);
    }
}
