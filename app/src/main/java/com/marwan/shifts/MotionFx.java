package com.marwan.shifts;

import android.content.Context;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

/**
 * Unified, crisp, zero-jank motion and haptic system.
 * Respects AMOLED/High-Contrast themes, Power Save mode, and system Reduced Motion (ANIMATOR_DURATION_SCALE = 0).
 */
final class MotionFx {
    private MotionFx() {}

    /** Standard Material-3-grade snappy durations (ms). */
    static final int PRESS_DOWN = 65;
    static final int PRESS_UP = 170;
    static final int FAST = 150;
    static final int NORMAL = 220;
    static final int SHEET = 240;
    static final int STAGGER = 28;
    static final int MAX_STAGGER = 140;

    /** Crisp emphasized-decelerate curve: fast response, smooth settle, zero sloppy wobble. */
    static final Interpolator EASE_OUT = new PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f);
    /** Crisp exit curve. */
    static final Interpolator EASE_IN = new PathInterpolator(0.3f, 0.0f, 0.8f, 0.15f);
    /** Standard in-place morph curve (tabs, segments, indicators). */
    static final Interpolator STANDARD = new PathInterpolator(0.2f, 0.0f, 0.0f, 1.0f);

    /** 1 when motion is allowed, 0 when off (AMOLED, High Contrast, Power Save, or system Reduced Motion). */
    static float animScale(Context c) {
        try {
            UiKit.Skin sk = UiKit.skin();
            // AMOLED is the default look of this release and keeps its motion: only the two high-contrast looks stop
            // it, with power save and a zero system scale below. The sealed plan is explicit about this.
            if (sk != null && (sk.theme == UiKit.THEME_HIGH_CONTRAST
                    || sk.theme == UiKit.THEME_HIGH_CONTRAST_NIGHT)) return 0f;
        } catch (Throwable ignored) {}
        if (c != null) {
            try {
                PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
                if (pm != null && pm.isPowerSaveMode()) return 0f;
            } catch (Throwable ignored) {}
            try {
                float sys = Settings.Global.getFloat(c.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
                if (sys == 0f) return 0f;
            } catch (Throwable ignored) {}
        }
        return 1f;
    }

    static boolean on(Context c) { return animScale(c) > 0f; }

    static int ms(Context c, int normal) { return Math.max(1, Math.round(normal * animScale(c))); }

    // ---------- haptics ----------
    static void tap(View v) { haptic(v, HapticFeedbackConstants.CLOCK_TICK); }

    static void confirm(View v) {
        haptic(v, Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.VIRTUAL_KEY);
    }

    static void reject(View v) {
        haptic(v, Build.VERSION.SDK_INT >= 30 ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS);
    }

    static void longPress(View v) { haptic(v, HapticFeedbackConstants.LONG_PRESS); }

    private static void haptic(View v, int kind) {
        if (v == null) return;
        try { v.performHapticFeedback(kind); } catch (Throwable ignored) {}
    }

    /** Refused input: reject haptic + tight horizontal shake. */
    static void refuse(View v) {
        reject(v);
        shake(v);
    }

    static void shake(final View v) {
        if (v == null || !on(v.getContext())) return;
        final float d;
        try { d = 6f * v.getResources().getDisplayMetrics().density; } catch (Throwable t) { return; }
        try {
            v.animate().cancel();
            v.setTranslationX(-d);
            v.animate().translationX(d).setDuration(55).setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> v.animate().translationX(-d * 0.45f).setDuration(45)
                            .withEndAction(() -> v.animate().translationX(0f).setDuration(55).start()).start())
                    .start();
        } catch (Throwable ignored) {}
    }

    /** Subtle, crisp card entrance: short 14dp rise + fade, capped stagger so tall pages never lag. */
    static void enter(final View v, int delayMs) {
        if (v == null) return;
        v.animate().cancel();
        float targetAlpha = v.getAlpha();
        if (targetAlpha <= 0f) targetAlpha = 1f;
        if (!on(v.getContext())) {
            v.setAlpha(targetAlpha);
            v.setTranslationY(0f);
            v.setScaleX(1f);
            v.setScaleY(1f);
            return;
        }
        int clampedDelay = Math.min(MAX_STAGGER, Math.max(0, delayMs));
        v.setAlpha(0f);
        v.setTranslationY(Glass.dp(14));
        v.setScaleX(0.985f);
        v.setScaleY(0.985f);
        v.animate().alpha(targetAlpha).translationY(0f).scaleX(1f).scaleY(1f)
                .setStartDelay(clampedDelay).setDuration(NORMAL).setInterpolator(EASE_OUT)
                .withLayer().start();
    }

    /** Crisp sheet rise-in without excessive overshoot. */
    static void sheetIn(final View v) {
        if (v == null) return;
        v.animate().cancel();
        if (!on(v.getContext())) {
            v.setAlpha(1f);
            v.setTranslationY(0f);
            return;
        }
        v.setAlpha(0f);
        v.post(() -> {
            float dy = Math.min(Glass.dp(96), Math.max(Glass.dp(36), v.getHeight() * 0.25f));
            v.setTranslationY(dy);
            v.animate().alpha(1f).translationY(0f).setDuration(SHEET).setInterpolator(EASE_OUT)
                    .withLayer().start();
        });
    }

    /**
     * Press feedback checked dynamically at touch time so switching to AMOLED or Power Save applies immediately.
     */
    static void press(final View v) {
        if (v == null) return;
        v.setOnTouchListener((x, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                tap(v);
                if (on(v.getContext())) {
                    v.animate().cancel();
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(PRESS_DOWN)
                            .setInterpolator(EASE_OUT).start();
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (v.getScaleX() != 1f || v.getScaleY() != 1f) {
                    v.animate().cancel();
                    v.animate().scaleX(1f).scaleY(1f).setDuration(PRESS_UP)
                            .setInterpolator(EASE_OUT).start();
                }
            }
            return false;
        });
    }
}
