package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The fresh build: the same code at the same version, with its own package id so it can sit beside the real app on
 * one phone and be walked as a first-time user.
 *
 * The two things that make it a separate build rather than a broken one are checked here, because neither can be
 * seen from a test that runs inside one variant: the id and the name in the build file, and the one rule that keeps
 * the release check out of it.
 */
public class FreshBuildTest {

    private static File root() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile())
            if (new File(d, "src/main/java").isDirectory()) return d;
        return new File("app").getAbsoluteFile();
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void theFreshBuildHasItsOwnIdAndName() throws Exception {
        File root = root().getCanonicalFile();
        String g = read(new File(root, "build.gradle"));
        assertTrue("the fresh flavor carries the id suffix: " + line(g, "fresh {"),
                line(g, "fresh {").contains("applicationIdSuffix '.fresh'"));
        // the code is declared once, in defaultConfig, and no flavor declares one of its own: the number moves
        // with every release, so the rule is that both builds share it, not that it equals a number written here
        int codes = g.split("versionCode", -1).length - 1;
        assertTrue("the version code is declared once: " + codes, codes == 1);
        assertTrue("and no flavor overrides it", !line(g, "fresh {").contains("versionCode")
                && !line(g, "trial {").contains("versionCode") && !line(g, "full {").contains("versionCode"));
        assertTrue("the fresh flavor says it is one: " + line(g, "fresh {"),
                line(g, "fresh {").contains("buildConfigField 'boolean', 'FRESH', 'true'"));
        assertTrue("the full flavor is not one", line(g, "full {").contains("'FRESH', 'false'"));
        assertTrue("nor is trial", line(g, "trial {").contains("'FRESH', 'false'"));

        String en = read(new File(root, "src/fresh/res/values/strings.xml"));
        String ar = read(new File(root, "src/fresh/res/values-ar/strings.xml"));
        String main = read(new File(root, "src/main/res/values/strings.xml"));
        assertTrue("the fresh name is on the launcher in English", en.contains("name=\"app_name\""));
        assertTrue("and in Arabic", ar.contains("name=\"app_name\""));
        assertTrue("and it is not the real app's name", !en.equals(main));
    }

    @Test public void nothingOffersItTheRelease() throws Exception {
        File root = root().getCanonicalFile();
        String update = read(new File(root, "src/main/java/com/marwan/shifts/Update.java"));
        String sync = read(new File(root, "src/main/java/com/marwan/shifts/Sync.java"));
        String settings = read(new File(root, "src/main/java/com/marwan/shifts/SettingsScreen.java"));
        // one rule, in one place, read by both readers: the check and the card
        // the rule is one function taking the two things it depends on, so all three editions can be read without
        // building three APKs; the no-arg form is what the check and the card call
        assertTrue("the rule lives in Update", update.contains("static boolean selfUpdates()")
                && update.contains("selfUpdates(BuildConfig.APPLICATION_ID, BuildConfig.FRESH)")
                && update.contains("!appId.endsWith(\".trial\")"));
        assertTrue("the check asks it", sync.contains("if (!Update.selfUpdates()) return false;"));
        assertTrue("the card asks it", settings.contains("if (!Update.selfUpdates())"));
        assertTrue("the card has a state of its own to say", settings.contains("R.string.upd_fresh"));
    }

    private static String line(String text, String start) {
        for (String l : text.split("\n")) if (l.contains(start)) return l;
        return "";
    }
}
