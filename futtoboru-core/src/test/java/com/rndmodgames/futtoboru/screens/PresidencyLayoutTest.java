package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.ExecSeat;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;

/** ASM-10 (D46): headless on the autumn save: the chair's invitation, the agenda letter and the casting vote record the choice. */
@Tag("slow")
class PresidencyLayoutTest extends SaveScreenHarness {

    private void place(VisTable actions) {
        stage().addActor(actions);
        actions.pack();
        actions.setPosition(20, 20);
        frame();
        assertTrue(actions.getX() + actions.getWidth() <= 1280 + EPS, "the actions fit the window's width");
    }

    private static Message letter(String type, String sender, String data) {
        Message m = new Message();
        m.setMessageType(type);
        m.setSender(sender);
        m.setActionData(data);
        return m;
    }

    @Test
    void theInvitationTheAgendaAndTheCastingVoteRecordTheChoice() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.setDelegateStanding(70);
        openScreen(1280, 720);
        String body = null;
        for (var b : Meetings.data().bodies()) {
            if (ExecSeat.officeOf(b) != null && Presidency.officeOf(b) != null) {
                body = b.id();
            }
        }
        assertNotNull(body, "the data has an executive and a chair");
        var b = Meetings.data().body(body);
        var exec = ExecSeat.officeOf(b);
        var pres = Presidency.officeOf(b);
        game.getDelegateBook().put("office " + body + " " + exec.id(), "1968");

        VisTable inv = CommitteeLetterActions.of(game,
                letter(Presidency.MSG_INVITE, body, body + "|" + pres.id() + "|1969-01-01"), () -> {
                });
        place(inv);
        press((Button) inv.findActor(CommitteeLetterActions.INVITE_NAME + "stand"));
        assertTrue(Presidency.standing(game, body, pres.id(), "1969-01-01"), "he stands for the chair");
        inv.remove();

        PoliticsState.of(game).presidencies().put(body + "/" + pres.id(), "1969-01-01");
        VisTable agenda = CommitteeLetterActions.of(game,
                letter(Presidency.MSG_AGENDA, body, body + "|" + exec.id() + "|1968|0"), () -> {
                });
        place(agenda);
        for (String q : new String[] { "fixtures", "tv", "referees", "nationalside" }) {
            assertNotNull(agenda.findActor(CommitteeLetterActions.AGENDA_NAME + q), q + " may be put");
        }
        press((Button) agenda.findActor(CommitteeLetterActions.AGENDA_NAME + "referees"));
        assertEquals("referees", Presidency.agendaChoice(game, body, exec.id(), 1968, 0));
        agenda.remove();

        String k = body + "/" + exec.id() + "/1968/tv";
        PoliticsState.of(game).motions().put(k, "1969-02-10|yes,no||1");
        VisTable cast = CommitteeLetterActions.of(game,
                letter(Presidency.MSG_CASTING, body, body + "|" + exec.id() + "|1968|tv"), () -> {
                });
        place(cast);
        assertNull(cast.findActor(CommitteeLetterActions.CAST_NAME + "abstain"), "a casting vote is yes or no");
        assertSound("the casting vote");
        press((Button) cast.findActor(CommitteeLetterActions.CAST_NAME + "no"));
        assertEquals("no", PoliticsState.read(game).casts().get(k));
    }
}
