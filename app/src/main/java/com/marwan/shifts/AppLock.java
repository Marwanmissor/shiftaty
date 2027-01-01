package com.marwan.shifts;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.biometric.BiometricManager;

/**
 * The optional lock on the app: his fingerprint, or the phone's own screen lock when the fingerprint is not
 * there. It is the same lock WhatsApp asks for, because it is the same one the phone already keeps.
 *
 * The app stores no secret at all. There is no PIN of its own, no hash, no key: the only thing written down is
 * the one flag that says he turned the lock on. Who he is, the phone answers, and the app never sees it. That is
 * also why the lock can never shut him out: if the phone has no fingerprint enrolled and no screen lock set, the
 * lock does not engage and turns itself off, and if the phone forgets both later it turns itself off too.
 *
 * The lock covers the whole window: it is the last child of the activity's frame, so it sits over the tabs, the
 * sheets and the scroll view, and nothing underneath can be read or tapped until the phone has said who he is.
 * It is asked for on every return to the app, not only on a cold start, which is what a lock is for.
 */
class AppLock {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    static final String ON = "lock_on";      // true when the lock is on; the only thing this class writes
    /** What the PIN pad of the first build wrote. Removed the moment the lock is read or turned off. */
    private static final String OLD_PIN = "lock_pin", OLD_LEN = "lock_len", OLD_AT = "lock_at";
    static final int REQ_CREDENTIAL = 91;    // the phone's own confirmation screen, on Android 8 and older
    static final String GATE = "app-lock-gate";   // the tag the cover carries, so the gate can be found and proved

    private final MainActivity a;
    private View overlay;
    private boolean asking;
    /** The prompt the gate is waiting on, so leaving the app can take it back instead of leaving it hanging. */
    private CancellationSignal bioCancel;
    /** The next pause is a file or photo picker, not leaving the app: the gate stays down for it. */
    boolean suppressNextPause;
    /** A picker pause happened and its answer has not come back yet. */
    private boolean pickerPause;

    /** The chooser came back with its answer: the pause it caused was this visit, not the end of it. */
    void pickerReturned() { pickerPause = false; }
    /** The line the gate shows when the phone would not open its prompt: a lock that cannot ask says so. */
    private TextView notice;
    /**
     * True for the one resume that follows the phone's own confirmation screen. Below Android 10 that screen is a
     * separate activity, so unlocking comes back through onActivityResult and then onResume - and onResume asks for
     * the lock again, which put the gate straight back up and asked a second time. The resume right after an unlock
     * is the same visit, not a new one; a real return to the app is preceded by a pause, and onPause clears this.
     */
    private boolean justUnlocked;
    /**
     * Whether this visit has already been unlocked. A rotation recreates the activity, and the lock read that
     * recreation as a return to the app, so every rotation - and every rotation back - put the gate up again and asked
     * for the password (his report, 24 Dec). The answer outlives the activity through the system's own retained
     * instance, which is handed to the rebuilt activity and to nothing else: a fresh start, or a return after
     * leaving, begins closed. It is not a static, so one activity's visit cannot open another's.
     */
    private boolean open;

    AppLock(MainActivity a) { this(a, false); }
    AppLock(MainActivity a, boolean alreadyOpen) { this.a = a; this.open = alreadyOpen; }

    // ----- what the phone can do -----

    /**
     * True when this phone can prove who he is: a fingerprint enrolled, or the phone's own screen lock set. The
     * library call is the one place that knows the difference between the Android versions.
     */
    static boolean available(Context c) {
        try {
            return BiometricManager.from(c).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS;
        } catch (Throwable t) {
            return false;   // a phone that cannot answer is a phone the app does not lock itself with
        }
    }

    /** Whether this visit has been unlocked already, for the activity that is being rebuilt to carry over. */
    boolean isOpen() { return open; }

    /** The answer the phone gives about itself. Overridden in tests, which cannot enrol a fingerprint. */
    boolean canAuthenticate() { return available(a); }

    static boolean enabled(SharedPreferences sp) { return sp.getBoolean(ON, false); }

    // ----- the gate -----

    /** Puts the lock over everything. Called from onCreate and from every return to the app. */
    void show() {
        if (justUnlocked) { justUnlocked = false; runAfter(); return; }
        // a picker pause whose answer never came back is not this visit any more: he pressed Home from inside the
        // chooser, so this return is a return to the app and the gate comes up (the review of 54006797)
        if (pickerPause) { pickerPause = false; open = false; }
        // this visit is already unlocked: a rebuilt activity, a rotation or a dialog opening is not a return to the app.
        // The secure flag comes off here too, because onPause put it on for the thumbnail on the way through the
        // rotation and nothing else takes it off: the rebuilt activity skips the gate, so hide() never runs, and every
        // screenshot inside the app was «protected content» until he left and came back (his decision, 24 Dec). The
        // flag still goes on in onPause and still covers the gate and the recents thumbnail.
        if (open) { clearSecure(); runAfter(); return; }
        if (overlay != null || asking) return;
        if (!enabled(a.sp)) { runAfter(); return; }
        if (!canAuthenticate()) { turnOff(); runAfter(); return; }   // never lock him out of his own roster
        // the roster must not be in the recents thumbnail or in a screenshot while the lock is up: the cover is on
        // the screen, and the picture the system keeps of the screen has to agree with it (reviewer item 3)
        try {
            a.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        } catch (Throwable ignored) {
        }
        buildGate();
        ask();
    }

    /**
     * True while the lock covers the app: he turned it on and this phone can prove who he is. The widget asks the
     * same question, so a locked app never has its roster printed on the home screen beside it.
     */
    static boolean up(Context c) {
        if (c == null) return false;
        // the stored flag alone: a phone that cannot ask who he is has the lock turned off the first time the app
        // opens, and until then the widget is the side that stays quiet rather than the side that shows the roster
        return c.getSharedPreferences("shifts", Context.MODE_PRIVATE).getBoolean(ON, false);
    }

    /** The full-window cover: the app behind it cannot be seen or touched until the phone says who he is. */
    private void buildGate() {
        // a dialog is its own window and would sit above this cover: close what is open before covering the app,
        // so nothing he opened before the lock can be read while the lock is up
        Dlg.dismissAll();
        FrameLayout gate = new FrameLayout(a);
        gate.setTag(GATE);
        gate.setBackgroundColor(sk().bg);
        gate.setClickable(true);          // swallows taps meant for the app behind it
        gate.setFocusable(true);
        gate.setOnClickListener(v -> { }); // and swallows them even when nothing is listening
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(a.dp(24), a.dp(24), a.dp(24), a.dp(24));
        TextView title = a.tv(Loc.s(R.string.lock_title), 20, sk().txt, true);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView sub = a.tv(Loc.s(R.string.lock_sub), 12, sk().muted, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, a.dp(8), 0, a.dp(22));
        box.addView(sub);
        TextView again = a.pill(Loc.s(R.string.lock_try_again), sk().acc, true);
        again.setOnClickListener(v -> ask());
        box.addView(again);
        // the app's own warning colour, made legible on this theme's page: a lock that cannot ask is a failure, not
        // a quiet note, and the line has to be readable in every theme
        notice = a.tv(Loc.s(R.string.lock_cannot_ask), 12, UiKit.readable(Extras.RED, sk().bg, sk().txt, 4.5), false);
        notice.setGravity(Gravity.CENTER);
        notice.setPadding(0, a.dp(14), 0, 0);
        notice.setVisibility(View.GONE);
        box.addView(notice);
        gate.addView(box, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        overlay = gate;
        a.fl.addView(gate, new FrameLayout.LayoutParams(-1, -1));
    }

    /**
     * Which way the phone is asked. The platform's BiometricPrompt exists from API 28, but the call that lets the
     * phone's own screen lock answer it (setDeviceCredentialAllowed) arrived in API 29: on an Android 9 phone the
     * prompt threw NoSuchMethodError and the gate stayed shut with nothing on the screen. So 29 and up ask with the
     * prompt, and below it the phone's own confirmation screen is the lock.
     */
    static boolean usesBiometricPrompt(int sdk) { return sdk >= 29; }

    /** Asks the phone who he is: fingerprint first, the phone's own screen lock as the way through when it fails. */
    void ask() {
        if (asking || overlay == null) return;
        asking = true;
        try {
            if (usesBiometricPrompt(Build.VERSION.SDK_INT)) askWithBiometricPrompt();
            else askWithKeyguard();
        } catch (Throwable t) {
            // no prompt, no unlock: the gate stays, and it says why instead of waiting for a prompt that will never
            // come. A lock whose asking broke is an app nobody can open, so the failure is never swallowed.
            asking = false;
            sayCannotAsk(t);
        }
    }

    /** Puts the reason on the gate. Kept apart from ask() so a test can prove the gate says it. */
    void sayCannotAsk(Throwable t) {
        if (notice != null) {
            notice.setText(Loc.s(R.string.lock_cannot_ask));
            notice.setVisibility(View.VISIBLE);
        }
        try {
            android.util.Log.w("AppLock", "the phone did not open its unlock prompt", t);
        } catch (Throwable ignored) {
        }
    }

    void askWithBiometricPrompt() {
        BiometricPrompt.Builder b = new BiometricPrompt.Builder(a)
                .setTitle(Loc.s(R.string.lock_title))
                .setSubtitle(Loc.s(R.string.lock_sub));
        // setAllowedAuthenticators arrived in API 30, so only 30 and up may call it; 29 uses the method that came
        // with 29. Both are reached only from 29 upward (usesBiometricPrompt), which is what the version below is
        if (Build.VERSION.SDK_INT >= 30) {
            // weak biometrics (fingerprint, face) with the phone's PIN/pattern/password as the fallback: the
            // app is a roster, not a bank, and a phone whose fingerprint is wet still has to get him in
            b.setAllowedAuthenticators(0x00FF | 0x8000);
        } else {
            b.setDeviceCredentialAllowed(true);
        }
        bioCancel = new CancellationSignal();
        b.build().authenticate(bioCancel, a.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                asking = false;
                justUnlocked = true;   // a phone that pauses for its own prompt must not be asked twice either
                hide();
            }
            @Override public void onAuthenticationError(int code, CharSequence msg) {
                asking = false;   // cancelled or refused: the gate stays, and the button asks again
            }
            @Override public void onAuthenticationFailed() {
                // a finger that was not his: the phone keeps the prompt open by itself
            }
        });
    }

    /** Android 8 and older have no BiometricPrompt: the phone's own confirmation screen is the lock. */
    void askWithKeyguard() {
        KeyguardManager km = (KeyguardManager) a.getSystemService(Context.KEYGUARD_SERVICE);
        Intent i = km == null ? null : km.createConfirmDeviceCredentialIntent(
                Loc.s(R.string.lock_title), Loc.s(R.string.lock_sub));
        if (i == null) { asking = false; turnOff(); return; }
        a.startActivityForResult(i, REQ_CREDENTIAL);
    }

    /** The phone's answer on Android 8 and older. Only its own OK lifts the gate. */
    void onCredentialResult(int resultCode) {
        asking = false;
        if (resultCode == android.app.Activity.RESULT_OK) { justUnlocked = true; hide(); }
    }

    /**
     * Work that belongs after the gate, never above it. A dialog is its own window and a view cannot cover it, so
     * anything that asks him something while the app opens has to wait for the lock to lift.
     */
    private final java.util.List<Runnable> after = new java.util.ArrayList<>();
    void afterUnlock(Runnable r) { after.add(r); }

    /**
     * Whether the cover is up right now. The preference says the lock is turned on; this says it is closed at this
     * moment. A question that arrives while he is already inside must not wait for the next unlock.
     */
    boolean showing() { return overlay != null; }
    private void runAfter() {
        if (after.isEmpty()) return;
        java.util.List<Runnable> r = new java.util.ArrayList<>(after);
        after.clear();
        for (Runnable x : r) x.run();
    }

    /** Leaving the app: whatever unlock just happened belongs to the visit that is ending. */
    void onPause() {
        // a picker is the system's own window over ours: the app is still the app, and the gate must not come back
        // behind the file chooser he is standing in
        if (suppressNextPause) {
            suppressNextPause = false;
            // the answer that keeps this visit open has not come back yet: the chooser's own return carries it
            pickerPause = true;
            return;
        }
        // a prompt still waiting when the app leaves is cancelled: it belongs to a visit that is over, and a
        // fingerprint asked for on the way out is a question nobody is there to answer
        if (bioCancel != null) { try { bioCancel.cancel(); } catch (Throwable ignored) {} bioCancel = null; }
        asking = false;
        justUnlocked = false;
        // a rotation is not leaving: the visit carries on, and the gate must not come back for it. Anything else - the
        // home button, another app, the screen going off - ends the visit, and the next return asks again.
        if (!a.isChangingConfigurations()) open = false;
        // the roster goes back behind the flag the moment the app leaves the screen (reviewer M1). hide() clears it so
        // he can take a screenshot while he is in the app, and nothing put it back: the recents thumbnail kept showing
        // the roster of a phone with the lock on.
        if (enabled(a.sp)) {
            try { a.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); } catch (Throwable ignored) {}
        }
    }

    /** Lifts the gate. Nothing is written: the next return to the app asks again. */
    /** Lets the screen be captured again: the flag belongs to the gate and the thumbnail, not to the app itself. */
    private void clearSecure() {
        try { a.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); } catch (Throwable ignored) {}
    }

    void hide() {
        open = true;
        // the flag that keeps the roster out of screenshots and the recents thumbnail belongs to the lock being up:
        // leaving it on after he unlocks blocked every screenshot for the rest of the session, and screenshots are
        // how he reports a problem
        try { a.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); } catch (Throwable ignored) {}
        if (overlay == null) return;
        final View v = overlay;
        overlay = null;
        v.animate().alpha(0f).setDuration(160).withEndAction(() -> {
            try { a.fl.removeView(v); } catch (Exception ignored) {}
        }).start();
        runAfter();
    }

    // ----- turning it on and off, from Settings -----

    /** The row's tap: on turns it off, off turns it on — but only when the phone can actually do the asking. */
    void toggle() {
        if (enabled(a.sp)) { turnOff(); a.render(); return; }
        if (!canAuthenticate()) {
            new Dlg.Builder(a)
                    .setTitle(Loc.s(R.string.lock_none_title))
                    .setMessage(Loc.s(R.string.lock_unavailable))
                    .setPositiveButton(Loc.s(R.string.s23), null)
                    .show();
            return;
        }
        a.sp.edit().putBoolean(ON, true).remove(OLD_PIN).remove(OLD_LEN).remove(OLD_AT).apply();
        a.render();
        try { ShiftWidget.refresh(a); } catch (Throwable ignored) {}
        show();
    }

    private void turnOff() {
        a.sp.edit().putBoolean(ON, false).remove(OLD_PIN).remove(OLD_LEN).remove(OLD_AT).apply();
        hide();
        // the widget says whether the app is locked, so it is redrawn when the answer changes
        try { ShiftWidget.refresh(a); } catch (Throwable ignored) {}
    }
}
