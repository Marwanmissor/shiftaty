package com.marwan.shifts;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * الإعدادات as a board of cards (اتجاه «لوحة»), not a list of rows: every card shows its own current value without
 * opening anything, and the four cards with details open a full page of their own. Only the hospitals card edits in
 * place. Everything saves the moment it changes, and the side effects the old Save button used to run (shift times,
 * reminders, the period, the theme, the language) run with it.
 *
 * Sizes come from the approved 1080px reference divided by 2.63 (1dp), the wide layout starts at 361dp and a tablet
 * caps the content at 840dp, exactly as the spec sheet describes.
 */
class SettingsScreen {
    static final int PAGE_BOARD = 0, PAGE_ROSTER = 1, PAGE_ALERTS = 2, PAGE_LOOK = 3, PAGE_BACKUP = 4;

    final MainActivity a;
    int page = PAGE_BOARD;
    /** Which hospital the shared colour palette under the rows belongs to. */
    int sel = -1;

    SettingsScreen(MainActivity a) { this.a = a; }

    /** The look resolved when the theme was applied: this screen reads it, never a static field of its own. */
    UiKit.Skin sk() { return UiKit.skin(); }

    int dp(int v) { return Glass.dp(v); }
    float s() { return a.tablet() ? 1.1f : 1f; }
    int sp(float v) { return Math.max(8, Math.round(v * s())); }

    // ---------- shared pieces ----------
    LinearLayout.LayoutParams fullLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8);
        return p;
    }

    Drawable cardBg() {
        // the board's card is the look's card, like every other card on every screen - and the capped shape, because a
        // short card at the full 26dp read as a capsule: the direction picker on the look page is 61dp tall, so its
        // ends were half circles in everything but the arithmetic (his video, 27 December)
        return new Glass.Soft(sk().card, sk().line, UiKit.guardBorderDp() > 0 ? dp(UiKit.guardBorderDp()) : 0);
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(cardBg());
        l.setPadding(dp(12), dp(12), dp(12), dp(12));
        return l;
    }

    /** One column of the shift-time table: both boxes are the same width on every row. */
    LinearLayout.LayoutParams colLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(54), -2);
        p.setMarginEnd(dp(5));
        return p;
    }

    /** The word over a shift-time column, so a box is never unlabelled. */
    TextView colHead(String t) {
        TextView v = txt(t, UiKit.T_MICRO, sk().muted, false);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    TextView txt(String t, float size, int color, boolean bold) {
        return a.tv(t, sp(size), color, bold);
    }

    /** Card head: tinted icon square, the card title, and an optional value at the far end. */
    LinearLayout head(int glyph, String title, String end, int endColor) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(sk().accSoft);
        g.setCornerRadius(dp(sk().m.radiusSmall));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, glyph, sk().acc), new android.widget.FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        row.addView(box, new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
        tl.setMarginStart(dp(8));
        row.addView(txt(title, UiKit.T_BODY, sk().txt, true), tl);
        if (end != null && end.length() > 0) row.addView(txt(end, 10.5f, endColor, false));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.topMargin = dp(10);
        row.setLayoutParams(rl);
        return row;
    }

    /** A stored millisecond stamp as he reads a time: «النهاردة ٠٨:١٠», or the day and the time. */
    String when(long ms) {
        if (ms <= 0) return Loc.s(R.string.upd_never);
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        Calendar td = Calendar.getInstance();
        String hm = String.format(java.util.Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
        if (!Loc.en) hm = Extras.arDigits(hm);
        if (c.get(Calendar.YEAR) == td.get(Calendar.YEAR) && c.get(Calendar.DAY_OF_YEAR) == td.get(Calendar.DAY_OF_YEAR))
            return Loc.f(R.string.upd_today, hm);
        return MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)] + " · " + hm;
    }

    /**
     * التحديثات: the version running, what the last check found, and the one button that acts on it. Nothing here
     * talks to the network on the main thread, and nothing installs anything without him tapping.
     */
    /** The update card as it was last drawn, so a notification can open the app on it. */
    View updCardView;

    LinearLayout updateCard() {
        LinearLayout c = card();
        updCardView = c;
        final boolean err = a.sp.getBoolean(Sync.A_ERR, false);
        final boolean found = a.sp.getBoolean(Sync.A_FOUND, false);
        final long at = a.sp.getLong(Sync.A_AT, 0);
        final String tag = a.sp.getString(Sync.A_TAG, "");
        final String body = a.sp.getString(Sync.A_BODY, "");
        final long size = a.sp.getLong(Sync.A_SIZE, 0);
        c.addView(head(Glyphs.CYCLE, Loc.s(R.string.upd_title), a.updChecking ? Loc.s(R.string.upd_checking) : a.ver(), sk().muted));
        // a build that does not take its updates from the release says so, instead of offering a file the install
        // guard would refuse as another package
        if (!Update.selfUpdates()) {
            TextView fresh = txt(Loc.s(R.string.upd_fresh), UiKit.T_SMALL, sk().txt, true);
            fresh.setPadding(dp(2), dp(7), dp(2), 0);
            c.addView(fresh);
            TextView hint = txt(Loc.s(R.string.upd_fresh_hint), 10.5f, sk().muted, false);
            hint.setPadding(dp(2), dp(3), dp(2), 0);
            c.addView(hint);
            return c;
        }
        // the file is already on the phone for this release: the card offers the install, not a second download
        final boolean ready = Sync.state(a) == Sync.UPD_READY;
        String state;
        int col;
        if (ready) { state = Loc.s(R.string.upd_ready_title); col = sk().green; }
        else if (found && tag.length() > 0) { state = Loc.f(R.string.upd_available, Version.plain(tag)); col = sk().green; }
        else if (err) { state = Loc.s(R.string.upd_offline); col = sk().amber; }
        else if (at > 0) { state = Loc.s(R.string.upd_latest); col = sk().green; }
        else { state = Loc.s(R.string.upd_checking); col = sk().muted; }
        TextView st = txt(state, UiKit.T_SMALL, col, true);
        st.setPadding(dp(2), dp(7), dp(2), 0);
        c.addView(st);
        if (err && at > 0) {
            TextView h = txt(Loc.s(R.string.upd_offline_hint), 10.5f, sk().muted, false);
            h.setPadding(dp(2), dp(2), dp(2), 0);
            c.addView(h);
        }
        if (found && body.length() > 0) {
            TextView w = txt(Loc.s(R.string.upd_whatsnew), 10.5f, sk().muted, true);
            w.setPadding(dp(2), dp(9), dp(2), 0);
            c.addView(w);
            TextView bd = txt(body, UiKit.T_SMALL, sk().txt, false);
            bd.setPadding(dp(2), dp(2), dp(2), 0);
            c.addView(bd);
        }
        if (found && size > 0) {
            TextView sz = txt(Loc.f(R.string.upd_mb, a.numLoc(Math.round(size / 10485.76) / 100.0)), 10.5f, sk().muted, false);
            sz.setPadding(dp(2), dp(4), dp(2), 0);
            c.addView(sz);
        }
        LinearLayout br = new LinearLayout(a);
        br.setPadding(0, dp(10), 0, 0);
        // the check is always a check. It used to become «نزّل» the moment a release was found, so once a build was
        // offered there was no way to ask again and a newer one could never be discovered: he sat on a build that
        // offered him beta6 while beta7 was already published, with nothing to tap.
        if (ready) {
            TextView go = a.pill(Loc.s(R.string.upd_install_now), sk().green, true);
            go.setMinimumHeight(dp(48));
            go.setOnClickListener(v -> {
                MotionFx.confirm(v);
                if (!Sync.install(a, Sync.readyFile(a)) && !Sync.takeAskedInstall()) Sync.openPage(a);
            });
            LinearLayout.LayoutParams glp = a.weight();
            // the gap goes on the end of the row, not on its physical right: in Arabic the buttons were spaced on the
            // wrong side and touched on the other (the second review)
            glp.setMarginEnd(dp(8));
            br.addView(go, glp);
        } else if (found) {
            TextView dl = a.pill(Loc.s(R.string.upd_download), sk().green, true);
            dl.setMinimumHeight(dp(48));
            dl.setOnClickListener(v -> { if (a.canDownload()) a.installUpdate(); });
            // while the file is coming down both buttons are there but inert: the bar below says what is happening,
            // and a second tap would only find the download already running
            dl.setAlpha(a.updDownloading ? 0.45f : 1f);
            LinearLayout.LayoutParams dlp = a.weight();
            dlp.setMarginEnd(dp(8));
            br.addView(dl, dlp);
        }
        int checkLabel = a.updChecking ? R.string.upd_checking : (found ? R.string.upd_recheck : R.string.upd_check);
        TextView chk = a.pill(Loc.s(checkLabel), sk().cyan, true);
        chk.setMinimumHeight(dp(48));
        chk.setOnClickListener(v -> { if (!a.updChecking && !a.updDownloading) a.checkUpdates(); });
        chk.setAlpha(a.updDownloading ? 0.45f : 1f);
        br.addView(chk, a.weight());
        c.addView(br);
        // the bar, directly under the two buttons and from the first frame of the tap: a determinate track when the
        // file said how big it is, and a spinner that still says "downloading" when it did not
        if (a.updDownloading) {
            int pct = Sync.UPD_PCT;
            android.widget.ProgressBar pb = new android.widget.ProgressBar(a, null,
                    android.R.attr.progressBarStyleHorizontal);
            pb.setMax(100);
            if (pct >= 0) { pb.setIndeterminate(false); pb.setProgress(pct); }
            else pb.setIndeterminate(true);
            pb.setProgressTintList(android.content.res.ColorStateList.valueOf(sk().green));
            pb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(sk().line));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(6));
            blp.topMargin = dp(10);
            c.addView(pb, blp);
            String line = pct >= 0
                    ? Loc.f(R.string.upd_dl_pct, a.numLoc(pct))
                    : Loc.f(R.string.upd_dl_mb, a.numLoc(Math.round(Sync.UPD_DONE / 10485.76) / 100.0));
            TextView pt = txt(line, 10.5f, sk().muted, false);
            pt.setPadding(dp(2), dp(6), dp(2), 0);
            c.addView(pt);
        }
        TextView lc = txt(Loc.f(R.string.upd_last_check, when(at)), 10.5f, sk().muted, false);
        lc.setPadding(dp(2), dp(7), dp(2), 0);
        c.addView(lc);
        return c;
    }

    View divider() {
        View v = new View(a);
        v.setBackgroundColor(sk().line);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        p.topMargin = dp(8);
        p.bottomMargin = dp(4);
        v.setLayoutParams(p);
        return v;
    }

    /** A number he typed, in either set of digits, or the fallback when it is not one. */
    private static int num(EditText e, int fallback) {
        try { return Integer.parseInt(Extras.latinDigits(e.getText().toString()).trim()); }
        catch (Exception bad) { return fallback; }
    }

    /**
     * Every warning the picker shows - the cap, an alert he already has, one close to it - drawn by this one method,
     * so the three of them cannot drift apart in the next change.
     */
    private TextView pickerWarn(String text) {
        TextView t = a.tv(Loc.warn(text), UiKit.T_SMALL, sk().amberTxt, true);
        t.setPadding(0, 0, 0, a.dp(8));
        return t;
    }

    /** The alerts in words, longest first: «١٢ ساعة، ٨ ساعات، ٦ ساعات». */
    static String leadsWord(int[] leads) {
        if (leads == null || leads.length == 0) return Loc.s(R.string.lead_off);
        StringBuilder sb = new StringBuilder();
        for (int m : leads) { if (sb.length() > 0) sb.append(Loc.listSep()); sb.append(Reminder.leadWord(m)); }
        return sb.toString();
    }

    /**
     * The alerts before a shift: a title row that opens the picker, and under it one row per alert, longest first,
     * each with its own remove (his words, 22 Dec - twelve hours, then eight, then six, all for the same shift).
     */
    LinearLayout leadBlock(final Runnable save) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        final int[] leads = a.leadList();
        LinearLayout title = new LinearLayout(a);
        title.setGravity(Gravity.CENTER_VERTICAL);
        title.setMinimumHeight(a.dp(48));
        TextView label = a.tv(Loc.s(R.string.lead_row), 14, sk().txt, false);
        title.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = a.tv(leads.length == 0 ? Loc.s(R.string.lead_off) : leads.length + "", 13, sk().muted, true);
        value.setText(leads.length == 0 ? Loc.s(R.string.lead_off) : Loc.f(R.string.lead_list_count, UiKit.ar(leads.length)));
        value.setPaddingRelative(a.dp(10), 0, 0, 0);
        title.addView(value);
        // the row's way forward: the same arrow the other rows carry, and pinned so the bidi pass cannot mirror it
        TextView chev = a.tv(Loc.rtl ? "\u2039" : "\u203a", 20, sk().muted, false);
        Loc.ltrRun(chev);
        chev.setPaddingRelative(a.dp(6), 0, 0, 0);
        title.addView(chev);
        title.setOnClickListener(v -> showLeadPicker(save));
        a.pressFx(title);
        box.addView(title);
        for (final int m : leads) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setMinimumHeight(a.dp(48));
            r.addView(a.tv(Reminder.leadWord(m), UiKit.T_SMALL, sk().ink2, false), new LinearLayout.LayoutParams(0, -2, 1));
            TextView x = a.tv("×", 18, sk().muted, false);
            x.setPaddingRelative(a.dp(12), 0, a.dp(8), 0);
            x.setContentDescription(Loc.s(R.string.lead_remove));
            x.setOnClickListener(v -> {
                java.util.List<Integer> keep = new java.util.ArrayList<>();
                for (int o : a.leadList()) if (o != m) keep.add(o);
                int[] k2 = new int[keep.size()];
                for (int i = 0; i < k2.length; i++) k2[i] = keep.get(i);
                a.setLeadList(k2);
                save.run();
                a.render();
            });
            r.addView(x);
            box.addView(r);
        }
        return box;
    }

    /**
     * The picker behind the row: the alerts he has, the leads most people pick, «مخصص» beside «مفيش تنبيه», the two
     * fields that only open when he asks for «مخصص», and «إضافة تنبيه آخر» under «تمام». At four the screen says so
     * instead of silently refusing the fifth.
     */
    /** An alert tapped on the picker: on comes off, off goes on, and both the chip and the × read the same rule. */
    void toggleLead(int minutes, Runnable save, Runnable refill) {
        int[] next = DataLayer.leadsToggled(a.leadList(), minutes);
        a.setLeadList(next);
        save.run();
        refill.run();
        a.render();
    }

    void showLeadPicker(final Runnable save) {
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        final int[] LEADS = {30, 60, 120, 180, 360, 720, 1440};
        final boolean[] custom = {false};
        // the last thing the picker had to say, in his words: the cap, an alert he already has, or one close to it
        final String[] note = {null};
        // empty, not the value he already has: the fields are an input for a new alert, and the readout of what he
        // has is the list above them. Filled with his current lead, the first thing he would do after opening
        // «مخصص» is ask for the alert he already owns and be refused
        final EditText hh = a.field("", true);
        final EditText mm = a.field("", true);
        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            box.removeAllViews();
            // the two fields are kept across a redraw, so they have to leave the row they were in first
            if (hh.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) hh.getParent()).removeView(hh);
            if (mm.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) mm.getParent()).removeView(mm);
            final int[] leads = a.leadList();
            final boolean full = DataLayer.atCap(leads);
            // the rule stands on every picker, at the top and in ordinary ink: one alert or more, up to three. The
            // cap used to be the only place it was said, and only once he had hit it (his voice note, 24 December)
            TextView hint = a.tv(Loc.s(R.string.lead_hint), UiKit.T_SMALL, sk().muted, false);
            hint.setPadding(0, 0, 0, a.dp(8));
            box.addView(hint);
            // at the cap the reason comes first: the line is above the alerts, in the colour a warning is drawn in,
            // and everything that could add is closed below it, so nothing looks like it works and does nothing
            if (full) box.addView(pickerWarn(Loc.s(R.string.lead_cap)));
            if (note[0] != null) box.addView(pickerWarn(note[0]));
            // the line that named the alerts he already has is gone (his voice note, 24 December, twice): the chips
            // already carry a tick for what he has, and telling him that the alert he just added is "already there"
            // reads as a complaint about a correct action
            // what he has, longest first, each with its own remove
            for (final int m : leads) {
                LinearLayout r = new LinearLayout(a);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setMinimumHeight(a.dp(48));
                r.addView(a.tv(Reminder.leadWord(m), UiKit.T_SMALL, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
                TextView x = a.tv("×", 18, sk().muted, false);
                x.setPaddingRelative(a.dp(12), 0, a.dp(8), 0);
                x.setContentDescription(Loc.s(R.string.lead_remove));
                x.setOnClickListener(v -> toggleLead(m, save, fill[0]));
                r.addView(x);
                box.addView(r);
            }
            if (leads.length == 0) box.addView(a.tv(Loc.s(R.string.lead_off), UiKit.T_SMALL, sk().muted, false));
            // the leads most people pick: tapping one adds it
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            for (int row2 = 0; row2 < 2; row2++) {
                LinearLayout line = new LinearLayout(a);
                for (int col = 0; col < 4; col++) {
                    int idx = row2 * 4 + col;
                    if (idx >= LEADS.length) break;
                    final int m = LEADS[idx];
                    boolean have = false;
                    for (int o : leads) if (o == m) have = true;
                    // the alert he already has is the one that stands out: filled, with a tick of its own, and the
                    // ones he can add stay plain. It read backwards before - the chosen pill was faded to 0.4 and
                    // the ones he had not chosen were bright, so the sheet showed him the opposite of his list.
                    // The tick carries its own space: hard against the number, «✓ ١٢ ساعة» read as «٧ ١٢ ساعة».
                    TextView p = a.pill((have ? "\u2713\u2002" : "") + Reminder.leadWord(m), sk().acc, have);
                    p.setTextSize(sp(UiKit.T_SMALL));
                    // at the cap nothing can be added, so the ones he does not have recede instead
                    p.setAlpha(!have && full ? 0.4f : 1f);
                    // a chosen chip is a switch, not a label: tapping it takes that alert away. His voice note of
                    // 24 December: it did nothing, which read as broken rather than as "you already have it"
                    final boolean hasIt = have;
                    p.setOnClickListener(x -> {
                        if (hasIt) toggleLead(m, save, fill[0]);
                        else if (!full) tryAdd(m, save, fill[0], note);
                    });
                    line.addView(p, a.weight());
                }
                grid.addView(line);
            }
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
            glp.topMargin = a.dp(6);
            box.addView(grid, glp);
            // «مخصص» beside «مفيش تنبيه», each a button of its own
            LinearLayout two = new LinearLayout(a);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
            tl.topMargin = a.dp(8);
            TextView cst = a.pill(Loc.s(R.string.lead_custom), sk().acc, custom[0] && !full);
            cst.setTextSize(sp(UiKit.T_SMALL));
            cst.setAlpha(full ? 0.4f : 1f);
            // every chip in this sheet is a switch: tap to choose, tap again to clear. «مخصص» only ever turned on,
            // so it stayed lit beside «مفيش تنبيه» and the sheet showed two answers at once (his voice note, 24 Dec)
            if (!full) cst.setOnClickListener(v -> {
                custom[0] = !custom[0];
                fill[0].run();
                if (custom[0]) hh.requestFocus();
            });
            // «مفيش تنبيه» is the answer when there is no alert at all, and it stands out the same way
            boolean offOn = leads.length == 0;
            TextView off = a.pill((offOn ? "\u2713\u2002" : "") + Loc.s(R.string.lead_off), sk().acc, offOn);
            off.setTextSize(sp(UiKit.T_SMALL));
            off.setOnClickListener(v -> {
                // tapping the answer that is already on leaves it on: it is the state with no alert, and the sheet
                // says so in words rather than falling back to some other chip
                a.setLeadList(new int[0]);
                custom[0] = false;
                save.run(); fill[0].run(); a.render();
            });
            two.addView(cst, a.weight());
            two.addView(off, a.weight());
            box.addView(two, tl);
            // his own number: the fields only open when he asked for «مخصص», so there is no doubt which value counts
            hh.setEnabled(custom[0]);
            mm.setEnabled(custom[0]);
            // a closed field that looks open invites a number that will never be read: it is drawn faded until he
            // taps «مخصص», so which value counts is visible and not only told
            hh.setAlpha(custom[0] ? 1f : 0.4f);
            mm.setAlpha(custom[0] ? 1f : 0.4f);
            // each unit sits in its own pair with its own field: laid out as four loose children, the labels drifted
            // away from the boxes they belong to and «ساعة» read as a caption for the wrong one (his voice note)
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, a.dp(8), 0, 0);
            LinearLayout hoursPair = new LinearLayout(a);
            hoursPair.setGravity(Gravity.CENTER_VERTICAL);
            hoursPair.addView(a.tv(Loc.s(R.string.lead_hours_unit), 12, sk().muted, false));
            hoursPair.addView(hh, a.weight());
            LinearLayout minsPair = new LinearLayout(a);
            minsPair.setGravity(Gravity.CENTER_VERTICAL);
            minsPair.addView(a.tv(Loc.s(R.string.lead_minutes_unit), 12, sk().muted, false));
            minsPair.addView(mm, a.weight());
            row.addView(hoursPair, a.weight());
            TextView gap = a.tv("", 12, sk().muted, false);
            gap.setPaddingRelative(a.dp(10), 0, 0, 0);
            row.addView(gap);
            row.addView(minsPair, a.weight());
            box.addView(row);
            // adding: at three the screen says so, and the button that would make a fourth is not offered. Under the
            // fields there is one action and one only that takes what he typed - «إضافة تنبيه آخر» - and «تمام» just
            // closes, so he is never looking at two buttons that could both take the number
            // «إضافة تنبيه آخر» is gone (his voice note of 24 December): the chips are enough, and a second button
            // beside the fields made the two ambiguous. A number he types is taken by «تمام», which is the only
            // action left, so there is nothing to guess about which one counts
        };
        fill[0].run();
        // the picker scrolls: at a small screen or at fontScale 1.3 the buttons under the fields were cut off, and a
        // button he cannot reach is a setting he cannot make (the fourth review, item 4)
        android.widget.ScrollView scroll = new android.widget.ScrollView(a);
        scroll.setOverScrollMode(android.view.View.OVER_SCROLL_NEVER);
        scroll.addView(box, new android.widget.FrameLayout.LayoutParams(-1, -2));
        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        final Dlg.Builder builder = new Dlg.Builder(a).setView(scroll)
                .setPositiveButton(Loc.s(R.string.s23), null)
                .setNegativeButton(Loc.s(R.string.copy_prev_cancel), null);
        self[0] = builder.show();
        // «تمام» is the one action left, and it used to close the sheet and then refuse the number: the cap and the
        // duplicate were written into the note and the note was never seen, because a positive button dismisses before
        // its listener finishes. The listener is replaced here so a refusal keeps the sheet open and says why.
        // the button he presses, not the platform's hidden one: Dlg.Builder draws its own «تمام», so the id lookup
        // found a view that is never on screen and the checking never ran
        builder.positiveView().setOnClickListener(v -> {
            if (custom[0]) {
                int total = num(hh, 0) * 60 + num(mm, 0);
                if (total > 0) {
                    int[] have = a.leadList();
                    if (DataLayer.atCap(have)) { note[0] = Loc.s(R.string.lead_cap); fill[0].run(); return; }
                    if (DataLayer.hasLead(have, total)) {
                        note[0] = Loc.f(R.string.lead_exists, Reminder.leadWord(total));
                        fill[0].run();
                        return;
                    }
                    tryAdd(total, save, fill[0], note);
                }
            }
            save.run();
            a.render();
            self[0].dismiss();
        });
    }

    /**
     * Adds one alert through the one operation that guards the cap, and says why when it does not.
     *
     * <p>An exact duplicate is closed, not accepted and ignored: it never reaches the list, and the picker says which
     * alert is already there. One close to it - within DataLayer.LEAD_NEAR_MIN (an hour) - is accepted, with the warning that he
     * already has something near it, which is what he asked for with his twelve-hour and twelve-hour-five example.
     */
    private void tryAdd(int minutes, Runnable save, final Runnable after, String[] note) {
        int[] have = a.leadList();
        if (DataLayer.atCap(have)) {
            note[0] = Loc.s(R.string.lead_cap);
            if (after != null) after.run();
            return;
        }
        if (DataLayer.hasLead(have, minutes)) {
            note[0] = Loc.f(R.string.lead_exists, Reminder.leadWord(minutes));
            if (after != null) after.run();
            return;
        }
        note[0] = DataLayer.nearLead(have, minutes) ? Loc.s(R.string.lead_near) : null;
        if (!a.addLead(minutes)) return;
        save.run();
        if (after != null) after.run();
        a.render();
    }

    LinearLayout kv(String k, String v) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(20));
        r.addView(txt(k, UiKit.T_SMALL, sk().muted, false), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(txt(v, 12.5f, sk().ink2, false));
        return r;
    }

    TextView button(String label, boolean primary, final Runnable run) {
        TextView b = txt(label, 11.5f, primary ? sk().onAcc : sk().ink2, true);
        b.setGravity(Gravity.CENTER);
        b.setMaxLines(1);
        b.setMinHeight(dp(48));
        b.setPadding(dp(12), dp(8), dp(12), dp(8));
        if (primary) {
            b.setBackground(a.softBox(sk().acc, 0));
        } else {
            // with the hairline gone the second action is told apart by its surface, not by a line round nothing
            b.setBackground(a.softBox(sk().s2, sk().line));
        }
        if (run != null) { b.setOnClickListener(v -> run.run()); a.pressFx(b); }
        return b;
    }

    void topBar(LinearLayout root, String title) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        String t = title == null ? Loc.s(R.string.sb_title) : title;
        col.addView(txt(t, UiKit.T_DISPLAY, sk().txt, true));
        // the version as it is written on the release: 5.0.0-beta2. The digits are not turned into Arabic-Indic
        // ones here, because a version is a name, not a count, and the conversion reordered its tail. The build
        // number stays; the commit hash and the build clock belong in a bug report, not on a screen he shares.
        // the version is a Latin run inside an Arabic line, so it is wrapped in an explicit left-to-right mark:
        // without it the bidi pass prints «beta2-5.0.0» and the number reads backwards
        if (title == null) col.addView(txt(Loc.f(R.string.sb_sub, "\u202A" + a.ver() + "\u202C", a.langLabel()), UiKit.T_MICRO, sk().muted, false));
        if (title == null) col.addView(txt(Loc.f(R.string.sb_build, Loc.num(BuildConfig.VERSION_CODE)), UiKit.T_MICRO, sk().muted, false));
        row.addView(backButton(), new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1);
        cl.setMarginStart(dp(10));
        row.addView(col, cl);
        // the back key is 32dp on the glass and 48 under the finger, like every other small control here
        row.setMinimumHeight(dp(48));
        Hit.fatFinger(a, row, 48);
        root.addView(row);
        a.drift = row;          // the one view the column's scroll drifts and fades
    }

    View backButton() {
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(sk().s2);
        g.setCornerRadius(dp(sk().m.radiusSmall));
        a.edge(g, 1, sk().line);
        box.setBackground(g);
        Glyphs.Icon ic = new Glyphs.Icon(a, Glyphs.BACK, sk().ink2);
        box.addView(ic, new android.widget.FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
        box.setContentDescription(Loc.s(R.string.sb_back));
        box.setOnClickListener(v -> a.settingsBack());
        a.pressFx(box);
        return box;
    }

    // ---------- the board ----------
    void build(LinearLayout root) {
        List<Integer> ids = a.hids();
        if (sel < 0 || !ids.contains(sel)) sel = ids.isEmpty() ? -1 : ids.get(0);
        if (page == PAGE_BOARD) { board(root); return; }
        topBar(root, pageTitle());
        switch (page) {
            case PAGE_ROSTER: rosterPage(root); break;
            case PAGE_ALERTS: alertsPage(root); break;
            case PAGE_LOOK: lookPage(root); break;
            default: backupPage(root); break;
        }
    }

    String pageTitle() {
        switch (page) {
            case PAGE_ROSTER: return Loc.s(R.string.sb_roster);
            case PAGE_ALERTS: return Loc.s(R.string.sb_alerts);
            case PAGE_LOOK: return Loc.s(R.string.sb_look);
            default: return Loc.s(R.string.sb_backup);
        }
    }

    void board(LinearLayout root) {
        topBar(root, null);
        // three groups, one card each: what the app looks like, what it tells him about, and the app itself. The
        // rows inside a group keep the hairline between them, and a group is a card of its own so the eye can stop
        // between one kind of setting and the next (phase 3)
        final List<Integer> ids = a.hids();
        LinearLayout c = group(Loc.s(R.string.grp_look));

        String mode = UiKit.THEME_NAME[Selection.of(a).id(a)];
        c.addView(sheetRow(Glyphs.PALETTE, Loc.s(R.string.st_row_look), a.langLabel() + " \u00b7 " + mode,
                chip("\u0639\u0631\u0628\u064a / EN", () -> {
                    a.switchLang(Loc.en ? "ar" : "en");
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_LOOK)));

        root.addView(c, fullLp());

        c = group(Loc.s(R.string.grp_alerts));

        StringBuilder hs = new StringBuilder();
        // every hospital, and the target in the unit that hospital is counted in: the row used to stop at the
        // second hospital and print the target in hours with nothing saying what the figure was
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) hs.append(" \u00b7 ");
            int h = ids.get(i);
            TargetCount t = a.target(h);
            // a hospital's name does not break: an English line broke "El Rehma Hospital" after "El"
            hs.append(a.hospName(h).replace(' ', '\u00a0'));
            if (t.isSet()) hs.append(" (").append(DataLayer.shiftsCount(t.value())).append(")");
        }
        if (ids.isEmpty()) hs.append(Loc.s(R.string.sb_no_hosp));
        c.addView(sheetRow(Glyphs.BUILDING, Loc.s(R.string.st_row_hosp), hs.toString(), dotsFor(ids),
                () -> openPage(PAGE_ROSTER)));

        c.addView(rowLine());

        final boolean[] shifts = {a.leadList().length > 0};
        c.addView(sheetRow(Glyphs.BELL, Loc.s(R.string.st_row_shifts),
                shifts[0] ? leadsWord(a.leadList()) : Loc.s(R.string.sb_off),
                toggle(shifts[0], on -> {
                    shifts[0] = on;
                    // the same rule the first run's alerts page keeps: on gives him the list he had, or twelve hours
                    // when there is none, and off keeps the list instead of wiping it. The row used to write one
                    // hour and throw away a list he had built (item 5)
                    if (on) {
                        int[] back = SetupScreen.leadsFromCsv(a.sp.getString(SetupScreen.LEAD_KEPT, ""));
                        a.setLeadList(back.length > 0 ? back : new int[]{720});
                    } else {
                        a.sp.edit().putString(SetupScreen.LEAD_KEPT, SetupScreen.csvOf(a.leadList())).apply();
                        a.setLeadList(new int[0]);
                    }
                    a.rescheduleReminders();
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_ALERTS)));

        c.addView(rowLine());

        // the shift question has its own switch: the first-run alerts page was the only place to set it, and a
        // question he turned off there could never be turned back on (his rule, 21 Dec)
        final boolean[] ask = {a.sp.getBoolean("askShift", true)};
        c.addView(sheetRow(Glyphs.CHECKLIST, Loc.s(R.string.ask_title),
                ask[0] ? Loc.s(R.string.ask_on) : Loc.s(R.string.sb_off),
                toggle(ask[0], on -> {
                    ask[0] = on;
                    a.sp.edit().putBoolean("askShift", on).apply();
                    a.rescheduleReminders();
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_ALERTS)));

        c.addView(rowLine());

        // the adhkar reminders, on their own switch and their own channel: silencing them leaves the prayer alerts on
        final boolean[] azk = {AzkarNotif.on(a.sp)};
        // his word, 29 December: the adhkar stay, and they are of the morning and the evening. The row's own title
        // already says «أذكار الصباح والمساء», so the subtitle said it twice and is dropped while the switch is on;
        // the off state keeps its one word, because that is the state and not the time.
        c.addView(sheetRow(Glyphs.DOC, Loc.s(R.string.az_set),
                azk[0] ? "" : Loc.s(R.string.sb_off),
                toggle(azk[0], on -> {
                    azk[0] = on;
                    a.sp.edit().putBoolean(AzkarNotif.ON, on).apply();
                    AzkarNotif.schedule(a, a.sp);
                    a.animNext = false;
                    a.render();
                }),
                null));

        c.addView(rowLine());

        final boolean[] pray = {a.sp.getBoolean("prayOn", true)};
        // no city caption here: nothing in the app ever writes a city preference, so the caption could only ever be
        // blank, and Today already names the city and the method under the prayer times. If a city setting is ever
        // wanted, PrayerCache.K_CITY is where it would be stored and this row is where it would be set.
        c.addView(sheetRow(Glyphs.CLOCK, Loc.s(R.string.st_row_prayer),
                pray[0] ? Loc.s(R.string.st_at_adhan) : Loc.s(R.string.sb_off),
                toggle(pray[0], on -> {
                    pray[0] = on;
                    a.sp.edit().putBoolean("prayOn", on).apply();
                    a.rescheduleReminders();
                    a.animNext = false;
                    a.render();
                }),
                () -> openPage(PAGE_ALERTS)));

        // the two things that make a prayer alert late or silent, on the row that owns them, with the way to each
        int warn = pray[0] ? Reminder.prayerWarning(a) : 0;
        if (warn != 0) {
            TextView w = a.tv(Loc.s(warn), UiKit.T_MICRO,
                    UiKit.readable(Extras.RED, sk().card, sk().txt, 4.5), false);
            w.setPadding(dp(4), dp(6), dp(4), dp(6));
            Loc.direction(w);
            final int which = warn;
            w.setOnClickListener(v -> {
                if (which == R.string.pray_exact_off) Awake.askExact(a);
                else openChannelSettings("prayer");
            });
            c.addView(w);
        }
        if (pray[0]) {
            TextView test = a.tv(Loc.s(R.string.pray_test_in), UiKit.T_SMALL, sk().acc, true);
            test.setGravity(Gravity.CENTER);
            test.setPadding(dp(8), dp(12), dp(8), dp(6));
            test.setOnClickListener(v -> {
                Reminder.testAlertIn(a, 60);
                android.widget.Toast.makeText(a, Loc.s(R.string.pray_test_booked),
                        android.widget.Toast.LENGTH_SHORT).show();
            });
            a.pressFx(test);
            c.addView(test);
        }

        root.addView(c, fullLp());

        c = group(Loc.s(R.string.grp_app));

        c.addView(sheetRow(Glyphs.DATABASE, Loc.s(R.string.st_row_backup), Loc.s(R.string.st_backup_sub), chevron(),
                () -> openPage(PAGE_BACKUP)));

        c.addView(rowLine());

        // the lock: his fingerprint, or the phone's own screen lock — nothing of the app's own. On a phone with
        // neither set up the row says so and cannot be turned on, rather than falling back to something weaker
        boolean locked = AppLock.enabled(a.sp);
        boolean canLock = locked || AppLock.available(a);
        c.addView(sheetRow(Glyphs.TARGET, Loc.s(R.string.lock_row),
                Loc.s(locked ? R.string.lock_on : canLock ? R.string.lock_off : R.string.lock_off_none), chevron(),
                // MainActivity owns the one lock: a temporary instance could raise a gate nothing could hide
                () -> a.lock.toggle()));

        c.addView(rowLine());

        // what the app is, where the Quran text comes from, and the one honest line about the internet: the
        // roster is offline, prayer times and the update check are not
        c.addView(sheetRow(Glyphs.DOC, Loc.s(R.string.about_title), Loc.s(R.string.about_row_sub), chevron(),
                this::aboutDialog));

        root.addView(c, fullLp());
        root.addView(updateCard(), fullLp());
        root.addView(tail());
    }

    /**
     * Room under the last card for the floating bar. The page's own padding already carries it, and this carries it
     * again at the end of the content: the bar floats, so a card that ends under it is a card he cannot read.
     */
    View tail() {
        View v = new View(a);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, a.barGap() + dp(6)));
        return v;
    }

    /**
     * One card of the board: a small muted title and the rows under it, with the sheet's padding. The board is three
     * of these, so a setting is found by the kind of thing it is before it is found by its words.
     */
    LinearLayout group(String title) {
        LinearLayout c = card();
        c.setPadding(dp(14), dp(12), dp(14), dp(3));
        TextView t = txt(title, UiKit.T_MICRO, sk().muted, true);
        t.setPadding(dp(2), 0, dp(2), dp(2));
        c.addView(t);
        return c;
    }

    /** One row of the sheet's list: title and its current value on the reading edge, the control at the far end. */
    LinearLayout sheetRow(String title, String sub, View control, Runnable tap) {
        return sheetRow(-1, title, sub, control, tap);
    }

    /**
     * The same row with its glyph in a 32dp glass square at the reading edge (his order for the board). A row without
     * a glyph passes -1 and gets no square, so nothing is drawn as an empty frame.
     */
    LinearLayout sheetRow(int glyph, String title, String sub, View control, Runnable tap) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // the row's height is the look's own spacing: a ruled look breathes wider than a compact one, which is the
        // same metric its cards use, so a list cannot be taller in one look than in another for no reason
        int padY = Math.max(6, sk().m.cardPadY);
        row.setPadding(dp(2), dp(padY), dp(2), dp(padY));
        if (glyph >= 0) {
            android.widget.FrameLayout box = new android.widget.FrameLayout(a);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(UiKit.al(0x14, sk().txt));
            bg.setCornerRadius(dp(sk().m.radiusSmall));
            a.edge(bg, 1, UiKit.al(0x22, sk().txt));
            box.setBackground(bg);
            box.addView(new Glyphs.Icon(a, glyph, sk().acc),
                    new android.widget.FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(32), dp(32));
            bl.setMarginEnd(dp(11));
            row.addView(box, bl);
        }
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(txt(title, UiKit.T_BODY, sk().txt, true));
        if (sub != null && sub.length() > 0) {
            TextView v = txt(sub, UiKit.T_MICRO, sk().muted, false);
            v.setPadding(0, dp(3), 0, 0);
            col.addView(v);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        if (control != null) {
            // a control that knows its own size keeps it; the rest are measured to their content
            LinearLayout.LayoutParams cl = control.getLayoutParams() instanceof LinearLayout.LayoutParams
                    ? (LinearLayout.LayoutParams) control.getLayoutParams()
                    : new LinearLayout.LayoutParams(-2, -2);
            cl.setMarginStart(dp(10));
            row.addView(control, cl);
        }
        if (tap != null) {
            row.setOnClickListener(v -> tap.run());
            a.pressFx(row);
        }
        return row;
    }

    /**
     * The hairline between two rows of the list, in the look's own rule: a ruled look draws the line its metrics name,
     * and a flat look separates rows with space instead - the flag was on the metrics all along and nothing read it.
     */
    View rowLine() {
        View v = new View(a);
        if (!sk().m.rules) {
            v.setLayoutParams(new LinearLayout.LayoutParams(-1, 0));
            return v;
        }
        v.setBackgroundColor(sk().line);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(sk().m.rule))));
        return v;
    }

    /** The current value as a chip, and a tap that changes it. */
    View chip(String t, Runnable tap) {
        TextView v = txt(t, UiKit.T_MICRO, sk().accInk, true);
        // a chip takes the look's own corner, capped so it can never end in a half circle (his rule, 27 December)
        v.setBackground(a.softBox(sk().accSoft, 0));
        v.setPadding(dp(9), dp(5), dp(9), dp(5));
        if (tap != null) { v.setOnClickListener(x -> tap.run()); a.pressFx(v); }
        return v;
    }

    /** The chevron that says this row opens a page. */
    View chevron() {
        // the glyph the bidi pass would mirror, so it is pinned: it points out of the row in either language
        TextView v = txt(Loc.rtl ? "\u2039" : "\u203a", UiKit.T_TITLE, sk().muted, false);
        Loc.ltrRun(v);   // the chevron points out of the row in either language, so bidi may not mirror it
        v.setPaddingRelative(dp(6), 0, dp(2), 0);
        return v;
    }

    /** One dot per hospital in its own colour, the way the sheet sums the row up at a glance. */
    View dotsFor(List<Integer> ids) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // the dots read in the same order as the names in the line above them, in either language
        Loc.applyDirection(row);
        // one dot per record, and a count for the rest: a roster of four hospitals with tracks has more than four
        // records, and the dots used to stop at four while the names above them did not
        int dots = Math.min(ids.size(), 4);
        for (int i = 0; i < dots; i++) {
            View d = new View(a);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(a.hospColorRaw(ids.get(i)));
            d.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(9), dp(9));
            lp.setMarginStart(i == 0 ? 0 : dp(4));
            row.addView(d, lp);
        }
        if (ids.size() > dots) {
            TextView more = txt("+" + MainActivity.ar(ids.size() - dots), 9, sk().muted, false);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-2, -2);
            mlp.setMarginStart(dp(3));
            row.addView(more, mlp);
        }
        return row;
    }

    /**
     * The sheet's switch, drawn rather than themed: a 40x22 pill with a white thumb that sits at the far end when it
     * is on, at the reading edge when it is off. The platform widget measures badly in the render and mirrors itself.
     */
    /** The phone's own page for one notification channel: the only place a blocked channel can be turned back on. */
    void openChannelSettings(String chan) {
        try {
            a.startActivity(new Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, a.getPackageName())
                    .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, chan)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable t) {
            try {
                a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + a.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Throwable ignored) {}
        }
    }

    /**
     * The switch on a settings row, and the same one every other screen draws: it retired into UiKit.switchControl
     * when the two switches on this page were found moving opposite ways in Arabic, in two greens and two shapes.
     */
    View toggle(boolean on, BoolCb set) {
        final boolean[] state = {on};
        return a.switchControl(state, () -> set.call(state[0]));
    }

    View footer() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(6), dp(16), dp(6), dp(10));
        TextView one = txt(Loc.s(R.string.sb_footer1), 9.5f, sk().muted, false);
        TextView two = txt(Loc.f(R.string.sb_footer2, a.ver()), 9.5f, sk().muted, false);
        one.setGravity(Gravity.CENTER); two.setGravity(Gravity.CENTER);
        col.addView(one);
        col.addView(two);
        return col;
    }

    // ---------- hospitals ----------
    LinearLayout hospCard() {
        LinearLayout c = card();
        LinearLayout h = new LinearLayout(a);
        h.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.FrameLayout box = new android.widget.FrameLayout(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(sk().accSoft);
        g.setCornerRadius(dp(sk().m.radiusSmall));
        box.setBackground(g);
        box.addView(new Glyphs.Icon(a, Glyphs.BUILDING, sk().acc), new android.widget.FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        h.addView(box, new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
        tl.setMarginStart(dp(8));
        h.addView(txt(Loc.s(R.string.sb_hospitals), UiKit.T_BODY, sk().txt, true), tl);
        c.addView(h);
        // the add control is the same button Day and Calendar carry, at the size of a finger, and it sits in the
        // card that lists the hospitals rather than as a small word at the end of its title
        LinearLayout.LayoutParams alb = new LinearLayout.LayoutParams(-1, -2);
        alb.topMargin = dp(8);
        alb.bottomMargin = dp(4);
        c.addView(a.addHospitalButton(), alb);
        // with two rosters or more, the card says which one is in front of him
        if (a.rosters().size() >= 2) c.addView(txt(a.rosterName(a.activeRoster()), 10.5f, sk().muted, false));

        // tracks are not listed as hospitals of their own: each row shows its track names under the hospital
        final List<Integer> ids = a.hospitals();
        for (final int hid : ids) c.addView(hospRow(hid, ids.size() > 1));
        if (ids.isEmpty()) c.addView(txt(Loc.s(R.string.sb_no_hosp), UiKit.T_MICRO, sk().muted, false));
        TextView newRoster = txt("+ " + Loc.s(R.string.track_new_roster), UiKit.T_MICRO, sk().acc, true);
        newRoster.setMinHeight(dp(48));
        newRoster.setGravity(Gravity.CENTER_VERTICAL);
        newRoster.setPadding(dp(2), dp(6), dp(2), dp(6));
        newRoster.setOnClickListener(v -> a.newRoster());
        a.pressFx(newRoster);
        c.addView(newRoster);

        if (sel >= 0 && ids.contains(sel)) {
            View div = divider();
            c.addView(div);
            TextView lab = txt(Loc.s(R.string.sb_palette), 10.5f, sk().muted, false);
            lab.setPadding(dp(2), dp(2), dp(2), dp(6));
            c.addView(lab);
            LinearLayout dots = new LinearLayout(a);
            StringBuilder locked = new StringBuilder();
            for (final int col : a.PALETTE) {
                final boolean on = a.hospColorRaw(sel) == col;
                // a colour another hospital of this roster already wears is shown locked and dimmed, and the line
                // under the row says whose it is: the editor offered all ten as free and let him pick one that was
                // taken, so the calendar had two hospitals in one colour (his recordings, video 3, item 4). The
                // first run's step already did this; this is the same rule, read from the same function.
                final int owner = a.colourOwner(col, a.rosterOf(sel), sel);
                android.widget.FrameLayout wrap = colourChip(col, sel, on, owner);
                if (owner >= 0) {
                    if (locked.length() > 0) locked.append(Loc.listSep());
                    locked.append(a.hospName(owner));
                }
                LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(0, dp(22), 1);
                dots.addView(wrap, wl);
            }
            c.addView(dots);
            if (locked.length() > 0) {
                TextView lk = txt(Loc.f(R.string.colour_locked_line, locked.toString()), 10.5f, sk().muted, false);
                lk.setPadding(dp(2), dp(2), dp(2), dp(2));
                Loc.direction(lk);
                c.addView(lk);
            }
        }
        return c;
    }

    /**
     * One colour chip of the hospital editor. A colour that belongs to another hospital of this roster comes back
     * dimmed, with no tap and with the owner's name on it; a free one takes the tap.
     */
    android.widget.FrameLayout colourChip(final int col, final int sel, final boolean on, final int owner) {
        android.widget.FrameLayout wrap = new android.widget.FrameLayout(a);
        View dot = new View(a);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(col);
        dot.setBackground(d);
        wrap.addView(dot, new android.widget.FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
        if (on) {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(Color.TRANSPARENT);
            ring.setStroke(dp(1), sk().txt);
            View rv = new View(a);
            rv.setBackground(ring);
            wrap.addView(rv, new android.widget.FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        }
        if (owner >= 0) {
            dot.setAlpha(0.32f);
            wrap.setContentDescription(Loc.f(R.string.colour_taken_by, a.hospName(owner)));
            return wrap;
        }
        wrap.setOnClickListener(v -> {
            a.sp.edit().putInt("hc" + sel, col).apply();
            a.animNext = false;
            a.render();
        });
        a.pressFx(wrap);
        return wrap;
    }

    View hospRow(final int hid, final boolean deletable) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(6), dp(8), dp(6));
        boolean selected = hid == sel;
        // every hospital sits on its own surface, not just the one being edited
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(selected ? sk().card : UiKit.blend(sk().bg, sk().card, 0.55f));
        bg.setCornerRadius(dp(sk().m.radiusSmall));
        a.edge(bg, 1, selected ? sk().acc : MainActivity.al(0x33, sk().line));
        row.setBackground(bg);
        View rail = new View(a);
        GradientDrawable rg = new GradientDrawable();
        rg.setColor(a.hospColor(hid));
        rg.setCornerRadius(dp(2));
        rail.setBackground(rg);
        LinearLayout.LayoutParams railLp = new LinearLayout.LayoutParams(dp(4), dp(35));
        railLp.setMarginEnd(dp(9));
        row.addView(rail, railLp);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        // the large line is the name in the language he is reading and the small one is the other language, so an
        // English screen leads with the English name (his instruction, 24 December)
        String nm = a.hospNameTop(hid).trim();
        if (nm.length() == 0) nm = Loc.f(R.string.sb_unnamed_n, MainActivity.ar(a.hids().indexOf(hid) + 1));
        TextView name = txt(nm, UiKit.T_BODY, sk().txt, true);
        TextView en = txt(a.hospNameUnder(hid), 10.5f, sk().muted, false);
        // the second line hugs the same edge the name starts from: an Arabic line under an English name drifted to
        // the far end of the row, away from the name it belongs to
        en.setTextAlignment(TextView.TEXT_ALIGNMENT_VIEW_START);
        // the work type he set reads beside the name: a private hospital, or one of two tracks, says which it is
        // the work line under the name can begin with the same word as the tag («خاص» beside «خاص / تعاقد»), and
        // then the row says the same thing twice. The line wins; the tag goes
        final String workLine = a.sp.contains("hk" + hid)
                ? Loc.s(a.sp.getInt("hk" + hid, 0) == 1 ? R.string.track_work_contract : R.string.track_work_basic) : null;
        String tag = a.typeTag(hid);
        if (tag != null && workLine != null && workLine.trim().startsWith(tag)) tag = null;
        if (tag == null) {
            col.addView(name);
        } else {
            LinearLayout nr = new LinearLayout(a);
            nr.setGravity(Gravity.CENTER_VERTICAL);
            nr.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
            tp.setMarginStart(dp(6));
            nr.addView(a.tagView(tag), tp);
            col.addView(nr);
        }
        if (en.getText().length() > 0) col.addView(en);
        // a hospital with two work tracks shows both track names on one small line
        if (a.trackOf(hid) >= 0) {
            String tracks = a.trackName(hid) + "  ·  " + a.trackName(a.trackOf(hid));
            col.addView(txt(tracks, 10.5f, sk().accInk, false));
        }
        // the work type saved in the edit dialog (hk<h>): shown only once one has been saved for this hospital
        if (workLine != null) col.addView(txt(workLine, 10.5f, sk().accInk, true));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
        clp.setMarginStart(dp(2));
        row.addView(col, clp);
        // a small camera button: this month's roster photo for this hospital (yyyy-MM, as RosterPhoto expects).
        // Filled in the accent when the photo is there and muted when it is not, the same as the calendar card: a
        // camera that looks the same either way tells him nothing about whether he has one for this month
        final String photoMonth = Sync.monthKey(a.periodStart());
        final boolean hasPhoto = RosterPhoto.file(a, hid, photoMonth).exists();
        LinearLayout cam = new LinearLayout(a);
        cam.setGravity(Gravity.CENTER_VERTICAL);
        cam.addView(new Glyphs.Icon(a, Glyphs.CAMERA, hasPhoto ? sk().cyan : sk().muted),
                new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView camLabel = a.tv(Loc.s(R.string.photo_short), 10, hasPhoto ? sk().cyan : sk().muted, true);
        camLabel.setPaddingRelative(dp(3), 0, 0, 0);
        cam.addView(camLabel);
        LinearLayout.LayoutParams stateLp = new LinearLayout.LayoutParams(dp(12), dp(12));
        stateLp.setMarginStart(dp(2));
        cam.addView(new Glyphs.Icon(a, hasPhoto ? Glyphs.CHECK : Glyphs.PLUS, sk().cyan), stateLp);
        cam.setContentDescription(Loc.s(hasPhoto ? R.string.photo_change : R.string.photo_add));
        cam.setOnClickListener(v -> {
            // the month of the period on screen, not the month of today
            RosterPhoto.open(a, hid, photoMonth);
        });
        a.pressFx(cam);
        row.addView(cam);
        if (deletable) {
            android.widget.FrameLayout del = new android.widget.FrameLayout(a);
            del.addView(new Glyphs.Icon(a, Glyphs.TRASH, sk().muted), new android.widget.FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            del.setContentDescription(Loc.s(R.string.sb_delete));
            del.setOnClickListener(v -> confirmDelete(hid));
            a.pressFx(del);
            row.addView(del, new LinearLayout.LayoutParams(dp(24), dp(24)));
        }
        row.setOnClickListener(v -> {
            if (sel == hid) { editHospital(hid); return; }
            sel = hid;
            a.render();
        });
        row.setMinimumHeight(dp(a.tablet() ? 56 : 48));
        // the camera and the delete are 24dp square, and the row itself answers a tap everywhere else: the finger
        // gets a 48dp area around each of the two, cut at the midpoint between them and at the row's own edges, so
        // the row's own tap keeps everything outside them
        Hit.fatFinger(a, row, 48);
        a.pressFx(row);
        return row;
    }

    /** One add path for the whole app: the record is made and its editor opened by MainActivity.addHospital. */
    void addHospital() { a.addHospital(); }

    void confirmDelete(final int hid) {
        new Dlg.Builder(a)
                .setMessage(Loc.s(R.string.s54))
                .setPositiveButton(Loc.s(R.string.s55), (d, w) -> removeHospital(hid))
                .setNegativeButton(Loc.s(R.string.s8), null).show();
    }

    /**
     * The record a new hospital would get in the roster in front of him: -1 when this roster already holds four,
     * -2 when the phone has no free record left. Pure, so the refusal is testable without a screen.
     */
    static int canAddHospital(DataLayer a) {
        // the cap counts hospitals, never records: two tracks of one hospital are one place, and counting records
        // refused a third hospital to a roster that held two (item 6)
        if (a.hospitals().size() >= DataLayer.MAX_PER_ROSTER) return -1;
        int nid = a.freeHid();
        return nid < 0 ? -2 : nid;
    }

    void removeHospital(int hid) {
        // a hospital another roster still holds is not this screen's to delete: the record is one thing for every
        // roster, so deleting it here would take it out of a roster he is not looking at (D6)
        if (a.sharedHosp(hid)) {
            android.widget.Toast.makeText(a, Loc.s(R.string.hosp_shared), android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        // a hospital's second track goes with it, so no track is left pointing at a record that is gone
        int track = a.trackOf(hid);
        if (track >= 0) a.deleteHospital(track);
        // one delete path. This was a second copy of it, key by key, and the copy had lost the line that deletes the
        // roster photos, so the next hospital to take the same free record inherited the deleted one's photos.
        a.deleteHospital(hid);
        List<Integer> ids = new ArrayList<>(a.hids());
        // the card stays on the hospital he was editing: deleting a different one used to send him back to the first
        sel = ids.isEmpty() ? -1 : (ids.contains(sel) ? sel : ids.get(0));
        a.animNext = false;
        a.render();
    }

    /** A colour tile: the same corner every control in this language uses, never a circle. */
    GradientDrawable tile() {
        GradientDrawable g = new GradientDrawable();
        // 6dp on a 22dp tile: the corner is visibly square on a swatch, and the ring sits inside it. A control's own
        // 14dp would round a tile this small into the circle the decision rules out
        g.setCornerRadius(Math.min(6, dp(sk().m.radiusSmall)));
        return g;
    }

    /**
     * The editor's colour and unit, held here and written on Save. They used to be written the moment he tapped
     * them, so backing out left a record half saved: colour and unit applied, name and target not. The name and the
     * target already worked this way.
     */
    int editColour = 0, editUnit = -1;

    /** Writes the two choices the editor was holding. Called by Save and by nothing else. */
    void writeColourAndUnit(int hid) {
        // a colour is an opaque ARGB value, so it is negative as an int: zero is the "nothing chosen" sentinel
        if (editColour != 0) a.sp.edit().putInt("hc" + hid, editColour).apply();
        if (editUnit > 0) a.setUnit(hid, editUnit);
        a.hidsC = null;
    }

    /**
     * The two targets the hospital editor writes, or null when either of them cannot be read. Both are decided in one
     * place, before the handler writes anything: a figure that is refused after the hospital was persisted is a
     * half-saved hospital, which is what the track's target used to do (the third review, item 4).
     */
    static TargetCount[] targetsToSave(String hospital, String track) {
        TargetCount h = TargetCount.parse(hospital);
        TargetCount t = track == null ? null : TargetCount.parse(track);
        if (h == null || (track != null && t == null)) return null;
        return new TargetCount[]{h, t};
    }

    android.app.AlertDialog editHospital(final int hid) {
        sel = hid;                       // the card stays on the hospital that was just made or tapped
        LinearLayout box = a.dialogBox();
        final android.app.AlertDialog dlg = a.styled(box);
        // what the editor starts from; the Save handler is the only place that writes them back
        editColour = a.hospColorRaw(hid);
        editUnit = a.unitOf(hid);
        box.addView(a.tv(Loc.s(R.string.sb_hosp_name), UiKit.T_TITLE, sk().txt, true));
        final EditText ar = a.field(a.sp.getString("h" + hid, ""), false);
        ar.setHint(Loc.s(R.string.sb_ar_hint));
        final EditText en = a.field(a.sp.getString("he" + hid, ""), false);
        en.setHint(Loc.s(R.string.sb_en_hint));
        box.addView(ar, a.gap());
        box.addView(en, a.gap());
        final TextView preview = a.tv("", UiKit.T_MICRO, sk().muted, false);
        preview.setPadding(dp(2), 0, dp(2), dp(8));
        box.addView(preview);
        // the work type of this hospital, stored as hk<h>: 0 is تكليف (the governmental assignment), 1 is تعاقد
        box.addView(a.tv(Loc.s(R.string.track_work_type), UiKit.T_MICRO, sk().muted, true));
        final int[] kind = {a.sp.getInt("hk" + hid, 0)};
        LinearLayout kr = new LinearLayout(a);
        kr.setPadding(0, dp(4), 0, dp(8));
        final TextView kBasic = a.pill(DataLayer.typeWord(0), sk().acc, kind[0] == 0);
        final TextView kContract = a.pill(DataLayer.typeWord(1), sk().acc, kind[0] == 1);
        kBasic.setOnClickListener(v -> { kind[0] = 0; a.setPillOn(kBasic, sk().acc, true); a.setPillOn(kContract, sk().acc, false); });
        kContract.setOnClickListener(v -> { kind[0] = 1; a.setPillOn(kBasic, sk().acc, false); a.setPillOn(kContract, sk().acc, true); });
        LinearLayout.LayoutParams k1 = new LinearLayout.LayoutParams(0, -2, 1);
        k1.setMarginEnd(dp(4));
        kr.addView(kBasic, k1);
        kr.addView(kContract, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(kr);
        // The unit belongs to this step, not only to the roster's target card: it is what turns the monthly target
        // from hours into shifts, and the first-run flow asks for the target here. The pills write the same htu_ key
        // through the same a.setUnit the roster uses, so there is one setting with two ways in, not two settings.
        box.addView(a.tv(Loc.s(R.string.start_unit), UiKit.T_MICRO, sk().muted, true));
        LinearLayout ur = new LinearLayout(a);
        ur.setPadding(0, dp(4), 0, dp(8));
        final TextView[] up = new TextView[DataLayer.UNITS.length];
        for (int i = 0; i < up.length; i++) {
            final int u = DataLayer.UNITS[i];
            // the number and the word are separate runs: with the «س» stuck to the digits the label was shaped as
            // one Arabic run and «١٢» came out «٢١». One accent for every selected state on the sheet
            up[i] = a.pill(MainActivity.ar(u) + " " + Loc.s(R.string.target_unit_h), sk().acc, editUnit == u);
            up[i].setTextSize(sp(UiKit.T_SMALL));
            up[i].setOnClickListener(v -> {
                // held, not written: the editor is not saved yet, and Back must leave nothing behind
                editUnit = u;
                for (int q = 0; q < up.length; q++) a.setPillOn(up[q], sk().acc, DataLayer.UNITS[q] == u);
                a.animNext = false;
            });
            ur.addView(up[i], a.weight());
        }
        box.addView(ur);
        // The colour, so the first hospital is his from the first screen: the same hc<h> key the roster and the
        // calendar read, written on the tap.
        box.addView(a.tv(Loc.s(R.string.start_colour), UiKit.T_MICRO, sk().muted, true));
        LinearLayout cr = new LinearLayout(a);
        cr.setPadding(0, dp(6), 0, dp(10));
        final android.view.View[] dots = new android.view.View[MainActivity.PALETTE.length];
        for (int i = 0; i < dots.length; i++) {
            final int colour = MainActivity.PALETTE[i];
            android.view.View dot = new android.view.View(a);
            if (Ctrl.on()) {
                dot.setBackground(Ctrl.swatch(colour, a.hospColor(hid) == MainActivity.matte(colour)));
            } else {
                GradientDrawable dg = new GradientDrawable();
                dg.setShape(GradientDrawable.OVAL);
                dg.setColor(colour);
                if (a.hospColor(hid) == MainActivity.matte(colour)) dg.setStroke(dp(2), sk().acc);
                dot.setBackground(dg);
            }
            // a colour another hospital of this roster already wears is locked here too: the same rule wherever the
            // palette is offered, so a colour cannot be taken in one screen and refused in the other
            final int owner = a.colourOwner(colour, a.rosterOf(hid), hid);
            dot.setContentDescription(owner >= 0
                    ? Loc.f(R.string.colour_taken_by, a.hospName(owner))
                    : Loc.s(R.string.start_colour));
            if (owner >= 0) dot.setAlpha(0.32f);
            dot.setOnClickListener(v -> {
                if (owner >= 0) {
                    android.widget.Toast.makeText(a, Loc.f(R.string.colour_taken_by, a.hospName(owner)),
                            android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                // held, not written, like the unit above
                editColour = colour;
                for (int q = 0; q < dots.length; q++) {
                    if (Ctrl.on()) {
                        dots[q].setBackground(Ctrl.swatch(MainActivity.PALETTE[q],
                                MainActivity.matte(MainActivity.PALETTE[q]) == MainActivity.matte(colour)));
                        continue;
                    }
                    GradientDrawable g2 = tile();
                    g2.setColor(MainActivity.PALETTE[q]);
                    if (MainActivity.matte(MainActivity.PALETTE[q]) == MainActivity.matte(colour)) g2.setStroke(dp(2), sk().acc);
                    dots[q].setBackground(g2);
                }
            });
            dots[i] = dot;
            // one grid: the tile is the same height family as a chip and sits on the same 8dp rhythm
            // ten tiles and nine gaps have to fit the sheet's own width: 24 and 6 is the largest pair that does
            int tile = Ctrl.LANG == Ctrl.SQUIRCLE ? 24 : 22;
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(tile), dp(tile));
            dl.setMarginEnd(dp(Ctrl.LANG == Ctrl.SQUIRCLE ? 6 : 6));
            cr.addView(dot, dl);
        }
        box.addView(cr);
        // the monthly target, in the unit chosen just above it
        box.addView(a.tv(Loc.s(R.string.start_target), UiKit.T_MICRO, sk().muted, true));
        TargetCount t0 = a.target(hid);
        final EditText tgt = a.fieldFrac(t0.isSet() ? DataLayer.numLoc(t0.value()) : "");
        // the field says what to type: an empty grey box left him guessing. A short hint, so it cannot be cut at the
        // field's edge in either language, and the digits sit in the line by the same rule as every other number
        tgt.setHint(Loc.s(R.string.setup_target_hint));
        tgt.setHintTextColor(sk().muted);
        tgt.setTextColor(sk().txt);
        box.addView(tgt, a.gap());
        // two work tracks: the switch adds the second record, or moves its shifts back after asking first
        box.addView(a.tv(Loc.s(R.string.track_two_tracks), UiKit.T_SMALL, sk().txt, true));
        final LinearLayout swSlot = new LinearLayout(a);
        swSlot.setPadding(0, 0, 0, dp(6));   // the switch sat against the Save button with no room between them
        box.addView(swSlot);
        final LinearLayout tracksBox = new LinearLayout(a);
        tracksBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(tracksBox);
        final EditText[] tn = new EditText[2];
        final String[] typed = new String[2];
        // the track's own target, on the hospital's page (reviewer M3): it was reachable only by tapping the track's
        // line on Today or Statistics, so a hospital that read short beside a track he never opened was a puzzle
        final EditText[] tt = new EditText[1];
        final String[] typedTarget2 = new String[1];
        final Runnable[] refresh = new Runnable[1];
        final BoolCb[] onTwo = new BoolCb[1];
        final boolean[] wantTwo = {a.trackOf(hid) >= 0};
        refresh[0] = () -> {
            int t = a.trackOf(hid);
            for (int i = 0; i < 2; i++) if (tn[i] != null) typed[i] = tn[i].getText().toString();
            if (tt[0] != null) typedTarget2[0] = tt[0].getText().toString();
            if (t < 0 && !wantTwo[0]) typed[1] = null;
            swSlot.removeAllViews();
            swSlot.addView(toggle(t >= 0 || wantTwo[0], onTwo[0]));
            tracksBox.removeAllViews();
            tn[0] = null;
            tn[1] = null;
            tt[0] = null;
            // the track's fields follow the switch, not the stored record: a track switched off is still there
            // until Save, so its name and target stay hidden from the moment he turns it off (reviewer M4)
            if (wantTwo[0]) {
                tn[0] = a.field(typed[0] != null ? typed[0] : a.sp.getString("tn" + hid, ""), false);
                tn[0].setHint(Loc.s(R.string.track_name_1));
                tn[1] = a.field(typed[1] != null ? typed[1] : a.sp.getString("tn" + t, ""), false);
                tn[1].setHint(Loc.s(R.string.track_name_2));
                tracksBox.addView(tn[0], a.gap());
                tracksBox.addView(tn[1], a.gap());
                // the track's target, in the same field and the same units as the hospital's above it: a second
                // record with a target he can only reach from another screen reads as a figure with no cause
                if (t >= 0) {
                    tracksBox.addView(a.tv(Loc.s(R.string.track_target), UiKit.T_MICRO, sk().muted, true));
                    TargetCount t2 = a.target(t);
                    tt[0] = a.fieldFrac(typedTarget2[0] != null ? typedTarget2[0]
                            : t2.isSet() ? DataLayer.numLoc(t2.value()) : "");
                    tt[0].setHint(Loc.s(R.string.setup_target_hint));
                    tt[0].setHintTextColor(sk().muted);
                    tt[0].setTextColor(sk().txt);
                    tracksBox.addView(tt[0], a.gap());
                }
            }
        };
        onTwo[0] = on -> {
            if (on) {
                // the record is written on Save, not here: flipping the switch and backing out used to leave a
                // second, unnamed record behind, and with the four-hospital guard it also took a place
                if (a.freeHid() < 0) {
                    android.widget.Toast.makeText(a, Loc.s(R.string.track_no_room), android.widget.Toast.LENGTH_LONG).show();
                    wantTwo[0] = false;
                } else wantTwo[0] = true;
                refresh[0].run();
            } else {
                new Dlg.Builder(a)
                        .setMessage(Loc.s(R.string.track_remove_q))
                        .setPositiveButton(Loc.s(R.string.s55), (d, w) -> {
                            // nothing is moved here (reviewer M4): turning the switch off used to move every shift
                            // and delete the record at once, so backing out of the page left the roster changed with
                            // no Save behind it. The switch only records the choice; Save does the move.
                            wantTwo[0] = false;
                            refresh[0].run();
                        })
                        .setNegativeButton(Loc.s(R.string.s8), (d, w) -> refresh[0].run())
                        .show();
            }
        };
        refresh[0].run();
        final Runnable upd = () -> {
            String arNow = ar.getText().toString().trim();
            String enNow = en.getText().toString().trim();
            if (arNow.length() == 0) { preview.setText(""); return; }
            String shown = enNow.length() > 0 ? enNow : HospName.en(a.getResources(), arNow);
            preview.setText(Loc.s(R.string.sb_shows_as) + shown);
        };
        upd.run();
        TextWatcher tw = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable e) { upd.run(); }
        };
        ar.addTextChangedListener(tw);
        en.addTextChangedListener(tw);
        TextView save = a.tv(Loc.s(R.string.s27), UiKit.T_BODY, Ctrl.on() ? Ctrl.primaryInk(sk().acc) : sk().onAcc, true);
        save.setGravity(Gravity.CENTER);
        if (Ctrl.on()) {
            save.setBackground(Ctrl.primary(sk().acc));
            save.setPadding(dp(8), dp(Ctrl.actionPadV()), dp(8), dp(Ctrl.actionPadV()));
        } else {
            // the merged theme's accent comes from the wallpaper and can be pale: a fill takes the value its ink
            // needs, which is the rule every other button in the app already follows
            save.setBackground(a.softBox(UiKit.merged(UiKit.CUR) ? UiKit.solid(sk().acc) : sk().acc, 0));
            save.setPadding(dp(8), dp(12), dp(8), dp(12));
        }
        save.setOnClickListener(v -> {
            String arName = ar.getText().toString().trim();
            // a hospital with no name is not saved, and a name already used in this roster is refused: both used to
            // go in silently, and a blank card is a hospital he cannot tell from another
            if (!a.isTrack(hid) && arName.length() == 0) { a.refuse(ar, Loc.s(R.string.name_needed)); return; }
            if (a.nameTakenInRoster(hid, arName)) { a.refuse(ar, Loc.s(R.string.name_taken)); return; }
            // both targets are read and checked before anything is written: a stray letter used to be dropped and
            // the old value kept without a word, and the track's figure was parsed at the end of the handler, after
            // the hospital had been persisted and the prefs written (the third review, item 4)
            final TargetCount[] both = targetsToSave(tgt.getText().toString(),
                    tt[0] == null ? null : tt[0].getText().toString());
            if (both == null) {
                // the field that was refused is the one that carries the bad figure: the track's when it has one
                EditText bad = tt[0] != null && TargetCount.parse(tt[0].getText().toString()) == null ? tt[0] : tgt;
                a.refuse(bad, Loc.s(R.string.target_bad));
                return;
            }
            final TargetCount typedTarget = both[0], typedTrackTarget = both[1];
            // the same Arabic name in another roster is allowed, but he is told: it is saved either way
            if (arName.length() > 0) {
                for (int o : a.allHids()) {
                    if (o != hid && !a.sharesRoster(o, hid) && a.sp.getString("h" + o, "").trim().equals(arName)) {
                        android.widget.Toast.makeText(a, Loc.s(R.string.track_dup_roster), android.widget.Toast.LENGTH_LONG).show();
                        break;
                    }
                }
            }
            // the second record is created here, with his Save, so backing out of the dialog changes nothing
            int track = a.trackOf(hid);
            // a track switched off is moved and removed here too, on the same Save: the switch alone used to move
            // every shift and delete the record before anything was saved (reviewer M4)
            final boolean dropTrack = track >= 0 && !wantTwo[0];
            // a hospital the add button opened the editor for does not exist yet: Save is what makes it, and it is
            // made before the second record is asked for. A track cannot hang under a hospital that is not in the
            // roster, so creating it first left the switch on and the second record missing.
            a.persistHospital(hid);
            if (wantTwo[0] && track < 0) { track = a.addTrack(hid); wantTwo[0] = track >= 0; }
            if (!wantTwo[0] && track < 0) track = -1;
            if (dropTrack) {
                // a shift on the same day and kind stops the whole move: the page stays open and nothing is written
                String clash = a.db().moveHospital(track, hid);
                if (clash != null) { android.widget.Toast.makeText(a, Loc.f(R.string.track_clash, clash), android.widget.Toast.LENGTH_LONG).show(); return; }
                // the track is the hospital's own record, not a hospital: it goes even when the hospital is shared
                a.deleteTrack(track);
                track = -1;
                a.hidsC = null;
            }
            android.content.SharedPreferences.Editor e = a.sp.edit()
                    .putString("h" + hid, arName)
                    .putString("he" + hid, en.getText().toString().trim())
                    .putInt("hk" + hid, kind[0]);
            if (tn[0] != null) e.putString("tn" + hid, tn[0].getText().toString().trim());
            if (tn[1] != null && track >= 0) e.putString("tn" + track, tn[1].getText().toString().trim());
            e.apply();
            // the two choices the editor was holding, written here and only here
            writeColourAndUnit(hid);
            a.setTarget(hid, typedTarget);
            // the track's target is written with the hospital's, on the same Save
            if (track >= 0 && typedTrackTarget != null) a.setTarget(track, typedTrackTarget);
            a.hidsC = null;
            dlg.dismiss();
            a.render();
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout(a.dialogWidth(0.92f), -2);
        return dlg;
    }

    // ---------- roster + target ----------
    // ---------- look ----------
    View languageSegment() {
        LinearLayout seg = new LinearLayout(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(sk().s2);
        // the segmented control takes the app's corner, and the chosen side a step inside it
        bg.setCornerRadius(dp(Ctrl.CORNER));
        a.edge(bg, 1, sk().line);
        seg.setBackground(bg);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        final String[] modes = {"ar", "en", "device"};
        final int[] names = {R.string.lang_ar, R.string.lang_en, R.string.lang_dev};
        final String cur = a.sp.getString("lang", "device");
        for (int i = 0; i < 3; i++) {
            final String mode = modes[i];
            boolean on = cur.equals(mode);
            TextView t = txt(Loc.s(names[i]), UiKit.T_MICRO, on ? sk().txt : sk().muted, on);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(7), 0, dp(7));
            t.setMaxLines(1);
            if (on) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(sk().card);
                g.setCornerRadius(dp(Math.max(2, Ctrl.CORNER - 2)));
                a.edge(g, 1, sk().line);
                t.setBackground(g);
            }
            t.setOnClickListener(v -> a.switchLang(mode));
            seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return seg;
    }

    // ---------- backup ----------
    // ---------- pages ----------
    void openPage(int p) { a.openPage(p); }

    /** The last settings write, so a burst of keystrokes writes once instead of once per character. */
    private Runnable pendingSave;
    private final android.os.Handler saveH = new android.os.Handler(android.os.Looper.getMainLooper());

    private void later(final Runnable r) {
        if (pendingSave != null) saveH.removeCallbacks(pendingSave);
        pendingSave = r;
        saveH.postDelayed(r, 450);
    }

    void rosterPage(LinearLayout root) {
        // the hospitals card first: add, rename, colour, delete and the roster photo are all reached from here
        root.addView(hospCard(), fullLp());
        List<Integer> ids = a.hids();
        if (ids.isEmpty()) return;
        if (sel < 0 || !ids.contains(sel)) sel = ids.get(0);
        final int h = sel;
        final TargetCount t0 = a.target(h);

        LinearLayout tc = card();
        tc.addView(head(Glyphs.TARGET, Loc.s(R.string.sb_target), a.hospName(h), a.hospText(h)));
        // which hospital this card edits, as chips across the top of it. The name on the head is a caption, so the
        // only way to reach the second hospital's target was one screen back on the board's hospitals card, and
        // from here the card looked as if صيدناوي were the only hospital he had.
        android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(a);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(a);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        chipRow.setPadding(0, dp(2), 0, dp(2));
        for (final int id : ids) {
            String sn = a.hospNameShort(id).trim();
            if (sn.length() == 0) sn = a.hospName(id);
            TextView p = a.pill(sn, sk().green, id == h);
            p.setTextSize(sp(UiKit.T_SMALL));
            p.setContentDescription(Loc.s(R.string.sb_target) + " " + a.hospName(id));
            p.setOnClickListener(v -> {
                if (sel == id) return;
                sel = id;
                a.animNext = false;
                a.render();
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.setMarginEnd(dp(6));
            chipRow.addView(p, plp);
        }
        hsv.addView(chipRow);
        LinearLayout.LayoutParams hsvLp = new LinearLayout.LayoutParams(-1, -2);
        hsvLp.topMargin = dp(2);
        tc.addView(hsv, hsvLp);
        // the count he types is the target, and the chips only say what one shift is worth here: a chip never
        // rewrites the count (rule 3). The sheet on Today saves through the same two calls, so both agree.
        final EditText es = a.fieldFrac(t0.isSet() ? DataLayer.numLoc(t0.value()) : "");
        es.setContentDescription(Loc.s(R.string.target_shifts));
        tc.addView(es, a.gap());
        LinearLayout ur = new LinearLayout(a);
        final TextView[] pills = new TextView[DataLayer.UNITS.length];
        for (int i = 0; i < pills.length; i++) {
            final int u = DataLayer.UNITS[i];
            final TextView p = a.pill(MainActivity.ar(u) + " " + Loc.s(R.string.target_unit_h), sk().acc, a.unitOf(h) == u);
            p.setTextSize(sp(UiKit.T_SMALL));
            pills[i] = p;
            p.setOnClickListener(v -> {
                a.setUnit(h, u);
                for (int q = 0; q < pills.length; q++) a.setPillOn(pills[q], sk().acc, DataLayer.UNITS[q] == u);
                a.animNext = false;
            });
            ur.addView(p, a.weight());
        }
        tc.addView(ur);
        // government or private, next to the target because it changes what the target and the price mean: a
        // government hospital is on a monthly salary, so the earnings sheet gives it no price field and leaves it
        // out of the estimate. The words say so, so the setting is not a bare toggle he has to guess at.
        TextView hl = txt(Loc.s(R.string.htype_row), 10.5f, sk().muted, false);
        hl.setPadding(dp(2), dp(6), dp(2), dp(4));
        tc.addView(hl);
        LinearLayout tr = new LinearLayout(a);
        final String[] TYPES = {DataLayer.PAY_SALARY, DataLayer.PAY_SHIFT};
        final TextView[] tpills = new TextView[TYPES.length];
        for (int i = 0; i < TYPES.length; i++) {
            final String ty = TYPES[i];
            final TextView p = a.pill(Loc.s(DataLayer.PAY_SALARY.equals(ty) ? R.string.htype_gov : R.string.htype_priv),
                    sk().green, a.payType(h).equals(ty));
            p.setTextSize(sp(UiKit.T_SMALL));
            tpills[i] = p;
            p.setOnClickListener(v -> {
                if (a.payType(h).equals(ty)) return;
                a.setPayType(h, ty);
                for (int q = 0; q < tpills.length; q++)
                    a.setPillOn(tpills[q], sk().green, TYPES[q].equals(ty));
                a.animNext = false;
                // the line under the pills is drawn from the pay type, so the page is drawn again: the note about a
                // monthly salary used to appear only after he left the page and came back (the fourth review, item 5)
                a.render();
            });
            tr.addView(p, a.weight());
        }
        tc.addView(tr);
        // the reason in words: a monthly salary means no shift price and no place in the estimate, which is the
        // question he asked when the exclusion was added
        if (!a.paidPerShift(h)) {
            TextView why = txt(Loc.s(R.string.htype_salary_note), 11, sk().muted, false);
            why.setPadding(dp(2), dp(4), dp(2), 0);
            Loc.direction(why);
            tc.addView(why);
        }
        // saved when he leaves the box or presses done, not on every keystroke. A value that is not a count yet (half
        // typed, or a stray letter) is not saved as no target: the box says so and the saved target stays what it was
        final String[] shownTarget = {es.getText().toString()};
        es.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) return;
            String now = es.getText().toString();
            if (now.equals(shownTarget[0])) return;
            TargetCount t = TargetCount.parse(now);
            if (t == null) { es.setError(Loc.s(R.string.target_bad)); return; }
            es.setError(null);
            shownTarget[0] = now;
            a.setTarget(h, t);
            a.animNext = false;
        });
        es.setOnEditorActionListener((tv, actionId, ev) -> { es.clearFocus(); return true; });
        root.addView(tc, fullLp());

        LinearLayout cc = card();
        cc.addView(head(Glyphs.CYCLE, Loc.s(R.string.sb_cycle), null, sk().muted));
        final EditText sd = a.field(MainActivity.ar(a.startDay()), true);
        sd.setHint(Loc.s(R.string.cycle_day_hint));
        cc.addView(a.valueRow(Loc.s(R.string.s58s), sd));
        // saved when he is done with the box, and a day that is not 1..28 is refused with the reason: clamping it
        // silently wrote 1 for a day he never chose, and saving on every keystroke wrote 1 while he was typing 15
        sd.setOnFocusChangeListener((v, hasFocus) -> { if (!hasFocus) saveDay(sd); });
        sd.setOnEditorActionListener((tv, actionId, ev) -> { sd.clearFocus(); return true; });
        root.addView(cc, fullLp());

        LinearLayout sc = card();
        sc.addView(head(Glyphs.CLOCK, Loc.s(R.string.shift_times), null, sk().muted));
        sc.addView(txt(Loc.s(R.string.shift_times_hint), UiKit.T_MICRO, sk().muted, false));
        // one head over each column, so every box on the page says what it holds
        LinearLayout hdr = new LinearLayout(a);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setPadding(0, dp(10), 0, 0);
        hdr.addView(new android.view.View(a), new LinearLayout.LayoutParams(0, 1, 1));
        hdr.addView(colHead(Loc.s(R.string.roster_start)), colLp());
        hdr.addView(colHead(Loc.s(R.string.roster_end)), colLp());
        sc.addView(hdr);
        for (int k = 0; k < 10; k++) {
            if (!ShiftTimes.timed(k) || ShiftStore.retired(k)) continue;
            final boolean combo = (k == ShiftTimes.AC || k == ShiftTimes.BC);
            LinearLayout rowT = new LinearLayout(a);
            rowT.setGravity(Gravity.CENTER_VERTICAL);
            rowT.setPadding(0, dp(6), 0, 0);
            LinearLayout nameCol = new LinearLayout(a);
            nameCol.setOrientation(LinearLayout.VERTICAL);
            nameCol.addView(txt(MainActivity.KIND_NAME[k], UiKit.T_BODY, sk().txt, true));
            // AC is A then the night and BC is B then the night, so their start is the first half's start.
            // The row says that instead of showing one box where the other rows show two.
            final int first = combo ? (k == ShiftTimes.AC ? ShiftTimes.A : ShiftTimes.B) : -1;
            if (combo) nameCol.addView(txt(Loc.f(R.string.roster_combo_note, MainActivity.KIND_NAME[first]), UiKit.T_MICRO, sk().muted, false));
            // name at the leading edge, the two columns at the trailing edge, the slack in between: the same
            // arrangement on every row whether or not the row has an editable start hour
            rowT.addView(nameCol);
            rowT.addView(new android.view.View(a), new LinearLayout.LayoutParams(0, 1, 1));
            if (combo) {
                TextView st = txt(TodayScreen.hhmm(ShiftTimes.start(first)), UiKit.T_BODY, sk().muted, false);
                st.setGravity(Gravity.CENTER);
                rowT.addView(st, colLp());
            } else {
                final int kk = k;
                final EditText e1 = a.field(MainActivity.ar(ShiftTimes.start(k) / 60), true);
                e1.setContentDescription(Loc.f(R.string.roster_start_of, MainActivity.KIND_NAME[k]));
                // saved when he is done with the box: typing "1" on the way to "18" used to write a start of 01:00
                // and shift every length on the roster for a moment, and an hour outside 0..23 was clamped to 0 or
                // 23 without a word
                e1.setOnFocusChangeListener((v, hasFocus) -> { if (!hasFocus) saveHour(e1, kk, true); });
                e1.setOnEditorActionListener((tv, actionId, ev) -> { e1.clearFocus(); return true; });
                rowT.addView(e1, colLp());
            }
            // the end on the clock, not a length: the length is worked out from the two times and never written
            // (decision 9). The stored value stays the length, so every count it feeds is the same as before.
            if (combo) {
                LinearLayout endCell = new LinearLayout(a);
                endCell.setGravity(Gravity.CENTER);
                TextView en = txt(TodayScreen.hhmm(ShiftStore.END_MIN[k]), UiKit.T_BODY, sk().muted, false);
                en.setGravity(Gravity.CENTER);
                endCell.addView(en);
                // a combo ends on the clock at its own start (AC and BC end 32 hours in, which the clock reads as
                // 08:00), so the row said "08:00 to 08:00", a shift of no length. The same plus-one the Today screen
                // carries says it runs into the next day, in both languages and with no word to translate
                if (TodayScreen.crossesMidnight(k)) {
                    TextView plus = txt(Loc.rtl ? "+" + MainActivity.ar(1) : "+1", UiKit.T_MICRO, sk().muted, true);
                    plus.setContentDescription(Loc.s(R.string.next_day));
                    plus.setPaddingRelative(a.dp(3), 0, 0, 0);
                    endCell.addView(plus);
                }
                rowT.addView(endCell, colLp());
            } else {
                final int kk = k;
                final EditText e2 = a.field(MainActivity.ar(ShiftTimes.endHour(k)), true);
                e2.setContentDescription(Loc.f(R.string.roster_end_of, MainActivity.KIND_NAME[k]));
                e2.setOnFocusChangeListener((v, hasFocus) -> { if (!hasFocus) saveHour(e2, kk, false); });
                e2.setOnEditorActionListener((tv, actionId, ev) -> { e2.clearFocus(); return true; });
                rowT.addView(e2, colLp());
            }
            sc.addView(rowT);
        }
        root.addView(sc, fullLp());
    }

    /** Reads a number the way he types it: Arabic-Indic digits included, since the fields are filled with them. */
    static String plainDigits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') b.append((char) ('0' + ch - '\u0660'));
            else if (ch >= '\u06F0' && ch <= '\u06F9') b.append((char) ('0' + ch - '\u06F0'));
            else b.append(ch);
        }
        return b.toString();
    }

    /**
     * Saves an hour of the clock typed in a roster box: 0..23, or nothing. Anything else is refused on the field and
     * the roster's times do not move.
     */
    void saveHour(EditText e, int k, boolean start) {
        int v;
        try { v = Integer.parseInt(plainDigits(e.getText().toString()).trim()); }
        catch (Exception bad) { a.refuse(e, Loc.s(R.string.hour_bad)); return; }
        if (v < 0 || v > 23) { a.refuse(e, Loc.s(R.string.hour_bad)); return; }
        e.setError(null);
        int was = start ? ShiftTimes.start(k) : ShiftTimes.hours(k);
        int now = start ? v * 60 : ShiftTimes.lengthTo(k, v);
        if (start) a.sp.edit().putInt("st_" + k, now).apply();
        else a.sp.edit().putInt("sh_" + k, now).apply();
        a.applyTimes(a.sp);
        if (was == now) return;
        // the alerts are booked from these hours: a D moved from 8 to 7 went on ringing for an 8 o'clock shift until
        // the next time a shift was saved
        final android.content.Context app = a.getApplicationContext();
        MainActivity.WORK.execute(() -> {
            try { Reminder.rescheduleAll(app); Reminder.scheduleAsk(app); ShiftWidget.refresh(app); } catch (Exception ignored) {}
        });
    }

    /**
     * Saves a day of the month typed in a box: 1..28, or nothing. A value outside that range, or one that is not a
     * number, is refused on the field with the reason and the saved day does not move.
     */
    void saveDay(EditText e) {
        String txt = e.getText().toString().trim();
        if (txt.equals(shownDay())) return;
        int v;
        try { v = Integer.parseInt(plainDigits(txt).trim()); } catch (Exception bad) { a.refuse(e, Loc.s(R.string.day_bad)); return; }
        if (v < 1 || v > 28) { a.refuse(e, Loc.s(R.string.day_bad)); return; }
        e.setError(null);
        a.sp.edit().putInt("startday", v).apply();
        a.periodOffset = a.reqMode ? 1 : 0;
    }

    /** What the box showed when it was built, so leaving it untouched writes nothing. */
    String shownDay() {
        return MainActivity.ar(a.startDay());
    }

    static int intOf(String s, int dflt) {
        try { return Integer.parseInt(plainDigits(s).trim()); } catch (Exception e) { return dflt; }
    }

    /** The travel gap as typed: minutes, and nothing outside what a day can hold. */
    void saveTravelGap(EditText e) {
        int v;
        try { v = Integer.parseInt(Extras.latinDigits(e.getText().toString()).trim()); }
        catch (Exception bad) { e.setText(MainActivity.ar(a.travelGap())); return; }
        a.setTravelGap(v);
        e.setText(MainActivity.ar(a.travelGap()));
    }

    void alertsPage(LinearLayout root) {
        LinearLayout c = card();
        c.addView(head(Glyphs.BELL, Loc.s(R.string.sb_alerts), null, sk().muted));
        // A refused notification permission is a reminder that fires and says nothing at all, so the page says
        // that plainly while it is missing instead of leaving the switches below looking like they work.
        if (!Reminder.canNotify(a) && android.os.Build.VERSION.SDK_INT >= 33) {
            LinearLayout ntf = new LinearLayout(a);
            ntf.setOrientation(LinearLayout.VERTICAL);
            LinearLayout nl = new LinearLayout(a);
            nl.setGravity(Gravity.CENTER_VERTICAL);
            nl.setMinimumHeight(a.dp(48));
            nl.addView(a.tv(Loc.s(R.string.notif_row), 14, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
            nl.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, sk().muted, false));
            ntf.addView(nl);
            ntf.addView(a.note(Loc.s(R.string.notif_hint)));
            ntf.setOnClickListener(v -> a.askNotifications());
            a.pressFx(ntf);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
            nlp.topMargin = a.dp(10);
            c.addView(ntf, nlp);
        }
        final Runnable save = () -> a.rescheduleReminders();
        final boolean[] pre = {a.sp.getBoolean("remind", false)};
        c.addView(a.switchRow(Loc.s(R.string.s61), pre, () -> {
            a.sp.edit().putBoolean("remind", pre[0]).apply();
            save.run();
        }));
        // the alerts before a shift: a list now, longest first, each one its own row (his words, 22 Dec)
        c.addView(leadBlock(save));
        // a real alert one minute out, through the same path a shift alert takes, so he can hear and see it instead
        // of reading a description of it. Nothing is written to the roster and nothing is recorded as a shift.
        LinearLayout tryBox = new LinearLayout(a);
        tryBox.setOrientation(LinearLayout.VERTICAL);
        tryBox.addView(button(Loc.s(R.string.try_alert), false, () -> {
            Reminder.scheduleTest(a);
            android.widget.Toast.makeText(a, Loc.s(R.string.try_alert_note), android.widget.Toast.LENGTH_LONG).show();
        }));
        tryBox.addView(a.note(Loc.s(R.string.try_alert_note)));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = a.dp(10);
        c.addView(tryBox, tlp);
        // how little time between two hospitals he counts as a warning: his own travel time, not the app's guess
        final EditText tg = a.field(MainActivity.ar(a.travelGap()), true);
        c.addView(a.valueRow(Loc.s(R.string.travel_gap_row), tg));
        tg.setOnFocusChangeListener((v, hasFocus) -> { if (!hasFocus) saveTravelGap(tg); });
        tg.setOnEditorActionListener((tv, actionId, ev) -> { tg.clearFocus(); return true; });
        // The phone's own battery saving is what actually kills alarms, and no app can lift it without a tap.
        // The offer is only there while there is something to do: once the app is exempt it goes, and on a phone
        // that keeps its own autostart switch the row becomes that step instead of repeating the first one.
        boolean askExempt = !Awake.exempt(a);
        // by capability: whatever this phone can actually open, no brand list and no dead row
        Intent maker = askExempt ? null : Awake.secondStep(a);
        if (askExempt || maker != null) {
            LinearLayout batt = new LinearLayout(a);
            batt.setOrientation(LinearLayout.VERTICAL);
            LinearLayout bl = new LinearLayout(a);
            bl.setGravity(Gravity.CENTER_VERTICAL);
            bl.setMinimumHeight(a.dp(48));
            bl.addView(a.tv(Loc.s(askExempt ? R.string.batt_row : R.string.batt_oem_row), 14, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
            bl.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, sk().muted, false));
            batt.addView(bl);
            batt.addView(a.note(Loc.s(askExempt ? R.string.batt_hint : R.string.batt_oem)));
            batt.setOnClickListener(v -> { if (askExempt) Awake.ask(a); else Awake.open(a); });
            a.pressFx(batt);
            LinearLayout.LayoutParams battLp = new LinearLayout.LayoutParams(-1, -2);
            battLp.topMargin = a.dp(14);
            c.addView(batt, battLp);
        }
        // A second, separate answer the phone owes us: exact alarms. Without it every reminder is booked
        // inexactly, so the row is there while the permission is missing and gone once it is granted.
        if (!Awake.exactOk(a)) {
            LinearLayout ex = new LinearLayout(a);
            ex.setOrientation(LinearLayout.VERTICAL);
            LinearLayout el = new LinearLayout(a);
            el.setGravity(Gravity.CENTER_VERTICAL);
            el.setMinimumHeight(a.dp(48));
            el.addView(a.tv(Loc.s(R.string.exact_row), 14, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
            el.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, sk().muted, false));
            ex.addView(el);
            ex.addView(a.note(Loc.s(R.string.exact_hint)));
            // a phone with no exact-alarm page gets told so: opening the battery page instead let him believe
            // he had granted exact alarms when all he had granted was a battery exemption
            ex.setOnClickListener(v -> {
                if (Awake.askExact(a)) return;
                android.widget.Toast.makeText(a, Loc.s(R.string.exact_no_page), android.widget.Toast.LENGTH_LONG).show();
            });
            a.pressFx(ex);
            LinearLayout.LayoutParams exLp = new LinearLayout.LayoutParams(-1, -2);
            exLp.topMargin = a.dp(10);
            c.addView(ex, exLp);
        }
        // The third answer the phone owes the alert: whether it may cover the lock screen. Android 14 made that a
        // permission, and without it the alert still fires but only as a normal notification - which the row says in
        // plain words, so he can tell the difference without reading a log.
        if (!Awake.fullScreenOk(a)) {
            LinearLayout fs = new LinearLayout(a);
            fs.setOrientation(LinearLayout.VERTICAL);
            LinearLayout fl = new LinearLayout(a);
            fl.setGravity(Gravity.CENTER_VERTICAL);
            fl.setMinimumHeight(a.dp(48));
            fl.addView(a.tv(Loc.s(R.string.fsi_row), 14, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
            fl.addView(a.tv(Loc.en ? "\u203a" : "\u2039", 20, sk().muted, false));
            fs.addView(fl);
            fs.addView(a.note(Loc.s(R.string.fsi_hint)));
            fs.setOnClickListener(v -> {
                if (Awake.askFullScreen(a)) return;
                android.widget.Toast.makeText(a, Loc.s(R.string.fsi_no_page), android.widget.Toast.LENGTH_LONG).show();
            });
            a.pressFx(fs);
            LinearLayout.LayoutParams fsLp = new LinearLayout.LayoutParams(-1, -2);
            fsLp.topMargin = a.dp(10);
            c.addView(fs, fsLp);
        }
        root.addView(c, fullLp());
    }

    /** One row of the picker: its dot, its name and a check when it is the look on the phone. */
    LinearLayout lookRow(final int t, Selection cur) {
        // following the phone is a mode, not a side: its row is ticked when the app follows, whatever the phone shows
        final boolean on = t == UiKit.FOLLOW_SYSTEM
                ? cur.mode == Selection.FOLLOW
                : Selection.familyOf(t) == cur.family
                        && cur.mode == (UiKit.FAMILIES[cur.family].day == t ? Selection.DAY : Selection.NIGHT);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.setPadding(dp(6), dp(4), dp(6), dp(4));
        if (on) {
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(sk().accSoft);
            bg.setCornerRadius(dp(sk().m.radiusSmall));
            row.setBackground(bg);
        }
        int[] prev = UiKit.previewOf(t == UiKit.FOLLOW_SYSTEM ? Selection.of(a).id(a) : t);
        View dot = new View(a);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(prev[0]);
        a.edge(dg, 1, sk().line);
        dot.setBackground(dg);
        row.addView(dot, new LinearLayout.LayoutParams(dp(16), dp(16)));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1);
        tl.setMarginStart(dp(9));
        row.addView(txt(UiKit.THEME_NAME[t], UiKit.T_SMALL, on ? sk().accInk : sk().txt, on), tl);
        if (on) row.addView(new Glyphs.Icon(a, Glyphs.CHECK, sk().acc), new LinearLayout.LayoutParams(dp(16), dp(16)));
        row.setOnClickListener(v -> a.pickTheme(t));
        a.pressFx(row);
        return row;
    }

    /**
     * Look: the six families as cards, each drawn in its own colours, and the side under them. A card is a look and
     * not a row of words, so he can see the glass or the ink before he picks it, and the side is one control instead
     * of a row per side - sixteen rows became six cards and three choices (his order for phase 3).
     */
    void lookPage(LinearLayout root) {
        final Selection cur = Selection.of(a);
        // the cards sit on the page's own ground and not inside a card of the page's own colour: a white look on a
        // white card is a card that is not there, which is what the day frame showed for High Contrast
        LinearLayout c = card();
        c.addView(modeSegment(cur));
        root.addView(c, fullLp());

        // one list, not a palette grid above a template section: his decision of 26 December is that a theme and its
        // shape are one thing, so the six looks are the page and a palette on its own lives under advanced colours
        LinearLayout shape = card();
        shape.addView(head(Glyphs.PALETTE, Loc.s(R.string.preset_label), null, sk().muted));
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(-1, -2);
        shlp.topMargin = dp(8);
        shape.addView(PresetPicker.grid(a), shlp);
        root.addView(shape, fullLp());

        LinearLayout adv = card();
        adv.addView(head(Glyphs.PALETTE, Loc.s(R.string.look_advanced), null, sk().muted));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
        glp.topMargin = dp(8);
        adv.addView(lookGrid(cur), glp);
        root.addView(adv, fullLp());

        LinearLayout more = card();
        final boolean[] sbg = {a.sp.getBoolean("staticBg", false)};
        more.addView(a.switchRow(Loc.s(R.string.s65), sbg, () -> {
            a.sp.edit().putBoolean("staticBg", sbg[0]).apply();
            if (a.aurora != null) { a.aurora.stop(); a.aurora.start(); }
        }));
        root.addView(more, fullLp());

        LinearLayout lang = card();
        lang.addView(head(Glyphs.PALETTE, Loc.s(R.string.lang_label), null, sk().muted));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        lang.addView(languageSegment(), lp);
        root.addView(lang, fullLp());
    }

    /** The six families, two to a row, each card drawn by the look it stands for. */
    View lookGrid(Selection cur) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < UiKit.FAMILIES.length; i += 2) {
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < Math.min(i + 2, UiKit.FAMILIES.length); j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                if (j > i) lp.setMarginStart(dp(8));
                row.addView(familyCard(j, cur), lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            if (i > 0) rlp.topMargin = dp(12);
            col.addView(row, rlp);
        }
        return col;
    }

    /**
     * One family's card: its ground, the card it puts on that ground, its accent and its two inks, all read from the
     * look itself, and its name in its own ink. The side it draws is the one the app is drawing now when he follows
     * the phone, and the side he pinned when he pinned one, so the cards show what he is looking at.
     */
    View familyCard(final int fam, Selection cur) {
        UiKit.Family f = UiKit.FAMILIES[fam];
        boolean day = cur.mode == Selection.DAY || (cur.mode == Selection.FOLLOW && UiKit.LIGHT);
        int id = day ? f.day : f.night;
        int[] p = UiKit.swatch(id);
        final boolean on = fam == cur.family;
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(p[0]);
        bg.setCornerRadius(dp(UiKit.themeAt(id).m.radius));
        c.setBackground(bg);
        a.edge(bg, on ? 2 : 1, on ? p[2] : UiKit.al(0x38, p[3]));
        c.setPadding(dp(9), dp(9), dp(9), dp(10));
        // the family's own card on its own ground: an accent pill and two lines of its inks
        LinearLayout mini = new LinearLayout(a);
        mini.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable mb = new GradientDrawable();
        mb.setColor(p[1]);
        mb.setCornerRadius(dp(UiKit.themeAt(id).m.radiusSmall));
        mini.setBackground(mb);
        mini.setPadding(dp(7), dp(7), dp(7), dp(7));
        View pill = new View(a);
        // the accent pill inside the miniature: six dp tall with a three-dp corner was half its height at every font
        pill.setBackground(new Glass.Soft(p[2], 0, 0));
        mini.addView(pill, new LinearLayout.LayoutParams(dp(26), dp(6)));
        mini.addView(bar(p[3], 0xFF), barLp(7));
        mini.addView(bar(p[4], 0x99), barLp(5));
        // the card takes a share of the page instead of hugging its contents: the grid is the page, and six small
        // cards in the top half leave the rest of it as dead glass (his note on the night frame)
        c.addView(mini, new LinearLayout.LayoutParams(-1, dp(84)));
        LinearLayout nm = new LinearLayout(a);
        nm.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = txt(UiKit.THEME_NAME[f.day], UiKit.T_MICRO, p[3], on);
        t.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26)
            t.setAutoSizeTextTypeUniformWithConfiguration(7, UiKit.T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        nm.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        if (on) nm.addView(new Glyphs.Icon(a, Glyphs.CHECK, p[2]), new LinearLayout.LayoutParams(dp(13), dp(13)));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = dp(7);
        c.addView(nm, nlp);
        c.setOnClickListener(v -> {
            new Selection(fam, Selection.of(a).mode).save(a.sp);
            a.animNext = false;
            a.applySelection();
            a.render();
        });
        a.pressFx(c);
        return c;
    }

    /** One line of a card's own ink, at the weight a line of text has on that look. */
    View bar(int colour, int alpha) {
        View v = new View(a);
        GradientDrawable g = new GradientDrawable();
        g.setColor(UiKit.al(alpha, colour));
        g.setCornerRadius(dp(2));
        v.setBackground(g);
        return v;
    }

    LinearLayout.LayoutParams barLp(int h) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(h));
        p.topMargin = dp(4);
        return p;
    }

    /**
     * The side: the family's day, its night, or the phone's own answer. It is one control rather than a row per side,
     * and it keeps the family: pinning a side pins that family's side, never another look's.
     */
    View modeSegment(final Selection cur) {
        LinearLayout seg = new LinearLayout(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(sk().s2);
        // the segmented control takes the app's corner, and the chosen side a step inside it
        bg.setCornerRadius(dp(Ctrl.CORNER));
        a.edge(bg, 1, sk().line);
        seg.setBackground(bg);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        // a family with one side - AMOLED, whose day and night are the same black - has no day to switch to, and the
        // segment offered one anyway: tapping «نهار» saved a side that drew the same screen, so the control did
        // nothing (Gemini on 54dffa4, 25 December)
        boolean twoSides = UiKit.FAMILIES[cur.family].day != UiKit.FAMILIES[cur.family].night;
        final int[] modes = twoSides
                ? new int[]{Selection.DAY, Selection.NIGHT, Selection.FOLLOW}
                : new int[]{Selection.NIGHT, Selection.FOLLOW};
        final int[] names = twoSides
                ? new int[]{R.string.mode_day, R.string.mode_night, R.string.mode_follow}
                : new int[]{R.string.mode_night, R.string.mode_follow};
        // a family with one side that was left on DAY shows that side as the one it is on, rather than showing none
        int shown = (!twoSides && cur.mode == Selection.DAY) ? Selection.NIGHT : cur.mode;
        for (int i = 0; i < modes.length; i++) {
            final int mode = modes[i];
            boolean on = shown == mode;
            TextView t = txt(Loc.s(names[i]), UiKit.T_MICRO, on ? sk().txt : sk().muted, on);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(7), 0, dp(7));
            t.setMaxLines(1);
            if (on) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(sk().card);
                g.setCornerRadius(dp(Math.max(2, Ctrl.CORNER - 2)));
                a.edge(g, 1, sk().line);
                t.setBackground(g);
            }
            t.setOnClickListener(v -> {
                new Selection(Selection.of(a).family, mode).save(a.sp);
                a.animNext = false;
                a.applySelection();
                a.render();
            });
            seg.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return seg;
    }

    void backupPage(LinearLayout root) {
        LinearLayout c = card();
        c.addView(head(Glyphs.DATABASE, Loc.s(R.string.sb_backup), null, sk().muted));
        TextView sub = txt(a.backupLine(), 10.5f, sk().muted, false);
        sub.setPadding(0, dp(4), 0, dp(6));
        c.addView(sub);
        // the two he presses: a copy into the app's own folder, and the newest copy in that folder found for him.
        // No picker, no choosing a file, no steps.
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, dp(4), 0, 0);
        row.addView(button(Loc.s(R.string.sb_save_now), true, a::saveToFolder), a.weight());
        TextView restore = button(Loc.s(R.string.sb_restore), false, a::restoreNewest);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(0, -2, 1);
        rl.setMarginStart(dp(6));
        row.addView(restore, rl);
        c.addView(row);
        // the two that leave the phone: the share copy that survives an uninstall, and a file from another phone.
        // Neither is removed, and neither is in the way of the two above.
        TextView share = button(Loc.s(R.string.sb_share), false, a::backup);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(8);
        c.addView(share, sl);
        TextView fromFile = button(Loc.s(R.string.sb_restore_file), false, a::pickBackup);
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2);
        fl.topMargin = dp(8);
        c.addView(fromFile, fl);
        root.addView(c, fullLp());

        LinearLayout auto = card();
        final boolean[] ab = {a.sp.getBoolean("autoBackup", false)};
        auto.addView(a.switchRow(Loc.s(R.string.auto_backup), ab,
                () -> a.sp.edit().putBoolean("autoBackup", ab[0]).apply()));
        TextView pick = button(Loc.s(R.string.pick_folder), false, a::pickBackupFolder);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
        pl.topMargin = dp(8);
        auto.addView(pick, pl);
        auto.addView(a.note(Loc.s(R.string.folder_note)));
        root.addView(auto, fullLp());
    }

    /**
     * The About sheet. It carries the two things a person reading it needs to be told plainly: the Quran text is
     * Tanzil's, copied unchanged, with the link their terms ask for; and the app is offline for the roster while
     * prayer times and the update check use the internet. No screen in the app may claim it is fully offline.
     */
    void aboutDialog() { a.styled(aboutView()).show(); }

    /** The About sheet's contents, as one view, so the render test can draw it without a window. */
    LinearLayout aboutView() {
        LinearLayout box = a.dialogBox();
        Loc.applyDirection(box);
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = txt(Loc.s(R.string.about_title), UiKit.T_TITLE, sk().txt, true);
        t.setTypeface(Fonts.title());
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(txt(a.ver(), UiKit.T_MICRO, sk().muted, false));
        box.addView(head);

        TextView off = txt(Loc.s(R.string.about_offline), UiKit.T_SMALL, sk().txt, false);
        off.setPadding(0, dp(10), 0, 0);
        off.setLineSpacing(dp(3), 1f);
        box.addView(off);

        TextView q = txt(Loc.s(R.string.about_quran), UiKit.T_SMALL, sk().muted, false);
        q.setPadding(0, dp(10), 0, 0);
        q.setLineSpacing(dp(3), 1f);
        box.addView(q);

        // the pages of the mushaf are the Complex's own printed pages, and the set they come from is named with them
        TextView pages = txt(Loc.s(R.string.mushaf_credit), UiKit.T_SMALL, sk().muted, false);
        pages.setPadding(0, dp(10), 0, 0);
        pages.setLineSpacing(dp(3), 1f);
        box.addView(pages);

        TextView az = txt(Loc.s(R.string.about_azkar), UiKit.T_SMALL, sk().muted, false);
        az.setPadding(0, dp(10), 0, 0);
        az.setLineSpacing(dp(3), 1f);
        box.addView(az);

        TextView link = a.pill(Loc.s(R.string.quran_link), sk().acc, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(10);
        link.setOnClickListener(v -> {
            try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://tanzil.net/"))); }
            catch (Exception ignored) {}
        });
        box.addView(link, lp);
        return box;
    }
}
