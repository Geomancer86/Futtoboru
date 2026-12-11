package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.authority.AuthorityActions;
import com.rndmodgames.futtoboru.tables.contracts.RetainedActions;
import com.rndmodgames.futtoboru.tables.recruitment.ShortlistActions;
import com.rndmodgames.futtoboru.tables.recruitment.ShortlistScreenTable;

/**
 * UXP-24, headless on the real game screen: Authority, the Shortlist and the Retained list at 1920x1080, 2560x1440
 * and 3840x2160 (1280x720 as the no-clip smoke), in the 1888-89 save and the 1965 Liverpool and Boca careers. Each has
 * one primary action with its why line; the test presses it and checks where it lands.
 */
@Tag("slow")
class Uxp24LayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private final StringBuilder gaps = new StringBuilder();

    private int usage() {
        gaps.setLength(0);
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        return ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
    }

    private String cardInfo() {
        Actor card = find(ShortlistActions.CARD);
        if (card == null || card.getParent() == null) {
            return "";
        }
        Actor flow = card.getParent();
        return " [card x=" + card.getX() + " w=" + card.getWidth() + "; flow w=" + flow.getWidth() + " children="
                + ((com.badlogic.gdx.scenes.scene2d.Group) flow).getChildren().size + "]";
    }

    private void checkSize(String where, int[] size) {
        if (size[0] == 1920) {
            int use = usage();
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT, where + " uses " + use + "% gaps" + gaps);
        } else if (size[0] == 2560) {
            int use = usage();
            assertTrue(use >= ScreenUsageTest.MIN_USE_PERCENT_1440, where + " uses " + use + "% gaps" + gaps + cardInfo());
        }
        assertFits(where);
        noErrors(where);
    }

    private VisTextButton primary(String name, String why, String where) {
        VisTextButton b = find(name);
        assertNotNull(b, where + ": the primary action");
        assertTrue(b.isVisible() && b.getText().length() > 0, where);
        assertNotNull(find(why), where + ": the why line");
        return b;
    }

    private void show(GameScreenId id) {
        screen.menuManager.setActiveMainScreen(id);
        frame();
        assertEquals(id, current());
    }

    private void fresh(int[] size) {
        application.getSession().navigation().reset();
        openScreen(size[0], size[1]);
    }

    private void authority(String who) {
        for (int[] size : WINDOWS) {
            String where = who + " authority " + size[0] + "x" + size[1];
            fresh(size);
            open(GameScreenId.AUTHORITY);
            primary(AuthorityActions.PRIMARY, AuthorityActions.WHY, where);
            checkSize(where, size);
        }
        fresh(WINDOWS[0]);
        open(GameScreenId.AUTHORITY);
        AuthorityActions.Pick pick = AuthorityActions.pick(game, game.getCurrentClub());
        press(find(AuthorityActions.PRIMARY));
        frame();
        assertEquals(pick.kind().screen(), current(), who + " authority primary lands");
        noErrors(who + " authority primary");
    }

    private void shortlist(String who) {
        Club mine = game.getCurrentClub();
        for (int[] size : WINDOWS) {
            String where = who + " shortlist " + size[0] + "x" + size[1];
            fresh(size);
            show(GameScreenId.SHORTLIST);
            VisTextButton empty = primary(ShortlistActions.PRIMARY, ShortlistActions.WHY, where + " empty");
            assertEquals(com.rndmodgames.localization.LanguageModLoader.getValue("uxp24_sl_find"),
                    empty.getText().toString(), where + ": an empty list points at the Candidates");
            checkSize(where + " empty", size);
        }
        // the empty list: the primary opens the Candidates
        fresh(WINDOWS[0]);
        show(GameScreenId.SHORTLIST);
        press(find(ShortlistActions.PRIMARY));
        frame();
        assertEquals(GameScreenId.CANDIDATES, current(), who + " shortlist find lands");

        // a man listed: the primary opens his report or his offer
        Player man = null;
        for (Club c : game.getAllClubs()) {
            if (c != mine && c.getPlayers() != null) {
                for (Player p : c.getPlayers()) {
                    if (p != null && p.getPerson() != null && p.getId() != null) {
                        man = p;
                        break;
                    }
                }
            }
            if (man != null) {
                break;
            }
        }
        assertNotNull(man, "a man at another club");
        assertTrue(Shortlists.add(game, mine, man, game.getGameDate()), "listed");
        for (int[] size : WINDOWS) {
            String where = who + " shortlist man " + size[0] + "x" + size[1];
            fresh(size);
            show(GameScreenId.SHORTLIST);
            primary(ShortlistActions.PRIMARY, ShortlistActions.WHY, where);
            checkSize(where, size);
        }
        fresh(WINDOWS[0]);
        show(GameScreenId.SHORTLIST);
        ShortlistActions.Pick pick = ShortlistActions.pick(game, mine, Shortlists.listed(game, mine), game.getGameDate());
        assertEquals(man, pick.man(), who + " the listed man is the pick");
        assertNull(find(ShortlistScreenTable.REPORT_NAME));
        press(find(ShortlistActions.PRIMARY));
        frame();
        assertEquals(GameScreenId.SHORTLIST, current());
        if (pick.kind() == ShortlistActions.Kind.OFFER) {
            assertNotNull(find(ShortlistScreenTable.SIGNING_NAME), who + " the offer opens his signing view");
        } else {
            assertNotNull(find(ShortlistScreenTable.REPORT_NAME), who + " the primary opens his report");
        }
        noErrors(who + " shortlist primary");
    }

    private void retained(String who) {
        Club mine = game.getCurrentClub();
        int season = engine().getContractManager().runningSeason(game, mine);
        LocalDate open = ContractCalendar.retainedListOpens(mine, season);
        for (boolean opened : new boolean[] { true, false }) {
            game.setGameDate(opened ? open.plusDays(1).atTime(9, 0) : open.minusDays(40).atTime(9, 0));
            for (int[] size : WINDOWS) {
                String where = who + " retained " + (opened ? "open " : "closed ") + size[0] + "x" + size[1];
                fresh(size);
                show(GameScreenId.RETAINED_LIST);
                if (opened) {
                    primary(RetainedActions.PRIMARY, RetainedActions.WHY, where);
                } else { // RET-02a: the register is read-only, so it has the line and no button
                    assertNotNull(find(RetainedActions.WHY), where + ": the why line");
                    assertNull(find(RetainedActions.PRIMARY), where + ": no button on the register");
                }
                checkSize(where, size);
            }
        }
        // open: the primary does what it says (a list with no man to decide goes back to the squad)
        game.setGameDate(open.plusDays(1).atTime(9, 0));
        fresh(WINDOWS[0]);
        show(GameScreenId.RETAINED_LIST);
        VisTextButton primary = find(RetainedActions.PRIMARY);
        boolean toSquad = primary.getText().toString()
                .equals(com.rndmodgames.localization.LanguageModLoader.getValue("uxp24_ret_done"));
        press(primary);
        frame();
        assertEquals(toSquad ? GameScreenId.MAIN_SQUAD : GameScreenId.RETAINED_LIST, current(), who + " retained primary");
        noErrors(who + " retained");
    }

    @Test
    void picksFollowTheCounts() {
        assertEquals(RetainedActions.Kind.DECIDE,
                RetainedActions.pick(new com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.Counts(2, 1, 0, 0)));
        assertEquals(RetainedActions.Kind.SEND,
                RetainedActions.pick(new com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.Counts(0, 1, 0, 0)));
        assertEquals(RetainedActions.Kind.DONE,
                RetainedActions.pick(new com.rndmodgames.futtoboru.engine.contracts.RetainedTerms.Counts(0, 0, 3, 1)));
        assertEquals(AuthorityActions.Kind.BOARD, AuthorityActions.pick(null, null).kind());
    }

    private void careers1965(boolean boca) {
        Career1965 run = boca ? Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false)
                : Career1965.start();
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        String who = boca ? "Boca 1965" : "Liverpool 1965";
        authority(who);
        shortlist(who);
        retained(who);
    }

    @Test
    void england1888() {
        loadTheSave();
        authority("1888");
        shortlist("1888");
        retained("1888");
    }

    @Test
    void liverpool1965() {
        careers1965(false);
    }

    @Test
    void boca1965() {
        careers1965(true);
    }
}
