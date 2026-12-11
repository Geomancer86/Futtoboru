package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Advisors;
import com.rndmodgames.futtoboru.engine.era.ExecSeat;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;
import com.rndmodgames.futtoboru.tables.inbox.CounselPanel;

/** ASM-16 (D46): headless at 1280x720 and 1920x1080: the casting and agenda letters carry the advisors' panel, which fits. */
@Tag("slow")
class CounselLayoutTest extends SaveScreenHarness {

    private static Message letter(String type, String sender, String data) {
        Message m = new Message();
        m.setMessageType(type);
        m.setSender(sender);
        m.setActionData(data);
        return m;
    }

    private void check(int width, int height) {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.setDelegateStanding(70);
        openScreen(width, height);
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
        PoliticsState s = PoliticsState.of(game);
        s.presidencies().put(body + "/" + pres.id(), "1969-01-01");
        s.visions().put(body + "/" + PoliticsState.PLAYER, "fair,lower");
        int id = 1;
        for (String p : Advisors.portfolios()) {
            s.advisors().put("player/" + body + "/" + p,
                    new Advisors.Advisor((long) id++, "Don Test Number" + id, 8 + id, "lawful", "good", 100,
                            LocalDate.of(1969, 1, 5)).encode());
        }

        String k = body + "/" + exec.id() + "/1968/tv";
        s.motions().put(k, "1969-02-10|yes,no||1");
        VisTable cast = CommitteeLetterActions.of(game,
                letter(Presidency.MSG_CASTING, body, body + "|" + exec.id() + "|1968|tv"), () -> {
                });
        stage().addActor(cast);
        cast.pack();
        cast.setPosition(20, 20);
        frame();
        Actor panel = cast.findActor(CounselPanel.PANEL_NAME);
        assertNotNull(panel, "the casting letter carries the advisors' panel");
        for (String p : Advisors.portfolios()) {
            assertNotNull(cast.findActor(CounselPanel.LINE_NAME + p), p + " speaks");
        }
        assertNotNull(cast.findActor(CounselPanel.WARN_NAME + "yes-vision"), "the answer that strays is warned of");
        assertTrue(cast.getX() + cast.getWidth() <= width + EPS, "the letter's actions fit the window's width");
        assertTrue(cast.getHeight() <= height * 2, "the panel does not run away");
        assertSound("the casting vote with advisors");
        cast.remove();

        VisTable agenda = CommitteeLetterActions.of(game,
                letter(Presidency.MSG_AGENDA, body, body + "|" + exec.id() + "|1968|0"), () -> {
                });
        stage().addActor(agenda);
        agenda.pack();
        agenda.setPosition(20, 20);
        frame();
        assertNotNull(agenda.findActor(CounselPanel.PANEL_NAME), "the agenda letter carries it too");
        assertEquals(Advisors.portfolios().size(), countLines(agenda), "one line per advisor");
        assertTrue(agenda.getX() + agenda.getWidth() <= width + EPS, "the agenda actions fit the window's width");
    }

    private static int countLines(VisTable t) {
        int n = 0;
        for (String p : Advisors.portfolios()) {
            n += t.findActor(CounselPanel.LINE_NAME + p) != null ? 1 : 0;
        }
        return n;
    }

    @Test
    void theAdvisorsPanelFitsAt1280x720() {
        check(1280, 720);
    }

    @Test
    void theAdvisorsPanelFitsAt1920x1080() {
        check(1920, 1080);
    }
}
