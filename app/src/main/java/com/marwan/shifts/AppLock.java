package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * The optional lock on the app: a PIN, asked for whenever he comes back to it.
 *
 * The PIN itself is never stored. What is stored is "iterations:salt:hash", the hash being PBKDF2 over the PIN
 * with its own random salt, so a copy of the preference file gives nothing away and two phones with the same PIN
 * do not share a hash. The PIN's length is stored beside it, in the clear, only so the pad can submit by itself
 * once the last digit is in; the length of a PIN is not the secret.
 *
 * The lock covers the whole window: it is the last child of the activity's frame, so it sits over the tabs, the
 * sheets and the scroll view, and nothing underneath can be read or tapped until the PIN is in. It is shown again
 * on every return to the app, not only on a cold start, which is what a lock is for. It never touches his data:
 * turning it on and off needs the PIN, but the roster, the backup and the restore are all behind the same pad.
 */
final class AppLock {
    static final String ON = "lock_on";      // true when the lock is on
    static final String PIN = "lock_pin";    // "iterations:saltHex:hashHex"
    static final String LEN = "lock_len";    // 4..6, the length the pad submits at
    private static final int ITERS = 50000;
    private static final int MIN = 4, MAX = 6;

    private final MainActivity a;
    private LinearLayout overlay;
    private final StringBuilder typed = new StringBuilder();
    private TextView dots, hint;
    private int len;

    AppLock(MainActivity a) { this.a = a; }

    // ----- the part that has no Android calls in it, so it can be tested on the JVM -----

    /** A PIN is four to six digits and nothing else. */
    static boolean validPin(String pin) {
        if (pin == null || pin.length() < MIN || pin.length() > MAX) return false;
        for (int i = 0; i < pin.length(); i++) {
            char c = pin.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    static byte[] newSalt() {
        byte[] s = new byte[16];
        new SecureRandom().nextBytes(s);
        return s;
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    static byte[] hash(String pin, byte[] salt, int iters) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, iters, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    /** What goes into the preference file: nothing that can be turned back into the PIN. */
    static String store(String pin, byte[] salt, int iters) {
        return iters + ":" + hex(salt) + ":" + hex(hash(pin, salt, iters));
    }

    /** True only when the PIN is the one this stored value was made from. A broken value verifies nothing. */
    static boolean verify(String stored, String pin) {
        if (stored == null || pin == null) return false;
        String[] p = stored.split(":");
        if (p.length != 3) return false;
        int iters;
        byte[] salt, want;
        try {
            iters = Integer.parseInt(p[0]);
            salt = unhex(p[1]);
            want = unhex(p[2]);
        } catch (Exception e) {
            return false;
        }
        if (iters <= 0 || salt == null || want == null || want.length == 0) return false;
        return java.util.Arrays.equals(want, hash(pin, salt, iters));
    }

    static byte[] unhex(String s) {
        if (s == null || s.length() % 2 != 0) return null;
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(s.charAt(i * 2), 16), lo = Character.digit(s.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) return null;
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    // ----- the lock itself -----

    static boolean enabled(SharedPreferences sp) { return sp.getBoolean(ON, false) && sp.getString(PIN, null) != null; }

    /** Puts the lock over everything. Called from onCreate and from every return to the app. */
    void show() {
        if (!enabled(a.sp) || overlay != null) return;
        len = Math.max(MIN, Math.min(MAX, a.sp.getInt(LEN, 4)));
        typed.setLength(0);

        overlay = new LinearLayout(a);
        overlay.setOrientation(LinearLayout.VERTICAL);
        overlay.setGravity(Gravity.CENTER);
        overlay.setBackgroundColor(UiKit.BG);
        overlay.setClickable(true);          // swallows taps meant for the app behind it
        overlay.setFocusable(true);
        overlay.setPadding(a.dp(24), a.dp(48), a.dp(24), a.dp(24));

        TextView title = a.tv(Loc.s(R.string.lock_title), 20, UiKit.TXT, true);
        title.setGravity(Gravity.CENTER);
        overlay.addView(title);

        TextView sub = a.tv(Loc.s(R.string.lock_sub), 12, UiKit.MUTED, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, a.dp(6), 0, a.dp(22));
        overlay.addView(sub);

        dots = a.tv("", 24, UiKit.ACC, true);
        dots.setGravity(Gravity.CENTER);
        dots.setLetterSpacing(0.3f);
        overlay.addView(dots);

        hint = a.tv("", 12, 0xFFFF5470, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, a.dp(10), 0, a.dp(10));
        overlay.addView(hint);

        LinearLayout pad = new LinearLayout(a);
        pad.setOrientation(LinearLayout.VERTICAL);
        pad.setGravity(Gravity.CENTER_HORIZONTAL);
        // a keypad is a fixed picture, not a paragraph: 1 2 3 stay left to right in Arabic too, the way the
        // phone's own dialer draws them, so a thumb that knows where 1 is does not have to re-learn it
        pad.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"", "0", "\u232b"}};
        for (String[] row : keys) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER);
            r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (String k : row) {
                TextView b = key(k);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(74), a.dp(58));
                lp.setMargins(a.dp(6), a.dp(5), a.dp(6), a.dp(5));
                r.addView(b, lp);
            }
            pad.addView(r);
        }
        overlay.addView(pad);

        a.fl.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        draw();
    }

    /** One key of the pad: a digit, or the backspace. */
    private TextView key(final String k) {
        boolean digit = k.length() == 1 && k.charAt(0) >= '0' && k.charAt(0) <= '9';
        // the digits in the app's own numerals, the way every other figure in the app is written
        TextView b = a.tv(digit ? Loc.num(k.charAt(0) - '0') : k, digit ? 24 : 20, UiKit.TXT, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(UiKit.ACC_SOFT);
        b.setBackground(g);
        b.setOnClickListener(v -> tap(k));
        a.pressFx(b);
        if (k.length() == 0) b.setVisibility(View.INVISIBLE);
        b.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        return b;
    }

    private void tap(String k) {
        if ("\u232b".equals(k)) {
            if (typed.length() > 0) typed.setLength(typed.length() - 1);
            hint.setText("");
            draw();
            return;
        }
        if (k.length() != 1 || k.charAt(0) < '0' || k.charAt(0) > '9') return;
        if (typed.length() >= len) return;
        typed.append(k);
        draw();
        if (typed.length() == len) check();
    }

    private void check() {
        String pin = typed.toString();
        if (verify(a.sp.getString(PIN, null), pin)) {
            a.sp.edit().putLong("lock_at", System.currentTimeMillis()).apply();
            hide();
            return;
        }
        typed.setLength(0);
        hint.setText(Loc.s(R.string.lock_wrong));
        draw();
    }

    /** The digits as filled and empty circles: how much is in, never what. */
    private void draw() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) sb.append(i < typed.length() ? "\u25cf " : "\u25cb ");
        dots.setText(sb.toString().trim());
    }

    void hide() {
        if (overlay == null) return;
        final View v = overlay;
        overlay = null;
        v.animate().alpha(0f).setDuration(160).withEndAction(() -> {
            try { a.fl.removeView(v); } catch (Exception ignored) {}
        }).start();
    }

    // ----- turning it on and off, from Settings -----

    /** The row's tap: on asks for a new PIN twice, off asks for the current one. */
    void toggle() {
        if (enabled(a.sp)) askCurrent();
        else askNew();
    }

    private void askNew() {
        final String[] first = {null};
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.lock_choose), 15, UiKit.TXT, true));
        final EditText in = pinField();
        box.addView(in);
        TextView ok = a.pill(Loc.s(R.string.lock_next), UiKit.ACC, true);
        ok.setOnClickListener(v -> {
            String p = in.getText().toString();
            if (!validPin(p)) { in.setError(Loc.s(R.string.lock_bad)); return; }
            if (first[0] == null) {
                first[0] = p;
                in.setText("");
                ((TextView) box.getChildAt(0)).setText(Loc.s(R.string.lock_again));
                in.setHint(Loc.s(R.string.lock_again));
                return;
            }
            if (!p.equals(first[0])) {
                first[0] = null;
                in.setText("");
                ((TextView) box.getChildAt(0)).setText(Loc.s(R.string.lock_choose));
                in.setError(Loc.s(R.string.lock_mismatch));
                return;
            }
            byte[] salt = newSalt();
            a.sp.edit().putString(PIN, store(p, salt, ITERS)).putInt(LEN, p.length()).putBoolean(ON, true).apply();
            dlg.dismiss();
            a.render();
        });
        box.addView(ok);
        dlg = a.styled(box);
        dlg.show();
    }

    private AlertDialog dlg;

    private void askCurrent() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.lock_turn_off), 15, UiKit.TXT, true));
        final EditText in = pinField();
        box.addView(in);
        TextView ok = a.pill(Loc.s(R.string.lock_turn_off_yes), 0xFFFF5470, true);
        ok.setOnClickListener(v -> {
            if (!verify(a.sp.getString(PIN, null), in.getText().toString())) {
                in.setError(Loc.s(R.string.lock_wrong));
                return;
            }
            a.sp.edit().putBoolean(ON, false).remove(PIN).remove(LEN).apply();
            dlg.dismiss();
            a.render();
        });
        box.addView(ok);
        dlg = a.styled(box);
        dlg.show();
    }

    private EditText pinField() {
        EditText in = new EditText(a);
        in.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        in.setTextColor(UiKit.TXT);
        in.setHintTextColor(UiKit.MUTED);
        in.setHint(Loc.s(R.string.lock_pin_hint));
        in.setPadding(0, a.dp(8), 0, a.dp(8));
        return in;
    }
}
