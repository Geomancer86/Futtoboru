package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.era.Council;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GB-3 (D46): headless on the v0.6.1 autumn save. With both offices (League committee and FA council) the Authorities
 * page's offices card names the council seat, the county rung and the council's club men; the council's invitation
 * and a council question record the choice through the shared letter actions. Everything fits the 1280x720 window.
 */
@Tag("slow")
class CouncilLayoutTest extends SaveScreenHarness {

    private Club other() {
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(game.getCurrentClub().getId())) {
                return c;
            }
        }
        throw new AssertionError("no other club");
    }

    private void place(VisTable actions) {
        stage().addActor(actions);
        actions.pack();
        actions.setPosition(20, 20);
        frame();
    }

    @Test
    void theOfficesCardShowsBothRoutes() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.getDelegateBook().put("office football-league committee", "1888");
        game.getDelegateBook().put("office fa council", "1888");
        game.getDelegateBook().put("county seat", "1887");
        game.getDelegateBook().put("council 1888", game.getCurrentClub().getId() + "," + other().getId());
        openScreen(1280, 720);
        open(GameScreenId.AUTHORITY);
        assertNotNull(stage().getRoot().findActor(AuthorityScreenTable.OFFICES_CARD_NAME), "the offices card");
        String page = text(stage().getRoot());
        assertTrue(page.contains(LanguageModLoader.format("gb_offices_count", 2, 2)), page);
        assertTrue(page.contains(LanguageModLoader.format("gb_county_seat", 1887)), page);
        assertTrue(page.contains(other().getName()), page);
        assertSound("Authorities, a committee member and a councillor");
    }

    @Test
    void theCouncilsLettersRecordTheChoice() {
        WorldOptions.recordWorldMode(game, WorldMode.HISTORICAL);
        openScreen(1280, 720);
        Message invite = new Message();
        invite.setMessageType(Council.FA.msgInvite());
        invite.setActionData("1890");
        VisTable inv = CommitteeLetterActions.of(game, invite, () -> {
        });
        place(inv);
        press((Button) inv.findActor(CommitteeLetterActions.INVITE_NAME + "stand"));
        assertTrue(Council.FA.standing(game, 1890));
        assertTrue(!Committee.standing(game, 1890), "the League's invitation is untouched");
        inv.remove();

        game.getDelegateBook().put("office fa council", "1889");
        Message q = new Message();
        q.setMessageType(Council.FA.msgQuestion());
        q.setActionData("amateur|1889|" + other().getId());
        VisTable actions = CommitteeLetterActions.of(game, q, () -> {
        });
        place(actions);
        for (Committee.Option o : Council.FA.question("amateur").options()) {
            assertNotNull(actions.findActor(CommitteeLetterActions.ANSWER_NAME + o.id()), o.id() + " is offered");
        }
        assertSound("a council question");
        press((Button) actions.findActor(CommitteeLetterActions.ANSWER_NAME + "enquire"));
        assertEquals("enquire", Council.FA.answer(game, 1889, "amateur"));
    }
}
