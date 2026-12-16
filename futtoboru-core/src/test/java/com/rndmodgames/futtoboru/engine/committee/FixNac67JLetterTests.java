package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.RouteGoalState;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-NAC67-J (NAC67-26/27/29/32): stage aim and verdict, result letter title, drawn final text */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class FixNac67JLetterTests extends BaseTest {

    private SaveGame game;
    private Club me;
    private List<Long> field;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        for (int i = 0; i < 120 && CommitteeManager.leagueOf(game, game.getCurrentClub()) == null; i++) {
            game.setGameDate(game.getGameDate().plusDays(1));
            application.getScriptsManager().checkGameScripts();
        }
        League league = CommitteeManager.leagueOf(game, game.getCurrentClub());
        me = game.getCurrentClub();
        field = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            CommitteeManager.ensure(game, c, Futtoboru.randomOf(application));
            field.add(c.getId());
        }
    }

    @Test
    void qualificationMeetsTheRouteAimAndTheBoardSetsAStageAim() {
        RouteGoalState s = new RouteGoalState();
        s.year = 1967;
        s.target = "the-stage";
        me.getCommittee().setRoute(s);
        RouteGoals.stageOpened(game, "the-stage", 1967, field, game.getGameDate());
        assertEquals(RouteGoals.QUALIFIED, s.result, "Reach the stage: met on qualification");
        assertNotNull(me.getCommittee().getStageAim());
        assertEquals(Math.max(1, field.size() / 2), me.getCommittee().getStageAim().place);
        List<String> lines = RouteGoals.lines(game, me.getCommittee());
        assertTrue(lines.stream().anyMatch(l -> l.contains("the board wants a place in the top")), lines.toString());
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("Delighted")), "the met route aim shows its word: " + lines);
    }

    @Test
    void theStageEndGivesThePlayerItsPlaceAndAVerdictWithWordAndStars() {
        RouteGoals.stageOpened(game, "the-stage", 1967, field, game.getGameDate());
        List<LeagueStandingRow> rows = new ArrayList<>();
        List<Long> order = new ArrayList<>(field);
        order.remove(me.getId());
        order.add(me.getId()); // the player's club finishes last
        for (int i = 0; i < order.size(); i++) {
            rows.add(LeagueStandingRow.of(i + 1, order.get(i), 10, 5, 0, 5, 10, 10, 30 - i));
        }
        int before = me.getCommittee().getConfidence();
        int sent = game.getAllMessages().size();
        RouteGoals.stageEnded(game, "the-stage", 1967, rows, game.getGameDate(),
                application.getGameEngine().getMessageManager(), c -> "Next road.");
        assertEquals("missed", me.getCommittee().getStageAim().result);
        assertEquals(field.size(), me.getCommittee().getStageAim().finalPlace);
        assertTrue(me.getCommittee().getConfidence() < before, "the board is displeased");
        Message m = game.getAllMessages().get(game.getAllMessages().size() - 1);
        assertTrue(game.getAllMessages().size() > sent);
        assertTrue(m.getTitle().contains("the board's verdict"), m.getTitle());
        assertTrue(m.getPlainTextMessage().contains("Displeased ★☆☆☆☆") && m.getPlainTextMessage().contains("Next road."),
                m.getPlainTextMessage());
    }

    @Test
    void aLeagueOrStageResultLetterNamesItsCompetition() {
        League league = CommitteeManager.leagueOf(game, me);
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setCompetitionId(league.getId());
        assertEquals(league.getName(), com.rndmodgames.futtoboru.engine.messages.MessageManager.competitionNameOf(game, m));
        m.setMatchType(Match.FRIENDLY_MATCH);
        assertNull(com.rndmodgames.futtoboru.engine.messages.MessageManager.competitionNameOf(game, m));
    }

    @Test
    void aFinalLevelAfterTheMatchSaysItWasDrawnAndWhoWentThrough() {
        Match fin = new Match();
        fin.setHomeGoals(0);
        fin.setAwayGoals(0);
        Club a = game.getClubById(field.get(0));
        Club b = game.getClubById(field.get(1));
        String text = com.rndmodgames.futtoboru.engine.season.SplitYear.metroText(game, 1967, a.getId(), b.getId(), fin);
        assertFalse(text.contains(" beat "), text);
        assertTrue(text.contains("was drawn 0-0") && text.contains(a.getName() + " went through"), text);
        fin.setHomeGoals(2);
        assertTrue(com.rndmodgames.futtoboru.engine.season.SplitYear.metroText(game, 1967, a.getId(), b.getId(), fin)
                .contains(" beat "));
    }
}
