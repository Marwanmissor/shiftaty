package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A counter for tasbih taps. The stored value in prefs "x_tasbih" is the truth: every tap reads it, changes it and
 * writes it back, so a rotation or a process restart never loses a count. The pure parts are static and have no
 * Android calls, so they can be tested on the JVM.
 */
final class Tasbih {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    static final String KEY = "x_tasbih";
    static final int[] GOALS = {33, 100, 0}; // 0 means no goal

    /** One counter: taps into the current round, the round goal (0 = none), and rounds finished. */
    static final class State {
        final int count, goal, rounds;
        /** True only on the tap that closed a round. Not stored. */
        final boolean roundDone;

        State(int count, int goal, int rounds, boolean roundDone) {
            this.count = count; this.goal = goal; this.rounds = rounds; this.roundDone = roundDone;
        }
    }

    /** What a missing or corrupt value reads as. */
    static State zero() { return new State(0, 33, 0, false); }

    /** One tap. With a goal, the round closes at the goal and the count starts again at zero. */
    static State next(State s) {
        int c = s.count + 1;
        if (s.goal > 0 && c >= s.goal) return new State(0, s.goal, s.rounds + 1, true);
        return new State(c, s.goal, s.rounds, false);
    }

    /** Takes back one tap. After a closed round this reopens the last one at goal - 1. */
    static State undo(State s) {
        if (s.count > 0) return new State(s.count - 1, s.goal, s.rounds, false);
        if (s.goal > 0 && s.rounds > 0) return new State(s.goal - 1, s.goal, s.rounds - 1, false);
        return new State(s.count, s.goal, s.rounds, false);
    }

    /** Changing the goal starts a fresh count. Choosing the goal that is already set changes nothing. */
    static State withGoal(State s, int goal) {
        if (goal == s.goal || !isGoal(goal)) return s;
        return new State(0, goal, 0, false);
    }

    /** Back to zero, keeping the goal. */
    static State reset(State s) { return new State(0, s.goal, 0, false); }

    static boolean isGoal(int g) {
        for (int x : GOALS) if (x == g) return true;
        return false;
    }

    /** Reads "count|goal|rounds". Anything that does not fit exactly reads as zero(). */
    static State parse(String raw) {
        if (raw == null) return zero();
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 3) return zero();
        try {
            int c = Integer.parseInt(parts[0].trim());
            int g = Integer.parseInt(parts[1].trim());
            int r = Integer.parseInt(parts[2].trim());
            if (c < 0 || r < 0 || !isGoal(g)) return zero();
            if (g > 0 && c >= g) return zero();
            if (g == 0 && r != 0) return zero();
            return new State(c, g, r, false);
        } catch (NumberFormatException e) {
            return zero();
        }
    }

    /** Writes "count|goal|rounds", the same shape parse() reads. */
    static String store(State s) { return s.count + "|" + s.goal + "|" + s.rounds; }

    private final MainActivity a;
    private TextView roundView, circle;
    private final TextView[] goalPills = new TextView[GOALS.length];

    Tasbih(MainActivity a) { this.a = a; }

    private State load() { return parse(a.sp.getString(KEY, null)); }

    private void save(State s) { a.sp.edit().putString(KEY, store(s)).apply(); }

    /** Reduced motion: the system animator scale is 0, so nothing animates. */
    static boolean reducedMotion(Context c) {
        try {
            return Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (RuntimeException e) {
            return false;
        }
    }

    void open() {
        LinearLayout box = a.dialogBox();
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = a.tv(Loc.s(R.string.tasbih_title), 16, sk().acc, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        roundView = a.tv("", 14, sk().muted, false);
        roundView.setGravity(Gravity.CENTER);
        box.addView(roundView);

        // the counter is the interface: 52sp as it is, not clamped to the display step of the ladder
        circle = a.tvRaw("", 52f, sk().txt, true);
        circle.setGravity(Gravity.CENTER);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(sk().accSoft);
        ring.setStroke(a.dp(2), sk().acc);
        circle.setBackground(ring);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(a.dp(220), a.dp(220));
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        cp.topMargin = a.dp(12);
        cp.bottomMargin = a.dp(12);
        circle.setLayoutParams(cp);
        circle.setOnClickListener(v -> tap(v));
        box.addView(circle);

        TextView goalLabel = a.tv(Loc.s(R.string.tasbih_goal), 13, sk().muted, true);
        goalLabel.setGravity(Gravity.CENTER);
        box.addView(goalLabel);

        LinearLayout goalRow = new LinearLayout(a);
        goalRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < GOALS.length; i++) {
            final int g = GOALS[i];
            String label = g == 0 ? Loc.s(R.string.tasbih_free) : MainActivity.ar(g);
            TextView p = a.pill(label, sk().acc, false);
            goalPills[i] = p;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(a.dp(3), a.dp(8), a.dp(3), a.dp(8));
            p.setLayoutParams(lp);
            p.setOnClickListener(v -> {
                State s = withGoal(load(), g);
                save(s);
                refresh();
            });
            goalRow.addView(p);
        }
        box.addView(goalRow);

        LinearLayout actions = new LinearLayout(a);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView undo = a.pill(Loc.s(R.string.tasbih_undo), sk().acc, false);
        undo.setOnClickListener(v -> {
            save(undo(load()));
            refresh();
        });
        TextView reset = a.pill(Loc.s(R.string.tasbih_reset), sk().stCol[2], false);
        reset.setOnClickListener(v -> confirmReset());
        LinearLayout.LayoutParams ua = new LinearLayout.LayoutParams(0, -2, 1f);
        ua.setMargins(a.dp(3), 0, a.dp(3), 0);
        LinearLayout.LayoutParams ra = new LinearLayout.LayoutParams(0, -2, 1f);
        ra.setMargins(a.dp(3), 0, a.dp(3), 0);
        actions.addView(undo, ua);
        actions.addView(reset, ra);
        box.addView(actions);

        refresh();
        a.styled(box).show();
    }

    /** Draws the stored value. Called on open and after every change, so the screen always shows what is saved. */
    private void refresh() {
        State s = load();
        circle.setText(MainActivity.ar(s.count));
        roundView.setText(Loc.f(R.string.tasbih_round, MainActivity.ar(s.rounds)));
        for (int i = 0; i < GOALS.length; i++) a.setPillOn(goalPills[i], sk().acc, GOALS[i] == s.goal);
    }

    private void tap(View v) {
        State s = next(load());
        save(s);
        refresh();
        v.performHapticFeedback(s.roundDone ? HapticFeedbackConstants.LONG_PRESS : HapticFeedbackConstants.VIRTUAL_KEY);
        if (!reducedMotion(a)) {
            v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(60).withEndAction(
                    () -> v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()).start();
        }
    }

    private void confirmReset() {
        LinearLayout box = a.dialogBox();
        TextView q = a.tv(Loc.s(R.string.tasbih_reset_ask), 16, sk().txt, true);
        q.setGravity(Gravity.CENTER);
        box.addView(q);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final AlertDialog ask = a.styled(box);
        TextView no = a.pill(Loc.s(R.string.tasbih_cancel), sk().muted, false);
        no.setOnClickListener(v -> ask.dismiss());
        TextView yes = a.pill(Loc.s(R.string.tasbih_reset), sk().stCol[2], true);
        yes.setOnClickListener(v -> {
            save(reset(load()));
            refresh();
            ask.dismiss();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(a.dp(3), a.dp(8), a.dp(3), 0);
        row.addView(no, lp);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1f);
        lp2.setMargins(a.dp(3), a.dp(8), a.dp(3), 0);
        row.addView(yes, lp2);
        box.addView(row);
        ask.show();
    }
}
