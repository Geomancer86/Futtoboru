package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.rndmodgames.futtoboru.data.jobs.JobOffer;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable;

/**
 * PT-FIX-SQUASH: after Continue reaches a match day the top bar shows Preview + Play and continue (wider); with a long
 * date its minimum width was past the window, which widened the window table and pushed the screen under it to the
 * right, squashed (seen on the Inbox and the counter-offer screen). The bar now gives way (date, facts, Find box) and
 * never widens the window's columns, at both window sizes.
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class SquashLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    @Test
    void theInboxStaysInTheWindowWhenContinueReachesAMatchDay() {
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            open(GameScreenId.INBOX);
            assertContentFits("inbox before Continue " + size[0]);
            toTheMatchDay();
            assertContentFits("inbox on the match day " + size[0]);
            InboxScreenTable inbox = screen.menuManager.getInboxScreenTable();
            inbox.openLetter(inbox.shownLetters().get(0));
            frame();
            assertContentFits("inbox, a letter open on the match day " + size[0]);
            noErrors("the inbox");
        }
    }

    @Test
    void theCounterOfferScreenStaysInTheWindowOnAMatchDay() {
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            // a post at another club (built directly: none is vacant in the save)
            com.rndmodgames.futtoboru.data.Club other = game.getClubById(
                    game.getCurrentClub().getId() == 1L ? 2L : 1L);
            JobOpening opening = new JobOpening(other, game.getOwner().getPrimaryProfession(), game.getGameDate());
            opening.setId(900_001L);
            opening.setSalary(new java.math.BigDecimal("12.495"));
            game.getActiveJobOpenings().add(opening);
            JobOffer offer = application.getJobManager().makeOffer(opening, game.getOwner());
            assertNotNull(offer, "an offer");
            screen.menuManager.setCurrentNegotiationOffer(offer);
            screen.menuManager.setActiveMainScreen(GameScreenId.NEGOTIATION);
            frame();
            assertContentFits("negotiation before Continue " + size[0]);
            toTheMatchDay();
            screen.menuManager.setActiveMainScreen(GameScreenId.NEGOTIATION);
            frame();
            assertContentFits("negotiation on the match day " + size[0]);
            noErrors("the negotiation");
        }
    }

    /** Continue until a match is next, the longest date the label can show, the bar rebuilt as the game does */
    private void toTheMatchDay() {
        for (int i = 0; i < 60 && engine().getNextGameAction() != 2; i++) {
            engine().continueGame(); // what the Continue button runs
        }
        ((com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable) screen.windowParts()[1]).setMainContainerButton();
        screen.menuManager.updateDynamicComponents();
        for (int k = 0; k < 30; k++) {
            screen.render(0.1f); // the bar is rebuilt
        }
        // QOL2-U1: Match Preview is on the bar or, when short of room, in the "..." overflow
        assertTrue(button("match_preview") != null || button("topbar_more") != null, "the bar offers the match");
        assertNotNull(button("play_match_and_continue"), "and Play and continue");
        frame();
    }

    /** the window table is the stage, the bar and the content panel are inside it, nothing sticks out */
    private void assertContentFits(String where) {
        Actor[] parts = screen.windowParts();
        float width = stage().getWidth();
        float[] window = bounds(parts[0]);
        assertEquals(0f, window[0], 0.5f, where + ": the window starts at the left edge");
        assertEquals(width, window[1], 0.5f, where + ": the window is as wide as the stage");
        for (int i = 1; i < parts.length; i++) {
            float[] b = bounds(parts[i]);
            assertTrue(b[0] >= -0.5f && b[1] <= width + 0.5f, where + ": part " + i + " spans " + b[0] + ".." + b[1]
                    + " of " + width);
        }
        assertTrue(((Layout) parts[1]).getMinWidth() <= parts[1].getWidth() + 0.5f, where + ": the top bar needs "
                + ((Layout) parts[1]).getMinWidth() + " of " + parts[1].getWidth());
        float[] content = bounds(parts[3]);
        assertTrue(content[1] - content[0] > 800f, where + ": the content is squashed to " + (content[1] - content[0]));
        assertFits(where);
    }

    /** left and right edge in stage coordinates */
    private static float[] bounds(Actor a) {
        return new float[] { a.localToStageCoordinates(new Vector2(0, 0)).x,
                a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x };
    }
}
