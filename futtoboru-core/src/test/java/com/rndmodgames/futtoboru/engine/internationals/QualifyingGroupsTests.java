package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** NAT66C-01: a sourced qualifying group plays with a table, opens on its real past and sends its winner to the finals. */
@Tag("slow") // plays 40 autumns day by day
class QualifyingGroupsTests extends BaseTest {

    private static final String GROUP = "world-cup-1966-qualifying-uefa-8";
    private static final String FINALS = "world-cup-1966";
    private static GameData DATA = GameData.loadDefault();

    private static SaveGame career(long seed, LocalDate from, LocalDate until) {
        SaveGame game = new SaveGame();
        game.setGameDate(from.atStartOfDay());
        game.setSeed(seed);
        RandomSource root = RandomSource.seeded(seed);
        for (LocalDate d = from; d.isBefore(until); d = d.plusDays(1)) {
            TournamentPlay.daily(game, d.atStartOfDay(), root, DATA, c -> false);
        }
        return game;
    }

    private static Tournament.Result of(SaveGame game, String id) {
        return Tournament.fromState(DATA, id, TournamentState.find(game, id), game.getSeed());
    }

    @Test
    void matchesBeforeTheCareerStandAtTheirRealScoreAndTheRestArePlayed() {
        SaveGame game = career(5L, LocalDate.of(1965, 8, 21), LocalDate.of(1965, 8, 23));
        Tournament.Result group = of(game, GROUP);
        assertEquals(6, group.matches().size(), "the six matches of October 1964 to June 1965");
        assertTrue(TournamentState.find(game, GROUP).getPlayed().stream()
                .allMatch(m -> QualifyingGroups.HISTORY.equals(m.engine())));
        RoundRobinTable table = RoundRobinTable.of(group, LocalDate.of(1965, 8, 23));
        assertEquals(4, table.lines().size());
        assertEquals("italy", table.lines().get(0).row().country(), "Italy and Scotland on 5 points, Italy on goal average");
        assertEquals(5, table.lines().get(0).row().points());
        assertEquals("scotland", table.lines().get(1).row().country());
        assertEquals(5, table.lines().get(1).row().points());

        SaveGame january = career(5L, LocalDate.of(1965, 1, 1), LocalDate.of(1965, 8, 23));
        long past = TournamentState.find(january, GROUP).getPlayed().stream()
                .filter(m -> QualifyingGroups.HISTORY.equals(m.engine())).count();
        assertEquals(2, past, "a January career plays the spring matches itself");
        assertEquals(6, of(january, GROUP).matches().size());
    }

    @Test
    void theCareersGroupWinnerTakesThePlaceInTheFinals() {
        Set<String> winners = new HashSet<>();
        for (long seed = 1; seed <= 40 && !(winners.contains("scotland") && winners.contains("italy")); seed++) {
            SaveGame game = career(seed, LocalDate.of(1965, 8, 21), LocalDate.of(1965, 12, 9));
            assertTrue(of(game, GROUP).complete());
            String winner = RoundRobinTable.of(of(game, GROUP), LocalDate.of(1966, 1, 1)).champions().get(0);
            if (!winners.add(winner)) {
                continue;
            }
            Tournament.Result cup = of(game, FINALS);
            assertEquals(16, cup.sides().size());
            assertTrue(cup.sides().contains(winner), winner);
            assertEquals("italy".equals(winner), cup.sides().contains("italy"));
            if ("italy".equals(winner)) {
                TournamentState finals = TournamentState.find(game, FINALS); // Chile's group ends later: its place may move
                assertTrue(finals == null || !finals.getPlaces().contains("italy"), "Italy keeps its place");
            }
        }
        assertTrue(winners.contains("scotland") && winners.contains("italy"), winners.toString());
    }

    @Test
    void theFinalsArePlayedToTheEndWithTheNewSide() {
        for (long seed = 1; seed <= 40; seed++) {
            SaveGame game = career(seed, LocalDate.of(1965, 8, 21), LocalDate.of(1965, 12, 9));
            TournamentState place = TournamentState.find(game, FINALS);
            if (place == null || !place.getPlaces().contains("italy")) {
                continue;
            }
            assertEquals(0, place.getPlayed().size());
            TournamentState loaded = TournamentState.find(SaveCodec.decode(SaveCodec.encode(game, "NAT66C-01", java.time.LocalDateTime.of(2026, 12, 17, 12, 0))).getGame(), FINALS);
            assertEquals(place.getPlaces(), loaded.getPlaces(), "the place is in the save");
            RandomSource root = RandomSource.seeded(seed);
            for (LocalDate d = LocalDate.of(1965, 12, 9); d.isBefore(LocalDate.of(1966, 8, 1)); d = d.plusDays(1)) {
                TournamentPlay.daily(game, d.atStartOfDay(), root, DATA, c -> false);
            }
            Tournament.Result cup = of(game, FINALS);
            assertTrue(cup.complete());
            assertNotNull(cup.winner());
            assertNotEquals("italy", cup.winner());
            assertEquals(new HashSet<>(place.getPlaces()).size(), place.getPlaces().size(), "each place settled once");
            assertTrue(cup.matches().stream().noneMatch(m -> m.home().equals("italy") || m.away().equals("italy")));
            return;
        }
        throw new AssertionError("no seed sent another side");
    }

    @Test
    void argentinaMustWinItsGroupToGoToTheFinals() {
        String group = "world-cup-1966-qualifying-conmebol";
        Set<Boolean> went = new HashSet<>();
        for (long seed = 1; seed <= 60 && went.size() < 2; seed++) {
            SaveGame game = career(seed, LocalDate.of(1965, 7, 20), LocalDate.of(1965, 8, 31));
            Tournament.Result r = of(game, group);
            assertTrue(r.complete());
            assertEquals(6, r.matches().size());
            String winner = RoundRobinTable.of(r, LocalDate.of(1965, 9, 1)).champions().get(0);
            assertEquals("argentina".equals(winner), of(game, FINALS).sides().contains("argentina"));
            assertTrue(of(game, FINALS).sides().contains(winner), winner);
            went.add("argentina".equals(winner));
        }
        assertEquals(2, went.size(), "some careers send Argentina, some do not");
    }

    @Test
    void everyQualifyingGroupOfTheDataNamesItsWinnersPlaceInTheFinals() {
        Set<String> finalists = new HashSet<>(Tournament.fromState(DATA, FINALS, null, 1L).sides());
        int groups = 0;
        for (com.rndmodgames.futtoboru.system.data.DataRecord r : DATA.records("international_competition", null)) {
            if (r.str("qualifiesFor") == null) {
                continue;
            }
            groups++;
            Tournament.Result group = Tournament.fromState(DATA, r.str("id"), null, 1L);
            Set<String> sides = new HashSet<>();
            group.schedule().forEach(f -> sides.add(f.home()));
            assertEquals(sides.size() * (sides.size() - 1), group.schedule().size(), r.str("id") + ": home and away");
            assertTrue(sides.contains(r.str("qualifiesAs")) && finalists.contains(r.str("qualifiesAs")), r.str("id"));
            assertEquals(1, sides.stream().filter(finalists::contains).count(), r.str("id") + ": one finalist");
        }
        assertEquals(4, groups);
    }

    @Test
    void aCareerBegunAfterTheGroupKeepsTheFinalsAsSourced() {
        SaveGame game = career(5L, LocalDate.of(1966, 1, 1), LocalDate.of(1966, 7, 13));
        assertNull(TournamentState.find(game, GROUP));
        assertTrue(of(game, FINALS).sides().contains("italy"));
        assertFalse(of(game, FINALS).sides().contains("scotland"));
    }
}
