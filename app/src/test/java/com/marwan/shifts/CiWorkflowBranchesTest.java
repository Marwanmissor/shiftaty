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
        // every branch, not a list of them: the list named four branches and missed the one the work was actually on,
        // so a push to audit ran nothing and every gate that night was a dispatch somebody had to remember to fire
        assertTrue("any pushed branch is built: " + list, list.contains("'**'") || list.contains("\"**\""));
        assertFalse("a deleted branch is not what it watches: " + list, list.contains("beta1"));
    }

    /**
     * The test task has to be named in full. The app ships two editions, full and trial, so "testDebugUnitTest" is
     * not a task Gradle can resolve: the step that ran it failed in seven seconds on the first run that reached it,
     * after the branch list was fixed and the build itself had already passed.
     */
    @Test public void theUnitTestStepNamesATaskThatExists() throws Exception {
        String y = workflow();
        String step = null;
        for (String line : y.split("\n")) if (line.contains("run:") && line.contains("UnitTest")) { step = line; break; }
        assertTrue("the workflow has a unit-test step", step != null);
        assertTrue("the task is named with its edition, not abbreviated: " + step,
                step.contains("testFullDebugUnitTest"));
        assertFalse("an ambiguous name is not a task: " + step, step.contains("testDebugUnitTest "));
    }
}
