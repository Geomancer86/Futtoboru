package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-10: the table of a round-robin international tournament, its points and tie-breaks from the data, a shared title. */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class RoundRobinTableTests extends BaseTest {

    static final String HC = "british-home-championship";

    /** The 1965-66 fixtures in data order with made-up scores (D17: no real score is in the data). */
    private static Tournament.Result edition(int[][] scores) {
        GameData data = GameData.loadDefault();
        TournamentState state = new TournamentState(HC, false);
        List<Tournament.Fixture> fixtures = Tournament.fixtures(data, HC);
        assertEquals(6, fixtures.size());
        for (int i = 0; i < scores.length; i++) {
            Tournament.Fixture f = fixtures.get(i);
            int h = scores[i][0];
            int a = scores[i][1];
            state.getPlayed().add(new TournamentState.Match(f.id(), f.home(), f.away(), h, a, h, a, false, false, false,
                    h > a ? f.home() : a > h ? f.away() : null, "strength"));
        }
        return Tournament.fromState(data, HC, state, 1L);
    }

    @Test
    void theHomeChampionshipTableCountsTwoPointsAWinFromItsFormat() {
        // order by day: ire-sco, wal-eng, eng-ire, sco-wal, wal-ire, sco-eng
        Tournament.Result r = edition(new int[][] { { 1, 0 }, { 0, 2 }, { 2, 1 }, { 4, 1 }, { 1, 4 }, { 3, 4 } });
        assertTrue(r.roundRobin());
        RoundRobinTable t = RoundRobinTable.of(r, LocalDate.of(1966, 5, 1));
        assertTrue(t.complete());
        assertEquals(2, t.pointsForWin());
        RoundRobinTable.Line top = t.lines().get(0);
        assertEquals("england", top.row().country());
        assertEquals(6, top.row().points());
        assertEquals(3, top.row().won());
        assertEquals(8, top.row().goalsFor());
        assertEquals(1, top.place());
        assertFalse(top.shared());
        assertFalse(t.sharedTitle());
        assertEquals(List.of("england"), t.champions());
        int played = t.lines().stream().mapToInt(l -> l.row().played()).sum();
        assertEquals(12, played);
    }

    @Test
    void levelLeadersShareTheTitleWhenTheRulesUseNoGoalTieBreak() {
        // Ireland and England both 4 points; England's goal difference is far better, but the rule is "shared-title"
        Tournament.Result r = edition(new int[][] { { 1, 0 }, { 0, 3 }, { 0, 0 }, { 0, 0 }, { 0, 0 }, { 0, 0 } });
        RoundRobinTable t = RoundRobinTable.of(r, LocalDate.of(1966, 5, 1));
        assertTrue(t.complete());
        assertEquals(2, t.lines().stream().filter(l -> l.place() == 1).count());
        assertTrue(t.sharedTitle());
        assertTrue(t.lines().get(0).shared());
        assertTrue(t.lines().get(1).shared());
        assertEquals(2, t.champions().size());
        assertTrue(t.champions().contains("england") && t.champions().contains("ireland"));
    }

    @Test
    void nothingAfterTheDayCountsAndNoTitleBeforeTheEnd() {
        Tournament.Result r = edition(new int[][] { { 1, 0 }, { 0, 2 }, { 2, 1 }, { 4, 1 }, { 1, 4 }, { 3, 4 } });
        RoundRobinTable t = RoundRobinTable.of(r, LocalDate.of(1965, 11, 1)); // only the 2 Oct matches are in the past
        assertFalse(t.complete());
        assertTrue(t.champions().isEmpty());
        assertEquals(4, t.lines().stream().mapToInt(l -> l.row().played()).sum());
        RoundRobinTable before = RoundRobinTable.of(r, LocalDate.of(1965, 10, 2)); // the day itself is not yet a result
        assertEquals(0, before.lines().stream().mapToInt(l -> l.row().played()).sum());
    }

    @Test
    void anotherEraRuleComesFromTheDatedFormatBlock() throws Exception {
        Tournament.Result r = edition(new int[][] { { 1, 0 }, { 0, 3 }, { 0, 0 }, { 0, 0 }, { 0, 0 }, { 0, 0 } });
        NationalData.Competition meta = r.meta();
        var block = new NationalData.Block(LocalDate.of(1884, 1, 1), null, new JsonReader()
                .parse("{from:\"1884-01-01\",pointsForWin:3,tieBreaks:[goal-difference]}"));
        NationalData.Competition three = new NationalData.Competition(meta.id(), meta.name(), meta.kind(), meta.from(),
                meta.until(), meta.sides(), meta.groups(), 2, meta.tieBreaks(), meta.nameHistory(), meta.rules(),
                meta.body(), List.of(block), meta.entry());
        Tournament.Result r3 = new Tournament.Result(r.tables(), r.matches(), r.winner(), r.runnerUp(), r.host(),
                r.competition(), three, r.schedule());
        RoundRobinTable t = RoundRobinTable.of(r3, LocalDate.of(1966, 5, 1));
        assertEquals(3, t.pointsForWin());
        assertEquals("england", t.lines().get(0).row().country()); // goal difference separates the level sides
        assertEquals(1, t.lines().get(0).place());
        assertEquals(2, t.lines().get(1).place());
        assertFalse(t.sharedTitle());
        assertNotNull(t.lines().get(0).row());
        assertEquals(5, t.lines().get(0).row().points()); // a 3-point win and two draws
    }
}
