package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC-NE: mixed marking ({@code defence:mixed}, knob {@code zonePickUp}) on ECS. The same home 4-2-4 plays seeded 1965
 * matches against the same 4-2-4, once with zonal marking (the default, Independent) and once mixed. Mixed: a home
 * back stands nearer the away man who comes into his zone (he is picked up); the cost: the home side ends with less in
 * its legs; and it is not dominant (shots for and against stay near the zonal side's). Small N (12 pairs; the sign
 * held at seed bases 1958, 3000 and 7000: {@code -Dtacne.seedBase}, {@code -Dtacne.seeds}), placeholder numbers (D30).
 */
@Tag("slow")
class MixedMarkingEcsEffectTest {

    private static final int SEEDS = Integer.getInteger("tacne.seeds", 12);
    private static final long SEED_BASE = Long.getLong("tacne.seedBase", 3000L);
    private static final int HALF = 20;
    private static final int SEASON = 1965;
    /** A back's zone: an away man this near him (the engine's marking radius). */
    private static final double ZONE_M = 18;
    private static final double HALF_LENGTH_M = 52.5;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Stats mixed;
    private static Stats zonal;

    private static final class Stats {
        long samples;
        double gapSum;
        double reserveSum;
        int reserveMen;
        int shots;
        int awayShots;
        int goals;
        int awayGoals;
        double awayShotDistSum;
        int homeFouls;

        double gap() {
            return gapSum / Math.max(1, samples);
        }

        double awayShotDist() {
            return awayShotDistSum / Math.max(1, awayShots);
        }

        double reserve() {
            return reserveSum / Math.max(1, reserveMen);
        }
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1965, 10, 2)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static List<TacticKnobs> knobs(String defence) {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setStep("defence", defence);
        return EcsMatchEngineAdapter.tacticsOf(t, TacticCompiler.compile(t, TacticContext.neutral(SEASON), CAT), CAT);
    }

    private static EcsMatchInput input(String key, String defence) {
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs(defence));
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs("independent"));
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
    }

    private static Stats play(String defence) {
        Stats st = new Stats();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac-ne-" + s;
            observe(engine().start(input(key, defence), RandomSource.seeded(SEED_BASE + s).fork("match:" + key)),
                    st);
        }
        System.out.println(String.format(Locale.ROOT, "TAC-NE %s: home back to the away man in his zone %.2f m (%d"
                + " samples), home reserve at the end %.3f, shots %d-%d (away from %.1f m), goals %d-%d, home fouls %d,"
                + " %d matches",
                defence, st.gap(), st.samples, st.reserve(), st.shots, st.awayShots, st.awayShotDist(), st.goals,
                st.awayGoals, st.homeFouls, SEEDS));
        return st;
    }

    private static void observe(EcsMatchEngine.Live live, Stats st) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        Map<Integer, BodyComponent> byIndex = new HashMap<>();
        List<BodyComponent> awayMen = new ArrayList<>();
        List<BodyComponent> homeBacks = new ArrayList<>();
        List<AthleteComponent> homeAthletes = new ArrayList<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            byIndex.put(e.getComponent(IdentityComponent.class).index, b);
            if (e.getComponent(AthleteComponent.class).isKeeper()) {
                continue;
            }
            if (b.team == Team.HOME) {
                if (home.slot(home.slotOf[b.slot]).position().getLine() == Position.Line.BACK) {
                    homeBacks.add(b);
                }
                homeAthletes.add(e.getComponent(AthleteComponent.class));
            } else {
                awayMen.add(b);
            }
        }
        long touches = -1;
        long ticks = 0;
        PossessionComponent poss = null;
        while (!live.finished()) {
            live.tick();
            if (poss == null) {
                poss = ballE.getComponent(PossessionComponent.class);
                if (poss == null) {
                    continue;
                }
            }
            if (++ticks % 10 == 0 && play.inPlay() && poss.lastTouchTeam == Team.AWAY.ordinal()) {
                for (BodyComponent h : homeBacks) {
                    double nearest = Double.MAX_VALUE;
                    for (BodyComponent a : awayMen) {
                        nearest = Math.min(nearest, Math.hypot(h.x - a.x, h.y - a.y));
                    }
                    if (nearest <= ZONE_M) { // a man in his zone
                        st.samples++;
                        st.gapSum += nearest;
                    }
                }
            }
            if (poss.touches == touches) {
                continue;
            }
            touches = poss.touches;
            BodyComponent by = byIndex.get(poss.lastTouchIndex);
            if (by != null && poss.lastTouchIntent == ActionIntent.SHOT.ordinal()) {
                if (by.team == Team.HOME) {
                    st.shots++;
                } else {
                    st.awayShots++;
                    // metres from the goal the home side defends (it attacks toward attackSign * hl)
                    st.awayShotDistSum += Math.hypot(by.x + home.attackSign * HALF_LENGTH_M, by.y);
                }
            }
        }
        for (int slot = 0; slot < 11; slot++) {
            st.homeFouls += live.foulsGiven(Team.HOME, slot);
        }
        for (AthleteComponent a : homeAthletes) {
            st.reserveSum += a.reserve;
            st.reserveMen++;
        }
        EcsMatchResult r = live.result();
        st.goals += r.homeGoals();
        st.awayGoals += r.awayGoals();
    }

    @BeforeAll
    static void playBoth() {
        mixed = play("mixed");
        zonal = play("independent");
    }

    @Test
    void theStepIsPlayedDatedAndReachesTheEngine() {
        TacticCatalogue.Setting defence = CAT.setting("defence");
        var step = CAT.step("defence:mixed");
        assertFalse(step.needsEngine(), "the ECS plays it");
        assertEquals(TacticEra.Verdict.ALLOWED, TacticEra.checkStep(defence, "mixed", step, 1965, null, false).verdict());
        assertTrue(TacticEra.checkStep(defence, "mixed", step, 1950, null, false).verdict() != TacticEra.Verdict.ALLOWED,
                "dated as data: not before its season");
        assertEquals(1.0, knobs("mixed").get(0).value(TacticKnobs.Knob.ZONE_PICK_UP), 1e-9);
        assertEquals(0.0, knobs("independent").get(0).value(TacticKnobs.Knob.ZONE_PICK_UP), 1e-9);
    }

    @Test
    void theManInTheZoneIsPickedUp() {
        assertTrue(mixed.gap() < zonal.gap(), "away man to nearest home man: mixed " + mixed.gap() + " vs zonal "
                + zonal.gap());
    }

    @Test
    void itCostsLegs() {
        assertTrue(mixed.reserve() < zonal.reserve(), "home reserve at the end: mixed " + mixed.reserve()
                + " vs zonal " + zonal.reserve());
    }

    @Test
    void itIsNotDominant() {
        // D31: shots for and against stay within a third of the zonal side's (an unbeatable setting is a bug)
        assertTrue(mixed.awayShots >= zonal.awayShots * 2 / 3 - 3,
                "away shots: mixed " + mixed.awayShots + " vs zonal " + zonal.awayShots);
        assertTrue(mixed.shots <= zonal.shots * 4 / 3 + 3, "home shots: mixed " + mixed.shots + " vs " + zonal.shots);
    }

    @Test
    void aMixedMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac-ne-replay", "mixed"), RandomSource.seeded(58L));
        EcsMatchResult b = engine().play(input("tac-ne-replay", "mixed"), RandomSource.seeded(58L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
    }
}
