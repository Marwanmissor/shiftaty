package com.marwan.shifts;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * One place for how the app moves and how it answers a touch.
 *
 * Two rules, and both are his: the motion has to feel like the app is alive under the finger, and it must never cost
 * a theme its character or a phone its battery. So everything animated reads {@link #animScale}, which is zero for the
 * themes that must not glow - AMOLED and the two high-contrast ones - and for a phone in power save, and one
 * everywhere else. A zero scale is not a smaller animation: it is no animation, and the control appears in its final
 * state.
 *
 * The haptics are here for the same reason: four kinds, one rule each, with the API 30 constants and the fallbacks
 * below it. A control that answers every touch the same way stops being information.
 */
final class MotionFx {
    private MotionFx() {}

    /** 1 when motion is wanted, 0 when it is not. Never anything in between. */
    static float animScale(Context c) {
        try {
            UiKit.Skin sk = UiKit.skin();
            if (sk != null && (sk.amoled || sk.theme == UiKit.THEME_HIGH_CONTRAST
                    || sk.theme == UiKit.THEME_HIGH_CONTRAST_NIGHT)) return 0f;
        } catch (Throwable ignored) {}
        try {
            if (c != null) {
                PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
                if (pm != null && pm.isPowerSaveMode()) return 0f;
            }
        } catch (Throwable ignored) {}
        return 1f;
    }

    static boolean on(Context c) { return animScale(c) > 0f; }

    /** A duration in the units this phone wants: the real one, or one millisecond when motion is off. */
    static int ms(Context c, int normal) { return Math.max(1, Math.round(normal * animScale(c))); }

    // ---------- the four answers ----------
    /** A plain touch: a calendar cell, a tab, a chip, a switch, a sheet opening. */
    static void tap(View v) { haptic(v, HapticFeedbackConstants.CLOCK_TICK); }
    /** Something was saved, taken or sent: a shift, a backup, a restore, an install. */
    static void confirm(View v) {
        haptic(v, Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
    }
    /** Something was refused: a letter in a number field, a duplicate name, a clash, a delete. */
    static void reject(View v) {
        haptic(v, Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS);
    }
    /** A long press that has done something: the roster's action, a selection. */
    static void longPress(View v) { haptic(v, HapticFeedbackConstants.LONG_PRESS); }

    private static void haptic(View v, int kind) {
        if (v == null) return;
        try { v.performHapticFeedback(kind); } catch (Throwable ignored) {}
    }

    /** A refused entry: the phone says no and the field says where, once. */
    static void refuse(View v) {
        reject(v);
        shake(v);
    }

    /** The field wobbles once to the side and back. Nothing at all when motion is off. */
    static void shake(final View v) {
        if (v == null) return;
        final float d;
        try { d = 8f * v.getResources().getDisplayMetrics().density / 3f; } catch (Throwable t) { return; }
        if (!on(v.getContext())) return;
        try {
            v.animate().cancel();
            v.setTranslationX(-d);
            v.animate().translationX(d).setDuration(60).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> {
                        v.animate().translationX(0f).setDuration(90).setInterpolator(new DecelerateInterpolator()).start();
                    }).start();
        } catch (Throwable ignored) {}
    }

    /**
     * Press feedback: shrinks a little under the finger, springs back when it lifts, and does not consume the touch.
     * The same function every control in the app goes through, so a button, a chip, a day cell and a tile all answer
     * the same way.
     */
    static void press(final View v) {
        if (v == null) return;
        final float scale = animScale(v.getContext()) > 0f ? 0.96f : 1f;
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                tap(v);
                if (scale < 1f) {
                    v.animate().cancel();
                    v.animate().scaleX(scale).scaleY(scale).setDuration(90)
                            .setInterpolator(new DecelerateInterpolator()).start();
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (scale < 1f) {
                    v.animate().cancel();
                    v.animate().scaleX(1f).scaleY(1f).setDuration(460).setInterpolator(Glass.SPRING).start();
                }
            }
            return false;
        });
    }
}
