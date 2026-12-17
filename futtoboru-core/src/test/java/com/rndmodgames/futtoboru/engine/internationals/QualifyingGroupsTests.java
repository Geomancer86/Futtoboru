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
    private static final String CHILE = "world-cup-1966-qualifying-conmebol-2";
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
            SaveGame game = career(seed, LocalDate.of(1965, 8, 21), LocalDate.of(1965, 12, 31));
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
            SaveGame game = career(seed, LocalDate.of(1965, 8, 21), LocalDate.of(1965, 12, 31));
            TournamentState place = TournamentState.find(game, FINALS);
            if (place == null || !place.getPlaces().contains("italy")) {
                continue;
            }
            assertEquals(0, place.getPlayed().size());
            TournamentState loaded = TournamentState.find(SaveCodec.decode(SaveCodec.encode(game, "NAT66C-01", java.time.LocalDateTime.of(2026, 12, 17, 12, 0))).getGame(), FINALS);
            assertEquals(place.getPlaces(), loaded.getPlaces(), "the place is in the save");
            RandomSource root = RandomSource.seeded(seed);
            for (LocalDate d = LocalDate.of(1965, 12, 31); d.isBefore(LocalDate.of(1966, 8, 1)); d = d.plusDays(1)) {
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
            SaveGame game = career(seed, LocalDate.of(1965, 7, 20), LocalDate.of(1965, 10, 14));
            Tournament.Result r = of(game, group);
            assertTrue(r.complete());
            assertTrue(r.matches().size() == 6 || r.matches().size() == 7, "a play-off at most");
            String winner = RoundRobinTable.of(r, LocalDate.of(1965, 10, 14)).champions().get(0);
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
            assertTrue(QualifyingGroups.decidesByPlayOff(DATA, r.str("id")), r.str("id") + ": level leaders play off");
            LocalDate playOff = LocalDate.parse(r.str("playOffDate"));
            assertTrue(playOff.isAfter(group.closes()) && playOff.isBefore(LocalDate.of(1966, 7, 11)), r.str("id"));
            assertEquals(1, sides.stream().filter(finalists::contains).count(), r.str("id") + ": one finalist");
        }
        assertEquals(12, groups);
    }

    /** Chile's group as it really ended: Chile and Ecuador on five points, Chile far ahead on goals. */
    private static SaveGame level(int lastHome) {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDate.of(1965, 8, 23).atStartOfDay());
        game.setSeed(3L);
        TournamentState state = TournamentState.ensure(game, CHILE, false);
        QualifyingGroups.history(DATA, CHILE, state, LocalDate.of(1965, 8, 22));
        Tournament.Fixture last = Tournament.fixtures(DATA, CHILE).get(5);
        state.getPlayed().add(new TournamentState.Match(last.id(), last.home(), last.away(), lastHome, 1, lastHome, 1,
                false, false, false, lastHome > 1 ? last.home() : last.away(), TournamentPlay.STRENGTH));
        return game;
    }

    @Test
    void leadersLevelOnPointsMeetOnceMoreAndTheWinnerGoesToTheFinals() {
        assertEquals(6, of(level(0), CHILE).schedule().size(), "Ecuador first alone: no play-off");
        Set<String> winners = new HashSet<>();
        for (long seed = 1; seed <= 60 && winners.size() < 2; seed++) {
            SaveGame game = level(3);
            game.setSeed(seed);
            Tournament.Result before = of(game, CHILE);
            assertFalse(before.complete(), "goal average settles nothing");
            Tournament.Fixture playOff = before.schedule().get(6);
            assertEquals(LocalDate.of(1965, 10, 12), playOff.date());
            assertEquals(Set.of("chile", "ecuador"), Set.of(playOff.home(), playOff.away()));
            assertTrue(playOff.neutral() && playOff.decides());
            RandomSource root = RandomSource.seeded(seed);
            for (LocalDate d = LocalDate.of(1965, 8, 23); d.isBefore(LocalDate.of(1965, 10, 14)); d = d.plusDays(1)) {
                TournamentPlay.daily(game, d.atStartOfDay(), root, DATA, c -> false);
                if (d.isBefore(playOff.date())) {
                    assertEquals(6, of(game, CHILE).matches().size(), "not before its day");
                    assertTrue(of(game, FINALS).sides().contains("chile") && !of(game, FINALS).sides().contains("ecuador"));
                }
            }
            Tournament.Result after = of(game, CHILE);
            assertTrue(after.complete());
            String winner = after.played(playOff.id()).winner();
            RoundRobinTable table = RoundRobinTable.of(after, LocalDate.of(1965, 10, 14));
            assertEquals(java.util.List.of(winner), table.champions());
            assertEquals(winner, after.winner());
            assertEquals(5, table.lines().get(0).row().points(), "the play-off gives no points");
            assertEquals(4, table.lines().get(0).row().played());
            assertEquals(5, table.lines().get(1).row().points());
            assertEquals("ecuador".equals(winner), of(game, FINALS).sides().contains("ecuador"));
            assertEquals("chile".equals(winner), of(game, FINALS).sides().contains("chile"));
            winners.add(winner);
        }
        assertEquals(Set.of("chile", "ecuador"), winners);
    }

    @Test
    void walesAndNorthernIrelandHaveTheirQualifiersOnTheCalendar() {
        for (String country : new String[] { "wales", "ireland" }) {
            assertEquals(6, CallUps.from(DATA).stream().filter(f -> f.competition().startsWith("world-cup-1966-qualifying"))
                    .filter(f -> country.equals(f.home()) || country.equals(f.away())).count(), country);
        }
    }

    @Test
    void thePlayOffIsAnInternationalLikeAnyOther() {
        SaveGame game = level(3);
        java.util.function.Predicate<CallUps.Fixture> playOff = f -> f.date().equals(LocalDate.of(1965, 10, 12))
                && f.home().equals("chile") && f.away().equals("ecuador");
        assertTrue(CallUps.current().stream().noneMatch(playOff), "only this career has it");
        CallUps.Fixture f = CallUps.withAi(game, LocalDate.of(1965, 9, 20), CallUps.current()).stream().filter(playOff)
                .findFirst().orElseThrow();
        assertTrue(TournamentPlay.neutral(game, f) && TournamentPlay.knockout(game, f));
        assertTrue(CallUps.withAi(game, LocalDate.of(1965, 10, 13), CallUps.current()).stream().noneMatch(playOff));
        assertTrue(CallUps.withAi(level(0), LocalDate.of(1965, 9, 20), CallUps.current()).stream().noneMatch(playOff));
    }

    @Test
    void aCareerBegunAfterTheGroupKeepsTheFinalsAsSourced() {
        SaveGame game = career(5L, LocalDate.of(1966, 1, 1), LocalDate.of(1966, 7, 13));
        assertNull(TournamentState.find(game, GROUP));
        assertTrue(of(game, FINALS).sides().contains("italy"));
        assertFalse(of(game, FINALS).sides().contains("scotland"));
    }
}
