package com.marwan.shifts;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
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

    private MediaPlayer player;
    private final Handler clock = new Handler(Looper.getMainLooper());
    private final Runnable quiet = this::stopAndLetTheCardGo;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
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
        if (ACT_STOP.equals(getIntent().getAction())) { finish(); return; }
        setContentView(build());
        live = this;
        ring();
    }

    @Override protected void onNewIntent(Intent in) {
        super.onNewIntent(in);
        if (in != null && ACT_STOP.equals(in.getAction())) { stopSound(); finish(); }
    }

    /** The one screen: what the alert is about, and the one control that stops it. */
    private View build() {
        // the skin is resolved from this context and the phone's stored theme, the way the widget resolves its own:
        // a ring can start in a process where no screen has ever been drawn, and the static skin is null there
        UiKit.Skin sk = UiKit.skinFor(this, UiKit.resolve(this, Selection.of(this).id(this)));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(sk.bg);
        int pad = (int) (getResources().getDisplayMetrics().density * 24);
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
        TextView stop = new TextView(this);
        stop.setText(Loc.s(R.string.alarm_stop));
        stop.setTextSize(19);
        stop.setGravity(Gravity.CENTER);
        stop.setTextColor(sk.bg);
        stop.setTypeface(Fonts.ui(true));
        stop.setBackgroundColor(sk.cyan);
        stop.setPadding(pad, pad, pad, pad);
        stop.setContentDescription(Loc.s(R.string.alarm_stop));
        stop.setOnClickListener(v -> { stopAndLetTheCardGo(); });
        box.addView(title, new LinearLayout.LayoutParams(-1, -2));
        box.addView(body, new LinearLayout.LayoutParams(-1, -2));
        box.addView(stop, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    private String text(String key) {
        String v = getIntent() == null ? null : getIntent().getStringExtra(key);
        return v == null ? "" : v;
    }

    /** The ring itself: the phone's own alarm sound, on the alarm stream, until he stops it or the five minutes are up. */
    private void ring() {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(this, Settings.System.DEFAULT_ALARM_ALERT_URI);
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Throwable silent) {
            // a phone with no alarm sound still shows the screen and the notification; it must not crash the ring,
            // and the player it could not prepare is let go here: a half-built one holds a native audio handle
            if (player != null) { try { player.release(); } catch (Throwable ignored) {} }
            player = null;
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
        int id = getIntent() == null ? 0 : getIntent().getIntExtra("id", 0);
        Reminder.letTheCardGo(this, id, text("title"), text("text"));
        finish();
    }

    /** Silence, and nothing else: the notification stays so the question can still be answered from it. */
    private void stopSound() {
        clock.removeCallbacks(quiet);
        MediaPlayer p = player;
        player = null;
        if (p != null) {
            try { if (p.isPlaying()) p.stop(); } catch (Throwable ignored) {}
            try { p.release(); } catch (Throwable ignored) {}
        }
    }

    @Override protected void onDestroy() {
        stopSound();
        if (live == this) live = null;
        super.onDestroy();
    }

    /** The notification's «وقف»: silence the screen that is ringing, if there is one. */
    static void stopIfRinging() {
        final AlarmActivity a = live;
        if (a == null) return;
        a.runOnUiThread(() -> { a.stopSound(); a.finish(); });
    }

    /** The intent the full-screen intent carries: the same words the card carries, and nothing about the roster. */
    static Intent ring(Context ctx, int id, String title, String text) {
        // the id travels with the screen: it is the card the screen has to let go when he stops the sound
        return new Intent(ctx, AlarmActivity.class)
                .putExtra("id", id).putExtra("title", title).putExtra("text", text)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
