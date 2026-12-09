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
 * restriction does not apply to it. IF IT EVER GOES TO PLAY, THIS IS THE LINE THAT HAS TO CHANGE: the direct
 * request goes, and only the settings list may be opened.
 *
 * No app can take the exemption without a tap, so the app says so in its own words instead of pretending.
 */
final class Awake {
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

    /** The maker's own autostart screen on the phones that keep one, or null where the path is not known. */
    static Intent autostart(Context c) {
        String[][] table;
        if (brandIs("xiaomi", "redmi", "poco")) {
            table = new String[][]{{"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"}};
        } else if (brandIs("oppo", "realme", "oneplus")) {
            table = new String[][]{
                    {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                    {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"}};
        } else if (brandIs("vivo", "iqoo")) {
            table = new String[][]{{"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"}};
        } else if (brandIs("samsung")) {
            table = new String[][]{{"com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"}};
        } else return null;
        for (String[] t : table) {
            Intent in = new Intent().setComponent(new ComponentName(t[0], t[1])).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { if (c.getPackageManager().resolveActivity(in, 0) != null) return in; } catch (Throwable ignored) {}
        }
        return null;
    }

    /** The system's one-tap dialog for this app, and the fallbacks when a phone will not show it. */
    static boolean ask(Activity a) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                a.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + a.getPackageName())));
                return true;
            }
        } catch (Throwable ignored) {}
        return open(a);
    }

    /** The brand's own screen when the phone has one, the system's list otherwise. */
    static boolean open(Activity a) {
        Intent s = autostart(a);
        if (s != null) { try { a.startActivity(s); return true; } catch (Throwable ignored) {} }
        try { a.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); return true; } catch (Throwable ignored) {}
        try { a.startActivity(new Intent(Settings.ACTION_SETTINGS)); return true; } catch (Throwable ignored) {}
        return false;
    }
}
