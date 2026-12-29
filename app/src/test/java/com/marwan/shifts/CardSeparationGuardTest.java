package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The stacked-cards guard (work order 90, section 4, second guard): where the card is the ground it sits on, the cards
 * melt into the page, so the guard gives them a 1dp border in a colour that reads on both surfaces.
 *
 * The threshold is the app's own: every separation the twenty looks ship is 1.063 or more, and the flat combinations
 * are 1.000. The guard must leave the approved looks alone and catch the flat one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-xxhdpi")
public class CardSeparationGuardTest {

    private static MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test public void aCardThatIsItsOwnGroundNeedsABorder() {
        assertTrue("white on white is not a card", UiKit.cardsNeedABorder(0xFFFFFFFF, 0xFFFFFFFF));
        assertTrue("true black on true black is not a card either",
                UiKit.cardsNeedABorder(0xFF000000, 0xFF000000));
        // a wallpaper that lands the card a hair off the ground: still flat, still a border
        assertTrue("a hair of separation is not a card", UiKit.cardsNeedABorder(0xFFFFFFFF, 0xFFFEFEFE));
    }

    @Test public void everySeparationTheLooksShipIsLeftAlone() {
        // the smallest the table ships: CLINICAL at 1.063
        assertFalse("the thinnest card the app ships keeps its own separation",
                UiKit.cardsNeedABorder(0xFFF3F2ED, 0xFFFAF9F4));
        assertFalse("and a plain white card on a grey ground", UiKit.cardsNeedABorder(0xFFF5F6F1, 0xFFFFFFFF));
    }

    @Test public void aFlatStackedLookGetsTheBorderAndARuleThatReads() {
        MainActivity a = activity();
        // the high-contrast palettes are the flat ones (card == ground), and look 2 stacks cards
        UiKit.LAYOUT = 2;
        UiKit.Skin s = UiKit.skinFor(a, UiKit.THEME_HIGH_CONTRAST_NIGHT);
        assertTrue("the cards wear a border, " + s.guardBorderDp, s.guardBorderDp >= 1);
        assertTrue("the border reads on the ground, " + UiKit.contrast(s.line, s.bg),
                UiKit.contrast(s.line, s.bg) >= 2.0);
        assertTrue("and on the card, " + UiKit.contrast(s.line, s.card),
                UiKit.contrast(s.line, s.card) >= 2.0);
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }

    @Test public void theGuardFiresInTheStackedLooksAndNowhereElse() {
        MainActivity a = activity();
        for (int t : UiKit.CHOICES) {
            if (UiKit.isMonet(t) || UiKit.glass(t) || UiKit.merged(t)) continue;   // the wallpaper decides those
            for (int i = 0; i < LayoutSpec.ALL.length; i++) {
                UiKit.LAYOUT = i;
                UiKit.Skin s = UiKit.skinFor(a, t);
                boolean hc = t == UiKit.THEME_HIGH_CONTRAST || t == UiKit.THEME_HIGH_CONTRAST_NIGHT;
                String where = "look " + i + " in theme " + t;
                if (s.spec.surface != LayoutSpec.SurfaceMode.STACKED_CARDS) {
                    assertEquals(where + ": no stacked-cards border outside a stacked look",
                            hc ? 2 : 0, s.guardBorderDp);
                } else {
                    boolean flat = UiKit.cardsNeedABorder(s.bg, s.card);
                    assertEquals(where + ": a stacked look takes the border exactly when it is flat",
                            hc || flat, s.guardBorderDp >= 1);
                }
            }
        }
        UiKit.LAYOUT = LayoutSpec.DEFAULT;
    }
}
