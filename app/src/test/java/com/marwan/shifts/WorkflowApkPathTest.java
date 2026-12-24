package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The workflow uploads the APK the build actually writes (reviewer low list).
 *
 * The artifact path predated the two editions and pointed at app/build/outputs/apk/debug, which no build has written
 * since: the step would have uploaded nothing, and only on the repository where UPLOAD_APK is turned on, which is the
 * last place a silent empty artifact would be noticed.
 */
public class WorkflowApkPathTest {

    private static File root() {
        File d = new File(".").getAbsoluteFile();
        for (int i = 0; i < 4 && d != null; i++, d = d.getParentFile())
            if (new File(d, "src/main/java").isDirectory()) return d;
        return new File("app").getAbsoluteFile();
    }

    @Test public void theArtifactPathNamesAnEdition() throws Exception {
        File root = root().getCanonicalFile();
        File wf = new File(root, "../.github/workflows/android.yml");
        assertTrue("the workflow is there: " + wf, wf.isFile());
        String text = new String(Files.readAllBytes(wf.toPath()), StandardCharsets.UTF_8);
        assertTrue("the APK path names the edition's own folder: " + pathLine(text),
                text.contains("app/build/outputs/apk/full/debug/*.apk"));
        assertTrue("and not the folder from before the editions",
                !text.contains("app/build/outputs/apk/debug/*.apk"));
    }

    private static String pathLine(String text) {
        for (String line : text.split("\n")) if (line.contains("outputs/apk")) return line;
        return "";
    }
}
