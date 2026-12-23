package com.marwan.shifts;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The token sweep: a colour belongs to the theme, not to a screen.
 *
 * A screen that writes its own hex is a screen that ignores the look he chose, and it is how one card ends up a
 * different grey from the card beside it. The theme file owns the colours; the three screens already moved onto the
 * resolved skin own none.
 *
 * The rest of the app still carries literals, and the sweep is a ratchet rather than a cliff: every other file's count
 * is written down here, and a file may only go down. Moving a screen onto the skin means lowering its number in the
 * same commit, so the direction of travel is one way and nothing creeps back in.
 */
public class TokenSweepTest {

    /** The one file that may name a colour: the theme table and the tokens derived from it. */
    static final String THEME_FILE = "UiKit.java";
    /** Glass draws surfaces and gradients from the tokens it is handed; its numbers are geometry, not colours. */
    static final String GLASS_FILE = "Glass.java";

    static File sourceDir() {
        File f = new File("src/main/java/com/marwan/shifts");
        assertTrue("the sources are where the test expects them: " + f.getAbsolutePath(), f.isDirectory());
        return f;
    }

    static final Pattern COLOUR = Pattern.compile("0x[0-9A-Fa-f]{8}");

    static int coloursIn(File f) throws Exception {
        String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        // a colour inside a comment is prose about a colour, not a colour
        StringBuilder code = new StringBuilder();
        for (String line : s.split("\n")) {
            int c = line.indexOf("//");
            code.append(c >= 0 ? line.substring(0, c) : line).append('\n');
        }
        Matcher m = COLOUR.matcher(code);
        int n = 0;
        while (m.find()) n++;
        return n;
    }

    /**
     * Every file's colour count as it stands. The three screens on the skin are at zero and stay there; the rest may
     * only come down. A number that has to go up is a design decision, not a sweep.
     */
    static final String[][] CEILING = {
            {"TodayScreen.java", "0"}, {"CalendarScreen.java", "1"}, {"SettingsScreen.java", "0"},
            {"SetupScreen.java", "0"}, {"ToolsScreen.java", "0"},
            {"DataLayer.java", "10"}, {"RosterPaint.java", "20"}, {"TeamScreen.java", "5"},
            {"InsightsScreen.java", "1"}, {"ShiftWidget.java", "1"}, {"DialogLayer.java", "8"},
            {"Extras.java", "42"}, {"MainActivity.java", "3"},
    };

    @Test public void theScreensOnTheSkinOwnNoColours() throws Exception {
        assertEquals("SettingsScreen names no colour of its own", 0, coloursIn(new File(sourceDir(), "SettingsScreen.java")));
        // the ring on Today took the theme's own accent in 5bde17d (the reviewer's item 10), so Today is at zero and
        // stays there. The calendar keeps one: the delete pill is a colour of its own that would change the look if it
        // became a token, and changing it is a design decision, not a sweep
        assertEquals("Today names no colour of its own", 0, coloursIn(new File(sourceDir(), "TodayScreen.java")));
        assertEquals("the calendar keeps one", 1, coloursIn(new File(sourceDir(), "CalendarScreen.java")));
    }

    @Test public void noFileTakesOnMoreColoursThanItHad() throws Exception {
        List<String> over = new ArrayList<>();
        for (String[] row : CEILING) {
            File f = new File(sourceDir(), row[0]);
            if (!f.isFile()) continue;
            int now = coloursIn(f), was = Integer.parseInt(row[1]);
            if (now > was) over.add(row[0] + ": " + was + " -> " + now);
        }
        assertTrue("a file took on a colour of its own: " + over, over.isEmpty());
    }

    /** The theme file is where they live: it must still be the one naming them, or this sweep is testing nothing. */
    @Test public void theThemeFileStillOwnsTheColours() throws Exception {
        assertTrue("the theme file names the colours", coloursIn(new File(sourceDir(), THEME_FILE)) > 50);
        assertTrue("and Glass is not a second palette", coloursIn(new File(sourceDir(), GLASS_FILE)) < 40);
    }
}
