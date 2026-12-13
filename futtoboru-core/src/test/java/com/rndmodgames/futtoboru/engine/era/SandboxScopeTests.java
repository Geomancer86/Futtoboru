package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-13 (LEAGUE_DETAIL Q7): the Sandbox rule book's scope column. A small Sandbox world where Spain gives 3 points for
 * a win and England keeps 2 plays a few rounds through the match recorder; the narrowest scope wins; Historical reads
 * none of it; a pyramid-link row changes how many clubs a link moves.
 */
class SandboxScopeTests extends BaseTest {

    @AfterEach
    void clear() {
        EraRules.useGame(application.getCurrentGame());
    }

    /** England's league (the world's own) plus a Spanish league of four more clubs, both on 2 points a win. */
    private static League spain(EngineTestWorld world) {
        world.league.setCountryDataId("england");
        League spain = new League();
        spain.setId(world.game.getIdAllocator().nextId());
        spain.setName("Liga");
        spain.setCountryDataId("spain");
        spain.setRules(CompetitionRules.createHistoricalRules());
        List<Club> clubs = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Club c = new Club("Spain " + i);
            c.setId(world.game.getIdAllocator().nextId());
            clubs.add(c);
            world.game.getAllClubs().add(c);
        }
        spain.setLeagueClubs(clubs);
        world.game.getMainAuthority().getLeagues().add(spain);
        return spain;
    }

    /** One round of a four-club league: 0 beats 1, 2 and 3 draw (then rotated by {@code round}). */
    private static void round(EngineTestWorld world, MatchResultRecorder recorder, List<Club> clubs, int round) {
        Club a = clubs.get(round % 4);
        Club b = clubs.get((round + 1) % 4);
        Club c = clubs.get((round + 2) % 4);
        Club d = clubs.get((round + 3) % 4);
        Match win = world.leagueMatch(a, b);
        EngineTestWorld.score(win, 2, 0);
        recorder.record(win);
        Match draw = world.leagueMatch(c, d);
        EngineTestWorld.score(draw, 1, 1);
        recorder.record(draw);
    }

    private static int points(List<Club> clubs) {
        int sum = 0;
        for (Club c : clubs) {
            sum += c.getPoints();
        }
        return sum;
    }

    @Test
    void aSandboxSpainPlaysWithThreePointsAndEnglandKeepsTwo() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        League spain = spain(world);
        WorldOptions.recordWorldMode(world.game, WorldMode.SANDBOX);
        SandboxRules.Picks picks = new SandboxRules.Picks();
        picks.scoped().add(new SandboxScope.Rule(SandboxScope.POINTS_WIN, SandboxScope.Kind.COUNTRY, "spain", 3));
        SandboxRules.seed(world.game, picks);
        assertEquals("league.pointsWin@country:spain=3", world.game.getWorld().get(SandboxScope.SCOPED_KEY));

        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        for (int r = 0; r < 3; r++) {
            round(world, recorder, world.league.getLeagueClubs(), r);
            round(world, recorder, spain.getLeagueClubs(), r);
        }
        // three rounds: three wins and three draws in each league
        assertEquals(3 * 2 + 3 * 2, points(world.league.getLeagueClubs()), "England: 2 a win, 1 each a draw");
        assertEquals(3 * 3 + 3 * 2, points(spain.getLeagueClubs()), "Spain: 3 a win, 1 each a draw");
        for (Club c : spain.getLeagueClubs()) {
            assertEquals(3 * c.getMatchesWon() + c.getMatchesDrawn(), c.getPoints(), c.getName());
        }
        for (Club c : world.league.getLeagueClubs()) {
            assertEquals(2 * c.getMatchesWon() + c.getMatchesDrawn(), c.getPoints(), c.getName());
        }
        assertEquals(3, SandboxScope.rules(world.game, spain).getPointsForWin());
        assertEquals(2, SandboxScope.rules(world.game, world.league).getPointsForWin());
        assertSame(world.league.getRules(), SandboxScope.rules(world.game, world.league), "England: its own rules");
        assertTrue(SandboxRules.labels(world.game).contains("Points for a win: 3 (Country: spain)"),
                SandboxRules.labels(world.game).toString());
    }

    @Test
    void theNarrowestScopeWins() {
        List<SandboxScope.Rule> rows = List.of(
                new SandboxScope.Rule(SandboxScope.POINTS_WIN, SandboxScope.Kind.COUNTRY, "spain", 3),
                new SandboxScope.Rule(SandboxScope.POINTS_WIN, SandboxScope.Kind.WORLD, "ignored", 4),
                new SandboxScope.Rule(SandboxScope.POINTS_WIN, SandboxScope.Kind.BODY, "football-league", 1));
        assertEquals(3, SandboxScope.value(rows, SandboxScope.POINTS_WIN, "spain", null), "country first");
        assertEquals(1, SandboxScope.value(rows, SandboxScope.POINTS_WIN, "england", "football-league"), "then body");
        assertEquals(4, SandboxScope.value(rows, SandboxScope.POINTS_WIN, "scotland", "scottish-league"), "then world");
        assertNull(SandboxScope.value(rows, SandboxScope.POINTS_DRAW, "spain", null), "no row for draws");
        assertNull(rows.get(1).target(), "a world row has no target");
    }

    @Test
    void historicalReadsNoneOfIt() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        League spain = spain(world);
        world.game.getWorld().put(SandboxScope.SCOPED_KEY, "league.pointsWin@country:spain=3");
        world.game.getWorld().put(SandboxScope.LINKS_KEY, "england-fl:1898:2:auto=4");
        assertSame(spain.getRules(), SandboxScope.rules(world.game, spain));
        assertTrue(SandboxScope.rules(world.game).isEmpty());
        List<PyramidSeason.Link> links = List.of(link());
        assertSame(links, SandboxScope.links(world.game, "england-fl", links));
        SandboxRules.seed(world.game, new SandboxRules.Picks()); // not Sandbox: writes nothing
        assertEquals("league.pointsWin@country:spain=3", world.game.getWorld().get(SandboxScope.SCOPED_KEY));
    }

    private static PyramidSeason.Link link() {
        PyramidSeason.Mechanism up = new PyramidSeason.Mechanism("auto", 2, null, "table", null, null, null, List.of(),
                List.of(), List.of(), null, null, "league.automaticPlaces", null, null, null, List.of(), null,
                List.of(), null, null, null, null, null);
        return new PyramidSeason.Link(1898, Integer.MAX_VALUE, 1, 2, List.of(up), List.of(up));
    }

    @Test
    void aLinkRowMovesItsOwnNumberOfClubs() {
        SaveGame game = new SaveGame();
        WorldOptions.recordWorldMode(game, WorldMode.SANDBOX);
        PyramidSeason.Link data = link();
        String key = SandboxScope.linkKey("england-fl", data, "auto");
        assertEquals("england-fl:1898:2:auto", key);
        assertEquals(2, SandboxScope.dataCount(SandboxScope.editable(data).get(0)));

        SandboxRules.Picks picks = new SandboxRules.Picks();
        picks.links().put(key, 4);
        game.setGameStartDate(java.time.LocalDateTime.of(1898, 8, 1, 12, 0));
        SandboxRules.seed(game, picks);
        List<PyramidSeason.Link> played = SandboxScope.links(game, "england-fl", List.of(data));
        assertNotSame(data, played.get(0));
        PyramidSeason.Mechanism up = played.get(0).up().get(0);
        assertEquals(4, up.count());
        assertNull(up.eraKey(), "the era's number no longer overrides the row");
        assertEquals(4, PyramidSeason.count(played.get(0).down().get(0), 1));
        assertEquals(4, SandboxRules.picks(game).links().get(key), "kept in the save");
        assertEquals("Sandbox: england-fl, level 2, automatic places: 4", SandboxRules.tag(game), "the save's tag");
    }
}
