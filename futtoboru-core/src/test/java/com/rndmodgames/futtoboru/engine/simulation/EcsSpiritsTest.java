package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ENG-SPIRITS: MOR-03's spirits reach the ECS engine (the default, D53) as a per-man factor on his ratings through
 * {@link EcsMatchEngineAdapter#dayFactor}, the ENG-SIDE path; the eleven's mean factor is the instant result's side
 * factor. Level spirits (or none saved) leave a man bit for bit as he was; over the same seeds a high-spirited side
 * makes more chances and goals than a low-spirited one, the instant result's sign.
 */
@Tag("slow")
class EcsSpiritsTest {

    /** 24 matches a side (about 4 min); {@code -Decs.spirits.seeds=N} for a longer measurement. */
    private static final int SEEDS = Integer.getInteger("ecs.spirits.seeds", 24);
    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 9, 8, 15, 30);

    @Test
    void aManAtLevelOrWithNoSpiritsIsReturnedAsHeIs() {
        Player p = new Player();
        p.setId(42L);
        p.setDrinkHabit(0.0);
        p.setConstitution(50.0);
        AthleteInputs in = EcsMatchEngineAdapter.inputs(p, Position.HALF_BACK, null);
        assertEquals(1.0, Spirits.manFactor(p), 0);
        assertSame(in, EcsMatchEngineAdapter.onTheDay(in, p, null));
        p.setSpirits(50.0);
        assertEquals(1.0, Spirits.manFactor(p), 0);
        assertSame(in, EcsMatchEngineAdapter.onTheDay(in, p, null));
    }

    @Test
    void hisSpiritsScaleHisRatingsAsTheInstantSideFactorDoes() {
        Player p = new Player();
        p.setId(42L);
        p.setDrinkHabit(0.0);
        p.setConstitution(50.0);
        p.setSpeed(15f);
        p.setSpirits(80.0);
        assertEquals(Spirits.sideFactor(List.of(p)), Spirits.manFactor(p), 1e-12);
        assertEquals(1.03, EcsMatchEngineAdapter.dayFactor(p, null), 1e-12, "placeholder: 30 over level is 3%");
        AthleteInputs in = EcsMatchEngineAdapter.inputs(p, Position.HALF_BACK, null);
        assertEquals(15 * 1.03, EcsMatchEngineAdapter.onTheDay(in, p, null).speed(), 1e-9);
        p.setSpirits(20.0);
        assertEquals(0.97, EcsMatchEngineAdapter.dayFactor(p, null), 1e-12);
        // the eleven's mean factor is the instant side factor (the rule is linear)
        Player q = new Player();
        q.setSpirits(40.0);
        assertEquals(Spirits.sideFactor(List.of(p, q)), (Spirits.manFactor(p) + Spirits.manFactor(q)) / 2, 1e-12);
    }

    @Test
    void highSpiritsMakeMoreChancesAndGoalsThanLowOverTheSameSeeds() {
        int[] low = play(10.0);
        int[] high = play(90.0);
        String seen = "low " + low[0] + "-" + low[1] + " shots " + low[2] + "-" + low[3] + "; high " + high[0] + "-"
                + high[1] + " shots " + high[2] + "-" + high[3];
        System.out.println("ENG-SPIRITS " + SEEDS + " matches: " + seen);
        // the chances carry the sign (goals over 24 matches are too few to read: the instant result moves a level
        // side's goal share by about 6 points between 10 and 90, the ECS shot share moves about 7)
        assertTrue(high[2] - high[3] > low[2] - low[3] + SEEDS, "high spirits: a better shot balance, " + seen);
        assertTrue(high[2] > low[2] && high[3] < low[3], "high spirits: more shots for, fewer against, " + seen);
    }

    /** home goals, away goals, home shots, away shots over the seeds, the home eleven at {@code homeSpirits}. */
    private static int[] play(double homeSpirits) {
        EcsMatchEngineAdapter engine = new EcsMatchEngineAdapter();
        int[] t = new int[4];
        for (int seed = 0; seed < SEEDS; seed++) {
            Club home = MatchEngineContractTests.club(1, 100, 13);
            Club away = MatchEngineContractTests.club(2, 200, 13);
            for (Player p : home.getPlayers()) {
                p.setSpirits(homeSpirits);
            }
            MatchFixture f = new MatchFixture("sp" + seed, home, away, KICK_OFF, MatchWeather.DRY, false,
                    MatchEngineContractTests.sheet(home), MatchEngineContractTests.sheet(away), List.of(), List.of(),
                    InjuryRules.current());
            MatchOutcome o = engine.play(f, RandomSource.seeded(seed).fork("match:sp" + seed));
            t[0] += o.homeGoals();
            t[1] += o.awayGoals();
            MatchEventLog log = MatchEventLog.decode(o.eventLog());
            t[2] += log.of(MatchEventType.SHOT).stream().filter(e -> e.side() == Team.HOME).count();
            t[3] += log.of(MatchEventType.SHOT).stream().filter(e -> e.side() == Team.AWAY).count();
        }
        return t;
    }
}
