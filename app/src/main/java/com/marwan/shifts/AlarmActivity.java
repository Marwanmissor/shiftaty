package com.marwan.shifts;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * The ring: the shift alert's own screen, started by the notification's full-screen intent so it comes up over the
 * lock screen, with the screen off and the phone on silent.
 *
 * His decision of 1 January: a real ringing alarm like the competitor's. The alert used to be a notification that
 * made one sound and stayed in the shade, and a phone on silent said nothing at all. The sound here plays on the
 * alarm stream, which is the one stream a phone on silent still plays, and it loops until he stops it.
 *
 * <b>This screen writes nothing.</b> It is the alert, not the answer: no shift is marked, no day is touched, and
 * nothing is recorded about whether he was there. Attendance stays in the day sheet, which is the one place that
 * writes a status - the same line the notification answer keeps (D3).
 *
 * Stopping the sound does not throw the question away: the notification stays in the shade so he can still answer
 * from it, and the ring stops itself after five minutes so it can never ring for ever.
 */
public class AlarmActivity extends Activity {

    /** The action that stops the ring from the notification's own «وقف». */
    static final String ACT_STOP = "com.marwan.shifts.ALARM_STOP";
    /** Five minutes: an alarm that cannot stop itself is worse than one that does not ring. */
    static final long RING_MAX_MS = 5 * 60000L;

    /** The one ringing screen, so the notification's stop can silence it without starting a second one. */
    private static AlarmActivity live;

    /** The cards whose screen came up and made a sound. The receiver asks, because Android does not say. */
    private static final java.util.Set<Integer> RANG = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private static volatile boolean sounding;

    static boolean rang(int id) { return RANG.contains(id); }
    static boolean soundingNow() { return sounding; }
    static void forget(int id) { RANG.remove(id); }

    private MediaPlayer player;
    /** The phone's own beep, for a phone with no tone left to play. */
    private android.media.ToneGenerator beep;
    /** The card was already dealt with, by «وقف» here or on the card itself, so closing the screen leaves it alone. */
    private boolean handled;
    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable quiet = this::stopAndLetTheCardGo;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        CrashLog.install(this);
        Loc.attach(this);
        // the faces are loaded by the screen that draws them, and this screen can come up in a process where no other
        // screen has ever drawn - the full-screen intent brings it up over the lock screen on its own. Without this
        // the ring showed the system face instead of the app's.
        Fonts.load(this);
        // over the lock screen, with the screen on: API 27 has the two methods, and every phone below it the two
        // window flags, which is the only way the app can be seen without his hand on it
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (ACT_STOP.equals(getIntent().getAction())) { handled = true; finish(); return; }
        setContentView(build());
        live = this;
        ring();
    }

    @Override protected void onNewIntent(Intent in) {
        super.onNewIntent(in);
        if (in == null) return;
        if (ACT_STOP.equals(in.getAction())) { handled = true; stopSound(); finish(); return; }
        // a second alert while the first is still ringing: the screen used to keep the first one's words and the new
        // alert was never shown. The first card is let go, and the screen and the sound start again for the new one.
        int was = cardId();
        if (was != 0 && was != in.getIntExtra("id", 0)) Reminder.letTheCardGo(this, was, text("title"), text("text"));
        stopSound();
        setIntent(in);
        handled = false;
        setContentView(build());
        ring();
    }

    /** The card this screen is ringing for. */
    private int cardId() { return getIntent() == null ? 0 : getIntent().getIntExtra("id", 0); }

    /** The one screen: what the alert is about, and the one control that stops it. */
    private View build() {
        // the skin is resolved from this context and the phone's stored theme, the way the widget resolves its own:
        // a ring can start in a process where no screen has ever been drawn, and the static skin is null there
        UiKit.Skin sk = UiKit.skinFor(this, UiKit.resolve(this, Selection.of(this).id(this)));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(sk.bg);
        final int pad = (int) (getResources().getDisplayMetrics().density * 24);
        box.setPadding(pad, pad, pad, pad);
        TextView title = new TextView(this);
        title.setText(text("title"));
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(sk.txt);
        title.setTypeface(Fonts.ui(true));
        TextView body = new TextView(this);
        body.setText(text("text"));
        body.setTextSize(17);
        body.setGravity(Gravity.CENTER);
        body.setTextColor(sk.muted);
        body.setPadding(0, pad / 2, 0, pad);
        body.setTypeface(Fonts.ui(false));
        // the words scroll between the title and the button, so the largest font never pushes «وقف» off the screen
        ScrollView words = new ScrollView(this);
        words.setFillViewport(true);
        // the line reads in the app's language even when it opens with a Latin code or an English hospital name
        Loc.applyTextDirection(title);
        Loc.applyTextDirection(body);
        words.addView(body, new ScrollView.LayoutParams(-1, -2));
        TextView stop = new TextView(this);
        stop.setText(Loc.s(R.string.alarm_stop));
        stop.setTextSize(19);
        stop.setGravity(Gravity.CENTER);
        stop.setTextColor(sk.bg);
        stop.setTypeface(Fonts.ui(true));
        // the look's own corner, and the tallest target in the app: it is pressed half asleep, in the dark
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable face = new GradientDrawable();
        face.setColor(sk.cyan);
        face.setCornerRadius(d * Math.max(8, sk.m.radiusPill));
        stop.setBackground(face);
        stop.setMinHeight((int) (d * 72));
        stop.setPadding(pad, pad / 2, pad, pad / 2);
        stop.setContentDescription(Loc.s(R.string.alarm_stop));
        stop.setOnClickListener(v -> stopAndLetTheCardGo());
        box.addView(title, new LinearLayout.LayoutParams(-1, -2));
        box.addView(words, new LinearLayout.LayoutParams(-1, 0, 1));
        box.addView(stop, new LinearLayout.LayoutParams(-1, -2));
        // edge to edge is not optional from Android 16: the title and the button keep clear of the bars and the notch
        box.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(pad + in.getSystemWindowInsetLeft(), pad * 2 + in.getSystemWindowInsetTop(),
                    pad + in.getSystemWindowInsetRight(), pad + in.getSystemWindowInsetBottom());
            return in;
        });
        return box;
    }

    private String text(String key) {
        String v = getIntent() == null ? null : getIntent().getStringExtra(key);
        return v == null ? "" : v;
    }

    /** The ring itself: the phone's own alarm sound, on the alarm stream, until he stops it or the five minutes are up. */
    private void ring() {
        // the alarm tone can be set to none, or its file can have gone with the memory card: the ringtone is next,
        // then the notification sound, and a phone with none of the three still beeps
        for (android.net.Uri tone : new android.net.Uri[]{Settings.System.DEFAULT_ALARM_ALERT_URI,
                Settings.System.DEFAULT_RINGTONE_URI, Settings.System.DEFAULT_NOTIFICATION_URI}) {
            MediaPlayer p = new MediaPlayer();
            try {
                p.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                p.setDataSource(this, tone);
                p.setLooping(true);
                p.prepare();
                p.start();
                player = p;
                break;
            } catch (Throwable next) {
                // a half-built player holds a native audio handle
                try { p.release(); } catch (Throwable ignored) {}
            }
        }
        if (player == null) {
            try {
                beep = new android.media.ToneGenerator(android.media.AudioManager.STREAM_ALARM, 100);
                if (!beep.startTone(android.media.ToneGenerator.TONE_SUP_RINGTONE, (int) RING_MAX_MS)) { beep.release(); beep = null; }
            } catch (Throwable none) { beep = null; }
        }
        if (player != null || beep != null) {
            sounding = true;
            RANG.add(cardId());
            Reminder.screenTookOver(this, cardId(), text("title"), text("text"));
        }
        clock.removeCallbacks(quiet);
        clock.postDelayed(quiet, RING_MAX_MS);
    }

    /**
     * The sound stops and the card is let go: it stays in the shade so the question can still be answered from it, and
     * it can be swiped away so it does not nag (his ruling of 1 January). The notification's own «وقف» still takes it
     * down outright.
     */
    private void stopAndLetTheCardGo() {
        stopSound();
        letGo();
        finish();
    }

    /** Lets the card be swiped away, once. */
    private void letGo() {
        if (handled) return;
        handled = true;
        Reminder.letTheCardGo(this, cardId(), text("title"), text("text"));
    }

    /** Silence, and nothing else: the notification stays so the question can still be answered from it. */
    private void stopSound() {
        clock.removeCallbacks(quiet);
        if (live == this || live == null) sounding = false;
        if (beep != null) {
            try { beep.stopTone(); } catch (Throwable ignored) {}
            try { beep.release(); } catch (Throwable ignored) {}
            beep = null;
        }
        MediaPlayer p = player;
        player = null;
        if (p != null) {
            try { if (p.isPlaying()) p.stop(); } catch (Throwable ignored) {}
            try { p.release(); } catch (Throwable ignored) {}
        }
    }

    @Override protected void onDestroy() {
        stopSound();
        // back closes the screen too, and it used to leave a card that could neither ring nor be swiped
        if (isFinishing()) letGo();
        if (live == this) live = null;
        super.onDestroy();
    }

    /** A card's «وقف»: silence the screen ringing for that card. Another alarm's screen goes on ringing. */
    static void stopIfRinging(int id) {
        final AlarmActivity a = live;
        if (a == null || a.cardId() != id) return;
        a.runOnUiThread(() -> { a.handled = true; a.stopSound(); a.finish(); });
    }

    /** The intent the full-screen intent carries: the same words the card carries, and nothing about the roster. */
    static Intent ring(Context ctx, int id, String title, String text) {
        // the id travels with the screen: it is the card the screen has to let go when he stops the sound
        return new Intent(ctx, AlarmActivity.class)
                .putExtra("id", id).putExtra("title", title).putExtra("text", text)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
