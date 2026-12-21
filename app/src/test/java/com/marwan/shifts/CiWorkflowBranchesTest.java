package com.marwan.shifts;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The workflow has to run on the branches the code is on. It listed beta1 and beta1-work, both of which were deleted
 * from the remote, so pushes to main and to the working branch ran no tests at all.
 */
public class CiWorkflowBranchesTest {

    private static String workflow() throws Exception {
        File f = new File("../.github/workflows/android.yml");
        if (!f.exists()) f = new File(".github/workflows/android.yml");
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void theWorkflowRunsOnTheBranchesTheCodeIsOn() throws Exception {
        String y = workflow();
        // the list itself, not the comment beside it: a comment may name the branches that were dropped
        String list = null;
        for (String line : y.split("\n")) if (line.trim().startsWith("branches:")) { list = line; break; }
        assertTrue("the workflow has a branch list", list != null);
        assertTrue("main is built on push: " + list, list.contains("main"));
        assertTrue("the working branch is built on push: " + list, list.contains("ctrl-lang-squircle"));
        assertFalse("a deleted branch is not what it watches: " + list, list.contains("beta1"));
    }
}
