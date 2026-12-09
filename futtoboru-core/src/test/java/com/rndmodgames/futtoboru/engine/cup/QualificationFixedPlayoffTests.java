package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;

/** ARG67-12: the {@code FIXED} and {@code PLAYOFF} qualification edges. */
class QualificationFixedPlayoffTests {

    /** a world whose play-off matches come from a seeded generator (club ids 1..n, a table 1,2,3,4,5 top first) */
    private static final class World implements Qualification.Outcomes {
        private final long seed;
        private final int[][] script; // per stage: {home, away} goals, or null: seeded

        World(long seed, int[][] script) {
            this.seed = seed;
            this.script = script;
        }

        @Override
        public Long holder(String competition, LocalDate by) {
            return null;
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return List.of();
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            return "lg".equals(competition) ? List.of(1L, 2L, 3L, 4L, 5L) : List.of();
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return Set.of();
        }

        @Override
        public Long club(String dataId) {
            return dataId.startsWith("c") ? Long.parseLong(dataId.substring(1)) : null;
        }

        @Override
        public String town(Long club) {
            return null;
        }

        @Override
        public int[] playOffGoals(Long home, Long away, int stage) {
            if (script != null) {
                return script[stage] != null ? script[stage] : new int[] { 0, 0 };
            }
            Random r = new Random(seed * 31 + stage * 7 + home * 13 + away);
            return new int[] { r.nextInt(3), r.nextInt(3) };
        }

        @Override
        public int goalsFor(Long club, LocalDate by) {
            return club == 2L ? 9 : 4;
        }
    }

    private static List<Long> run(String edges, Qualification.Outcomes w) {
        Qualification.Rule r = Qualification.parse(new JsonReader().parse(
                "{\"to\": \"t\", \"from\": \"1967\", \"edges\": [" + edges + "]}"));
        return Qualification.resolve(r, w, 1970, c -> true, 0).clubs();
    }

    private static String playoff(String rule, String venue) {
        return "{\"source\": \"PLAYOFF\", \"clubs\": [\"c1\", \"c2\"], \"tieRule\": \"" + rule + "\""
                + (venue != null ? ", \"venue\": \"" + venue + "\"" : "") + "}";
    }

    @Test
    void fixedPlaceResolvesFromNamedClubsAndFromALeagueRule() {
        assertEquals(List.of(7L, 8L), run("{\"source\": \"FIXED\", \"clubs\": [\"c7\", \"c8\"]}", new World(1, null)));
        assertEquals(List.of(3L, 1L), run("{\"source\": \"FIXED\", \"competition\": \"lg\", \"places\": [3, 1]}",
                new World(1, null)));
    }

    @Test
    void playoffTieRulesDecideALevelMatch() {
        int[] none = null;
        // played result decides, whatever the tie rule
        assertEquals(List.of(2L), run(playoff("PENALTIES", null), new World(1, new int[][] { { 0, 1 }, none, none, none })));
        // extra time decides
        assertEquals(List.of(2L), run(playoff("EXTRA_TIME", null),
                new World(1, new int[][] { { 1, 1 }, { 0, 1 }, none, { 5, 0 } })));
        // extra time level: the shoot-out
        assertEquals(List.of(2L), run(playoff("EXTRA_TIME", null),
                new World(1, new int[][] { { 1, 1 }, { 0, 0 }, none, { 3, 4 } })));
        // replay at the second club's ground: stage 2 is {home = c2, away = c1}; c1 wins it 0-... i.e. home goals 0
        assertEquals(List.of(2L), run(playoff("REPLAY", "home"),
                new World(1, new int[][] { { 2, 2 }, none, { 1, 0 }, { 0, 0 } })));
        // replay on a neutral ground keeps the first-named entrant first
        assertEquals(List.of(1L), run(playoff("REPLAY", "neutral"),
                new World(1, new int[][] { { 2, 2 }, none, { 1, 0 }, { 0, 0 } })));
        // penalties straight away
        assertEquals(List.of(2L), run(playoff("PENALTIES", null),
                new World(1, new int[][] { { 0, 0 }, { 9, 0 }, { 9, 0 }, { 2, 3 } })));
        // goals-for: the greater goals scored in the table wins (c2: 9 against 4)
        assertEquals(List.of(2L), run(playoff("GOALS_FOR", null), new World(1, new int[][] { { 1, 1 }, none, none, none })));
        // a last tie goes to the first-named entrant
        assertEquals(List.of(1L), run(playoff("PENALTIES", null), new World(1, new int[][] { none, none, none, none })));
    }

    @Test
    void playoffIsDeterministicFromASeededMatchAndRanksEntrantsFromATable() {
        for (String rule : List.of("EXTRA_TIME", "REPLAY", "PENALTIES", "GOALS_FOR")) {
            List<Long> a = run(playoff(rule, null), new World(42, null));
            assertEquals(a, run(playoff(rule, null), new World(42, null)));
            assertEquals(1, a.size());
            assertTrue(a.get(0) == 1L || a.get(0) == 2L);
        }
        List<Long> ranked = run("{\"source\": \"PLAYOFF\", \"competition\": \"lg\", \"places\": [4, 5],"
                + " \"tieRule\": \"PENALTIES\"}", new World(1, new int[][] { { 0, 1 }, null, null, null }));
        assertEquals(List.of(5L), ranked);
    }

    @Test
    void aClubTakenByAnEarlierEdgeDoesNotPlayAndALoneEntrantWalksIn() {
        List<Long> out = run("{\"source\": \"FIXED\", \"clubs\": [\"c1\"]}," + playoff("PENALTIES", null),
                new World(1, new int[][] { { 0, 1 }, null, null, null }));
        assertEquals(List.of(1L, 2L), out); // c2 alone, no match
    }
}
