package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * NAT-11 (D88): editions beyond the sourced files are generated from the competition records' {@code format} and
 * {@code entry} data: qualifiers the year before, then the finals; a sourced file always wins; a fictional body's
 * tournament generates from data alone.
 */
@Tag("long") // FIX-RED-1214: over the fast tier's budget (Jenkins #583)
class TournamentGenTests extends BaseTest {

    private static final String QUALIFYING = "world-cup-1970-qualifying";

    private static GameData data() {
        return GameData.load(new GameData.ClasspathSource("gamedata"));
    }

    private static List<String> ids(List<Tournament.Fixture> fixtures) {
        return fixtures.stream().map(Tournament.Fixture::id).toList();
    }

    @Test
    void the1970QualifyingIsIn1969AndTheFinalsIn1970() {
        GameData data = data();
        List<Tournament.Fixture> q = Tournament.fixtures(data, QUALIFYING);
        List<Tournament.Fixture> f = Tournament.fixtures(data, "world-cup-1970");
        assertFalse(q.isEmpty(), "contenders beyond the slots play a qualifying");
        assertTrue(q.stream().allMatch(x -> x.date().getYear() == 1969), "qualifiers in 1969");
        assertTrue(f.stream().allMatch(x -> x.date().getYear() == 1970), "finals in 1970");
        assertEquals(LocalDate.of(1970, 5, 31), f.get(0).date(), "the sourced opening day of the 1970 edition");
        assertEquals("mexico", f.get(0).home(), "the sourced host opens the finals");
        assertEquals(LocalDate.of(1970, 6, 21), f.get(f.size() - 1).date(), "and the final closes it");
        Set<String> sides = new HashSet<>();
        f.stream().filter(x -> "group".equals(x.stage())).forEach(x -> {
            sides.add(x.home());
            sides.add(x.away());
        });
        assertEquals(16, sides.size(), "16 finalists, 4 groups of 4");
        assertEquals(24, f.stream().filter(x -> "group".equals(x.stage())).count());
        assertTrue(sides.contains("england"), "the holders are a direct entry");
        assertEquals(7, f.stream().filter(x -> x.stage().endsWith("final")).count(), "4 quarter-finals, 2 semi-finals, the final");
        assertEquals(ids(q), ids(Tournament.fixtures(data(), QUALIFYING)), "a draw is a pure function of the data");
        assertEquals(ids(f), ids(Tournament.fixtures(data(), "world-cup-1970")));
        assertTrue(Tournament.competitions(data).contains(QUALIFYING));
    }

    @Test
    void aCareerPlaysTheQualifiersThenTheFinalsAsStates() {
        GameData data = data();
        SaveGame game = new SaveGame();
        game.setSeed(11L);
        RandomSource root = RandomSource.seeded(11L);
        LocalDate day = LocalDate.of(1969, 1, 1);
        int qualifiers = 0;
        while (day.isBefore(LocalDate.of(1970, 7, 2))) {
            List<TournamentState.Match> played = TournamentPlay.daily(game, day.atStartOfDay(), root, data, c -> false);
            for (TournamentState.Match m : played) {
                if (m.fixtureId().startsWith(QUALIFYING)) {
                    assertEquals(1969, day.getYear());
                    qualifiers++;
                }
            }
            day = day.plusDays(1);
        }
        TournamentState q = TournamentState.find(game, QUALIFYING);
        TournamentState f = TournamentState.find(game, "world-cup-1970");
        assertNotNull(q);
        assertNotNull(f);
        assertEquals(qualifiers, q.getPlayed().size());
        assertEquals(Tournament.fixtures(data, QUALIFYING).size(), q.getPlayed().size());
        Tournament.Result cup = Tournament.fromState(data, "world-cup-1970", f, 11L);
        assertTrue(cup.complete(), "the finals ran to the final: " + cup.matches().size() + " of " + cup.schedule().size() + " " + cup.schedule().stream().filter(x -> cup.played(x.id()) == null).toList());
        assertNotNull(cup.winner());
        assertTrue(Tournament.fromState(data, QUALIFYING, q, 11L).roundRobin(), "no finals squad, no cup screen");
        // the same seed, the same cup
        SaveGame again = new SaveGame();
        again.setSeed(11L);
        RandomSource root2 = RandomSource.seeded(11L);
        day = LocalDate.of(1969, 1, 1);
        while (day.isBefore(LocalDate.of(1970, 7, 2))) {
            TournamentPlay.daily(again, day.atStartOfDay(), root2, data, c -> false);
            day = day.plusDays(1);
        }
        assertEquals(cup.winner(), Tournament.fromState(data, "world-cup-1970",
                TournamentState.find(again, "world-cup-1970"), 11L).winner());
    }

    @Test
    void theSourced1966EditionIsUntouchedAndLaterRoundRobinsAreGenerated() {
        GameData data = data();
        assertEquals(Tournament.sourced(data, "world-cup-1966").size(), Tournament.fixtures(data, "world-cup-1966").size());
        assertEquals(ids(Tournament.sourced(data, "world-cup-1966")), ids(Tournament.fixtures(data, "world-cup-1966")));
        assertNull(TournamentGen.meta(data, "world-cup-1966"), "a sourced edition is never generated");
        List<Tournament.Fixture> sourced = Tournament.fixtures(data, "british-home-championship");
        assertEquals(6, sourced.size());
        assertTrue(sourced.stream().allMatch(x -> x.date().isBefore(LocalDate.of(1966, 9, 1))), "1965-66 stays the file");
        List<Tournament.Fixture> hc = Tournament.fixtures(data, "british-home-championship-1966");
        assertEquals(6, hc.size(), "four sides, each plays three");
        assertEquals(LocalDate.of(1966, 10, 2), hc.get(0).date());
        Set<String> sides = new HashSet<>();
        hc.forEach(x -> {
            sides.add(x.home());
            sides.add(x.away());
        });
        assertEquals(Set.of("england", "scotland", "wales", "ireland"), sides);
        Tournament.Result r = Tournament.fromState(data, "british-home-championship-1966", null, 3L);
        assertTrue(r.roundRobin());
        assertFalse(r.qualifying());
    }

    @Test
    void aFictionalBodysTournamentGeneratesFromDataOnly() {
        String record = "{\"id\": \"fictional-trophy-2040\", \"name\": \"Fictional Trophy 2040\", \"kind\": \"tournament\","
                + " \"from\": 2040, \"until\": 2040, \"sides\": 8, \"groups\": 2, \"confidence\": \"placeholder\","
                + " \"sources\": [\"https://example.org/fictional\"],"
                + " \"format\": [{\"from\": \"2040-01-01\", \"sides\": 8, \"groups\": 2, \"stages\": [\"group\", \"semi-final\", \"final\"],"
                + " \"editionsFrom\": 2040, \"editionsUntil\": 2040, \"open\": \"07-01\", \"qualifyingOpen\": \"02-01\","
                + " \"qualifyingGroupSize\": 4, \"sources\": [\"https://example.org/fictional\"]}],"
                + " \"entry\": [{\"from\": \"2000-01-01\", \"hostQualifies\": true,"
                + " \"slots\": [{\"body\": \"world\", \"count\": 8, \"teams\": [\"england\"]}],"
                + " \"sources\": [\"https://example.org/fictional\"]}]}";
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                if (path.equals("core/internationals/competitions.json")) {
                    return text.replaceFirst("\\]\\s*$", "," + record + "]");
                }
                return text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
        List<Tournament.Fixture> f = Tournament.fixtures(data, "fictional-trophy-2040");
        assertFalse(f.isEmpty());
        assertTrue(f.stream().allMatch(x -> x.date().getYear() == 2040));
        assertEquals(12, f.stream().filter(x -> "group".equals(x.stage())).count(), "two groups of four");
        assertEquals(1, f.stream().filter(x -> "final".equals(x.stage())).count());
        assertEquals(2, f.stream().filter(x -> "semi-final".equals(x.stage())).count());
        Set<String> sides = new HashSet<>();
        f.stream().filter(x -> "group".equals(x.stage())).forEach(x -> {
            sides.add(x.home());
            sides.add(x.away());
        });
        assertEquals(8, sides.size());
        assertTrue(sides.contains("england"));
        assertTrue(sides.contains(f.get(0).home()), "the seeded host opens");
        assertFalse(Tournament.fixtures(data, "fictional-trophy-2040-qualifying").isEmpty(), "contenders beyond 8 qualify");
        Tournament.Result r = Tournament.play(data, "fictional-trophy-2040", 4L);
        assertNotNull(r.winner());
        assertEquals(ids(f), ids(Tournament.fixtures(data, "fictional-trophy-2040")));
    }
}
