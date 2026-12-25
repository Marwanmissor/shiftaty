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
        String[][] table = autostartTable(brand());
        if (table == null) return null;
        for (String[] t : table) {
            Intent in = new Intent().setComponent(new ComponentName(t[0], t[1])).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { if (c.getPackageManager().resolveActivity(in, 0) != null) return in; } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * The screens a maker keeps its startup and battery switches on, newest name first. Every entry is only opened if
     * the phone resolves it, so a name that has moved on costs nothing; the order is what decides which one he sees.
     *
     * OnePlus, Oppo and Realme: ColorOS 12 and Realme UI 3 moved the startup list to com.oplus.safe, and OxygenOS 15
     * and ColorOS 15 keep the battery and startup policy in com.oplus.battery - the package the LSPosed module for
     * OxygenOS 15 has to hook to change a startup decision. Both are listed ahead of the older com.coloros.safecenter,
     * com.oppo.safe and com.oneplus.security names, which are still what the older phones answer.
     */
    static String[][] autostartTable(String brand) {
        String m = brand == null ? "" : brand;
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) {
            return new String[][]{{"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"}};
        } else if (m.contains("oppo") || m.contains("realme") || m.contains("oneplus")) {
            return new String[][]{
                    {"com.oplus.safe", "com.oplus.safe.permission.startup.StartupAppListActivity"},
                    {"com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"},
                    {"com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"},
                    {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                    {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                    {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
                    {"com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"}};
        } else if (m.contains("vivo") || m.contains("iqoo")) {
            return new String[][]{{"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"}};
        } else if (m.contains("huawei") || m.contains("honor")) {
            return new String[][]{
                    {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
                    {"com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"}};
        } else if (m.contains("samsung")) {
            return new String[][]{{"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"}};
        }
        return null;
    }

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
