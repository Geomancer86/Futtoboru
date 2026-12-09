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
import com.rndmodgames.futtoboru.engine.era.ExecSeat;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;

/** ASM-09 (D46): headless on the autumn save: the executive invitation's Stand button and a seat's question letter fit the window. */
@Tag("slow")
class ExecSeatLayoutTest extends SaveScreenHarness {

    private void place(VisTable actions) {
        stage().addActor(actions);
        actions.pack();
        actions.setPosition(20, 20);
        frame();
    }

    @Test
    void theInvitationAndTheSeatsQuestionRecordTheChoice() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.setDelegateStanding(70);
        openScreen(1280, 720);
        String body = null;
        for (var b : Meetings.data().bodies()) {
            if (ExecSeat.officeOf(b) != null) {
                body = b.id();
            }
        }
        assertNotNull(body, "the data has an executive seat");
        var b = Meetings.data().body(body);
        var o = ExecSeat.officeOf(b);
        Message invite = new Message();
        invite.setMessageType(ExecSeat.MSG_INVITE);
        invite.setSender(body);
        invite.setActionData(body + "|" + o.id() + "|1969-01-01");
        VisTable inv = CommitteeLetterActions.of(game, invite, () -> {
        });
        place(inv);
        press((Button) inv.findActor(CommitteeLetterActions.INVITE_NAME + "stand"));
        assertTrue(ExecSeat.standing(game, body, o.id(), "1969-01-01"));
        inv.remove();

        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(game.getCurrentClub().getId())) {
                other = c;
                break;
            }
        }
        game.getDelegateBook().put("office " + body + " " + o.id(), "1968");
        Message q = new Message();
        q.setMessageType(ExecSeat.MSG_QUESTION);
        q.setSender(body);
        q.setActionData("fixtures|1968|" + other.getId());
        VisTable actions = CommitteeLetterActions.of(game, q, () -> {
        });
        place(actions);
        for (String id : new String[] { "yes", "no", "abstain" }) {
            assertNotNull(actions.findActor(CommitteeLetterActions.ANSWER_NAME + id), id + " is offered");
        }
        assertSound("an executive question");
        press((Button) actions.findActor(CommitteeLetterActions.ANSWER_NAME + "abstain"));
        assertEquals("abstain", ExecSeat.seat(b, o).answer(game, 1968, "fixtures"));
    }
}
