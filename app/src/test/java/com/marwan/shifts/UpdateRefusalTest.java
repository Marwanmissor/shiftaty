package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The three refusals that stand between a downloaded file and the installer, each pinned so a later edit cannot quietly
 * drop one: a different package, a version that is not newer, and a certificate that is not the running app's. The
 * fourth case — ours, newer, same key — must pass.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateRefusalTest {

    MainActivity a;
    PackageManager pm;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        pm = a.getPackageManager();
    }

    /** The running app's own record, so the signing certificate in it is the real one. */
    PackageInfo mine() throws Exception {
        return pm.getPackageInfo(a.getPackageName(), Sync.signerFlags());
    }

    static long code(PackageInfo pi) { return pi.getLongVersionCode(); }

    @Test public void aFileForAnotherAppIsRefused() throws Exception {
        PackageInfo other = mine();
        other.packageName = "com.marwan.shifts.someoneelse";
        other.setLongVersionCode(code(mine()) + 1);
        assertEquals("package", Sync.refusal(a, other));
    }

    @Test public void aFileThatIsNotNewerIsRefused() throws Exception {
        PackageInfo old = mine();
        old.setLongVersionCode(code(mine()) - 1);
        assertEquals("old", Sync.refusal(a, old));
    }

    @Test public void aFileSignedWithAnotherKeyIsRefused() throws Exception {
        PackageInfo foreign = mine();
        foreign.setLongVersionCode(code(mine()) + 1);
        foreign.signingInfo = null;             // a file carrying no certificate we can read is not ours
        assertEquals("signer", Sync.refusal(a, foreign));
    }

    /**
     * The allowed case, at the level that decides it. The refusal cannot be exercised end to end here: the test
     * package itself carries no signing info under Robolectric, so there is no "our own key" to put in an archive.
     * The comparison the allowed case rests on is pinned instead - the same certificate passes, a different one does
     * not, and nothing readable does not.
     */
    @Test public void theSameCertificatePassesAndADifferentOneDoesNot() {
        byte[][] mine = {new byte[]{1, 2, 3, 4, 5}};
        byte[][] same = {new byte[]{1, 2, 3, 4, 5}};
        byte[][] other = {new byte[]{9, 8, 7, 6, 5}};
        assertTrue("the app's own certificate matches itself", Sync.sameCerts(mine, same));
        assertFalse("a different certificate does not match", Sync.sameCerts(mine, other));
        assertFalse("and nothing readable never matches", Sync.sameCerts(mine, null));
        assertFalse("and an empty set never matches", Sync.sameCerts(mine, new byte[0][]));
    }

    @Test public void nothingAtAllIsRefused() {
        assertEquals("a file that cannot be read as a package is refused", "package", Sync.refusal(a, null));
    }
}
