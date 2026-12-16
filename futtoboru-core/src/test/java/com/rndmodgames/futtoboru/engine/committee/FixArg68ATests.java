package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.RouteGoalState;
import com.rndmodgames.futtoboru.data.StageAimState;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/** FIX-ARG68-A (ARG68-01/05/06/07/08): the season turn's letters, names, papers and digest */
@Tag("slow") // D111: 33 s, over the 2 s of a per-merge test
class FixArg68ATests extends BaseTest {

    private SaveGame game;
    private Club me;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        me = game.getCurrentClub();
        CommitteeManager.ensure(game, me, com.rndmodgames.futtoboru.game.Futtoboru.randomOf(application));
    }

    @Test
    void theSeasonTurnClearsLastYearsStageAim() {
        ClubCommittee c = me.getCommittee();
        StageAimState a = new StageAimState();
        a.stage = "the-stage";
        a.year = 1887;
        a.place = 8;
        a.size = 16;
        a.result = "missed";
        a.finalPlace = 13;
        c.setStageAim(a);
        CommitteeManager.setExpectations(game, me, c, 1888, game.getGameDate());
        assertNull(c.getStageAim(), "the verdict of an earlier year is not in the new expectations");
        assertTrue(RouteGoals.lines(game, c).stream().noneMatch(l -> l.contains("Finished") || l.contains("finished")));
    }

    @Test
    void noLeagueWithARouteIsWordedAsTheRoute() {
        ClubCommittee c = me.getCommittee();
        c.setSeasonYear(1888);
        c.setTargetPosition(null);
        c.setRoute(new RouteGoalState());
        String line = CommitteeManager.expectationLines(game, c, me).get(0);
        assertTrue(line.contains("route"), line);
        c.setRoute(null);
        assertFalse(CommitteeManager.expectationLines(game, c, me).get(0).contains("route"));
    }

    @Test
    void aGroupAimBeforeTheDrawSaysThroughTheRegional() {
        RouteGoalState s = new RouteGoalState();
        s.year = 1888;
        s.target = "t";
        s.via = "v";
        s.source = Qualification.STAGE;
        s.stage = Qualification.GROUP_WINNERS;
        String text = RouteGoals.goalText(game, s);
        assertTrue(text.contains("not drawn yet"), text);
        assertFalse(text.contains("win your group"), text);
    }

    @Test
    void eachVerdictNamesTheAimItJudges() {
        RouteGoalState s = new RouteGoalState();
        s.target = "t";
        s.result = RouteGoals.QUALIFIED;
        assertTrue(RouteGoals.resultText(game, s).contains("route aim"), RouteGoals.resultText(game, s));
        StageAimState a = new StageAimState();
        a.stage = "t";
        a.place = 8;
        a.size = 16;
        a.finalPlace = 13;
        assertTrue(RouteGoals.stageResultText(a).contains("stage aim"), RouteGoals.stageResultText(a));
    }

    @Test
    void noEditionNameCarriesADataNote() throws Exception {
        Path root = Path.of("src/main/resources/gamedata");
        try (Stream<Path> files = Files.walk(root)) {
            for (Path p : (Iterable<Path>) files.filter(f -> f.toString().endsWith("season.json"))::iterator) {
                for (String line : Files.readAllLines(p)) {
                    assertFalse(line.contains("\"name\"") && line.contains("names only"), p + ": " + line);
                }
            }
        }
    }

    @Test
    void aClubOfACountryWithItsOwnPressGetsOnePaper() {
        Press all = Press.from(GameData.loadDefault());
        Press argentina = all.forCountry("argentina");
        Press.Paper own = argentina.forRegion(null);
        int others = 0;
        for (Press.Paper p : argentina.all()) {
            if (!p.id().equals(own.id()) && WeeklyPaper.keptAlongside(argentina, own, p)) {
                others++;
            }
        }
        assertEquals(0, others, "no other Argentine paper prints for the club");
        Press england = all.forCountry("england");
        int kept = 0;
        for (Press.Paper p : england.all()) {
            if (!p.id().equals(england.all().get(0).id()) && WeeklyPaper.keptAlongside(england, england.all().get(0), p)) {
                kept++;
            }
        }
        assertTrue(kept > 0, "the default press keeps its back numbers");
    }

    @Test
    void manyRivalTrainerNotesOfAWeekAreOneDigestLine() {
        LocalDateTime day = LocalDateTime.of(1888, 10, 9, 10, 0); // a Tuesday
        Message digest = null;
        for (int i = 0; i < 10; i++) {
            Message m = new Message();
            m.setId(game.nextLetterId());
            m.setMessageType(TrainerHiring.MSG_RIVAL);
            m.setTitle("rival " + i);
            m.setMessageTime(day);
            game.getAllMessages().add(m);
            InboxBudget.digestOnly(game, m, day.toLocalDate());
            digest = game.getAllMessages().stream()
                    .filter(x -> x.getId().equals(m.getFoldedInto())).findFirst().orElseThrow();
        }
        String body = digest.getPlainTextMessage();
        assertEquals(1, List.of(body.split("\n")).stream().filter(l -> l.contains("trainers")).count(), body);
        assertFalse(body.contains("rival 3"), "no line per club");
    }

    @Test
    void aClubWithNoLeagueIsToldWhenItsCompetitiveFootballResumes() {
        me.setScheduledMatches(new java.util.ArrayList<>());
        assertTrue(CommitteeManager.nextCompetitiveLine(game, me).contains("No competitive match is fixed yet"));
        for (int i = 0; i < 120 && CommitteeManager.leagueOf(game, me) == null; i++) {
            game.setGameDate(game.getGameDate().plusDays(1));
            application.getScriptsManager().checkGameScripts();
        }
        me.setScheduledMatches(new java.util.ArrayList<>());
        com.rndmodgames.futtoboru.data.League league = CommitteeManager.leagueOf(game, me);
        com.rndmodgames.futtoboru.data.Match friendly = new com.rndmodgames.futtoboru.data.Match();
        friendly.setMatchType(com.rndmodgames.futtoboru.data.Match.FRIENDLY_MATCH);
        friendly.setMatchDateTime(game.getGameDate().plusDays(2));
        com.rndmodgames.futtoboru.data.Match comp = new com.rndmodgames.futtoboru.data.Match();
        comp.setMatchType(com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH);
        comp.setCompetitionId(league.getId());
        comp.setMatchDateTime(game.getGameDate().plusDays(40));
        me.getScheduledMatches().add(friendly);
        me.getScheduledMatches().add(comp);
        String line = CommitteeManager.nextCompetitiveLine(game, me);
        assertTrue(line.contains(league.getName()) && line.contains("friendlies fill the gap"), line);
    }
}
