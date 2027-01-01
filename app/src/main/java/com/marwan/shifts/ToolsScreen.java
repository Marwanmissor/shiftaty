package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tab 4: everything else, as a grid of glass tiles with plain line icons. */
class ToolsScreen extends Screen {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    ToolsScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        root.addView(header(Loc.s(R.string.s280), Loc.s(R.string.k83),
                iconBtnGlyph(Glyphs.GEAR, Loc.s(R.string.k76), v -> a.openSettings())));
        delay = 0;
        // the sheet's module grid: each pair of tools sits under its module's eyebrow, «CALC // 01», so the page
        // reads as numbered modules instead of one long list. Every tool that was here is still here, in its module.
        section(root, R.string.s281, 1, tile(Glyphs.CYCLE,Loc.s(R.string.k84),Loc.s(R.string.k85), sk().acc, () -> a.qk.patternDialog()),
                  tile(Glyphs.COPY,Loc.s(R.string.k86),Loc.s(R.string.k87), sk().acc, () -> a.ex.copyDialog()));
        section(root, R.string.tools_s2, 2, tile(Glyphs.COMPARE,Loc.s(R.string.k88),Loc.s(R.string.k89), sk().acc, () -> a.ex.compareDialog()),
                  tile(Glyphs.SWAP,Loc.s(R.string.k90),Loc.s(R.string.k91), sk().acc, () -> a.ex.swapsDialog()));
        section(root, R.string.s282, 3, tile(Glyphs.WALLET,Loc.s(R.string.k92),Loc.s(R.string.k93), sk().acc, () -> a.ex.earningsDialog()),
                  tile(Glyphs.UMBRELLA,Loc.s(R.string.k94),Loc.s(R.string.k95), sk().acc, () -> a.ex.leaveDialog()));
        // the page opens on the six tools he uses, and the rest wait behind «المزيد»: eleven modules in one scroll
        // buried the three he opens most. Nothing is removed; the second half is one tap away and says so.
        if (!more) {
            TextView m = a.pill(Loc.s(R.string.tools_more), sk().acc, false);
            m.setGravity(Gravity.CENTER);
            m.setOnClickListener(v -> { more = true; a.render(); });
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
            mlp.topMargin = dp(14);
            root.addView(m, mlp);
            root.addView(lastBackupCard());
            foot(root);
            return;
        }
        section(root, R.string.s283, 4, tile(Glyphs.DOC,Loc.s(R.string.k96),Loc.s(R.string.k97), sk().acc, () -> a.ex.reportPdf()),
                  tile(Glyphs.PHONE,Loc.s(R.string.k98),Loc.s(R.string.k99), sk().acc, () -> a.ex.storyDialog()),
                  tile(Glyphs.CHECK,Loc.s(R.string.review_title),Loc.s(R.string.review_tile_sub), sk().acc, () -> a.monthReview()),
                  tile(Glyphs.DATABASE,Loc.s(R.string.check_title),Loc.s(R.string.check_tile_sub), sk().acc, () -> a.dataCheck()));
        section(root, R.string.tools_s5, 5, tile(Glyphs.SHARE,Loc.s(R.string.k100),Loc.s(R.string.k101), sk().acc, () -> a.exportDialog()),
                  tile(Glyphs.CALENDAR,Loc.s(R.string.ics_title),Loc.s(R.string.ics_sub), sk().acc, () -> a.ex.icsExport()));
        // the QR and the settings gear are not a share section: this one is the app itself
        section(root, R.string.tools_sec_app, 6, tile(Glyphs.QR,Loc.s(R.string.sh_tile),Loc.s(R.string.sh_tile_sub), sk().acc, () -> new ShareApp(a).open()),
                  tile(Glyphs.GEAR,Loc.s(R.string.k76),Loc.s(R.string.sb_tile_sub), sk().acc, () -> a.openSettings()));
        section(root, R.string.tools_sec_backup, 7, tile(Glyphs.SAVE,Loc.s(R.string.k102),Loc.s(R.string.k103), sk().acc, () -> a.backup()),
                  tile(Glyphs.PALETTE,Loc.s(R.string.k104),Loc.s(R.string.k105), sk().acc, () -> a.openPage(SettingsScreen.PAGE_LOOK)));
        section(root, R.string.tools_sec_quran, 8, tile(Glyphs.BOOK,Loc.s(R.string.tools_quran),Loc.s(R.string.tools_quran_sub), sk().acc, () -> MushafOpen.open(a)),
                  tile(Glyphs.DOC,Loc.s(R.string.tools_azkar),Loc.s(R.string.tools_azkar_sub), sk().acc, () -> new AzkarReader(a).open()),
                  tile(Glyphs.BEADS,Loc.s(R.string.tools_tasbih),Loc.s(R.string.tools_tasbih_sub), sk().acc, () -> new Tasbih(a).open()));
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
    /** True once he asked for the second half of the tools: the page remembers it for this visit, nothing saved. */
    boolean more;

    /**
     * One module: its eyebrow and its tiles, and nothing at all when it has no tile to show. A heading over an empty
     * space reads as something hidden that failed to load, which is worse than no heading: the module takes its
     * eyebrow with it. A module with one tile gives it the full width; two or three sit two to a row.
     */
    void section(LinearLayout root, int name, int n, View... tiles) {
        java.util.List<View> live = new java.util.ArrayList<>();
        for (View t : tiles) if (t != null) live.add(t);
        if (live.isEmpty()) return;
        root.addView(eyebrow(name, n));
        for (int i = 0; i < live.size(); i += 2) {
            if (i + 1 < live.size()) {
                delay = row(root, delay, live.get(i), live.get(i + 1));
                continue;
            }
            View one = live.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            root.addView(one, lp);
            if (a.curAnim) Glass.enter(one, delay);
            delay += 110;
        }
    }

    /** The sheet's module eyebrow: the module's own name, then the module's number, over the pair it introduces. */
    View eyebrow(int name, int n) {
        TextView v = a.label(Loc.s(name) + " // " + (Loc.en ? String.format(java.util.Locale.US, "%02d", n)
                : "\u0660" + MainActivity.ar(n)));
        v.setPadding(dp(6), dp(16), dp(6), dp(2));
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
        t.setBackground(sk().m.flat ? a.box(sk().card, sk().line, sk().m.radius)
                                     : Glass.surface(sk().m.radius, color, 0.55f));
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        // start, not centre: the sheet puts the icon and the title on the reading edge in both languages
        t.setGravity(Gravity.START);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(MainActivity.al(sk().m.flat ? 0x1E : (MainActivity.LIGHT ? 0x14 : 0x1F), color));
        g.setCornerRadius(dp(sk().m.flat ? sk().m.radiusSmall : 14));
        a.edge(g, 1, MainActivity.al(sk().m.flat ? 0x59 : 0x40, color));
        box.setBackground(g);
        Glyphs.Icon ic = new Glyphs.Icon(a, glyph, MainActivity.LIGHT ? a.txtOn(color) : color);
        android.widget.FrameLayout.LayoutParams il = new android.widget.FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER);
        box.addView(ic, il);
        t.addView(box, new LinearLayout.LayoutParams(dp(46), dp(46)));
        TextView ti = a.tv(title, UiKit.T_BODY, sk().txt, true);
        ti.setPadding(0, dp(12), 0, 0);
        t.addView(ti);
        TextView su = a.tv(sub, UiKit.T_MICRO, sk().muted, false);
        su.setPadding(0, dp(2), 0, 0);
        t.addView(su);
        t.setOnClickListener(v -> run.run());
        t.setContentDescription(title + Loc.s(R.string.s17) + sub);
        a.pressFx(t);
        return t;
    }
}
