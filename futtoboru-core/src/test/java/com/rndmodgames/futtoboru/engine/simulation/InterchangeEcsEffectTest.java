package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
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
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.InterchangeKnobs;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-26 (D86): fluid interchange on ECS. The same home 4-3-3 plays seeded 1971 matches against the same 4-3-3,
 * once with {@code interchange} fluid and once holding places. With interchange each place of the shape (its spot in
 * the phase, moving with the ball) is left without a home outfielder near it less often and for shorter spells, at a
 * cost: the side ends with less in its legs and completes fewer passes. A balance check keeps it from being dominant:
 * shots for and against stay near the holding side's. Small N (12 pairs keep the sign; {@code -Dtac66.seeds=30} for
 * a wider look), placeholder numbers (D30).
 */
@Tag("slow")
class InterchangeEcsEffectTest {

    private static final int SEEDS = Integer.getInteger("tac66.seeds", 12);
    private static final int HALF = 20;
    private static final int SEASON = 1971;
    /** A place is covered when a home outfielder is within this many metres of its spot. */
    private static final double GAP_M = 10;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Stats with;
    private static Stats without;

    private static final class Stats {
        long placeSamples;
        long gaps;
        /** Spells of a place without cover (a gap that opens counts once). */
        long spells;
        double nearestSum;
        double reserveSum;
        int reserveMen;
        int passes;
        int completed;
        int shots;
        int awayShots;
        int goals;
        int awayGoals;

        double gapShare() {
            return gaps / (double) Math.max(1, placeSamples);
        }

        double spellLength() {
            return gaps / (double) Math.max(1, spells);
        }

        double nearest() {
            return nearestSum / Math.max(1, placeSamples);
        }

        double reserve() {
            return reserveSum / Math.max(1, reserveMen);
        }

        double completion() {
            return completed / (double) Math.max(1, passes);
        }
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1971, 10, 1)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static EcsMatchInput input(String key, boolean fluid) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_THREE_THREE, null);
        home.setStep("interchange", fluid ? "fluid" : "holdPlaces");
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home,
                TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT), CAT);
        Tactic away = new Tactic("a", null, TeamShape.FOUR_THREE_THREE, null);
        List<TacticKnobs> awayKnobs = EcsMatchEngineAdapter.tacticsOf(away,
                TacticCompiler.compile(away, TacticContext.neutral(SEASON), CAT), CAT);
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_THREE_THREE),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_THREE_THREE),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), awayKnobs);
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
    }

    private static Stats play(boolean fluid) {
        Stats st = new Stats();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-26-" + s;
            observe(engine().start(input(key, fluid), RandomSource.seeded(2666L + s).fork("match:" + key)), st, fluid);
        }
        System.out.println(String.format(Locale.ROOT, "TAC66-26 %s: places uncovered %.3f of %d samples (spells %d,"
                + " mean %.2f samples), nearest home man to a place %.2f m, home reserve at the end %.3f, home passes"
                + " %d completed %.3f, shots %d-%d, goals %d-%d, %d matches", fluid ? "fluid" : "hold", st.gapShare(),
                st.placeSamples, st.spells, st.spellLength(), st.nearest(), st.reserve(), st.passes, st.completion(),
                st.shots, st.awayShots, st.goals, st.awayGoals, SEEDS));
        try {
            Class<?> c = Class.forName("com.rndmodgames.futtoboru.match.ecs.ai.AiContext");
            StringBuilder sb = new StringBuilder("DBG");
            for (String f : new String[] {"DBG_COVERS", "DBG_SWAPS", "DBG_RETURNS"}) {
                var fl = c.getDeclaredField(f);
                fl.setAccessible(true);
                sb.append(' ').append(f).append('=').append(fl.get(null));
                fl.set(null, 0L);
            }
            System.out.println(sb);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return st;
    }

    private static void observe(EcsMatchEngine.Live live, Stats st, boolean fluid) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        BallComponent ball = ballE.getComponent(BallComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        assertEquals(fluid, home.knobs().interchange(), "the order reaches the engine");
        Map<Integer, BodyComponent> byIndex = new HashMap<>();
        BodyComponent[] homeBySlot = new BodyComponent[11];
        AthleteComponent[] homeAthletes = new AthleteComponent[11];
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            byIndex.put(e.getComponent(IdentityComponent.class).index, b);
            if (b.team == Team.HOME) {
                homeBySlot[home.slotOf[b.slot]] = b;
                homeAthletes[home.slotOf[b.slot]] = e.getComponent(AthleteComponent.class);
            }
        }
        boolean[] open = new boolean[11];
        long touches = -1;
        long ticks = 0;
        int passer = -1;
        PossessionComponent poss = null;
        while (!live.finished()) {
            live.tick();
            if (poss == null) {
                poss = ballE.getComponent(PossessionComponent.class);
                if (poss == null) {
                    continue;
                }
            }
            if (++ticks % 10 == 0 && play.inPlay()) {
                int sign = home.attackSign;
                boolean attacking = poss.lastTouchTeam == Team.HOME.ordinal();
                Shape.Anchors an = home.anchors();
                for (int s = 1; s < 11; s++) {
                    Shape.Slot sl = home.slot(s);
                    Shape.Phase ph = attacking ? Shape.Phase.ATTACK : Shape.Phase.DEFEND;
                    double depth = an == null ? sl.depth() : an.depth(s, sl, ph);
                    double lateral = an == null ? sl.lateral() : an.lateral(s, sl, ph);
                    double hl = 50;
                    double hw = 34;
                    double x = clamp(-hl + Math.min(depth, 1) * hl + 0.5 * sign * ball.x, -hl + 5, hl - 7);
                    double y = clamp(lateral * hw * 0.9 + 0.25 * sign * ball.y, -(hw - 2), hw - 2);
                    double nearest = Double.MAX_VALUE;
                    for (int q = 1; q < 11; q++) {
                        BodyComponent b = homeBySlot[q];
                        nearest = Math.min(nearest, Math.hypot(sign * b.x - x, sign * b.y - y));
                    }
                    st.placeSamples++;
                    st.nearestSum += Math.min(nearest, 40);
                    boolean gap = nearest > GAP_M;
                    if (gap) {
                        st.gaps++;
                        if (!open[s]) {
                            st.spells++;
                        }
                    }
                    open[s] = gap;
                }
            }
            if (poss.touches == touches) {
                continue;
            }
            touches = poss.touches;
            BodyComponent by = byIndex.get(poss.lastTouchIndex);
            if (by == null) {
                continue;
            }
            if (passer >= 0 && poss.lastTouchIndex != passer) {
                st.passes++;
                if (by.team == Team.HOME) {
                    st.completed++;
                }
                passer = -1;
            }
            int intent = poss.lastTouchIntent;
            if (intent == ActionIntent.SHOT.ordinal()) {
                if (by.team == Team.HOME) {
                    st.shots++;
                } else {
                    st.awayShots++;
                }
            }
            if (by.team == Team.HOME && intent == ActionIntent.PASS.ordinal()) {
                passer = poss.lastTouchIndex;
            }
        }
        for (int s = 1; s < 11; s++) {
            st.reserveSum += homeAthletes[s].reserve;
            st.reserveMen++;
        }
        EcsMatchResult r = live.result();
        st.goals += r.homeGoals();
        st.awayGoals += r.awayGoals();
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    @BeforeAll
    static void playBoth() {
        with = play(true);
        without = play(false);
    }

    @Test
    void placesStayCoveredWhenAManRoams() {
        assertTrue(with.gapShare() < without.gapShare(),
                "places uncovered: fluid " + with.gapShare() + " vs hold " + without.gapShare());
        assertTrue(with.spellLength() < without.spellLength() || with.spells < without.spells,
                "gaps fewer or shorter: fluid " + with.spells + " x " + with.spellLength() + " vs hold "
                        + without.spells + " x " + without.spellLength());
    }

    @Test
    void itCostsLegsAndUnderstanding() {
        assertTrue(with.reserve() < without.reserve(),
                "home reserve at the end: fluid " + with.reserve() + " vs hold " + without.reserve());
        assertTrue(with.completion() < without.completion(),
                "home pass completion: fluid " + with.completion() + " vs hold " + without.completion());
    }

    @Test
    void itIsNotDominant() {
        // D31: shots for and against stay within a third of the holding side's (an unbeatable tactic is a bug)
        assertTrue(with.shots <= without.shots * 4 / 3 + 3, "home shots: fluid " + with.shots + " vs " + without.shots);
        assertTrue(with.awayShots >= without.awayShots * 2 / 3 - 3,
                "away shots: fluid " + with.awayShots + " vs " + without.awayShots);
    }

    @Test
    void theStrengthIsDated() {
        InterchangeKnobs k = BrainProfiles.loadDefault().interchange();
        assertEquals(0, k.strength(1950), "no interchange before the first row");
        assertTrue(k.strength(1960) > 0 && k.strength(1960) < k.strength(1972));
    }

    @Test
    void aFluidMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac66-26-replay", true), RandomSource.seeded(26L));
        EcsMatchResult b = engine().play(input("tac66-26-replay", true), RandomSource.seeded(26L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
    }
}
