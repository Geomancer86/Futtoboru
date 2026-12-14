package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * NAT-11b (D88): a generated finals field is decided by its qualifying: the qualifiers, the hosts and the holders play
 * the finals, the draw is made on its dated day from the career's seed, and a save mid-qualifiers continues.
 */
@Tag("long") // FIX-RED-1214: over the fast tier's budget (Jenkins #583)
class TournamentDrawTests extends BaseTest {

    private static final String QUALIFYING = "world-cup-1970-qualifying";
    private static final String FINALS = "world-cup-1970";

    private static GameData data() {
        return GameData.load(new GameData.ClasspathSource("gamedata"));
    }

    private static void play(SaveGame game, GameData data, LocalDate from, LocalDate to) {
        RandomSource root = RandomSource.seeded(game.getSeed());
        for (LocalDate d = from; d.isBefore(to); d = d.plusDays(1)) {
            game.setGameDate(d.atStartOfDay());
            TournamentPlay.daily(game, d.atStartOfDay(), root, data, c -> false);
        }
    }

    private static SaveGame career(long seed) {
        SaveGame game = new SaveGame();
        game.setSeed(seed);
        return game;
    }

    private static Set<String> sides(List<Tournament.Fixture> fixtures) {
        Set<String> out = new HashSet<>();
        for (Tournament.Fixture f : fixtures) {
            if ("group".equals(f.stage())) {
                out.add(f.home());
                out.add(f.away());
            }
        }
        return out;
    }

    @Test
    void theQualifiersDecideTheFinalsField() {
        GameData data = data();
        SaveGame game = career(11L);
        LocalDate draw = TournamentGen.drawDay(data, FINALS);
        assertNotNull(draw);
        play(game, data, LocalDate.of(1969, 1, 1), draw.minusDays(1));
        assertNull(TournamentState.find(game, FINALS), "nothing is drawn while the qualifiers are on");
        assertTrue(Tournament.all(game).stream().noneMatch(r -> FINALS.equals(r.competition())), "and no field is shown");
        play(game, data, draw.minusDays(1), LocalDate.of(1970, 5, 31));
        TournamentState finals = TournamentState.find(game, FINALS);
        assertNotNull(finals, "drawn on the draw day");
        Tournament.Result q = Tournament.fromState(data, QUALIFYING, TournamentState.find(game, QUALIFYING), 11L);
        assertTrue(q.complete(), "the qualifiers ended before the draw");
        Set<String> in = sides(Tournament.fixtures(data, FINALS, finals, 11L));
        assertEquals(16, in.size());
        assertTrue(finals.getField().containsAll(in));
        assertTrue(in.contains("england"), "the holders");
        Set<String> winners = new java.util.HashSet<>();
        for (var g : q.tables().entrySet()) {
            List<Tournament.Row> rows = g.getValue();
            String winner = rows.get(0).country();
            winners.add(winner);
            assertTrue(in.contains(winner), g.getKey() + " winner " + winner + " plays the finals " + in);
            for (Tournament.Row r : rows.subList(1, rows.size())) {
                assertFalse(in.contains(r.country()) && !"england".equals(r.country()) && !"mexico".equals(r.country()),
                        g.getKey() + ": " + r.country() + " is not a winner, so it does not play the finals");
            }
        }
        // NAT-11c: the printed zones: 8 European winners (+ England), 3 South American, one each from the others
        assertEquals(7, winners.stream().filter(w -> q.tables().keySet().stream()
                .anyMatch(k -> k.startsWith("uefa-") && q.tables().get(k).get(0).country().equals(w))).count());
        assertTrue(in.containsAll(List.of("mexico", "england", "bulgaria", "el-salvador", "morocco", "israel")),
                "hosts, holders and the sides alone in their printed group or zone");
        assertTrue(q.tables().keySet().stream().filter(k -> k.startsWith("conmebol-")).count() == 3,
                "three played South American groups (NAT-FMT-COPA: Paraguay, Colombia and Venezuela are modelled, "
                        + "so Brazil's group is played)");
    }

    @Test
    void aSaveMidQualifiersLoadsAndDrawsTheSameField() {
        GameData data = data();
        SaveGame game = career(21L);
        play(game, data, LocalDate.of(1969, 1, 1), LocalDate.of(1969, 6, 1));
        String text = SaveCodec.encode(game, "NAT-11b", LocalDateTime.of(2026, 12, 9, 12, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame again = loaded.getGame();
        assertEquals(TournamentState.find(game, QUALIFYING).getPlayed().size(),
                TournamentState.find(again, QUALIFYING).getPlayed().size());
        LocalDate to = LocalDate.of(1970, 5, 31);
        play(game, data, LocalDate.of(1969, 6, 1), to);
        play(again, data, LocalDate.of(1969, 6, 1), to);
        assertNotNull(TournamentState.find(again, FINALS).getField());
        assertEquals(TournamentState.find(game, FINALS).getField(), TournamentState.find(again, FINALS).getField());
        // the drawn field is in the save too: reload after the draw, the finals fixtures are the same
        SaveGame third = SaveCodec.decode(SaveCodec.encode(again, "NAT-11b", LocalDateTime.of(2026, 12, 9, 12, 0))).getGame();
        assertEquals(Tournament.fixtures(data, FINALS, TournamentState.find(game, FINALS), 21L),
                Tournament.fixtures(data, FINALS, TournamentState.find(third, FINALS), 21L));
    }

    @Test
    void theDrawIsSeededByTheCareerAndDeterministic() {
        GameData data = data();
        List<String> field = TournamentGen.field(data, FINALS, null, 0L);
        List<Tournament.Fixture> a = TournamentGen.fixtures(data, FINALS, field, 5L);
        List<Tournament.Fixture> again = TournamentGen.fixtures(data, FINALS, field, 5L);
        List<Tournament.Fixture> b = TournamentGen.fixtures(data, FINALS, field, 6L);
        assertFalse(a.isEmpty());
        assertEquals(a, again, "same seed, same draw");
        assertNotEquals(a.stream().map(Tournament.Fixture::id).toList(), b.stream().map(Tournament.Fixture::id).toList(),
                "another seed, another draw");
        assertEquals(sides(a), sides(b), "the same field");
    }
}
