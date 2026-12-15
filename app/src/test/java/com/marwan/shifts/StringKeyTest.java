package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A string that exists in one language and not the other shows as an empty label on the screen and nothing else:
 * Loc.s() answers "" and the app carries on. This walks the code for every R.string it asks for and every name the
 * two files declare, and fails when a name is missing on either side.
 */
public class StringKeyTest {

    static File module() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile()) {
            if (new File(d, "src/main/java").isDirectory()) return d;
        }
        return new File("app").getAbsoluteFile();
    }

    /** Every strings*.xml in a values folder (strings.xml, strings_wire.xml, ...), so a key in any of them is checked. */
    static Set<String> names(File valuesDir) throws Exception {
        Set<String> out = new TreeSet<>();
        File[] fs = valuesDir.listFiles();
        if (fs == null) return out;
        for (File xml : fs) {
            if (!xml.getName().startsWith("strings") || !xml.getName().endsWith(".xml")) continue;
            String s = new String(Files.readAllBytes(xml.toPath()), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("<string name=\"([^\"]+)\"").matcher(s);
            while (m.find()) out.add(m.group(1));
        }
        return out;
    }

    @Test public void everyStringIsDeclaredInBothLanguages() throws Exception {
        File app = module();
        Set<String> en = names(new File(app, "src/main/res/values"));
        Set<String> ar = names(new File(app, "src/main/res/values-ar"));
        Set<String> missingAr = new TreeSet<>(en);
        missingAr.removeAll(ar);
        Set<String> missingEn = new TreeSet<>(ar);
        missingEn.removeAll(en);
        assertTrue("declared in English and missing in Arabic: " + missingAr, missingAr.isEmpty());
        assertTrue("declared in Arabic and missing in English: " + missingEn, missingEn.isEmpty());
    }

    @Test public void everyStringTheCodeAsksForExists() throws Exception {
        File app = module();
        Set<String> declared = names(new File(app, "src/main/res/values"));
        Set<String> used = new LinkedHashSet<>();
        collect(new File(app, "src/main/java"), used);
        used.removeAll(declared);
        assertTrue("asked for in the code and not declared: " + used, used.isEmpty());
    }

    static void collect(File dir, Set<String> out) throws Exception {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) { collect(f, out); continue; }
            if (!f.getName().endsWith(".java")) continue;
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("R\\.string\\.([A-Za-z0-9_]+)").matcher(s);
            while (m.find()) out.add(m.group(1));
        }
    }

    /** The same walk over the resources: a string a layout or the manifest names is used, not dead. */
    static void collectRes(File dir, Set<String> out) throws Exception {
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) { collectRes(f, out); continue; }
            if (!f.getName().endsWith(".xml")) continue;
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("@string/([A-Za-z0-9_]+)").matcher(s);
            while (m.find()) out.add(m.group(1));
        }
    }

    /**
     * A string nobody asks for is dead weight that still gets translated, and the two-language check above cannot see
     * it: it only compares the files with each other. This one asks whether anything in the app or its resources still
     * names the key.
     */
    @Test public void everyDeclaredStringIsUsed() throws Exception {
        File app = module();
        Set<String> declared = names(new File(app, "src/main/res/values"));
        Set<String> used = new LinkedHashSet<>();
        collect(new File(app, "src/main/java"), used);
        collectRes(new File(app, "src/main/res"), used);
        collectRes(new File(app, "src/main"), used);
        Set<String> dead = new TreeSet<>(declared);
        dead.removeAll(used);
        assertTrue("declared and never asked for: " + dead, dead.isEmpty());
    }
}
