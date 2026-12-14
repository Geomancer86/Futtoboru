package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Advisors;
import com.rndmodgames.futtoboru.engine.era.ExecSeat;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;
import com.rndmodgames.futtoboru.tables.inbox.CounselPanel;
import com.rndmodgames.futtoboru.tables.inbox.CommitteeLetterActions;

/**
 * REV-POL88 (D89, D46): the 1888 Preston autumn save as a player on the FA's executive and in its chair: the Authorities
 * screen (bodies tree, offices card, advisors) and the casting letter's advisors' panel fit at 1080p and 1440p, and the
 * page names the FA's own offices without a modern word.
 */
@Tag("slow")
class Pol88ScreensTest extends SaveScreenHarness {

    private static final int[][] BIG = { { 1920, 1080 }, { 2560, 1440 } };

    private void inOffice() {
        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        game.setDelegateStanding(70);
        game.getDelegateBook().put("office football-league committee", "1888");
        var body = Meetings.data().body("fa");
        PoliticsState s = PoliticsState.of(game);
        game.getDelegateBook().put("office fa " + ExecSeat.officeOf(body).id(), "1889");
        s.presidencies().put("fa/" + Presidency.officeOf(body).id(), "1889-01-01");
        s.visions().put("fa/" + PoliticsState.PLAYER, "fair,lower");
        int id = 1;
        for (String p : Advisors.portfolios()) {
            s.advisors().put("player/fa/" + p, new Advisors.Advisor((long) id++, "Mr Test Number" + id, 8 + id, "lawful", "good", 100,
                    LocalDate.of(1888, 10, 5)).encode());
        }
    }

    @Test
    void theAuthoritiesPageOfAnFaOfficeHolderFitsAt1080pAnd1440p() {
        inOffice();
        for (int[] size : BIG) {
            openScreen(size[0], size[1]);
            open(GameScreenId.AUTHORITY);
            String where = "authority " + size[0] + "x" + size[1];
            assertNotNull(stage().getRoot().findActor(AuthorityScreenTable.OFFICES_CARD_NAME), where + ": the offices card");
            String page = text(stage().getRoot());
            assertTrue(page.contains("Football Association"), where);
            assertFalse(page.matches("(?s).*\\b(television|broadcast|sponsors?)\\b.*"), where + ": a modern word in 1888: " + page);
            assertFits(where);
            noErrors(where);
            open(GameScreenId.AUTHORITIES);
            assertFits("authorities " + size[0] + "x" + size[1]);
            noErrors("authorities");
        }
    }

    @Test
    void theAgendaLettersAdvisorsPanelFitsAt1080pAnd1440p() {
        inOffice();
        var body = Meetings.data().body("fa");
        var exec = ExecSeat.officeOf(body);
        for (int[] size : BIG) {
            openScreen(size[0], size[1]);
            Message m = new Message();
            m.setMessageType(Presidency.MSG_AGENDA);
            m.setSender("fa");
            m.setActionData("fa|" + exec.id() + "|1888|0");
            VisTable cast = CommitteeLetterActions.of(game, m, () -> {
            });
            stage().addActor(cast);
            cast.pack();
            cast.setPosition(20, 20);
            frame();
            assertNotNull(cast.findActor(CounselPanel.PANEL_NAME), "the advisors speak");
            assertTrue(cast.getX() + cast.getWidth() <= size[0] + EPS, "the agenda letter fits " + size[0]);
            cast.remove();
        }
    }
}
