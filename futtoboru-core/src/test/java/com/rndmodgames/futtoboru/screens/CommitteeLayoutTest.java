package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GB-2 (D46): headless on the v0.6.1 autumn save. The Authorities page carries the offices card (the committee seat,
 * the five judged values in words + stars, the committee's clubs), none in Sandbox; the invitation's Stand button and a
 * question's answer buttons record the choice and the answer moves the values. Everything fits the 1280x720 window.
 */
@Tag("slow")
class CommitteeLayoutTest extends SaveScreenHarness {

    private Actor card() {
        return stage().getRoot().findActor(AuthorityScreenTable.OFFICES_CARD_NAME);
    }

    private void place(VisTable actions) {
        stage().addActor(actions);
        actions.pack();
        actions.setPosition(20, 20);
        frame();
    }

    private Club other() {
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(game.getCurrentClub().getId())) {
                return c;
            }
        }
        throw new AssertionError("no other club");
    }

    @Test
    void theAuthoritiesPageShowsTheSeatAndTheJudgedValues() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.getDelegateBook().put("office football-league committee", "1888");
        game.getDelegateBook().put("committee 1889", game.getCurrentClub().getId() + "," + other().getId());
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNotNull(card(), "the offices card");
        String page = text(stage().getRoot());
        assertTrue(page.contains(LanguageModLoader.getValue("gb_index_fairness")), page);
        assertTrue(page.contains("(since 1888)"), page);
        assertTrue(page.contains(other().getName()), page);
        assertSound("Authorities, a committee member");
    }

    @Test
    void sandboxHasNoOfficesCard() {
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNull(card(), "Sandbox has no seats");
    }

    @Test
    void theInvitationAndAQuestionRecordTheChoice() {
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        openScreen(1280, 720);
        Message invite = new Message();
        invite.setMessageType(Committee.MSG_INVITE);
        invite.setActionData("1890");
        VisTable inv = CommitteeLetterActions.of(game, invite, () -> {
        });
        place(inv);
        press((Button) inv.findActor(CommitteeLetterActions.INVITE_NAME + "stand"));
        assertTrue(Committee.standing(game, 1890));
        inv.remove();

        game.getDelegateBook().put("office football-league committee", "1889");
        Message q = new Message();
        q.setMessageType(Committee.MSG_QUESTION);
        q.setActionData("ineligible|1889|" + other().getId());
        VisTable actions = CommitteeLetterActions.of(game, q, () -> {
        });
        place(actions);
        for (Committee.Option o : Committee.question("ineligible").options()) {
            assertNotNull(actions.findActor(CommitteeLetterActions.ANSWER_NAME + o.id()), o.id() + " is offered");
        }
        assertSound("a committee question");
        press((Button) actions.findActor(CommitteeLetterActions.ANSWER_NAME + "points"));
        assertEquals("points", Committee.answer(game, 1889, "ineligible"));
        assertEquals(58, Committee.reading(game, Committee.Index.FAIRNESS).points());
    }
}
