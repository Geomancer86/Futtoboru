package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ECS-PEN-TAKER: in an ECS match under the 1891 laws the penalty kick goes to the side's penalty man (the first of its
 * order still on the field), the kick is logged with its taker and result, the same seed plays the same match, and a
 * match before the 1891 laws is bit for bit what it was with or without an order. Seeds found by search (stub sides,
 * dry ground; re-found by CAL-E, ecs-0.40, the 1891 cover tightening): seed 4 gives the home side a kick in the 2nd minute
 * (ENG-FIX1: 73rd; ENG-VOICES: 61st;
 * ENG-TEAM2: 31st; ENG-TEAM1: seed 5 at 75); in seed 14 home slot 9 is carried off (20th) before a home kick (ENG-FIX1:
 * seed 29) (ENG-VOICES: seed
 * 88, 10th, 29th) (ENG-TEAM2: seed 280, 6th, 11th) (ENG-TEAM1: seed 64, 25th, 80th) (AI-S3: seed 5 at 13, seed 49) (AI-S2: seed 5 at 10', seed 38) (ENG-MEN2: seed 5 at 79, seed
 * 136) (CAL-MEN1: seeds 17, 384) (before: seed 38, off in the 15th, kick in the 66th). A match-AI change moves these: re-find a seed by scanning seeds for a
 * home CARRIED_OFF of slot 9 followed by a home PENALTY (the rule check below holds whatever the play).
 */
@Tag("slow")
class EcsPenaltyTakerTest {

    private static final LocalDateTime SEASON_1891 = LocalDateTime.of(1891, 10, 3, 15, 0);
    private static final LocalDateTime SEASON_1888 = LocalDateTime.of(1888, 10, 6, 15, 0);

    /**
     * The engine of the day, every zone foul a penalty (CAL-E: the era gives the referee's share of intentional ones,
     * {@code rules.penaltyAwardShare}; here the kick itself is under test, so the seeds keep their kicks).
     */
    private static EcsMatchEngine engineAt(LocalDateTime kickOff) {
        MatchFixture f = MatchEngineContractTests.fixture(new MatchWeather(Surface.DRY, 0.0));
        EcsMatchEngine e = new EcsMatchEngineAdapter().engineFor(new MatchFixture(f.matchKey(), f.home(), f.away(),
                kickOff, f.weather(), false, f.homeSheet(), f.awaySheet()));
        com.rndmodgames.futtoboru.match.ecs.PhysicsParams p = e.params().copy();
        p.laws = e.params().laws.copy();
        p.laws.penaltyAwardShare = 1.0;
        return new EcsMatchEngine(p, e.pitchParams(), e.kit());
    }

    private static EcsMatchInput input(int seed, List<Integer> homeOrder, List<Integer> awayOrder) {
        EcsMatchInput.Side stub = EcsMatchInput.Side.stub();
        return new EcsMatchInput("m" + seed, new UniformPitch(Surface.DRY, 0), 0, 45,
                new EcsMatchInput.Side(stub.sheet(), stub.style(), homeOrder),
                new EcsMatchInput.Side(stub.sheet(), stub.style(), awayOrder));
    }

    private static List<MatchEvent> kicks(EcsMatchResult r, Team side) {
        return r.events().of(MatchEventType.PENALTY).stream().filter(e -> e.side() == side).toList();
    }

    @Test
    void theChosenManTakesThePenaltyAndAnotherOrderAnotherMan() {
        EcsMatchEngine e = engineAt(SEASON_1891);
        EcsMatchResult nine = e.play(input(4, List.of(9, 3), List.of(7, 2)), RandomSource.seeded(4));
        List<MatchEvent> k9 = kicks(nine, Team.HOME);
        assertFalse(k9.isEmpty(), "seed 4 gives the home side a penalty kick");
        assertEquals(9, MatchEvent.refSlot(k9.get(0).actor()), "the chosen man steps up");
        assertEquals(2, k9.get(0).minute());
        for (MatchEvent k : nine.events().of(MatchEventType.PENALTY)) {
            int r = k.penaltyResult();
            assertTrue(r == MatchEvent.PENALTY_SCORED || r == MatchEvent.PENALTY_SAVED
                    || r == MatchEvent.PENALTY_MISSED, k.toString());
        }
        // the order is read only at the kick: the match is the same up to it, and the other man takes it
        EcsMatchResult five = e.play(input(4, List.of(5), List.of(7, 2)), RandomSource.seeded(4));
        List<MatchEvent> k5 = kicks(five, Team.HOME);
        assertFalse(k5.isEmpty());
        assertEquals(5, MatchEvent.refSlot(k5.get(0).actor()));
        assertEquals(k9.get(0).minute(), k5.get(0).minute());
    }

    @Test
    void aTakerOffTheFieldFallsBackToTheNextOfTheOrder() {
        EcsMatchResult r = engineAt(SEASON_1891).play(input(14, List.of(9, 3), List.of(7, 2)),
                RandomSource.seeded(14));
        // the rule, for every home kick: slot 9 takes it unless he was carried off before it, then slot 3
        Integer nineOffAt = r.events().of(MatchEventType.INJURY).stream()
                .filter(e -> e.actor() == MatchEvent.ref(Team.HOME.ordinal(), 9) && e.severity() == MatchEvent.CARRIED_OFF)
                .map(MatchEvent::minute).findFirst().orElse(null);
        List<MatchEvent> k = kicks(r, Team.HOME);
        assertFalse(k.isEmpty(), "seed 14 gives the home side a penalty kick");
        boolean fellBack = false;
        for (MatchEvent kick : k) {
            boolean off = nineOffAt != null && nineOffAt < kick.minute();
            assertEquals(off ? 3 : 9, MatchEvent.refSlot(kick.actor()), "kick at " + kick.minute() + "': first of the order on the field");
            fellBack |= off;
        }
        assertTrue(fellBack, "seed 14: home slot 9 is carried off before a home kick (re-find the seed if the AI changed)");
    }

    /**
     * Through the adapter (the game's path, both clubs alike): the kicks go on the outcome credited to the man who
     * took them, the home side's to its named man, and a scored kick points at its taker among the scorers.
     */
    @Test
    void theOutcomeCreditsTheTaker() {
        com.rndmodgames.futtoboru.data.Club home = MatchEngineContractTests.club(1, 100, 13);
        com.rndmodgames.futtoboru.data.Club away = MatchEngineContractTests.club(2, 200, 13);
        com.rndmodgames.futtoboru.data.TeamSheet sheet = MatchEngineContractTests.sheet(home);
        Long chosen = sheet.getPlayerId(8);
        sheet.setPenaltyTakerId(chosen);
        Long chosenPerson = com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(home).get(chosen).getPerson()
                .getId();
        EcsMatchEngineAdapter adapter = new EcsMatchEngineAdapter();
        int found = 0;
        for (int seed = 0; seed < 40 && found == 0; seed++) {
            MatchFixture f = new MatchFixture("m" + seed, home, away, SEASON_1891, MatchWeather.DRY, false, sheet,
                    MatchEngineContractTests.sheet(away), List.of(), List.of(),
                    com.rndmodgames.futtoboru.engine.injuries.InjuryRules.current(), null, "football-league");
            MatchOutcome o = adapter.play(f, RandomSource.seeded(seed).fork("match:m" + seed));
            if (o.penalties() == null) {
                continue;
            }
            for (PenaltyKicks.Kick k : o.penalties()) {
                found++;
                if (k.home()) {
                    assertEquals(chosenPerson, k.takerId(), "seed " + seed + ": the named man takes it");
                }
                if (k.result() == PenaltyKicks.Result.SCORED) {
                    List<Long> scorers = k.home() ? o.homeScorerIds() : o.awayScorerIds();
                    assertTrue(scorers.contains(k.takerId()), "the taker scored: " + k);
                    List<Integer> minutes = k.home() ? o.homeGoalMinutes() : o.awayGoalMinutes();
                    assertEquals(k.minute(), minutes.get(k.goalIndex()), "the kick points at its goal: " + k);
                }
            }
            List<PenaltyKicks.Kick> back = PenaltyKicks.decode(PenaltyKicks.encode(o.penalties()));
            assertEquals(o.penalties().size(), back.size(), "saved and read back");
            for (int i = 0; i < back.size(); i++) {
                assertEquals(o.penalties().get(i).takerId(), back.get(i).takerId());
                assertEquals(o.penalties().get(i).result(), back.get(i).result());
            }
        }
        assertTrue(found > 0, "some seed gives a penalty kick");
    }

    @Test
    void sameSeedSameMatch() {
        EcsMatchEngine e = engineAt(SEASON_1891);
        EcsMatchResult a = e.play(input(5, List.of(9, 3), List.of(7, 2)), RandomSource.seeded(5));
        EcsMatchResult b = e.play(input(5, List.of(9, 3), List.of(7, 2)), RandomSource.seeded(5));
        assertEquals(a.finalStateHash(), b.finalStateHash());
        assertEquals(a.events().encode(), b.events().encode());
    }

    @Test
    void before1891TheOrderChangesNoBit() {
        EcsMatchEngine e = engineAt(SEASON_1888);
        EcsMatchResult with = e.play(input(5, List.of(9, 3), List.of(7, 2)), RandomSource.seeded(5));
        EcsMatchResult without = e.play(input(5, List.of(), List.of()), RandomSource.seeded(5));
        assertEquals(without.finalStateHash(), with.finalStateHash());
        assertEquals(without.events().encode(), with.events().encode());
        assertTrue(with.events().of(MatchEventType.PENALTY).isEmpty(), "no penalty kick in 1888-89");
        assertNotEquals(0L, with.ticks());
    }
}
