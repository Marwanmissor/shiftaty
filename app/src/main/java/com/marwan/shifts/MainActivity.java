package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.Calendar;
import android.widget.TextView;
import android.widget.EditText;
import android.content.SharedPreferences;
import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * Hosts the four screens (اليوم / التقويم / إحصائيات / أدوات), the floating glass tab bar and the aurora
 * background. Data, dialogs and exports live in the classes it extends; each screen draws itself.
 */
public class MainActivity extends DialogLayer {

    ScrollView sv;
    AppLock lock;
    StepsScreen stepsPage;
    SetupScreen setupPage;
    Screen[] screens;
    String renderedDay = "";
    /** الإعدادات is a full screen of its own now (the board plus four pages), not a sheet over the tabs. */
    SettingsScreen settings;
    CalendarScreen calendar;      // the roster the first-run step shows, built once and reused
    boolean settingsOpen = false;
    /** The screens standing on the tab (the settings board and the page open on it), one back step each. */
    final Nav nav = new Nav();
    static final String N_SETTINGS = "settings";
    /** How long a second press has to land in before it closes the app instead of warning again. */
    static final long EXIT_WINDOW_MS = 2000;
    long exitArmedAt = 0;
    long backAt = 0;
    Object backCb;

    /** Whether this activity is in front. A day asked for before onResume must wait for it. */
    boolean resumed;
    /** What stood in the way of an alert when the app was last left, or -1 before it ever was. */
    private int alarmProblemAtPause = -1;

    /** What the lock needs to know across a rotation: whether this visit is already unlocked. */
    @Override public Object onRetainNonConfigurationInstance() {
        return lock != null && lock.isOpen() ? Boolean.TRUE : null;
    }

    /**
     * The update sheet's two statics hold this screen's own views. They are not cleared on dismissal, because the
     * sheet's screens read them after a dismissal to finish what it started; but a screen that is going away must not
     * be kept alive by them, which is the whole of the leak (the release review's item 6).
     */
    @Override protected void onDestroy() {
        UpdateDialog.lastBox = null;
        UpdateDialog.lastSheet = null;
        super.onDestroy();
    }

    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        alarmProblemAtPause = Notice.alarmProblem(this, sp);
        if (aurora != null) aurora.stop();
        // an unlock belongs to the visit it happened in: leaving ends it, so coming back asks again
        if (lock != null) lock.onPause();
    }
    /** The release this visit has already asked him about. */
    String updAsked = "";

    /**
     * Coming back to an app the phone kept in memory is an opening too, and it never went through onCreate: a phone
     * that holds the app for days was never asked about a release. What is already known is asked first, once the
     * lock lifts, and the check follows.
     */
    @Override protected void onRestart() {
        super.onRestart();
        updAsked = "";
        if (lock == null) return;
        lock.afterUnlock(() -> UpdateDialog.maybeShow(this));
        checkOnOpen(false, false);
    }

    /** The trip to the network that opening the app makes. With no connection it is skipped and says nothing. */
    private void checkOnOpen(boolean now, boolean redraw) {
        final Context appc = getApplicationContext();
        WORK.execute(() -> {
            if (!now && !Sync.due(appc)) return;
            String before = sp.getString(Sync.A_TAG, "");
            boolean month = PrayerCache.covers(sp, Sync.thisMonth());
            try { Sync.run(appc); } catch (Throwable ignored) {}
            final boolean changed = redraw || !before.equals(sp.getString(Sync.A_TAG, ""))
                    || month != PrayerCache.covers(sp, Sync.thisMonth());
            // the check has just said whether there is a newer release: the question is asked as soon as it lands,
            // not on the next open, and never on top of the lock
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (changed) render();
                if (lock != null && AppLock.up(this) && (lock.showing() || !lock.isOpen() || !resumed))
                    lock.afterUnlock(() -> UpdateDialog.maybeShow(this));
                else UpdateDialog.maybeShow(this);
            });
        });
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        // every return to the app, not only a cold start: that is what a lock is for
        if (lock != null) lock.show();
        // a progress overlay must never survive a trip out to the share sheet and back
        closeBusy();
        // the ready notification brought him here: the file is checked and the installer is next
        installReadyWhenUnlocked();
        if (aurora != null) aurora.start();
        // the day changed while the app was in the background
        if (root != null && renderedDay.length() > 0 && !renderedDay.equals(key(today()))) render();
        // and the phone may have granted or taken away exact alarms while he was away in its settings
        try {
            // granted or taken away while he was in the phone's settings: re-book, then redraw so the alerts page
            // stops offering a permission the phone has already given
            if (Reminder.rebookIfExactChanged(this, sp)) { rescheduleReminders(); render(); }
            // the line on Today about an alarm that will not ring goes, or comes, with the answer he just gave
            else if (root != null && renderedDay.length() > 0 && alarmProblemAtPause >= 0
                    && alarmProblemAtPause != Notice.alarmProblem(this, sp)) render();
        } catch (Throwable ignored) {}
    }

    @Override
    /** In-app language choice: "device" follows the phone, "ar" and "en" force one. */
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(withLang(base));
    }

    static android.content.Context withLang(android.content.Context base) {
        try {
            String mode = base.getSharedPreferences("shifts", MODE_PRIVATE).getString("lang", "device");
            if (mode == null || mode.equals("device") || mode.length() == 0) return base;
            boolean ar = mode.equals("ar");
            java.util.Locale l = new java.util.Locale(ar ? "ar" : "en", ar ? "EG" : "US");
            android.content.res.Configuration c = new android.content.res.Configuration(base.getResources().getConfiguration());
            c.setLocale(l);
            Loc.applyLanguageDirection(c, l);
            return base.createConfigurationContext(c);
        } catch (Exception e) { return base; }
    }

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        CrashLog.install(this);
        Loc.attach(this);
        Fonts.load(this);
        Glass.D = getResources().getDisplayMetrics().density;
        sp = getSharedPreferences("shifts", MODE_PRIVATE);
        // The one-time move from SharedPreferences is a couple of seconds of writes and reads on 1200 keys, which
        // is not something to do on the thread that draws the first frame. It happens once, off the UI thread,
        // behind a quiet line, and the screen is built again when it is done. On every later launch this is a key
        // scan and nothing else.
        if (RosterDb.pendingMigration(this) && RosterDb.migrationError == null) {
            preparing();
            final Context appc0 = getApplicationContext();
            WORK.execute(() -> {
                try { RosterDb.get(appc0); } catch (Throwable ignored) {}
                runOnUiThread(this::recreate);
            });
            return;
        }
        RosterDb.get(this);
        // a shift that started while the phone was off still gets its question: the alarm never rang, so this open
        // is the first chance the app has to ask, and the answer is recorded through the same path
        try { Reminder.askMissed(this); } catch (Throwable ignored) {}
        if (RosterDb.migrationError != null) {
            applyTheme(this, Selection.of(this).id(this));
            getWindow().setBackgroundDrawable(new ColorDrawable(sk().bg));
            new Dlg.Builder(this).setCancelable(false)
                .setMessage(Loc.s(R.string.s213) + RosterDb.migrationError)
                .setPositiveButton(Loc.s(R.string.s214), (dd, w0) -> finish())
                .setNegativeButton(Loc.s(R.string.s215), (dd, w0) -> { RosterDb.reset(); recreate(); }).show();
            return;
        }
        finishPendingDeletes();   // a hospital delete cut off half way is finished before anything reads the list
        // a database that came back corrupt was moved aside, not deleted: say so before he starts wondering
        // where his roster went, and offer the restore instead of a silent empty month
        String keptDb = RosterDb.corruptionPath(this);
        if (keptDb != null) {
            android.widget.LinearLayout box = new android.widget.LinearLayout(this);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setPadding(dp(22), dp(6), dp(22), 0);
            box.addView(tv(Loc.s(R.string.s287), 15, sk().txt, false));
            if (keptDb.isEmpty()) {
                android.widget.TextView none = tv(Loc.s(R.string.s290), 13, sk().muted, false);
                none.setPadding(0, dp(10), 0, 0);
                box.addView(none);
            } else {
                // the file name identifies the file; the folder is support information and reads as such
                String name = keptDb.substring(keptDb.lastIndexOf('/') + 1);
                String folder = keptDb.substring(0, Math.max(0, keptDb.lastIndexOf('/')));
                android.widget.TextView n = tv(name, 15, sk().txt, true);
                n.setPadding(0, dp(12), 0, 0);
                box.addView(n);
                android.widget.TextView f = tv(folder, 11, sk().muted, false);
                box.addView(f);
            }
            new Dlg.Builder(this).setCancelable(false).setView(box)
                .setPositiveButton(Loc.s(R.string.s288), (dd, w0) -> {
                    RosterDb.clearCorruption(this); tab = TAB_TOOLS; recreate();
                })
                .setNegativeButton(Loc.s(R.string.s289), (dd, w0) -> RosterDb.clearCorruption(this)).show();
        }
        cacheL = (p, key0) -> { if (key0 == null || !key0.startsWith("n_")) { DataLayer.bumpVersion(); if (key0 == null || key0.equals("hids") || key0.equals("roster") || key0.matches("(hr|hp)\\d{1,2}")) hidsC = null; } };
        sp.registerOnSharedPreferenceChangeListener(cacheL);
        // the shape goes first: the type ladder and the corners are read while the theme is applied, so a look
        // applied after it drew the previous look's sizes for one frame
        Shape shapeNow = Shape.of(this);
        shapeNow.apply();
        Presets.Preset look = Presets.current(Selection.of(this).family, shapeNow);
        Ctrl.corners(look.corner, look.ctrlCorner);
        applyTheme(this, Selection.of(this).id(this));
        ex = new Extras(this);
        qk = new Quick(this, ex);
        screens = new Screen[]{new TodayScreen(this), new CalendarScreen(this), new InsightsScreen(this), new ToolsScreen(this)};
        boolean undone = undoInterruptedRestore();   // a restore cut off half way is put back first (item 5)
        migrate();
        swapRemindKeys();            // the two reminder switches were bound to each other's key, once
        migrateTargets(false);       // hospital targets were shifts in old versions, hours now
        migrateRates();              // earnings rates are per shift only from Beta 1
        cleanSeededEnglishNames();   // no fixed hospital names: drop the two v4.2.2 prefilled ones, once
        applyTimes(sp);              // shift start times and hours come from settings, not constants
        boolean openAzkar = false;
        // the adhkar reminder opens the reader at the dhikr it showed: the cursor it advanced is the reader's own place
        if (getIntent().getBooleanExtra("azkar", false)) {
            String at = getIntent().getStringExtra("azkar_pos");
            getIntent().removeExtra("azkar");
            getIntent().removeExtra("azkar_pos");
            if (at != null) sp.edit().putString(Azkar.POS_KEY, at).apply();
            openAzkar = true;
        }
        final String fromWidget = getIntent().getStringExtra("day");
        // taken once: left on the intent, a rotation opened the same day's sheet again over whatever he was doing
        getIntent().removeExtra("day");
        if (fromWidget != null) getWindow().getDecorView().post(() -> { android.content.Intent i = new android.content.Intent(); i.putExtra("day", fromWidget); openDayFromIntent(i); });

        // edge to edge: bars are transparent and the aurora shows through them
        insetTop = dp(30); insetBottom = 0; insetSide = 0;

        // restore / open state
        if (getIntent().getBooleanExtra("req", false)) { tab = TAB_CAL; calReq = true; calOff = 1; }
        if (getIntent().getBooleanExtra("upd_card", false)) { getIntent().removeExtra("upd_card"); showUpdateCard(); }
        // launched from a widget row: that day's sheet, once the screens exist
        if (b != null) {
            tab = Math.max(0, Math.min(3, b.getInt("tab", tab)));
            calReq = b.getBoolean("calReq", calReq); calOff = b.getInt("calOff", calOff); stOff = b.getInt("stOff", stOff);
            selMode = b.getBoolean("sel", false);
            String[] sk = b.getStringArray("selk"); if (sk != null) for (String q : sk) selected.add(q);
            String[] nv = b.getStringArray("nav"); if (nv != null) nav.restore(nv);
            if (b.getBoolean("setOpen", false)) {
                settingsOpen = true;
                if (settings == null) settings = new SettingsScreen(this);
                settings.page = b.getInt("setPage", SettingsScreen.PAGE_BOARD);
                // the hospital he had picked inside the roster page: rotating used to send him back to the first one
                settings.sel = b.getInt("setSel", -1);
            }
        }
        loadTabState();

        fl = new android.widget.FrameLayout(this);
        // the app's language decides the direction of the whole window, once, here (his note of 24 December). The
        // language he picks in settings is a configuration override, and the phone's own language can still be the
        // one the window resolves its direction from; forcing it on the root makes every view built under it follow
        // the app's language and never the phone's
        // the one place the direction is set, and it is set on the window: every view under it inherits (Loc)
        Loc.applyDirection(fl);
        Loc.applyDirection(getWindow().getDecorView());
        fl.setBackgroundColor(sk().bg);
        aurora = new AuroraView(this);
        fl.addView(aurora, new android.widget.FrameLayout.LayoutParams(-1, -1));
        aurora.shift = tab * 0.2f;
        sv = new ScrollView(this);
        sv.setBackgroundColor(0x00000000);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.setFillViewport(true);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        sv.addView(root, new ViewGroup.LayoutParams(-1, -2));
        fl.addView(sv, new android.widget.FrameLayout.LayoutParams(-1, -1));
        // the big title drifts up and fades as you scroll
        sv.getViewTreeObserver().addOnScrollChangedListener(() -> driftFor(sv.getScrollY()));
        tabBar = new Glass.TabBar(this, tabLabels(), tab, i -> goTab(i));
        tabBar.onReselect = () -> { if (sv != null) sv.smoothScrollTo(0, 0); };
        // the bar floats with an edge on each side: it is not the full width of the glass, so the page shows past both
        // its ends and it reads as one thing lying over the screen (his note, 27 December: «اعمل حواف البار الي تحت»).
        // Its own surface stays transparent - no card, no border, no outline - and the rounded block behind the open
        // tab is the corner the bar is read by. Its distance from the bottom is unchanged.
        fl.addView(tabBar, new android.widget.FrameLayout.LayoutParams(dp(340), dp(68),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        syncTabBarLayout();
        fl.setOnApplyWindowInsetsListener((v, ins) -> {
            int top, bottom, side;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                // Android 11+: the typed insets, so the keyboard and the cutout are part of the sum
                android.graphics.Insets sb = ins.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = ins.getInsets(android.view.WindowInsets.Type.ime());
                top = sb.top;
                side = Math.max(sb.left, sb.right);
                bottom = Math.max(sb.bottom, ime.bottom);
            } else {
                top = ins.getSystemWindowInsetTop();
                bottom = ins.getSystemWindowInsetBottom();
                side = Math.max(ins.getSystemWindowInsetLeft(), ins.getSystemWindowInsetRight());
            }
            if (top == insetTop && bottom == insetBottom && side == insetSide) return ins;
            insetTop = top; insetBottom = bottom; insetSide = side;
            applyInsets();
            return ins;
        });
        setContentView(fl);
        bars(getWindow());   // the insets controller needs the decor view, so this waits for setContentView
        applyInsets();
        fl.requestApplyInsets();

        java.io.File exd = new java.io.File(getCacheDir(), "export");
        // a phone that downloaded the update on the build before this one keeps it: the file moves out of the cache
        // rather than being offered again as a second download
        Store.migrate(new java.io.File(exd, "shiftaty-update.apk"), Sync.readyFile(this));
        java.io.File[] oldF = exd.listFiles();
        if (oldF != null) for (java.io.File f0 : oldF) {
            // the update file lives in this folder and is NOT the clean-up's to take: a build downloaded yesterday and
            // installed from the notification today was deleted out from under the install. Sync decides for it.
            if ("shiftaty-update.apk".equals(f0.getName())) continue;
            if (f0.getName().endsWith(".tmp") || System.currentTimeMillis() - f0.lastModified() > 86400000L) f0.delete();
        }
        // the update file is spent the moment the build it carries is running, but a cold start from the ready
        // notification is also an onCreate: deleting it here took away the file that notification was about, before
        // onResume could install it. Sync decides, and never while an install is waiting on it (Gemini, 25 December)
        Sync.dropSpentUpdate(this, getIntent() != null && getIntent().getBooleanExtra("install_ready", false));
        listenForBack();
        render();
        // the lock, if he turned it on, goes over everything before he can see or touch anything
        // a rotation hands the last instance over to the rebuilt activity: that is how the lock knows this is the same
        // visit and not a return to the app
        Object kept = getLastNonConfigurationInstance();
        lock = new AppLock(this, kept instanceof Boolean && (Boolean) kept);
        // an old install or backup can hold more than four hospitals in one roster: let him choose (item 6). It is a
        // dialog, and a dialog is its own window, so asking it here put it on top of the lock: it waits for the gate
        // to lift instead
        // the restore notice is a dialog too, so it waits for the gate like every other one: it used to be shown
        // right after the cover went up and sat on top of it (the third review, item 5)
        // a build different from the one that made the last check: the stored answer is about another version, and it
        // is dropped here, before the question can be asked. It used to be dropped on the worker thread below, after
        // the prompt had already gone up, so the first open after an update asked him about the update he had taken.
        final boolean newBuild;
        boolean changed = false;
        try { changed = Sync.runningVersionChanged(sp); } catch (Throwable ignored) {}
        newBuild = changed;
        lock.afterUnlock(() -> {
            HospitalChooser.maybeShow(this);
            UpdateDialog.maybeShow(this);
            if (undone) new Dlg.Builder(this).setMessage(Loc.s(R.string.restore_interrupted))
                    .setPositiveButton(Loc.s(R.string.s23), null).show();
        });
        // the reader is a window of its own, so it waits for the lock: posted straight away it opened over the cover
        if (openAzkar) lock.afterUnlock(() -> getWindow().getDecorView().post(() -> {
            if (!isFinishing() && !isDestroyed()) new AzkarReader(this).open();
        }));
        lock.show();
        final Context appc = getApplicationContext();
        WORK.execute(() -> {
            // the evening reminder and the shift question are booked here too: after a force stop a plain open booked
            // the shift alerts again and left these two off until the next restart or the next saved shift
            try { Reminder.schedule(appc, sp.getBoolean("remind", false)); Reminder.scheduleAsk(appc); NapAlarm.schedule(appc); } catch (Exception ignored) {}
            try { Reminder.scheduleDaily(appc); Reminder.schedulePrayers(appc); Reminder.rescheduleAll(appc); Reminder.scheduleMidnight(appc); ShiftWidget.refresh(appc); } catch (Exception ignored) {}
            // the twice-a-day release check was booked only after a reboot or an update, so a phone that had not
            // restarted since install never ran it: it is booked on a plain open as well, and it books itself again
            try { Reminder.scheduleSync(appc); } catch (Exception ignored) {}
        });
        // the twice a day trip to the network: the release check and the prayer month, off the main thread
        // (a build different from the one that made the last check means the stored answer is about another version:
        // it is dropped and the check runs now, however recent the last one is)
        checkOnOpen(newBuild, true);
        // the hospital it asks about is the one this phone has, not a key called "h0": a roster whose first hospital
        // was deleted and re-added carries another id, and the check then never fired
        if (hids().size() == 1 && sp.getString("h" + hids().get(0), "").trim().length() == 0)
            sv.post(this::openSettings);
        // Two answers the phone owes us before a reminder can be trusted to arrive: notifications, and exact
        // alarms. The battery offer comes first because it is the app's own question; the phone's two follow it.
        // nothing is asked over the intro and nothing before there is a hospital: the first-run flow has its own
        // alerts step where the notification ask belongs, and spending it at launch over the intro used up the one
        // time Android gives (Claude's finding 9)
        // asked once per open, and a rotation is the same open; and behind the lock it waits for the unlock
        if (b != null) battAskedNow = b.getBoolean("battNow", false);
        final Runnable gates = () -> {
            if (isFinishing() || isDestroyed()) return;
            if (sp.getBoolean(SetupScreen.K_RUNNING, false)) return;
            if (hids().isEmpty()) return;
            if (!offerAwake()) sv.postDelayed(this::firstRunGates, 600);
        };
        sv.post(() -> { if (lock != null && lock.showing()) lock.afterUnlock(gates); else gates.run(); });
    }

    /**
     * One offer, once, on the first run after install. Android will not lift battery saving for an app without a
     * tap from him, so the app asks in its own words at the moment it is worth something, and never again.
     */
    boolean offerAwake() {
        try {
            // the offer used to be spent for the life of the install: one dismissal and the app never asked again,
            // while Android goes on throttling it. It is offered once per open while the exemption is still missing,
            // so a man who dismisses it today is asked again tomorrow and never twice in one run.
            if (Awake.exempt(this) || battAskedNow) return false;
            battAskedNow = true;
            LinearLayout box = dialogBox();
            final AlertDialog dlg = styled(box);
            box.addView(tv(Loc.s(R.string.batt_row), 19, sk().cyan, true));
            box.addView(note(Loc.s(R.string.batt_hint)));
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            android.widget.TextView later = tv(Loc.s(R.string.batt_later), 15, sk().muted, false);
            later.setGravity(Gravity.CENTER);
            later.setPadding(dp(8), dp(14), dp(8), dp(14));
            // the offer is spent when he answers it: dismissing the dialog without a choice used to spend it too,
            // so the one offer he never saw was the last one he got
            later.setOnClickListener(v -> { sp.edit().putBoolean("battAsked", true).apply(); dlg.dismiss();
                sv.postDelayed(this::firstRunGates, 400); });
            android.widget.TextView allow = tv(Loc.s(R.string.batt_allow), 15, btnInk(sk().cyan), true);
            allow.setGravity(Gravity.CENTER);
            allow.setBackground(btn(sk().cyan));
            allow.setPadding(dp(8), dp(14), dp(8), dp(14));
            // the offer is spent only when a screen actually opened: a phone where nothing opens has not been
            // asked anything, and spending the one offer on a failed call left the exemption never requested
            allow.setOnClickListener(v -> {
                dlg.dismiss();
                if (Awake.ask(this) != Awake.ASKED_NOTHING) sp.edit().putBoolean("battAsked", true).apply();
                sv.postDelayed(this::firstRunGates, 800);
            });
            row.addView(later, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(allow, new LinearLayout.LayoutParams(0, -2, 1));
            box.addView(row);
            // cancelling the dialog is not an answer either: the two asks still have to happen
            dlg.setOnCancelListener(d -> sv.postDelayed(this::firstRunGates, 400));
            dlg.show();
            return true;
        } catch (Throwable ignored) {}
        return false;
    }

    /**
     * The two permissions a reminder cannot work without, asked once on the first run: a refused notification
     * permission means an alarm fires and says nothing, and without exact alarms it can slip by minutes. Each
     * ask is one-time; the alerts page shows the state afterwards and its rows are the way back to both.
     */
    void firstRunGates() {
        boolean asked = false;
        try {
            // one ask per install: the key is read here so a cold start does not put the dialog back every time
            if (android.os.Build.VERSION.SDK_INT >= 33 && !sp.getBoolean("notifAsked", false)
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                sp.edit().putBoolean("notifAsked", true).apply();
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
                asked = true;
            }
        } catch (Throwable ignored) {}
        // the exact-alarm page would open on top of the notification dialog the system just put up, so it waits for
        // the answer to that dialog instead of fighting it
        if (asked) {
            pendingExactAsk = true;
            // the answer usually arrives through onRequestPermissionsResult, but a dialog dismissed with a back press
            // does not always deliver one: this follow-up makes sure the exact ask happens either way
            sv.postDelayed(this::exactAskFollowUp, 4000);
            return;
        }
        askExactOnce();
    }

    /** Set while the notification dialog is up, so the exact-alarm ask follows it rather than landing on top of it. */
    boolean pendingExactAsk = false;

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 1) exactAskFollowUp();
    }

    /** Runs the deferred exact-alarm ask once, whichever way the notification dialog went away. */
    void exactAskFollowUp() {
        if (!pendingExactAsk) return;
        pendingExactAsk = false;
        sv.postDelayed(this::askExactOnce, 400);
    }

    /** The exact-alarm ask, spent only when a page actually opened: a failed call has not asked anything. */
    void askExactOnce() {
        try {
            if (Awake.exactOk(this) || sp.getBoolean("exactAsked", false)) return;
            if (Awake.askExact(this)) sp.edit().putBoolean("exactAsked", true).apply();
        } catch (Throwable ignored) {}
    }

    /** Android 13 and up can refuse notifications outright, and a refused one is a silent alarm. */
    void askNotifications() {
        try {
            if (android.os.Build.VERSION.SDK_INT < 33) return;
            if (checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) return;
            sp.edit().putBoolean("notifAsked", true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        } catch (Throwable ignored) {}
    }

    /**
     * The same from a row he taps to mend it. Android shows its dialog twice at most and then answers no by itself, and
     * below 13 there is no dialog at all: there the phone's own notification page is the only way back.
     */
    void fixNotifications() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED
                    && (!sp.getBoolean("notifAsked", false)
                        || shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS"))) {
                askNotifications();
                return;
            }
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
                return;
            }
        } catch (Throwable ignored) {}
        try {
            startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + getPackageName())));
        } catch (Throwable ignored) {}
    }

    /** The quiet line shown while the one-time move runs. It is the first frame, not a screen he sits on. */
    void preparing() {
        try {
            applyTheme(this, Selection.of(this).id(this));
            LinearLayout box = new LinearLayout(this);
            box.setGravity(Gravity.CENTER);
            box.setBackgroundColor(sk().bg);
            box.addView(tv(Loc.s(R.string.prep_roster), 15, sk().muted, false));
            setContentView(box);
        } catch (Throwable ignored) {}
    }

    /** One small sun/moon icon (sun in light mode, moon in dark). Tap flips the theme in place. */
    View themeToggle() {
        final ThemeToggle tgb = new ThemeToggle(this, LIGHT);
        tgb.setContentDescription(Loc.s(R.string.s216));
        tgb.setOnClickListener(v -> {
            final boolean toLight = !LIGHT;
            tgb.flip(toLight);
            v.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM);
            // the switch is delayed so the icon's flip is seen first, and the delay is why it has to be cancellable:
            // a rebuild inside those 200 ms used to let the callback land on a screen that had moved on, and it
            // wrote DAY or NIGHT into the selection - the segment moved on its own (videos 6 and 7)
            themeTask = () -> { themeTask = null; if (isFinishing() || isDestroyed()) return; switchTheme(toLight); };
            // posted on the scroll view, which is the view render() cancels on: posting it on the toggle and cancelling
            // on another view meant the cancel never found the callback, so a rebuild inside the window let it land
            // on the rebuilt screen (Gemini on 54dffa4, 25 December)
            sv.postDelayed(themeTask, 200);
        });
        return tgb;
    }
    /**
     * The theme the day/night switch lands on. It stays inside the family he picked: a direction keeps its row and
     * only the side he asked for is recorded, so the look goes back to following the phone when he asks again.
     */
    int familyTheme(boolean toLight) {
        // the switch moves the side of the family he is on and never leaves it: the family is his choice, the side is
        // what he just asked for
        Selection cur = Selection.of(this);
        Selection next = new Selection(cur.family, toLight ? Selection.DAY : Selection.NIGHT);
        // the side is recorded here, not only when the redraw lands: the switch fades the screen first, and a man who
        // leaves the app inside that fade still finds the side he tapped
        next.save(sp);
        return next.id(this);
    }
    /** A theme picked from its card: its colours and its shape together, on the side he is already on. */
    void pickLook(int family) {
        new Selection(family, Selection.of(this).mode).save(sp);
        Presets.applyShape(this, Presets.forFamily(family));
        applySelection();
    }

    /** Switch dark/light in place: the old screen fades out over the new one. */
    void switchTheme(boolean toLight) {
        if (fl == null || fl.getWidth() == 0) return;
        // the switch records the side it was asked for before the screen is captured, so a phone put down inside the
        // fade still opens on the side he tapped
        familyTheme(toLight);
        // the fading snapshot is a nicety, not the theme: a phone that cannot spare ten megabytes gets the switch
        // without the crossfade instead of a crash, and the bitmap is handed back as soon as it has faded
        android.graphics.Bitmap bmp = null;
        try {
            bmp = android.graphics.Bitmap.createBitmap(fl.getWidth(), fl.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
            fl.draw(new android.graphics.Canvas(bmp));
        } catch (Throwable oom) {
            if (bmp != null) bmp.recycle();
            bmp = null;
        }
        applySelection();
        // no snapshot and no crossfade where motion is off: the switch is the theme, the fade is a nicety
        if (bmp == null || !MotionFx.on(this)) { if (bmp != null) bmp.recycle(); return; }
        final android.graphics.Bitmap shot = bmp;
        final android.widget.ImageView ov = new android.widget.ImageView(this);
        ov.setImageBitmap(shot);
        fl.addView(ov, new android.widget.FrameLayout.LayoutParams(-1, -1));
        ov.animate().alpha(0f).scaleX(1.04f).scaleY(1.04f).setDuration(260).setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f))
            .withEndAction(() -> { fl.removeView(ov); shot.recycle(); }).start();
    }

    /**
     * One place that switches the theme, because a theme shows up in more than the colours the screens read: the
     * system bar icons, the window and root backgrounds behind the screens, and the aurora. A control that only
     * re-read the palette left the page white behind white text and the status bar clock white on white.
     */
    void themeLive(int t) {
        // one writer: a cell of the picker is a family and a side, and following the phone is a mode of its own
        Selection.fromTheme(t, Selection.of(this)).save(sp);
        applySelection();
    }

    /** Draws whatever the selection now says, without deciding it: the two writers above have already saved it. */
    void applySelection() {
        applyTheme(this, Selection.of(this).id(this));
        Window w = getWindow();
        bars(w);
        w.setBackgroundDrawable(new ColorDrawable(sk().bg));
        if (fl != null) fl.setBackgroundColor(sk().bg);
        if (aurora != null) {
            int ai = fl.indexOfChild(aurora);
            fl.removeView(aurora); aurora.stop();
            aurora = new AuroraView(this);
            aurora.shift = tab * 0.2f;
            fl.addView(aurora, Math.max(0, ai), new android.widget.FrameLayout.LayoutParams(-1, -1));
            aurora.start();
        }
        animNext = true;
        // the gutter is the theme's own, so the insets have to be re-applied or the old theme's side padding stays
        applyInsets();
        render();
        if (tabBar != null) tabBar.refresh();
    }

    /**
     * The phone went from day to night, or back, while the app was open. A look that follows the phone flips with it;
     * a look he pinned stays exactly where he put it, because the selection says which of the two it is. The screen is
     * drawn again rather than the activity recreated, so nothing he was in the middle of is thrown away.
     */
    @Override public void onConfigurationChanged(android.content.res.Configuration cfg) {
        super.onConfigurationChanged(cfg);
        try {
            applyTheme(this, Selection.of(this).id(this));
            Window w = getWindow();
            bars(w);
            w.setBackgroundDrawable(new ColorDrawable(sk().bg));
            if (fl != null) fl.setBackgroundColor(sk().bg);
            if (aurora != null) {
                int ai = fl.indexOfChild(aurora);
                fl.removeView(aurora); aurora.stop();
                aurora = new AuroraView(this);
                aurora.shift = tab * 0.2f;
                fl.addView(aurora, Math.max(0, ai), new android.widget.FrameLayout.LayoutParams(-1, -1));
                aurora.start();
            }
            animNext = false;
            applyInsets();
            render();
            if (tabBar != null) tabBar.refresh();
            // the widget follows the same selection from its own process, so it is told to draw again
            ShiftWidget.refresh(this);
        } catch (Throwable ignored) {}
    }

    /**
     * Transparent system bars with icons that match the theme. Android 15+ (target 35 and up) forces
     * edge to edge and ignores the bar colours, so from Android 11 the appearance comes from the insets
     * controller; older versions keep the legacy flags.
     */
    static void bars(Window w) {
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            // edge to edge is enforced: the aurora already shows through both bars
        } else {
            w.setStatusBarColor(0x00000000);
            w.setNavigationBarColor(0x00000000);
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) w.setNavigationBarContrastEnforced(false);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            try {
                android.view.WindowInsetsController c = w.getInsetsController();
                if (c != null) {
                    int light = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    c.setSystemBarsAppearance(LIGHT ? light : 0, light);
                }
            } catch (Throwable ignored) {}
        } else {
            int ui = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (LIGHT && android.os.Build.VERSION.SDK_INT >= 23) ui |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (android.os.Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            w.getDecorView().setSystemUiVisibility(ui);
        }
    }

    /** Height the docked tab bar takes at the bottom, so the scrolling column ends above it instead of under it. */
    /**
     * The view the column's scroll drifts up and fades: the screen's own big title, named by the builder that makes it,
     * and nothing when the screen has none. It used to be the column's first child, which on the first run is the
     * whole four-screen page: a scroll of 130dp faded the hospital form to nothing and left him on empty glass (his
     * video, 27 December). A guess about what a child is has no business driving what a scroll does to it.
     */
    View drift;
    void driftFor(int y) {
        View h = drift;
        if (h == null) return;
        if (y <= 0) { h.setTranslationY(0); h.setAlpha(1f); return; }
        h.setTranslationY(y * 0.35f);
        h.setAlpha(Math.max(0f, 1f - y / (float) dp(130)));
    }
    /** The room the bar takes under the last row: its own height from the look, plus its distance from the bottom
     *  when it floats (work order 90, section 4). A docked or transparent bar sits on the edge and takes none. */
    int barSpace() {
        LayoutSpec spec = sk() != null ? sk().spec : LayoutSpec.at(UiKit.LAYOUT);
        return dp(spec.navHeight) + (spec.nav == LayoutSpec.NavBarMode.FLOATING_FLAT ? dp(14) : 0);
    }
    /** A little air under the last row, so nothing ends flush against the floating bar. */
    int barGap() { return dp(24); }
    /**
     * The tab bar floats over the page rather than sitting under it as a section of its own: the column runs to the
     * bottom of the window and the page carries the room the capsule takes, so a card passes under the glass while
     * scrolling and the last one still comes to rest above it instead of hiding beneath it.
     */
    void syncBarSpace() {
        if (sv != null && sv.getLayoutParams() instanceof android.widget.FrameLayout.LayoutParams) {
            android.widget.FrameLayout.LayoutParams sl = (android.widget.FrameLayout.LayoutParams) sv.getLayoutParams();
            if (sl.bottomMargin != insetBottom) {
                sl.bottomMargin = insetBottom;
                sv.setLayoutParams(sl);
            }
        }
        if (root == null) return;
        int side = Math.max(dp(M.gutter), (getResources().getDisplayMetrics().widthPixels - dp(840)) / 2);
        // the room for the status bar is a margin on the scrolling column, not padding inside it: with padding the
        // content scrolled up into the clock and the battery, with a margin it stops under the bar and the aurora
        // still runs edge to edge behind it
        if (sv != null && sv.getLayoutParams() instanceof android.widget.FrameLayout.LayoutParams) {
            android.widget.FrameLayout.LayoutParams vl = (android.widget.FrameLayout.LayoutParams) sv.getLayoutParams();
            if (vl.topMargin != insetTop) { vl.topMargin = insetTop; sv.setLayoutParams(vl); }
        }
        root.setPadding(side + insetSide, dp(8), side + insetSide, barSpace() + barGap());
    }
    /**
     * The bar's own frame, from the look: its mode decides the width, the corner and the distance from the bottom, and
     * its navHeight decides the height. The floating tray is the limited-width bar he asked for on 27 December; the
     * docked and transparent modes run the full width of the screen with no gap under them (work order 90, section 4).
     */
    void syncTabBarLayout() {
        if (tabBar == null || !(tabBar.getLayoutParams() instanceof android.widget.FrameLayout.LayoutParams)) return;
        LayoutSpec spec = sk() != null ? sk().spec : LayoutSpec.at(UiKit.LAYOUT);
        boolean floating = spec.nav == LayoutSpec.NavBarMode.FLOATING_FLAT;
        android.widget.FrameLayout.LayoutParams tl =
                (android.widget.FrameLayout.LayoutParams) tabBar.getLayoutParams();
        int w = floating ? Math.min(dp(340), getResources().getDisplayMetrics().widthPixels - dp(56))
                : android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        int h = dp(spec.navHeight);
        // the floating tray stands off the bottom edge, which is what makes it a tray; the docked and the transparent
        // bars run to the edge, as the work order says. They can, now that every mode paints its own surface: the
        // labels sit well inside the bar (measured: baseline at 0.8 of the height, so a 12sp label's descent ends
        // ~26px above a 186px bar's foot), and a 14dp gap under a full-width bar only shows a slice of the page
        int bottom = insetBottom + (floating ? dp(14) : 0);
        int gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        if (tl.width != w || tl.height != h || tl.bottomMargin != bottom || tl.gravity != gravity) {
            tl.width = w;
            tl.height = h;
            tl.bottomMargin = bottom;
            tl.gravity = gravity;
            tabBar.setLayoutParams(tl);
        }
        tabBar.refresh();
    }

    void applyInsets() {
        if (root == null) return;
        // a tablet keeps a readable column instead of stretching to the glass, and the bottom padding leaves the
        // last row clear of the floating tab bar even on phones whose gesture bar is tall
        syncBarSpace();
        syncTabBarLayout();
    }

    // ---------- settings, language, layout ----------
    String[] tabLabels() {
        return new String[]{Loc.s(R.string.nav_today), Loc.s(R.string.k2), Loc.s(R.string.k66), Loc.s(R.string.k67)};
    }

    void openSettings() {
        if (settings == null) settings = new SettingsScreen(this);
        settings.page = SettingsScreen.PAGE_BOARD;
        settingsOpen = true;
        nav.clear();
        nav.push(N_SETTINGS);
        exitArmedAt = 0;
        animNext = true;
        if (sv != null) sv.scrollTo(0, 0);
        render();
    }

    /** A page of الإعدادات is one more step on the stack, so back returns to the board before it returns to the tab. */
    void openPage(int p) {
        // a page asked for from outside الإعدادات opens the board under it: «الثيمات» on الأدوات named its page with the
        // board shut, so الأدوات was drawn again from the top and nothing opened
        if (settings == null) settings = new SettingsScreen(this);
        if (!settingsOpen) {
            settingsOpen = true;
            nav.clear();
            nav.push(N_SETTINGS);
        }
        nav.dropPrefix(N_SETTINGS + ":");
        nav.push(N_SETTINGS + ":" + p);
        settings.page = p;
        exitArmedAt = 0;
        animNext = true;
        if (sv != null) sv.scrollTo(0, 0);
        render();
    }

    /** The arrow in the corner is the same one step up the hardware back takes. */
    void settingsBack() { handleBack(); }

    // ---------- back ----------
    /**
     * Android 16 stopped calling onBackPressed for an app that targets 36: the press never reached the app, so
     * every back left the screen instead of going up one. Back is heard through the platform callback now, on
     * every API 33 and up, and through onBackPressed on the versions below that.
     */
    void listenForBack() {
        if (android.os.Build.VERSION.SDK_INT < 33 || backCb != null) return;
        try {
            android.window.OnBackInvokedCallback cb = this::backPressed;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
            backCb = cb;
        } catch (Throwable ignored) { backCb = null; }
    }

    /** One gesture, one step: whichever route the platform used, only the first of the two counts. */
    void backPressed() {
        long now = android.os.SystemClock.uptimeMillis();
        if (now - backAt < 100) return;
        backAt = now;
        handleBack();
    }

    /**
     * One press, one step up: a settings page returns to the board, the board returns to the tab it came from,
     * a selection ends, another tab returns to اليوم, and only اليوم asks for a second press before the app
     * closes. Always used, so the press never falls through to closing the app.
     */
    boolean handleBack() {
        if (root == null) return false;
        // a chapter of the adhkar book steps back to the book's own list before the book closes
        if (AzkarReader.backStep()) return true;
        // a roster being built from inside the app: back leaves the page, and because the roster is only made by
        // its first Save, leaving it makes nothing
        if (sp.getInt(SetupScreen.K_NEW_ROSTER, 0) > 0) {
            if (setupPage == null) setupPage = new SetupScreen(this);
            setupPage.cancelRoster();
            return true;
        }
        // the first run: back goes a step back, and on the first step it does nothing at all. It used to fall
        // through every branch below to the "press again to leave" toast, on a screen where leaving would abandon
        // the setup he is halfway through (his recording, item 7). It comes after the roster branch on purpose: a roster
        // being built from inside the app sets this flag too, and back there must cancel the page, not step it back
        if (sp.getBoolean(SetupScreen.K_RUNNING, false)) {
            if (setupPage == null) setupPage = new SetupScreen(this);
            int step = sp.getInt(SetupScreen.K_STEP, 0);
            // the same way out the footer's button takes: a hospital form that was never saved asks first
            if (step > 0) setupPage.back(step);
            return true;
        }
        // a field is validated when it loses focus, and a page torn down with the focus still in it never runs that:
        // the refusal was set on a view removed in the same pass, so a half-typed target stayed unsaid and the old
        // number survived. The focus is dropped here, while the field is still on the screen, so the refusal lands
        // and the value is either taken or refused before the page goes (Claude's review, the Back case)
        View focused = getCurrentFocus();
        if (focused instanceof EditText) focused.clearFocus();
        long armed = exitArmedAt;
        exitArmedAt = 0;
        String top = nav.pop();
        if (top != null) {
            if (N_SETTINGS.equals(top)) settingsOpen = false;
            else if (settings != null) settings.page = SettingsScreen.PAGE_BOARD;
            animNext = true;
            if (sv != null) sv.scrollTo(0, 0);
            render();
            return true;
        }
        if (settingsOpen) {
            settingsOpen = false;
            animNext = true;
            if (sv != null) sv.scrollTo(0, 0);
            render();
            return true;
        }
        if (selMode) {
            selMode = false;
            selected.clear();
            render();
            return true;
        }
        if (tab != TAB_TODAY) { goTab(TAB_TODAY); return true; }
        if (armed != 0 && android.os.SystemClock.uptimeMillis() - armed < EXIT_WINDOW_MS) { finish(); return true; }
        exitArmedAt = android.os.SystemClock.uptimeMillis();
        android.widget.Toast.makeText(this, Loc.s(R.string.sb_exit), android.widget.Toast.LENGTH_SHORT).show();
        return true;
    }

    /**
     * The language changes in place: the resources are re-read through a language-wrapped context, the theme is
     * re-applied, the tab bar gets its new labels and the column is rebuilt. No restart.
     */
    void switchLang(String mode) {
        if (mode == null || mode.length() == 0) mode = "device";
        sp.edit().putString("lang", mode).apply();
        Loc.attach(this);
        applyTheme(this, Selection.of(this).id(this));
        Glass.D = getResources().getDisplayMetrics().density;
        Loc.applyDirection(fl);
        if (tabBar != null) tabBar.setLabels(tabLabels());
        bars(getWindow());
        getWindow().setBackgroundDrawable(new ColorDrawable(sk().bg));
        if (fl != null) fl.setBackgroundColor(sk().bg);
        if (aurora != null) aurora.stop();
        animNext = true;
        // the reminders and the widget are written in the language too, and they are booked before the activity is
        // thrown away: after recreate() this one is on its way out, and a render or a start on it draws a screen
        // nobody will see (the sealed plan's switchLang item)
        WORK.execute(() -> {
            try { Reminder.scheduleDaily(getApplicationContext()); Reminder.rescheduleAll(getApplicationContext()); ShiftWidget.refresh(getApplicationContext()); } catch (Exception ignored) {}
        });
        // and the activity is built again, because every string and every measurement on it was read from the
        // resources of the language it was created with: nothing short of a new activity changes them all
        recreate();
    }

    int wDp() { return getResources().getConfiguration().screenWidthDp; }
    boolean narrow() { return wDp() <= 360; }
    boolean tablet() { return wDp() >= 600; }

    String verName;
    String ver() {
        if (verName == null) {
            try { verName = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { verName = ""; }
        }
        return verName == null ? "" : verName;
    }

    /**
     * Days in a row that closed without lateness, counting back from today (his list of 24 December, item 3): the
     * number is already in the attendance record, this only reads it as a run. A day counts when it holds at least
     * one attended shift and none of its shifts is late; the run stops at the first late day, at the first day whose
     * shift is still unmarked, and at the first day he did not work - a leave or an off day is not a day "closed".
     */
    int lateFreeStreak() {
        int n = 0;
        Calendar c = today();
        long now = PeriodAgg.now();
        for (int guard = 0; guard < 400; guard++, c.add(Calendar.DAY_OF_MONTH, -1)) {
            // three questions per day, kept apart: was there work at all, is it still waiting for him, and was any of
            // it late. A day with no work - an off day, a leave, an absence, or today's shift before it begins - is
            // skipped and the run carries on through it; a day with an unanswered shift or a late one ends the run.
            boolean anyWork = false, unanswered = false, late = false;
            for (int[] x : shiftsOn(key(c))) {
                int st = x.length > 2 ? x[2] : 0;
                if (ShiftStore.off(x[0]) || ShiftStore.noWork(st)) continue;
                if (guard == 0 && TodayScreen.at(c, ShiftStore.START_MIN[x[0]]) > now) continue;
                anyWork = true;
                if (!ShiftStore.answered(x)) { unanswered = true; break; }
                if ((st & ShiftStore.ST_LATE) != 0) late = true;
            }
            // today is not "a day he did not work": a shift that has not begun is skipped and the count goes on.
            // Any other day with no work ends the run, because the line says "in a row" and a run that jumps a blank
            // day is not one. (The sealed plan's snippet continues through such a day; the line's own words decide it.)
            if (!anyWork) {
                if (guard == 0) continue;
                break;
            }
            if (unanswered || late) break;
            n++;
        }
        return n;
    }

    /**
     * Whether another hospital in this one's roster already has this name: the rule both the first run and the hospital
     * editor ask, in one place so the two cannot disagree (the fifth review, item 4).
     */
    boolean nameTakenInRoster(int hid, String name) {
        if (name == null || name.trim().length() == 0) return false;
        for (int o : allHids()) {
            if (o == hid || isTrack(o) || !sharesRoster(o, hid)) continue;
            if (sp.getString("h" + o, "").trim().equals(name.trim())) return true;
        }
        return false;
    }

    String langLabel() {
        String m = sp.getString("lang", "device");
        return Loc.s(m.equals("ar") ? R.string.lang_ar : m.equals("en") ? R.string.lang_en : R.string.lang_dev);
    }

    /** The colour he picked for a hospital, before the matte pass, so the palette can show the chosen dot. */
    int hospColorRaw(int h) { return sp.getInt("hc" + h, PALETTE[h % PALETTE.length]); }

    /**
     * The two lines a hospital's name takes in a list (his instruction, 24 December): the one for the language he is
     * reading is the large line, the other one is the small line under it. In English that is the English name on
     * top, and in Arabic the Arabic one, whichever way round the record was typed.
     */
    String hospNameTop(int h) {
        String ar = hospNameAr(h).trim(), en = hospNameEnShown(h).trim();
        if (Loc.en) return en.length() > 0 ? en : ar;
        return ar.length() > 0 ? ar : en;
    }

    /** The line under the name: the other language, and nothing at all when there is no other name. */
    String hospNameUnder(int h) {
        String ar = hospNameAr(h).trim(), en = hospNameEnShown(h).trim();
        String top = hospNameTop(h);
        if (Loc.en) return ar.equals(top) ? "" : ar;
        return en.equals(top) ? "" : en;
    }

    /** The English name the app will actually write for a hospital: what he typed, or the derived one. */
    String hospNameEnShown(int h) {
        String en = hospNameEn(h).trim();
        if (en.length() > 0) return en;
        String ar = hospNameAr(h).trim();
        if (ar.length() == 0) return "";
        return HospName.en(getResources(), ar);
    }

    /** Where and when the last backup went. */
    /** A count of hospitals the way Arabic says it: «مستشفى واحد», «مستشفيتين», «٣ مستشفيات», «١١ مستشفى». */
    String hospitalsWord(int n) {
        if (Loc.en) return Loc.f(n == 1 ? R.string.roster_hosp_1 : R.string.roster_hosp_few, ar(n));
        int m = Math.abs(n) % 100;
        if (n == 1) return Loc.s(R.string.roster_hosp_1);
        if (n == 2) return Loc.s(R.string.roster_hosp_2);
        return Loc.f(m >= 3 && m <= 10 ? R.string.roster_hosp_few : R.string.roster_hosp_many, ar(n));
    }

    String backupLine() {
        long last = lastBackupAt();
        String when = last <= 0 ? Loc.s(R.string.sb_never) : dayLabel(last);
        String where = sp.getBoolean("autoBackup", false) ? Loc.s(R.string.sb_drive)
                : (ExportLayer.newest(this) != null ? Loc.s(R.string.sb_folder) : Loc.s(R.string.sb_manual));
        return Loc.f(R.string.sb_backup_sub, where, when);
    }

    String dayLabel(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[c.get(Calendar.MONTH)];
    }

    /**
     * The lead picker the settings row opens, for the first run's alerts step: one value, one picker, two places it
     * can be set. Nothing here writes a lead of its own.
     */
    void leadPicker() {
        if (settings == null) settings = new SettingsScreen(this);
        settings.showLeadPicker(this::rescheduleReminders);
    }

    void rescheduleReminders() {
        try {
            Reminder.schedule(this, sp.getBoolean("remind", false));
            // a switch turned on books its alarms now, not at the next launch: the shift reminders and the prayers
            Reminder.rescheduleAll(this);
            Reminder.schedulePrayers(this);
            // the question the shift asks is booked on the same pass: it was booked only by the daily alarm, so a
            // shift entered after that pass got no question (item 5)
            Reminder.scheduleAsk(this);
            NapAlarm.schedule(this);
            if ((leadList().length > 0 || sp.getBoolean("askShift", true) || sp.getBoolean("prayOn", true))
                    && android.os.Build.VERSION.SDK_INT >= 33)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        } catch (Exception ignored) {}
        animNext = false;
    }

    // ---------- navigation ----------
    void saveTabState() {
        if (tab == TAB_CAL) { calReq = reqMode; calOff = periodOffset; }
        else if (tab == TAB_STATS) stOff = periodOffset;
    }
    void loadTabState() {
        if (tab == TAB_CAL) { reqMode = calReq; periodOffset = calOff; }
        else if (tab == TAB_STATS) { reqMode = false; periodOffset = stOff; }
        else { reqMode = false; periodOffset = 0; }
    }
    /** Switch tab with a slide-and-fade; the lens on the tab bar and the background blobs move with it. */
    void goTab(final int t) {
        if (sv == null) return;
        // the tab he is already on is the way out of an open board: returning here left the board open and the tab
        // reading as dead (his videos of build 83). Nothing else about the same-tab tap changes.
        if (t == tab) {
            if (settingsOpen) {
                settingsOpen = false;
                // the tap is a way out of the board, not a step into it: the entry it pushed stayed on the stack, so
                // the next Back press popped it and closed a board that was already closed - a press that did nothing
                // visible and could not arm the exit (Gemini on 54dffa4, 25 December)
                nav.clear();
                exitArmedAt = 0;
                if (tabBar != null) tabBar.setVisibility(View.VISIBLE);
                animNext = true;
                render();
            }
            return;
        }
        if (settingsOpen) { settingsOpen = false; if (tabBar != null) tabBar.setVisibility(View.VISIBLE); }
        nav.clear(); exitArmedAt = 0;   // the tabs are peers: leaving one drops whatever was open on it
        final int dir = t > tab ? 1 : -1;
        saveTabState();
        tab = t;
        loadTabState();
        selMode = false; selected.clear();
        if (tabBar != null) tabBar.setSelected(t, true);
        if (aurora != null) aurora.shiftTo(t * 0.2f);
        sv.animate().cancel();
        // the app's own two beats - a short way out, a shorter way back in - and nothing at all when the phone asks
        // for less motion: a page that slides for half a second is a page that feels stuck (the sealed plan's goTab
        // item). The slide keeps its direction from the tab he moved to, not from the reading direction: the tabs are
        // in the same order in both languages, so the page moves the way the bar did.
        if (!MotionFx.on(this)) {
            animNext = true;
            render();
            sv.scrollTo(0, 0);
            sv.setAlpha(1f);
            sv.setTranslationX(0);
            return;
        }
        sv.animate().alpha(0f).translationX(-dir * dp(34)).setDuration(MotionFx.ms(this, 90))
                .setInterpolator(MotionFx.EASE_OUT).withEndAction(() -> {
            animNext = true;
            render();
            sv.scrollTo(0, 0);
            sv.setTranslationX(dir * dp(34));
            sv.animate().alpha(1f).translationX(0).setDuration(MotionFx.ms(this, 220))
                    .setInterpolator(MotionFx.EASE_OUT).start();
        }).start();
    }
    /** Called from the reminder notification: open the wishes of next period. */
    void openWishes() {
        calReq = true; calOff = 1;
        if (tab == TAB_CAL) { reqMode = true; periodOffset = 1; selected.clear(); selMode = false; animNext = true; render(); }
        else goTab(TAB_CAL);
    }

    @Override protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        saveTabState();
        o.putInt("tab", tab); o.putBoolean("calReq", calReq); o.putInt("calOff", calOff); o.putInt("stOff", stOff);
        o.putBoolean("sel", selMode);
        o.putBoolean("battNow", battAskedNow);
        o.putStringArray("selk", selected.toArray(new String[0]));
        // rotating inside الإعدادات has to come back to the page he was on, not to اليوم
        o.putBoolean("setOpen", settingsOpen);
        o.putStringArray("nav", nav.snapshot());
        o.putInt("setPage", settings == null ? SettingsScreen.PAGE_BOARD : settings.page);
        o.putInt("setSel", settings == null ? -1 : settings.sel);
        // an open sheet is not saved here: it is a DialogFragment, and the framework brings it back itself, with
        // the day, the shift and the hospital it was showing
    }
    @Override protected void onNewIntent(android.content.Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (root == null) return;
        if (i.getBooleanExtra("req", false)) openWishes();
        openDayFromIntent(i);
        // an adhkar reminder and the update card arrive through here as well, not only through onCreate: tapping the
        // notification while the app was alive used to do nothing at all. Both wait for the lock, like the day sheet.
        if (i.getBooleanExtra("azkar", false)) {
            final String at = i.getStringExtra("azkar_pos");
            i.removeExtra("azkar");
            i.removeExtra("azkar_pos");
            Runnable open = () -> {
                if (isFinishing() || isDestroyed()) return;
                if (at != null) sp.edit().putString(Azkar.POS_KEY, at).apply();
                new AzkarReader(this).open();
            };
            if (lock != null && (lock.showing() || !lock.isOpen() || !resumed)) lock.afterUnlock(open); else open.run();
        }
        if (i.getBooleanExtra("upd_card", false)) {
            i.removeExtra("upd_card");
            Runnable card = () -> { if (!isFinishing() && !isDestroyed()) showUpdateCard(); };
            if (lock != null && (lock.showing() || !lock.isOpen() || !resumed)) lock.afterUnlock(card); else card.run();
        }
        installReadyWhenUnlocked();
    }

    /**
     * A widget row says which day it is: opening the app on that day means the calendar of that day's period, drawn,
     * with the day's own sheet open - the same place a tap on the grid lands.
     */
    void openDayFromIntent(android.content.Intent i) {
        String key = i.getStringExtra("day");
        if (key == null || key.length() < 10) return;
        i.removeExtra("day");
        try {
            java.util.Calendar d = java.util.Calendar.getInstance();
            String[] p = key.split("-");
            d.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
            d.set(java.util.Calendar.MILLISECOND, 0);
            // the day may be in a period after the one on screen: a widget row for a day in the next month opened the
            // current month's grid with that day's sheet on top of a month that does not contain it
            int off = 0;
            while (off > -24 && d.before(PeriodCalc.start(today(), startDay(), off))) off--;
            // the comparison is against the instant after the period, not the last day's midnight: at noon on the
            // last day of the month the day was "not before" its own midnight, so the last day opened the month
            // after it (the third review, item 8)
            while (off < 24 && !d.before(PeriodCalc.afterEnd(PeriodCalc.start(today(), startDay(), off)))) off++;
            tab = TAB_CAL;
            reqMode = false;
            periodOffset = off;
            animNext = false;
            render();
            // a dialog is its own window and sits above the lock's cover (reviewer M2): a day opened from a widget
            // while the lock was up appeared above the gate, roster and all. It waits for the unlock like every other
            // question the app asks while it opens.
            Runnable open = () -> dayDialog(d);
            // Two conditions, and the day opens once, when both hold. The cover must be down - the live state, not
            // the preference: with the lock on but already lifted the day used to wait for the next unlock, so a
            // widget row or the insights discount row did nothing until he left the app. And the activity must be in
            // front: a widget tap arrives through onNewIntent before onResume, and opening the sheet there put it up
            // only for the lock's own dismissAll to close it a moment later.
            boolean locked = AppLock.up(this);
            if (lock != null && locked && (lock.showing() || !lock.isOpen() || !resumed)) lock.afterUnlock(open); else open.run();
        } catch (Throwable ignored) {}
    }
    @Override public void onBackPressed() { backPressed(); }

    /** Floating view above the tab bar (selection actions). It springs in only when it was not already there. */
    void setOverlay(View v, int bottomDp) {
        if (overlay != null) fl.removeView(overlay);
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(dp(16), 0, dp(16), dp(bottomDp) + insetBottom);
        fl.addView(v, lp);
        overlay = v;
        if (overlayAnim) MotionFx.enter(v, 0);
    }

    // ---------- period swipe ----------
    /** The next period lies where the reading goes: on the left in Arabic, on the right in English. */
    static int swipeStep(float dx, boolean rtl) { return (dx > 0) == rtl ? 1 : -1; }

    float tx0, ty0; long tt0;
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (root == null) return super.dispatchTouchEvent(e);
        int a = e.getActionMasked();
        if (a == android.view.MotionEvent.ACTION_DOWN) { tx0 = e.getX(); ty0 = e.getY(); tt0 = e.getEventTime(); return super.dispatchTouchEvent(e); }
        if (a != android.view.MotionEvent.ACTION_UP || selMode || overlay != null || settingsOpen) return super.dispatchTouchEvent(e);
        float dx = e.getX() - tx0, dy = e.getY() - ty0;
        boolean onBar = tabBar != null && ty0 > tabBar.getTop() - dp(10);
        boolean quick = e.getEventTime() - tt0 < 600;
        boolean sideways = Math.abs(dx) > 2.2f * Math.abs(dy);
        if (!onBar && quick && sideways) {
            if ((tab == TAB_CAL || tab == TAB_STATS) && Math.abs(dx) > dp(110)) {
                animNext = true; periodOffset += swipeStep(dx, Loc.rtl);
                android.view.MotionEvent c = android.view.MotionEvent.obtain(e); c.setAction(android.view.MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(c); c.recycle();
                render();
                return true;
            }
            // on اليوم and الأدوات the same gesture moves between tabs, so the whole app is swipeable
            if ((tab == TAB_TODAY || tab == TAB_TOOLS) && Math.abs(dx) > dp(80)) {
                int next = tab + (dx < 0 ? 1 : -1);
                if (next >= 0 && next <= 3) {
                    goTab(next);
                    return true;
                }
            }
        }
        return super.dispatchTouchEvent(e);
    }

    // ---------- updates ----------

    /** True while a check is running, so the card can say so and the buttons stay inert. */
    volatile boolean updChecking;

    /** True while the update file is coming down. A download is not a check: the card draws a bar for this one. */
    volatile boolean updDownloading;

    /** The last figure the card was drawn for, so a redraw happens when the number changes and not per chunk. */
    private volatile int updShown = Integer.MIN_VALUE;

    /** True when the card may start the download: a release on offer, and nothing already running. */
    boolean canDownload() {
        return sp.getBoolean(Sync.A_FOUND, false) && !updChecking && !updDownloading;
    }

    /** Asks GitHub for the newest release off the main thread, then redraws the card with what came back. */
    void checkUpdates() {
        // not while the file is coming down: the answer would replace the release the download is for
        if (updChecking || updDownloading) return;
        updChecking = true;
        render();
        WORK.execute(() -> {
            try { Sync.check(getApplicationContext(), sp, false); } catch (Throwable ignored) {}
            updChecking = false;
            runOnUiThread(this::render);
        });
    }

    /** Downloads the release on file and hands it to Android's installer; the release page when that fails. */
    void installUpdate() {
        if (!canDownload()) return;
        // its own flag, not the check's: the card said «بيدور…» the moment he pressed «نزّل», so the tap looked like a
        // check and the only sign of the file was a sheet he had not opened
        updDownloading = true;
        updShown = Integer.MIN_VALUE;
        render();
        // the tests' switch: no test may reach the network (Sync.OFF is the same one the checks use)
        if (Sync.OFF) return;
        Sync.UPD_TICK = this::onUpdProgress;
        // the download runs on a thread of its own inside Sync, and the card is drawn again when the answer lands
        Sync.downloadAndInstall(this, ok -> {
            Sync.UPD_TICK = null;
            updDownloading = false;
            if (!ok && !Sync.takeAskedInstall()) Sync.openPage(this);
            render();
        });
    }

    /**
     * Draws the card again when the figure moved. The download reports every chunk, and rebuilding the whole screen a
     * thousand times for a file would make the bar stutter: one redraw per percent, and quarter megabytes when the
     * server sent no length at all.
     */
    void onUpdProgress() {
        int pct = Sync.UPD_PCT;
        int key = pct >= 0 ? pct : (int) (Sync.UPD_DONE / 262144L);
        if (key == updShown) return;
        updShown = key;
        runOnUiThread(this::render);
    }

    /**
     * The one way a hospital is added, from any screen: make its record in the roster in front of him, then open its
     * editor so he can name it and set its shift system. Day, Calendar and Settings all call this, so the path is the
     * same wherever he starts, and it is a tap, never a gesture.
     */
    /**
     * Makes the record for one more hospital and returns it, or -1 when the roster or the storage has no room. The
     * first-run step and the add button both come through here, so a hospital made either way is the same record.
     */
    int createHospital() {
        int nid = SettingsScreen.canAddHospital(this);
        if (nid < 0) {
            android.widget.Toast.makeText(this, Loc.s(nid == -1 ? R.string.sb_hosp_max : R.string.sb_hosp_records),
                    android.widget.Toast.LENGTH_LONG).show();
            return -1;
        }
        persistHospital(nid);
        return nid;
    }

    /**
     * Writes one hospital record into the list and its roster. Split out of createHospital so the add button can
     * open the editor on a free id and write the record only when he saves: making it up front left a nameless
     * hospital behind whenever he backed out.
     */
    void persistHospital(int nid) {
        List<Integer> all = new ArrayList<>(allHids());
        if (all.contains(nid)) return;
        all.add(nid);
        SharedPreferences.Editor e = sp.edit();
        putHids(e, all);
        e.putString("h" + nid, "").putString("he" + nid, "");
        // the editor writes the colour the moment he picks it, and Save runs this after: writing the palette entry
        // here threw his choice away and every new hospital came out the same colour as its id
        if (!sp.contains("hc" + nid)) e.putInt("hc" + nid, PALETTE[nid % PALETTE.length]);
        DataLayer.setRosters(e, nid, Arrays.asList(activeRoster()));
        e.apply();
        hidsC = null;
    }

    android.app.AlertDialog addHospital() {
        // the record is written by Save, not here: an editor he backs out of must leave nothing behind
        int nid = SettingsScreen.canAddHospital(this);
        if (nid < 0) {
            android.widget.Toast.makeText(this, Loc.s(nid == -1 ? R.string.sb_hosp_max : R.string.sb_hosp_records),
                    android.widget.Toast.LENGTH_LONG).show();
            return null;
        }
        animNext = false;
        if (settings == null) settings = new SettingsScreen(this);
        return settings.editHospital(nid);
    }

    /**
     * The control that adds a hospital: the same button on Day, on Calendar and in Settings. The plus is its own
     * view rather than a character in the label, so the layout direction puts it on the leading edge in both
     * languages: the bidi pass read "+ ضيف مستشفى" as one Arabic run and parked the plus at the end of the words.
     */
    android.widget.LinearLayout addHospitalButton() {
        int ink = Ctrl.on() ? Ctrl.actionInk(sk().cyan) : UiKit.inkOnSolid(UiKit.solid(sk().cyan));
        android.widget.LinearLayout b = new android.widget.LinearLayout(this);
        b.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        b.setGravity(android.view.Gravity.CENTER);
        b.setMinimumHeight(dp(Ctrl.on() ? Ctrl.actionHeight() : 48));
        b.setPadding(dp(Ctrl.on() ? Ctrl.actionPadH() : 16), dp(Ctrl.on() ? Ctrl.actionPadV() : 12), dp(Ctrl.on() ? Ctrl.actionPadH() : 16), dp(Ctrl.on() ? Ctrl.actionPadV() : 12));
        b.setBackground(Ctrl.on() ? Ctrl.action(sk().cyan) : Glass.accent(16, sk().cyan));
        TextView plus = tv("+", UiKit.T_BODY, ink, true);
        TextView word = tv(Loc.s(R.string.no_hosp_add), UiKit.T_BODY, ink, true);
        android.widget.LinearLayout.LayoutParams wl = new android.widget.LinearLayout.LayoutParams(-2, -2);
        wl.setMarginStart(dp(6));
        b.addView(plus, new android.widget.LinearLayout.LayoutParams(-2, -2));
        b.addView(word, wl);
        b.setContentDescription(Loc.s(R.string.no_hosp_add));
        b.setOnClickListener(v -> addHospital());
        pressFx(b);
        return b;
    }

    /**
     * The announced release opened the app: الإعدادات on the board, scrolled to the update card, with «نزّل» in front
     * of him. The note used to open the release page in a browser, which is not where he takes an update from.
     */
    void showUpdateCard() {
        openSettings();
        if (sv == null || settings == null) return;
        final View card = settings.updCardView;
        if (card == null) return;
        sv.post(() -> {
            int y = 0;
            View c = card;
            View stop = sv.getChildCount() > 0 ? sv.getChildAt(0) : sv;
            while (c != null && c != stop) { y += c.getTop(); Object up = c.getParent(); c = up instanceof View ? (View) up : null; }
            sv.smoothScrollTo(0, Math.max(0, y - dp(8)));
        });
    }

    /**
     * The ready notification opened the app: the checked file is on the phone, so this hands it to the installer
     * straight away - one tap, and the tap was the notification.
     */
    /**
     * The ready notification brought him here, and the installer is the next thing - unless the lock is up.
     *
     * Android's installer and its install-permission screen are windows of their own, so opening them from onResume
     * put them on top of the cover he had not passed yet: the update was being installed with the app still locked
     * behind it. The install waits for the unlock now, the same way every other question does.
     */
    void installReadyWhenUnlocked() {
        if (lock != null && AppLock.up(this) && lock.showing()) {
            lock.afterUnlock(this::maybeInstallReady);
            return;
        }
        maybeInstallReady();
    }

    void maybeInstallReady() {
        try {
            if (!getIntent().getBooleanExtra("install_ready", false)) return;
            java.io.File f = Sync.readyFile(this);
            if (!f.isFile()) { getIntent().removeExtra("install_ready"); Sync.clearReady(this); return; }
            if (android.os.Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                // the extra stays: he is on his way to the phone's settings and comes back to finish this install.
                // Removing it first meant the return found nothing to do and the update was silently dropped.
                // The settings trip is offered once per visit, so refusing it does not bounce him there again.
                if (!installPermAsked) {
                    installPermAsked = true;
                    try {
                        startActivity(new android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                android.net.Uri.parse("package:" + getPackageName())));
                    } catch (Throwable ignored) {}
                }
                return;
            }
            getIntent().removeExtra("install_ready");
            if (Sync.install(this, f)) Sync.clearReady(this);
        } catch (Throwable ignored) {}
    }

    /** Whether the install-permission settings screen has already been opened for this ready file. */
    private boolean installPermAsked;

    /** Whether the battery offer has already been made in this run of the app. */
    private boolean battAskedNow;

    /** The delayed theme switch, kept so a rebuild can cancel it before it lands on a screen that has moved on. */
    private Runnable themeTask;

    // ---------- render ----------
    void render() {
        if (themeTask != null) { sv.removeCallbacks(themeTask); themeTask = null; }
        if (root == null) return;
        // a fresh install has no hospital and nothing to count, so it opens on the start page: one headline, one
        // action. The tab bar goes with it, because every tab behind it would be an empty screen.
        // the first run is four full screens now, and it stays in front until he saves on the last one: step one
        // makes the hospital, so from step two on the list is no longer empty and the step itself has to hold it
        boolean setupRunning = sp.getBoolean(SetupScreen.K_RUNNING, false);
        boolean startPage = !settingsOpen && (hids().isEmpty() || setupRunning);
        if (tabBar != null) tabBar.setVisibility(startPage ? View.GONE : View.VISIBLE);
        syncBarSpace();          // every screen change settles how much room the bar below takes, open or hidden
        curAnim = animNext; animNext = false; cellN = 0;
        cellViews.clear();
        boolean hadOverlay = overlay != null;
        if (overlay != null) { fl.removeView(overlay); overlay = null; }
        overlayAnim = !hadOverlay;
        root.removeAllViews();
        drift = null;          // each screen names its own title below, so a scroll cannot carry the last one over
        Calendar td = today();
        renderedDay = key(td);
        Calendar ps = periodStart(), pe = periodEnd();
        Calendar pf0 = (Calendar) ps.clone(); pf0.add(Calendar.DAY_OF_MONTH, -7);
        Calendar pf1 = (Calendar) pe.clone(); pf1.add(Calendar.DAY_OF_MONTH, 7);
        Calendar nf1 = (Calendar) td.clone(); nf1.add(Calendar.DAY_OF_MONTH, 45);
        prefetch(pre(), pf0, pf1);
        prefetch("d_", pf0.before(td) ? pf0 : td, pf1.after(nf1) ? pf1 : nf1);
        if (startPage) {
            // the first run is the four screens he approved, and its first screen is the steps page
            if (setupPage == null) setupPage = new SetupScreen(this);
            setupPage.build(root);
        } else if (settingsOpen) {
            if (settings == null) settings = new SettingsScreen(this);
            settings.build(root);
        } else {
            // Today and the calendar draw the roster bar themselves, under the date and under the month: the
            // toolbar chip that used to sit here said the same thing a second time on the same screen
            screens[tab].build(root);
        }
        // the bar lights the section the screen belongs to, so a settings page lights أدوات rather than the tab
        // he happened to be on when he opened it
        if (tabBar != null) tabBar.setSelected(settingsOpen ? TAB_TOOLS : tab, false);
        if (curAnim) for (int q = 0; q < root.getChildCount(); q++) Glass.enter(root.getChildAt(q), q * MotionFx.STAGGER);
    }

    // ---------- rosters (item 8) ----------
    /**
     * The roster bar (his voice note, 24 December): a small word saying this is the roster, then its name, then the
     * mark that says it opens. It sits under the date on Today and under the month on the calendar, always, because
     * the name of the roster in front of him is the one thing that has to be readable without a tap - with a single
     * roster it still says which one, and it is still the way in to the list.
     */
    View rosterBar() {
        // the name and, under it, the one line that says the name can be pressed: he asked for both on the screen
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        // no capsule: the roster's name is a line of text on the page, centred, and the shape it takes comes from
        // the preset rather than from a chip drawn here (his voice note, 26 December)
        bar.setGravity(Gravity.CENTER);
        bar.setBackground(null);
        bar.setPadding(dp(12), dp(6), dp(12), dp(6));
        // one name and nothing before it: «الروستر» in front of «روستر ١» said the same word twice, and beside the
        // calendar's own header it made three (his screenshot, 24 December)
        TextView name = tv(rosterName(activeRoster()) + "  \u25BE", UiKit.T_BODY, sk().acc, true);
        name.setGravity(Gravity.CENTER);
        // the name takes what is left beside the button, not the whole row: with MATCH_PARENT plus a 40dp sibling the
        // row measured wider than its parent and the name was drawn outside it (SetupScreensMeasuredTest, step 2)
        bar.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        // the way in is on the screen: a long press alone is a gesture nobody finds, so the roster's own actions sit
        // behind a visible "⋯" at the trailing end of the row
        TextView more = tv("\u22EF", UiKit.T_TITLE, sk().acc, true);
        more.setGravity(Gravity.CENTER);
        more.setMinimumWidth(dp(48));
        more.setMinimumHeight(dp(48));
        more.setContentDescription(Loc.s(R.string.roster_hint));
        more.setOnClickListener(v -> rosterActions());
        pressFx(more);
        bar.addView(more, new LinearLayout.LayoutParams(dp(48), -2));
        bar.setMinimumHeight(dp(48));
        bar.setContentDescription(Loc.f(R.string.roster_switch_cd, rosterName(activeRoster())));
        block.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        // the press is the whole block, name and hint together: the hint is not a target of its own
        block.setOnClickListener(v -> rosterMenu());
        // a long press is the roster itself, not the list: rename it or delete it (his voice note, 24 December)
        block.setOnLongClickListener(v -> { rosterActions(); return true; });
        pressFx(block);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.topMargin = dp(6);
        block.setLayoutParams(blp);
        return block;
    }

    /**
     * The hospital in this roster that already wears this colour, or -1 when the colour is free there. Colours are
     * unique inside a roster and only inside one: the same mauve for a hospital in roster 1 and another in roster 2 is
     * fine, because the two are never on the same screen (his voice note, 24 December). A hospital's own colour is
     * never a clash with itself.
     */
    /**
     * The first palette colour no other hospital of this roster wears, for a record that has not chosen one yet. A new
     * hospital used to default to the first colour in the palette whether or not the hospital beside it wore it, so
     * adding a second one and saving without picking gave two hospitals the same colour - the same defect the colour
     * lock exists to stop, on the one path the lock cannot reach.
     */
    int firstFreeColour(int roster, int selfHid) {
        for (int c : PALETTE) if (colourOwner(c, roster, selfHid) < 0) return c;
        return PALETTE[0];
    }

    int colourOwner(int colour, int roster, int selfHid) {
        int matte = MainActivity.matte(colour);
        for (int h : allHids()) {
            if (h == selfHid || isTrack(h)) continue;
            if (!inRoster(h, roster)) continue;
            if (hospColor(h) == matte) return h;
        }
        return -1;
    }

    /**
     * Whether the roster on screen has nothing written on it yet: hospitals exist and not one shift is recorded on any
     * of them, in this roster. That is the difference between «a day off» and «a roster he has not started», and the
     * Today screen says the second instead of the first (his voice note, 24 December).
     */
    boolean rosterHasNoShifts() {
        int[] counts = db().shiftCounts();
        if (counts == null) return true;
        for (int h : hids()) {
            if (h < counts.length && counts[h] > 0) return false;
            // a second track holds its own shifts, and it lives and dies with its hospital
            for (int t : allHids()) if (isTrack(t) && parentOf(t) == h && t < counts.length && counts[t] > 0) return false;
        }
        return true;
    }

    /**
     * What a long press on the roster opens: its own two actions. Kept apart from the switcher, which is about which
     * roster is on screen; this is about the roster itself (his voice note, 24 December).
     */
    void rosterActions() { rosterActions(activeRoster()); }

    /** The same actions for a named roster, which is what a long press inside the sheet asks for. */
    void rosterActions(final int which) {
        final int cur = which;
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(rosterName(cur), 17, sk().txt, true));
        TextView rn = tv(Loc.s(R.string.roster_rename), 15, sk().txt, false);
        rn.setPadding(dp(4), dp(12), dp(4), dp(12));
        rn.setOnClickListener(v -> { dlg.dismiss(); renameRoster(cur); });
        box.addView(rn);
        if (rosters().size() > 1) {
            TextView del = tv(Loc.s(R.string.roster_delete), 15, sk().mag, true);
            del.setPadding(dp(4), dp(12), dp(4), dp(12));
            del.setOnClickListener(v -> { dlg.dismiss(); confirmDeleteRoster(cur); });
            box.addView(del);
        } else {
            // the sentence, not a greyed row: a control that does nothing is worse than one that says why
            TextView last = tv(Loc.s(R.string.roster_del_last), 13, sk().muted, false);
            last.setPadding(dp(4), dp(12), dp(4), dp(12));
            box.addView(last);
        }
        dlg.show();
    }

    /**
     * The delete confirmation, saying what actually goes. A day belongs to a hospital and the hospital record does not
     * move when a roster does, so the truthful answer is that the roster and its name go and everything else stays -
     * a generic «كل بياناته هتتمسح» would be a lie, and a vague one would leave him guessing (his voice note, 24
     * December).
     */
    void confirmDeleteRoster(final int r) {
        if (rosters().size() <= 1) {
            android.widget.Toast.makeText(this, Loc.s(R.string.roster_del_last), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        // his rule of 27 December, replacing the fixed outcome: he ticks the hospitals that go with the roster, and the
        // ones he leaves unticked move to the roster that remains. The boxes start unticked, so the safe outcome -
        // every hospital survives - is what a stray tap gets.
        final List<Integer> inside = new ArrayList<>();
        for (int h : allHids()) if (!isTrack(h) && inRoster(h, r)) inside.add(h);
        final boolean[] ticked = new boolean[DataLayer.MAX_IDS];
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.f(R.string.roster_del_title, rosterName(r)), 17, sk().txt, true));
        TextView why = tv(Loc.s(R.string.roster_del_pick), 13, sk().muted, false);
        why.setPadding(0, dp(6), 0, dp(8));
        Loc.direction(why);
        box.addView(why);
        final TextView counts = tv("", 14, sk().txt, true);
        counts.setPadding(0, dp(8), 0, 0);
        final Runnable[] repaint = new Runnable[1];
        for (final int h : inside) {
            final LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), dp(10), dp(4), dp(10));
            row.setMinimumHeight(dp(48));   // a finger's 48, not the 41 the box and its padding came to
            // the gap belongs between the box and the name: the padding it used to carry landed on the outer edge in
            // RTL, so the box sat hard against the name
            final TickBox mark = new TickBox();
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-2, -2);
            mlp.setMarginEnd(dp(12));
            row.addView(mark, mlp);
            row.addView(tv(hospName(h), 15, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
            row.setOnClickListener(v -> {
                ticked[h] = !ticked[h];
                mark.on = ticked[h];
                mark.invalidate();
                if (repaint[0] != null) repaint[0].run();
            });
            pressFx(row);
            box.addView(row);
        }
        repaint[0] = () -> {
            int gone = 0, moved = 0;
            for (int h : inside) { if (ticked[h]) gone++; else moved++; }
            counts.setText(moved == inside.size() ? Loc.s(R.string.roster_del_none_ticked)
                    : Loc.f(R.string.roster_del_counts, MainActivity.ar(gone), MainActivity.ar(moved)));
            Loc.direction(counts);
        };
        repaint[0].run();
        box.addView(counts);
        TextView go = tv(Loc.s(R.string.roster_delete), 16, btnInk(sk().mag), true);
        go.setGravity(Gravity.CENTER); go.setBackground(btn(sk().mag)); go.setPadding(dp(8), dp(12), dp(8), dp(12));
        go.setOnClickListener(v -> {
            List<Integer> gone = new ArrayList<>(), moving = new ArrayList<>();
            for (int h : inside) { if (ticked[h]) gone.add(h); else moving.add(h); }
            dlg.dismiss();
            if (!fitsInto(firstRosterOtherThan(r), moving)) {
                // his other rule stands: nothing is dropped to make room, and nothing leaves without a screen that says so
                warnDoesNotFit(r, gone, moving);
                return;
            }
            deleteRosterWith(r, gone);
        });
        dlg.setCanceledOnTouchOutside(true);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = dp(12);
        box.addView(go, gl);
        TextView keep = tv(Loc.s(R.string.copy_prev_cancel), 15, sk().txt, false);
        keep.setGravity(Gravity.CENTER);
        keep.setPadding(dp(8), dp(12), dp(8), dp(6));
        keep.setOnClickListener(v -> dlg.dismiss());
        box.addView(keep);
        dlg.show();
    }

    /** Whether these hospitals would fit in a roster: the ones already there count against its four. */
    boolean fitsInto(int roster, List<Integer> moving) {
        int already = 0;
        for (int h : allHids()) {
            if (isTrack(h)) continue;
            if (moving.contains(Integer.valueOf(h))) continue;
            if (rostersOf(h).contains(Integer.valueOf(roster))) already++;
        }
        return already + moving.size() <= DataLayer.MAX_PER_ROSTER;
    }

    /** The screen that says the unticked hospitals do not fit, naming them, before anything is deleted. */
    void warnDoesNotFit(final int r, final List<Integer> gone, final List<Integer> moving) {
        final int fallback = firstRosterOtherThan(r);
        StringBuilder names = new StringBuilder();
        for (int h : moving) {
            if (names.length() > 0) names.append(Loc.en ? ", " : "\u060C ");
            names.append(hospName(h));
        }
        LinearLayout full = dialogBox();
        final AlertDialog stop = styled(full);
        full.addView(tv(Loc.f(R.string.roster_del_full_title, rosterName(r)), 17, sk().txt, true));
        TextView why = tv(Loc.f(R.string.roster_del_full, rosterName(fallback),
                MainActivity.ar(DataLayer.MAX_PER_ROSTER), MainActivity.ar(moving.size()), names.toString()),
                14, sk().muted, false);
        why.setPadding(0, dp(8), 0, dp(4));
        Loc.direction(why);
        full.addView(why);
        TextView ok = tv(Loc.s(R.string.roster_del_close), 16, btnInk(sk().mag), true);
        ok.setGravity(Gravity.CENTER);
        ok.setBackground(btn(sk().mag));
        ok.setPadding(dp(8), dp(12), dp(8), dp(12));
        // the warning says these hospitals go with the roster, so they go: the deletion used to take `gone` only and
        // leave the ones it had just told him would be removed, which is the worst kind of warning
        ok.setOnClickListener(v -> {
            stop.dismiss();
            List<Integer> toDelete = new ArrayList<>(gone);
            toDelete.addAll(moving);
            deleteRosterWith(r, toDelete);
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-1, -2);
        olp.topMargin = dp(12);
        full.addView(ok, olp);
        TextView keep = tv(Loc.s(R.string.copy_prev_cancel), 15, sk().txt, false);
        keep.setGravity(Gravity.CENTER);
        keep.setPadding(dp(8), dp(12), dp(8), dp(6));
        keep.setOnClickListener(v -> stop.dismiss());
        full.addView(keep);
        stop.show();
    }

    /**
     * What the delete confirmation says, as one string: the hospitals inside, how many shifts are recorded on them,
     * what goes and what stays, and where each hospital ends up. Separate from the dialog so a test can read it.
     */
    String rosterDeleteBody(int r) {
        final int fallback = firstRosterOtherThan(r);
        StringBuilder names = new StringBuilder();
        List<Integer> moving = new ArrayList<>(), shared = new ArrayList<>();
        int shifts = 0;
        int[] counts = db().shiftCounts();
        for (int h : allHids()) {
            if (isTrack(h) || !inRoster(h, r)) continue;
            if (names.length() > 0) names.append(Loc.en ? ", " : "\u060C ");
            names.append(hospName(h));
            if (counts != null && h < counts.length) shifts += counts[h];
            boolean elsewhere = false;
            for (int o : rostersOf(h)) if (o != r) elsewhere = true;
            if (elsewhere) shared.add(h); else moving.add(h);
        }
        // his own words, in his own order, and nothing shorter (his message, 26 December): the hospitals by name, the
        // shifts it holds, then the two lines that say what he is about to do
        StringBuilder body = new StringBuilder();
        body.append(Loc.f(R.string.roster_del_has, names.toString()));
        if (shifts > 0) body.append("\n").append(Loc.f(R.string.roster_del_shifts, DataLayer.numLoc(shifts)));
        body.append("\n\n").append(Loc.s(R.string.roster_del_gone));
        body.append("\n").append(Loc.s(R.string.roster_del_again));
        return body.toString();
    }

    /** The first roster that is not this one: where the hospitals of a deleted roster land. */
    int firstRosterOtherThan(int r) {
        for (int o : rosters()) if (o != r) return o;
        return 1;
    }

    /**
     * Deletes a roster: it leaves every hospital's list, and a hospital that was only in it moves to the first roster
     * left rather than being orphaned - a hospital with no roster fell back to roster 1 silently, which is the same
     * outcome said out loud. No day is touched: the days belong to the hospitals, and they stay.
     */
    /**
     * Whether a roster can go without losing a hospital: a roster holds four, so the hospitals that live only in this
     * one must fit in the roster they move to. Dropping a hospital to make room is the one outcome he would never
     * forgive, so the answer is no rather than a smaller move (his rule, 26 December).
     */
    boolean canDeleteRoster(int r) {
        if (rosters().size() <= 1) return false;
        int fallback = firstRosterOtherThan(r);
        if (fallback <= 0) return false;
        // the roster they land in counts every hospital it already holds, not only the ones this roster shares
        int alreadyThere = 0, moving = 0;
        for (int h : allHids()) {
            if (isTrack(h)) continue;
            List<Integer> m = rostersOf(h);
            if (m.contains(Integer.valueOf(fallback))) alreadyThere++;
            if (m.size() == 1 && m.contains(Integer.valueOf(r))) moving++;
        }
        return alreadyThere + moving <= DataLayer.MAX_PER_ROSTER;
    }

    /** The hospitals that live only in this roster and would find no room in the one that remains. */
    List<Integer> homelessIn(int r) {
        List<Integer> out = new ArrayList<>();
        if (canDeleteRoster(r)) return out;   // they fit, so nothing is homeless
        int fallback = firstRosterOtherThan(r);
        for (int h : allHids()) {
            if (isTrack(h)) continue;
            List<Integer> m = rostersOf(h);
            if (m.size() == 1 && m.contains(Integer.valueOf(r)) && !m.contains(Integer.valueOf(fallback)))
                out.add(h);
        }
        return out;
    }

    /** The delete he confirmed twice: the hospitals that do not fit go with the roster, their days included. */
    void deleteRosterWith(int r, List<Integer> hospitals) {
        for (int h : hospitals) {
            int track = trackOf(h);
            if (track >= 0) deleteHospital(track);
            deleteHospital(h);
        }
        deleteRoster(r);
    }

    void deleteRoster(int r) {
        if (rosters().size() <= 1) return;
        final int fallback = firstRosterOtherThan(r);
        SharedPreferences.Editor e = sp.edit();
        for (int h : allHids()) {
            List<Integer> m = new ArrayList<>(rostersOf(h));
            if (!m.contains(Integer.valueOf(r))) continue;
            m.remove(Integer.valueOf(r));
            if (m.isEmpty()) m.add(fallback);
            DataLayer.setRosters(e, h, m);
        }
        e.remove("rn" + r);
        if (activeRoster() == r) e.putInt("roster", fallback);
        e.apply();
        hidsC = null;
        animNext = true;
        render();
        android.widget.Toast.makeText(this, Loc.f(R.string.roster_now, rosterName(activeRoster())), android.widget.Toast.LENGTH_SHORT).show();
    }

    /** Every roster with its hospital count, a new roster, and a new name for the one in front of him. */
    void rosterMenu() {
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.roster_pick), 17, sk().txt, true));
        final int cur = activeRoster();
        for (final int r : rosters()) {
            // the count is hospitals, not records: one hospital with two tracks read «٢ مستشفى»
            int n = 0;
            for (int h : allHids()) if (!isTrack(h) && inRoster(h, r)) n++;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = tv((r == cur ? "\u25CF " : "\u25CB ") + rosterName(r) + "  \u00B7  " + hospitalsWord(n),
                    15, r == cur ? sk().acc : sk().txt, r == cur);
            label.setPadding(dp(4), dp(12), dp(4), dp(12));
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            // the delete sits on the row itself: the sheet had no way to remove a roster at all, which is why three
            // of them stayed on his phone (his screenshot, 26 December)
            // a row action is one word: the dialog's own sentence is the confirm button's words, not a row's
            TextView del = tv(Loc.s(R.string.roster_del_short), 14, sk().mag, true);
            del.setPadding(dp(8), dp(12), dp(4), dp(12));
            if (rosters().size() > 1) {
                del.setOnClickListener(v -> { dlg.dismiss(); confirmDeleteRoster(r); });
            } else {
                // disabled, not hidden: a control that disappears leaves him wondering where it went
                del.setAlpha(0.38f);
                del.setEnabled(false);
            }
            row.addView(del);
            row.setOnClickListener(v -> {
                dlg.dismiss();
                if (r == cur) return;
                switchRoster(r);
                animNext = true; render();
                android.widget.Toast.makeText(this, Loc.f(R.string.roster_now, rosterName(r)), android.widget.Toast.LENGTH_SHORT).show();
            });
            row.setOnLongClickListener(v -> { dlg.dismiss(); rosterActions(r); return true; });
            box.addView(row);
        }
        // the add row is the last row of the list, and at the cap it stops being a row and becomes the sentence
        // that says why (his voice note, 24 December)
        if (rosters().size() >= MAX_ROSTERS) {
            TextView at = tv(Loc.f(R.string.roster_cap, MainActivity.ar(MAX_ROSTERS)), 13, sk().muted, false);
            at.setPadding(dp(4), dp(12), dp(4), dp(12));
            box.addView(at);
        } else {
            TextView nw = tv("+ " + Loc.s(R.string.roster_add_more), 15, sk().acc, true);
            nw.setPadding(dp(4), dp(12), dp(4), dp(12));
            nw.setOnClickListener(v -> { dlg.dismiss(); newRoster(); });
            box.addView(nw);
        }
        TextView rn = tv(Loc.s(R.string.roster_rename), 15, sk().txt, false);
        rn.setPadding(dp(4), dp(12), dp(4), dp(12));
        rn.setOnClickListener(v -> { dlg.dismiss(); renameRoster(cur); });
        box.addView(rn);
        if (rosters().size() <= 1) {
            TextView min = tv(Loc.s(R.string.roster_del_min), 12, sk().muted, false);
            min.setPadding(dp(4), dp(2), dp(4), dp(2));
            Loc.direction(min);
            box.addView(min);
        }
        // the one line that says a row can be held: it lives here, in the sheet, not on Today (his correction)
        TextView hint = tv(Loc.s(R.string.roster_hint), 12, sk().muted, false);
        hint.setPadding(dp(4), dp(2), dp(4), dp(10));
        Loc.direction(hint);
        box.addView(hint);
        dlg.show();
    }

    /**
     * A new roster selects from the hospitals already on the phone (item 9). He ticks the ones he wants, each comes
     * with its days, its unit and its target because the record itself does not move, and then he is asked whether
     * they leave the roster they were in. A hospital defined once stays one hospital: nothing is copied, so a day
     * painted in either roster is the same day.
     */
    void newRoster() {
        // every door to a new roster comes through here, so the cap is checked once, here
        if (rosters().size() >= MAX_ROSTERS) {
            android.widget.Toast.makeText(this, Loc.f(R.string.roster_cap, MainActivity.ar(MAX_ROSTERS)),
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        final List<Integer> existing = new ArrayList<>();
        for (int h : allHids()) if (!isTrack(h)) existing.add(h);
        if (existing.isEmpty()) { startEmptyRoster(); return; }
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.roster_new), 17, sk().txt, true));
        TextView sub = tv(Loc.s(R.string.roster_new_sub), 13, sk().muted, false);
        sub.setPadding(0, dp(4), 0, dp(8));
        box.addView(sub);
        final int[] counts = db().shiftCounts();
        final List<Integer> tick = new ArrayList<>();
        for (final int h : existing) {
            // the tick is the marker this app already uses for a choice, drawn as text: a CheckBox's own box came out
            // blank in the render, and a row he cannot see is a row he cannot tick
            final TextView row = tv("", 15, sk().txt, false);
            row.setPadding(dp(4), dp(12), dp(4), dp(12));
            final Runnable paint = () -> {
                boolean on = tick.contains(Integer.valueOf(h));
                TargetCount t = target(h);
                StringBuilder line = new StringBuilder((on ? "\u25CF " : "\u25CB ") + hospName(h));
                if (counts[h] > 0) line.append("  \u00B7  ").append(DataLayer.shiftsCount(counts[h]));
                if (!TargetCount.NONE.equals(t)) line.append("  \u00B7  ").append(Loc.f(R.string.roster_target, targetText(t)));
                row.setText(line.toString());
                row.setTextColor(on ? sk().acc : sk().txt);
            };
            row.setOnClickListener(v -> {
                if (tick.contains(Integer.valueOf(h))) tick.remove(Integer.valueOf(h));
                else if (tick.size() >= DataLayer.MAX_PER_ROSTER)
                    android.widget.Toast.makeText(this, Loc.s(R.string.roster_four), android.widget.Toast.LENGTH_SHORT).show();
                else tick.add(Integer.valueOf(h));
                paint.run();
            });
            paint.run();
            box.addView(row);
        }
        TextView ok = tv(Loc.s(R.string.s23), 16, btnInk(sk().acc), true);
        ok.setGravity(Gravity.CENTER); ok.setBackground(btn(sk().acc)); ok.setPadding(dp(8), dp(12), dp(8), dp(12));
        ok.setOnClickListener(v -> { dlg.dismiss(); makeRoster(new ArrayList<>(tick)); });
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2); ol.topMargin = dp(12);
        box.addView(ok, ol);
        TextView empty = tv(Loc.s(R.string.roster_new_none), 15, sk().muted, false);
        empty.setPadding(dp(4), dp(12), dp(4), dp(12));
        empty.setOnClickListener(v -> { dlg.dismiss(); startEmptyRoster(); });
        box.addView(empty);
        dlg.setCancelable(true);
        dlg.show();
    }

    /**
     * «أو ابدأ بروستر فاضي»: the first run's hospital step, for a roster he is about to fill (his voice note, 24
     * December). He types the hospitals he works in, each with its colour, its unit and its target, «ضيف مستشفى
     * تاني» adds the next one, and «يلا بينا نحط الشيفتات» lands him on that roster's calendar.
     *
     * Nothing is written here: the roster and its first hospital are made by the Save on that page, so leaving it
     * leaves nothing behind - no roster he did not finish and no nameless hospital record.
     */
    void startEmptyRoster() {
        if (rosters().size() >= MAX_ROSTERS) {
            android.widget.Toast.makeText(this, Loc.f(R.string.roster_cap, MainActivity.ar(MAX_ROSTERS)),
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        // the number is taken now and only used on the first Save: numbering from every roster that ever existed
        // keeps a name he gave a roster from landing on the next one
        int r = maxRosterUsed() + 1;
        sp.edit().putInt(SetupScreen.K_NEW_ROSTER, r)
                .putBoolean(SetupScreen.K_RUNNING, true)
                .putInt(SetupScreen.K_STEP, 1)
                .remove(SetupScreen.K_HID).apply();
        hidsC = null;
        animNext = true;
        render();
    }

    /**
     * Creates the roster and puts the ticked hospitals in it. An empty pick is not a roster with a nameless hospital
     * in it: it is the guided setup, which asks for the name before it saves anything (the sealed plan's makeRoster
     * item, and the rule SetupNoNamelessHospitalTest holds).
     */
    void makeRoster(List<Integer> pick) {
        if (pick.isEmpty()) { startEmptyRoster(); return; }
        // numbered from every roster that ever existed: an emptied roster is still a name he gave something
        final int r = maxRosterUsed() + 1;
        SharedPreferences.Editor e = sp.edit();
        final List<Integer> from = new ArrayList<>();
        {
            for (int h : pick) {
                List<Integer> m = new ArrayList<>(rostersOf(h));
                for (int o : m) if (!from.contains(o)) from.add(o);
                if (!m.contains(r)) m.add(r);
                DataLayer.setRosters(e, h, m);
                // a second track lives and dies with its hospital, so it joins the same rosters
                for (int t : allHids()) if (isTrack(t) && parentOf(t) == h) {
                    List<Integer> mt = new ArrayList<>(rostersOf(t));
                    if (!mt.contains(r)) mt.add(r);
                    DataLayer.setRosters(e, t, mt);
                }
            }
        }
        e.putInt("roster", r).apply();
        switchRoster(r);
        if (from.isEmpty()) { openSettings(); return; }
        askTakeOut(pick, from);
    }

    /** Takes these hospitals, and their second tracks, out of the rosters they came from; the record stays. */
    void takeOut(List<Integer> pick, List<Integer> from) {
        SharedPreferences.Editor e = sp.edit();
        for (int h : pick) {
            List<Integer> m = new ArrayList<>(rostersOf(h));
            m.removeAll(from);
            if (m.isEmpty()) m.add(activeRoster());
            DataLayer.setRosters(e, h, m);
            for (int t : allHids()) if (isTrack(t) && parentOf(t) == h) {
                List<Integer> mt = new ArrayList<>(rostersOf(t));
                mt.removeAll(from);
                if (mt.isEmpty()) mt.add(activeRoster());
                DataLayer.setRosters(e, t, mt);
            }
        }
        e.apply();
        dbChanged();
        hidsC = null;
        render();
    }

    /** The last question of item 9: the hospitals he took into the new roster, do they leave the old one? */
    void askTakeOut(final List<Integer> pick, final List<Integer> from) {
        new Dlg.Builder(this)
                .setTitle(Loc.s(R.string.roster_off_prev))
                .setPositiveButton(Loc.s(R.string.roster_off_yes), (d, w) -> { takeOut(pick, from); openSettings(); })
                .setNegativeButton(Loc.s(R.string.roster_off_no), (d, w) -> openSettings())
                .show();
    }

    void renameRoster(final int r) {
        LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.roster_rename), 17, sk().txt, true));
        final EditText f = field(sp.getString("rn" + r, ""), false);
        f.setHint(rosterName(r));
        box.addView(f);
        TextView ok = tv(Loc.s(R.string.s23), 16, btnInk(sk().acc), true);
        ok.setGravity(Gravity.CENTER); ok.setBackground(btn(sk().acc)); ok.setPadding(dp(8), dp(12), dp(8), dp(12));
        ok.setOnClickListener(v -> {
            String n = f.getText().toString().trim();
            if (n.length() > 40) n = n.substring(0, 40);
            sp.edit().putString("rn" + r, n).apply();
            dlg.dismiss();
            render();
        });
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2); ol.topMargin = dp(12);
        box.addView(ok, ol);
        dlg.show();
    }

    View bar(double done, double planned, int tg) {
        FrameLayoutLike f = new FrameLayoutLike(this, done, planned, tg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(12));
        p.topMargin = dp(8); p.bottomMargin = dp(8);
        f.setLayoutParams(p);
        return f;
    }
}
