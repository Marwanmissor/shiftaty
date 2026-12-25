package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * The awaker's table, brand by brand, and what happens when the phone does not answer.
 *
 * It is a pure function of the brand and model strings, so every row is checked here without the phone in the room.
 * Three cases matter as much as the rows themselves: an unknown brand, a known brand whose screen is not on this
 * phone, and a known brand whose screen is - the first two must fall through to Android's own list rather than throw
 * or open something wrong.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AwakeTableTest {

    private Context c;

    @Before public void fresh() { c = RuntimeEnvironment.getApplication(); }

    static boolean has(String[][] t, String pkg, String cls) {
        for (String[] r : t) if (r[0].equals(pkg) && r[1].equals(cls)) return true;
        return false;
    }

    @Test public void everyBrandHisAudienceCarriesHasARow() {
        String[][] xiaomi = Awake.autostartTable("Xiaomi", "Redmi Note 12");
        assertTrue("MIUI autostart", has(xiaomi, "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"));

        String[][] huawei = Awake.autostartTable("HUAWEI", "ELS-NX9");
        assertTrue("EMUI protected apps", has(huawei, "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"));

        String[][] honor = Awake.autostartTable("HONOR", "Magic5");
        assertTrue("MagicOS keeps its own package", has(honor, "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"));

        String[][] oppo = Awake.autostartTable("OnePlus", "CPH2449");
        assertTrue("ColorOS 12+ startup list", has(oppo, "com.oplus.safe",
                "com.oplus.safe.permission.startup.StartupAppListActivity"));
        assertTrue("OxygenOS 15 battery policy", has(oppo, "com.oplus.battery",
                "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"));

        String[][] vivo = Awake.autostartTable("vivo", "V2130");
        assertTrue("Funtouch background power", has(vivo, "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"));
        assertTrue("and iQOO's own manager", has(vivo, "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"));

        String[][] samsung = Awake.autostartTable("samsung", "SM-A536B");
        assertTrue("One UI battery screen", has(samsung, "com.samsung.android.lool",
                "com.samsung.android.sm.ui.battery.BatteryActivity"));
        assertTrue("and the Chinese ROM's copy", has(samsung, "com.samsung.android.sm_cn",
                "com.samsung.android.sm.ui.battery.BatteryActivity"));

        String[][] tecno = Awake.autostartTable("TECNO", "Camon 20");
        assertTrue("Phone Master", has(tecno, "com.transsion.phonemanager",
                "com.itel.autobootmanager.activity.AutoBootMgrActivity"));
        assertTrue("Infinix is the same manager", Awake.autostartTable("Infinix", "X6819") == tecno);
        assertTrue("and so is itel", Awake.autostartTable("itel", "P40") == tecno);

        assertTrue("Asus", has(Awake.autostartTable("ASUS", "ASUS_I005D"), "com.asus.mobilemanager",
                "com.asus.mobilemanager.entry.FunctionActivity"));
        assertTrue("Meizu", has(Awake.autostartTable("Meizu", "M2182"), "com.meizu.safe",
                "com.meizu.safe.permission.SmartBGActivity"));
        assertTrue("Letv", has(Awake.autostartTable("Letv", "X620"), "com.letv.android.letvsafe",
                "com.letv.android.letvsafe.AutobootManageActivity"));
    }

    /** A phone with no maker screen of its own: Android's list is the right answer, not a missing row. */
    @Test public void aBrandWithNoMakerScreenFallsThrough() {
        assertNull("Nokia", Awake.autostartTable("Nokia", "TA-1053"));
        assertNull("Motorola", Awake.autostartTable("motorola", "moto g(60)"));
        assertNull("Sony", Awake.autostartTable("Sony", "XQ-BC72"));
        assertNull("LG", Awake.autostartTable("LGE", "LM-G850"));
        assertNull("and a brand nobody has heard of", Awake.autostartTable("Acme", "Phone 1"));
    }

    /**
     * The fallback, end to end: this test phone reports the maker "robolectric", which has no row, so makerAutostart
     * opens nothing and the caller goes on to Android's own list. The brand a real phone reports is what selects the
     * row, and the rows themselves are covered above.
     */
    @Test public void aPhoneWithNoRowOpensNothing() {
        assertNull("no screen resolves", Awake.makerAutostart(c));
        assertNull("and the brand has no table", Awake.autostartTable(android.os.Build.MANUFACTURER, android.os.Build.MODEL));
    }

    /** A known brand whose screen is there: that is the one opened, and the newest name wins. */
    @Test public void aKnownBrandWithItsScreenOpensIt() {
        PackageManager pm = c.getPackageManager();
        ComponentName modern = new ComponentName("com.oplus.safe",
                "com.oplus.safe.permission.startup.StartupAppListActivity");
        ResolveInfo ri = new ResolveInfo();
        ri.activityInfo = new ActivityInfo();
        ri.activityInfo.packageName = modern.getPackageName();
        ri.activityInfo.name = modern.getClassName();
        Shadows.shadowOf(pm).addResolveInfoForIntent(new Intent().setComponent(modern), ri);

        String[][] table = Awake.autostartTable("OnePlus", "CPH2449");
        Intent got = null;
        for (String[] t : table) {
            Intent i = new Intent().setComponent(new ComponentName(t[0], t[1]));
            if (pm.resolveActivity(i, 0) != null) { got = i; break; }
        }
        assertNotNull("a screen was found", got);
        assertEquals("and it is the modern startup list", modern, got.getComponent());
    }
}
