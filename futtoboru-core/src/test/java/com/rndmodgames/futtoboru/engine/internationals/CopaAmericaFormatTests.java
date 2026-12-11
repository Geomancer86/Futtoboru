package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.InstantMatchEngine;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-FMT-COPA (D88): the Copa America 1975-89 with its ten CONMEBOL sides and its real formats as data: home-and-away
 * groups, the holder's bye, two-leg ties decided on points then a play-off or lots, a single-host edition with a third
 * place match, and a final round robin whose table winner is champion.
 */
@Tag("slow")
class CopaAmericaFormatTests extends BaseTest {

    private static final GameData DATA = GameData.load(new GameData.ClasspathSource("gamedata"));
    private static final int[] YEARS = { 1975, 1979, 1983, 1987, 1989 };

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void allTenConmebolSidesAreInTheData() {
        NationalData n = NationalData.of(DATA);
        for (String c : List.of("argentina", "bolivia", "brazil", "chile", "colombia", "ecuador", "paraguay", "peru",
                "uruguay", "venezuela")) {
            assertTrue(n.sides().stream().anyMatch(s -> c.equals(s.country())), c);
        }
    }

    @Test
    void everyEditionHasTenSidesPlaysItsStagesAndEndsWithAChampion() {
        for (int y : YEARS) {
            String id = "copa-america-" + y;
            Tournament.Result r = Tournament.play(DATA, id, 7L);
            assertNotNull(r, id);
            assertEquals(10, r.sides().size(), id + ": " + r.sides());
            assertTrue(r.complete(), id);
            assertNotNull(r.winner(), id + " has a champion");
            assertNotNull(r.runnerUp(), id);
            assertEquals(stagesOf(id), seen(r), id + " plays the stages the data lists, in order");
            assertEquals(NationalData.of(DATA).edition(id).closes(), r.closes(), id + " ends on its closing day");
        }
    }

    @Test
    void homeAndAwayGroupsAndTheHolderByeAndTwoLegTies() {
        List<Tournament.Fixture> f = Tournament.fixtures(DATA, "copa-america-1975");
        assertEquals(18, f.stream().filter(x -> "group".equals(x.stage())).count(), "3 groups of 3, home and away");
        assertTrue(f.stream().anyMatch(x -> "argentina".equals(x.home()) && "venezuela".equals(x.away())));
        assertTrue(f.stream().anyMatch(x -> "venezuela".equals(x.home()) && "argentina".equals(x.away())));
        assertFalse(f.stream().anyMatch(x -> "uruguay".equals(x.home()) || "uruguay".equals(x.away())),
                "the holder plays no group match");
        assertEquals(4, f.stream().filter(x -> "semi-final".equals(x.stage())).count(), "two ties of two legs");
        assertEquals(2, f.stream().filter(x -> "final".equals(x.stage())).count(), "a two-leg final");
        assertTrue(f.stream().anyMatch(x -> "B:uruguay".equals(x.awaySlot()) || "B:uruguay".equals(x.homeSlot())));
        assertTrue(f.get(f.size() - 1).decides(), "the last match is the second leg of the final");
        assertTrue(f.get(f.size() - 1).date().isAfter(f.get(0).date().plusMonths(2)), "spread over months");
        Tournament.Result r = Tournament.play(DATA, "copa-america-1975", 3L);
        assertTrue(r.stage("semi-final").stream().anyMatch(p -> "uruguay".equals(p.home()) || "uruguay".equals(p.away())),
                "the holder enters at the semi-finals");
        assertTrue(TournamentCallUps.spread(r), "its men are held per match day");
    }

    @Test
    void aTwoLegTieGoesOnPointsThenGoalDifferenceThenAPlayOffOrLots() {
        List<String> semi = List.of("points", "goal-difference", "lots");
        List<String> fin = List.of("points", "playoff", "goal-difference", "lots");
        assertEquals("a", Tournament.decideTie(semi, "a", "b", new int[] { 2, 0 }, new int[] { 1, 1 }, null,
                () -> false).winner(), "three points to one");
        assertEquals("b", Tournament.decideTie(semi, "a", "b", new int[] { 1, 0 }, new int[] { 3, 0 }, null,
                () -> true).winner(), "level on points, b on goal difference");
        Tournament.TieOutcome lots = Tournament.decideTie(semi, "a", "b", new int[] { 1, 0 }, new int[] { 1, 0 }, null,
                () -> true);
        assertTrue(lots.lots());
        assertEquals("a", lots.winner());
        Tournament.TieOutcome playoff = Tournament.decideTie(fin, "a", "b", new int[] { 1, 0 }, new int[] { 2, 0 },
                () -> "a", () -> false);
        assertTrue(playoff.playoff(), "level on points: the play-off decides before goal difference");
        assertEquals("a", playoff.winner());
        assertEquals("b", Tournament.decideTie(fin, "a", "b", new int[] { 1, 0 }, new int[] { 2, 0 }, () -> null,
                () -> false).winner(), "a drawn play-off: goal difference");
    }

    @Test
    void theSingleHostEditionAndTheFinalRoundRobin() {
        List<Tournament.Fixture> f87 = Tournament.fixtures(DATA, "copa-america-1987");
        assertEquals(9, f87.stream().filter(x -> "group".equals(x.stage())).count(), "3 groups of 3, once");
        assertEquals(1, f87.stream().filter(x -> "third-place".equals(x.stage())).count());
        assertEquals(LocalDate.of(1987, 7, 12), f87.get(f87.size() - 1).date());
        assertTrue(f87.stream().filter(x -> "group".equals(x.stage())).allMatch(x -> x.venue().equals(f87.get(0).venue())),
                "every match at the host's ground");
        List<Tournament.Fixture> f89 = Tournament.fixtures(DATA, "copa-america-1989");
        assertEquals(20, f89.stream().filter(x -> "group".equals(x.stage())).count(), "2 groups of 5, once");
        assertEquals(6, f89.stream().filter(x -> "group2".equals(x.stage())).count(), "a final round robin of four");
        assertFalse(f89.stream().anyMatch(x -> "final".equals(x.stage())));
        assertEquals(LocalDate.of(1989, 7, 16), f89.get(f89.size() - 1).date());
        Tournament.Result r = Tournament.play(DATA, "copa-america-1989", 11L);
        assertEquals(r.tables().get("A").get(0).country(), r.winner(), "the final round's table winner is champion");
    }

    @Test
    void anAiOnlyCareerPlaysEachEditionToTheEnd() {
        for (int y : YEARS) {
            String id = "copa-america-" + y;
            SaveGame game = new SaveGame();
            game.setSeed(21L);
            RandomSource root = RandomSource.seeded(21L);
            NationalData.Edition e = NationalData.of(DATA).edition(id);
            for (LocalDate d = e.opens().minusDays(1); !d.isAfter(e.closes().plusDays(1)); d = d.plusDays(1)) {
                TournamentPlay.daily(game, d.atStartOfDay(), root, DATA, c -> false);
            }
            TournamentState st = TournamentState.find(game, id);
            assertNotNull(st, id);
            Tournament.Result cup = Tournament.fromState(DATA, id, st, 21L);
            assertTrue(cup.complete(), id + " ran to the end: " + cup.matches().size() + " of " + cup.schedule().size());
            assertNotNull(cup.winner(), id);
            assertEquals(10, cup.sides().size(), id);
        }
    }

    @Test
    void argentinaManagedByThePlayerPlaysItsMatchesOnItsMatchDays() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        GameData data = DatabaseLoader.getInstance().getGameData();
        for (int y : new int[] { 1975, 1987 }) {
            String id = "copa-america-" + y;
            NationalData.Edition e = NationalData.of(data).edition(id);
            NationalJob.appoint(game, "argentina", e.opens().minusDays(30), true, null);
            RandomSource root = RandomSource.seeded(5L + y);
            int mine = 0;
            for (LocalDate d = e.opens().minusDays(1); !d.isAfter(e.closes().plusDays(1)); d = d.plusDays(1)) {
                TournamentPlay.daily(game, d.atStartOfDay(), root, data, "argentina"::equals);
                CallUps.Fixture f;
                while ((f = TournamentPlay.nextFor(game, d, "argentina")) != null) {
                    assertNotNull(NationalMatchDay.play(game, root, null, f, new InstantMatchEngine()), f.id());
                    mine++;
                }
                TournamentPlay.daily(game, d.atStartOfDay(), root, data, "argentina"::equals);
            }
            Tournament.Result cup = Tournament.fromState(data, id, TournamentState.find(game, id),
                    game.getSeed() == null ? 0L : game.getSeed());
            assertTrue(mine >= 2, id + ": the player played Argentina's matches (" + mine + ")");
            assertTrue(cup.complete(), id + " ran to the end: " + cup.matches().size() + " of " + cup.schedule().size());
            assertNotNull(cup.winner(), id);
        }
    }

    private static List<String> seen(Tournament.Result r) {
        List<String> seen = new ArrayList<>();
        r.schedule().forEach(f -> {
            if (!seen.contains(f.stage())) {
                seen.add(f.stage());
            }
        });
        return seen;
    }

    private static List<String> stagesOf(String id) {
        NationalData.Block b = NationalData.of(DATA).competition(id).format().get(0);
        List<String> stages = new ArrayList<>();
        for (var s = b.fields().get("stages").child; s != null; s = s.next) {
            stages.add(s.asString());
        }
        return stages;
    }
}
