package com.marwan.shifts;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

/**
 * Keeping the process alive so a 4am alert can be shown.
 *
 * The request is ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS for our own package, which is the one-tap dialog
 * Android owns; it needs REQUEST_IGNORE_BATTERY_OPTIMIZATIONS in the manifest. Google Play restricts that
 * permission to a narrow set of app categories. This app is sideloaded as an APK and released on GitHub, so the
 * restriction does not apply to it. IF IT EVER GOES TO PLAY, THIS IS THE sk().line THAT HAS TO CHANGE: the direct
 * request goes, and only the settings list may be opened.
 *
 * No app can take the exemption without a tap, so the app says so in its own words instead of pretending.
 */
final class Awake {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    static UiKit.Skin sk() { return UiKit.skin(); }
    private Awake() {}

    /** True when the system already lets the app run when it needs to, or when it is too old to ask. */
    static boolean exempt(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 23) return true;
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) { return false; }
    }

    static String brand() {
        try { return (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase(java.util.Locale.US); }
        catch (Throwable t) { return ""; }
    }

    static boolean brandIs(String... keys) {
        String m = brand();
        for (String k : keys) if (m.contains(k)) return true;
        return false;
    }

    /** The maker's own autostart screen on the phones whose path is known, or null where it is not. */
    static Intent makerAutostart(Context c) {
        String[][] table = autostartTable(brand(), Build.MODEL);
        if (table == null) return null;
        for (String[] t : table) {
            Intent in = new Intent().setComponent(new ComponentName(t[0], t[1])).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { if (c.getPackageManager().resolveActivity(in, 0) != null) return in; } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * The screens a maker keeps its startup and battery switches on, newest name first, or null for a phone whose
     * answer is Android's own list.
     *
     * Pure: the brand and the model are the whole input, so every row can be tested without the phone in the room.
     * Every entry is opened only if the phone resolves it, so a name that has moved on costs one no-op and the next
     * row is tried. Where a row's activity is not something I could confirm, the comment says so; the resolver is what
     * decides, and a row that opens nothing is harmless where a row that opened the wrong screen would not be.
     *
     * The sources: the shipped tables in the OEM autostart deep-link write-up (codewithkarani, 2026) and the
     * battery-whitelist component lists, checked against each other; where they disagree the newer one wins and the
     * older name stays in the table behind it, because the phones that answer to it are still in people's hands.
     */
    static String[][] autostartTable(String brand, String model) {
        String m = ((brand == null ? "" : brand) + " " + (model == null ? "" : model)).toLowerCase(java.util.Locale.US);
        if (has(m, "xiaomi", "redmi", "poco", "miui", "hyperos")) return XIAOMI;
        if (has(m, "huawei", "honor", "hihonor", "harmony")) return HUAWEI;
        if (has(m, "oppo", "realme", "oneplus", "oplus", "coloros", "oxygenos")) return OPPO;
        if (has(m, "vivo", "iqoo", "funtouch", "originos")) return VIVO;
        if (has(m, "samsung")) return SAMSUNG;
        if (has(m, "tecno", "infinix", "itel", "transsion")) return TRANSSION;
        if (has(m, "asus")) return ASUS;
        if (has(m, "meizu", "flyme")) return MEIZU;
        if (has(m, "letv", "leeco")) return LETV;
        // Nokia, Motorola, Sony, LG and everything else: those phones run Android's own battery screens and have no
        // maker screen worth opening, so the list below is the right answer rather than a missing row
        return null;
    }

    private static boolean has(String m, String... keys) {
        for (String k : keys) if (m.contains(k)) return true;
        return false;
    }

    /** MIUI, HyperOS, and the Poco and Redmi skins on top of them. */
    private static final String[][] XIAOMI = {
            {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"}};

    /**
     * EMUI, MagicOS and HarmonyOS. The Honor package is its own since Honor split off, and the older Huawei build
     * keeps the same screen under a different name.
     */
    private static final String[][] HUAWEI = {
            {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
            {"com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
            {"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"}};

    /**
     * ColorOS, realme UI, OxygenOS. ColorOS 12 and realme UI 3 moved the startup list to com.oplus.safe, and
     * OxygenOS 15 and ColorOS 15 keep the startup and battery policy in com.oplus.battery. The activity inside
     * com.oplus.battery is NOT confirmed - it is the class name the older ColorOS power screen uses under another
     * package - so it is listed for the resolver to accept or refuse, never assumed to be there.
     */
    private static final String[][] OPPO = {
            {"com.oplus.safe", "com.oplus.safe.permission.startup.StartupAppListActivity"},
            {"com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"},
            {"com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"},
            {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
            {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
            {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
            {"com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"}};

    /** Funtouch OS and OriginOS, and iQOO's own manager, which keeps two different startup screens. */
    private static final String[][] VIVO = {
            {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
            {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"},
            {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"}};

    /** One UI: the battery screen, and the Chinese ROM's own copy of it under a different package. */
    private static final String[][] SAMSUNG = {
            {"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"},
            {"com.samsung.android.sm_cn", "com.samsung.android.sm.ui.battery.BatteryActivity"}};

    /**
     * Tecno, Infinix, itel: Phone Master. The 2026 write-up says these phones expose no public component at all and
     * fall through to Android's list; the older component lists name an itel autostart screen, so it is tried first
     * and the resolver decides. NOT confirmed on a Transsion phone.
     */
    private static final String[][] TRANSSION = {
            {"com.transsion.phonemanager", "com.itel.autobootmanager.activity.AutoBootMgrActivity"}};

    /** ZenUI's mobile manager, which is also where Asus keeps its startup list. */
    private static final String[][] ASUS = {
            {"com.asus.mobilemanager", "com.asus.mobilemanager.entry.FunctionActivity"},
            {"com.asus.mobilemanager", "com.asus.mobilemanager.MainActivity"}};

    /** Flyme: the background management screen, then the permission list it also lives under. */
    private static final String[][] MEIZU = {
            {"com.meizu.safe", "com.meizu.safe.permission.SmartBGActivity"},
            {"com.meizu.safe", "com.meizu.safe.permission.PermissionMainActivity"}};

    private static final String[][] LETV = {
            {"com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity"}};

    /**
     * The second step, on any phone that has one: the maker's own screen where the path is known, the system's
     * battery list otherwise, and nothing at all when neither resolves. By capability, not by brand: the list of
     * makers that keep a second switch is a guess, and a phone that is not on it can still have the switch.
     */
    static Intent secondStep(Context c) {
        Intent m = makerAutostart(c);
        if (m != null) return m;
        try {
            Intent list = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            if (c.getPackageManager().resolveActivity(list, 0) != null) return list;
        } catch (Throwable ignored) {}
        return null;
    }

    /** True when the phone will let an alarm be booked to the minute. */
    static boolean exactOk(Context c) { return Reminder.exactOk(c); }

    /**
     * Whether an alarm may cover the lock screen. Android 14 made the full-screen intent a permission the user
     * grants from the phone's own page; below it the intent is not a permission at all and the answer is always yes.
     * A phone that cannot answer is treated as yes: the ring still sounds, it just may not take the screen.
     */
    static boolean fullScreenOk(Context c) {
        if (Build.VERSION.SDK_INT < 34) return true;
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm == null || nm.canUseFullScreenIntent();
        } catch (Throwable t) { return true; }
    }

    /** The phone's own page for that permission. */
    static boolean askFullScreen(Activity a) {
        if (Build.VERSION.SDK_INT < 34) return false;
        try {
            a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + a.getPackageName())));
            return true;
        } catch (Throwable ignored) {}
        try {
            a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT));
            return true;
        } catch (Throwable ignored) { return false; }
    }

    /**
     * This app's own battery page, where the phone that hides the exemption behind its own screen keeps it. The two
     * actions are the platform's own names for that page and are not in the SDK as constants; a phone that does not
     * have one resolves nothing and the list is used instead.
     */
    static boolean appBatteryPage(Activity a) {
        String[] actions = {"android.settings.MANAGE_APP_BATTERY_USAGE", "android.settings.APP_BATTERY_SETTINGS"};
        for (String action : actions) {
            try {
                Intent i = new Intent(action).setData(Uri.parse("package:" + a.getPackageName()));
                if (a.getPackageManager().resolveActivity(i, 0) == null) continue;
                a.startActivity(i);
                return true;
            } catch (Throwable ignored) {}
        }
        return false;
    }

    /**
     * Asks the system for the exact-alarm permission, for our own package. From Android 12 the user can refuse it,
     * and until it is granted every reminder is booked inexactly: the request is the only way to get it, and the
     * app never asked before this.
     */
    static boolean askExact(Activity a) {
        if (Build.VERSION.SDK_INT < 31) return false;
        try {
            a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + a.getPackageName())));
            return true;
        } catch (Throwable ignored) {}
        try { a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)); return true; }
        catch (Throwable ignored) { return false; }
    }

    /** The request showed the system's own one-tap dialog. */
    static final int ASKED = 0;
    /** The phone would not show the dialog: a settings page opened instead, and he has to find the switch. */
    static final int ASKED_MANUAL = 1;
    /** Nothing opened at all. */
    static final int ASKED_NOTHING = 2;

    /**
     * The system's one-tap dialog for this app, and the fallbacks when a phone will not show it. A fallback is not
     * the same thing as the request: the exemption was not asked for, so the app says that instead of letting a
     * settings page open in silence and leaving him to wonder what he agreed to.
     */
    static int ask(Activity a) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                a.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + a.getPackageName())));
                return ASKED;
            }
        } catch (Throwable ignored) {}
        int r = open(a) ? ASKED_MANUAL : ASKED_NOTHING;
        try {
            android.widget.Toast.makeText(a, Loc.s(r == ASKED_MANUAL ? R.string.batt_manual : R.string.share_none),
                    android.widget.Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {}
        return r;
    }

    /** The brand's own screen when the phone has one, the system's list otherwise. */
    static boolean open(Activity a) {
        Intent s = makerAutostart(a);
        if (s != null) { try { a.startActivity(s); return true; } catch (Throwable ignored) {} }
        // the per-app page first, then the list: on 11 and up the app's own page is the one that carries the switch
        // for this app, and the list makes him find it (the reference app's ladder, 25 December)
        if (appBatteryPage(a)) return true;
        try { a.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); return true; } catch (Throwable ignored) {}
        try { a.startActivity(new Intent(Settings.ACTION_SETTINGS)); return true; } catch (Throwable ignored) {}
        return false;
    }
}
