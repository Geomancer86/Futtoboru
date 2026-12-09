package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.match.ecs.ai.brain.SweeperKnobs;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-24 (D86): ECS man-marking per slot. The same home 4-2-4 plays seeded 1967 matches against the same 4-2-4, once
 * with its right centre half (slot 2) given the stopper's role (a MARK slot) and once without. Slot 2's man is the away
 * striker whose kick-off spot faces his (away slot 9, from {@code markingModern}). With the stopper that man receives
 * the ball fewer times, in all and in the home side's last third, and slot 2 stands nearer him while the away side has
 * it (he follows the man, not his zone). The report line also gives the cost: the space he leaves (away shots). Small
 * N (12 pairs keep the sign; {@code -Dtac66.seeds=30} for a wider look), placeholder strength (D30).
 */
@Tag("slow")
class ManMarkingEcsEffectTest {

    private static final int SEEDS = Integer.getInteger("tac66.seeds", 12);
    private static final int HALF = 20;
    private static final int SEASON = 1967;
    private static final int MARKER = 2;
    private static final int MARKED = 9;
    /** Metres from halfway into the home half where the last third starts (a pitch about 100 m long). */
    private static final double DEEP_M = 17;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Stats with;
    private static Stats without;

    private static final class Stats {
        /** Receptions (a touch after someone else's) of the away man slot 2 marks. */
        int touches;
        /** Receptions of the other away striker (slot 8), for the report. */
        int otherTouches;
        /** His receptions in the home side's last third (the ball deeper than {@link #DEEP_M} in the home half). */
        int deep;
        /** His shots. */
        int shots;
        /** Every away touch, for the report. */
        int awayTouches;
        /** Every away shot, for the report. */
        int awayShots;
        double gapSum;
        int gapSamples;

        double gap() {
            return gapSum / Math.max(1, gapSamples);
        }
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1967, 10, 1)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static EcsMatchInput input(String key, boolean marker) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        if (marker) {
            home.setRole(MARKER, "stopper");
        }
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home,
                TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT), CAT);
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
    }

    private static Stats play(boolean marker) {
        Stats st = new Stats();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-24-" + s;
            observe(engine().start(input(key, marker), RandomSource.seeded(1924L + s).fork("match:" + key)), st,
                    marker);
        }
        System.out.println(String.format(Locale.ROOT, "TAC66-24 %s: marked man's receptions %d (in the last third %d,"
                + " shots %d; other striker %d), away touches %d (shots %d), slot 2 to his man %.1f m while they have the ball,"
                + " %d matches", marker ? "stopper" : "no marker", st.touches, st.deep, st.shots, st.otherTouches,
                st.awayTouches, st.awayShots, st.gap(), SEEDS));
        return st;
    }

    private static void observe(EcsMatchEngine.Live live, Stats st, boolean marker) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        if (marker) {
            assertTrue(home.anchors().duty(MARKER).marksTight(), "slot 2 plays as the stopper");
        }
        BodyComponent mine = null;
        BodyComponent his = null;
        Map<Integer, BodyComponent> byIndex = new java.util.HashMap<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            byIndex.put(e.getComponent(IdentityComponent.class).index, b);
            if (b.team == Team.HOME && b.slot == MARKER) {
                mine = b;
            } else if (b.team == Team.AWAY && b.slot == MARKED) {
                his = b;
            }
        }
        int awayTeam = Team.AWAY.ordinal();
        long touches = -1;
        long ticks = 0;
        int last = -1;
        PossessionComponent poss = null;
        while (!live.finished()) {
            live.tick();
            if (poss == null) {
                poss = ballE.getComponent(PossessionComponent.class);
                if (poss == null) {
                    continue;
                }
            }
            if (++ticks % 10 == 0 && poss.lastTouchTeam == awayTeam) {
                st.gapSum += Math.hypot(mine.x - his.x, mine.y - his.y);
                st.gapSamples++;
            }
            if (poss.touches == touches) {
                continue;
            }
            touches = poss.touches;
            BodyComponent t0 = byIndex.get(poss.lastTouchIndex);
            if (t0 != null && t0.team == Team.AWAY) {
                st.awayTouches++;
                if (poss.lastTouchIntent == ActionIntent.SHOT.ordinal()) {
                    st.awayShots++;
                }
                if (t0.slot == MARKED && poss.lastTouchIntent == ActionIntent.SHOT.ordinal()) {
                    st.shots++;
                }
            }
            boolean fresh = poss.lastTouchIndex != last; // a reception, not his next dribble touch
            last = poss.lastTouchIndex;
            BodyComponent by = byIndex.get(poss.lastTouchIndex);
            if (by == null || by.team != Team.AWAY || !fresh) {
                continue;
            }
            if (by.slot == MARKED) {
                st.touches++;
                if (home.attackSign * by.x < -DEEP_M) {
                    st.deep++;
                }
            } else if (by.slot == 8) {
                st.otherTouches++;
            }
        }
    }


    @BeforeAll
    static void playBoth() {
        with = play(true);
        without = play(false);
    }

    @Test
    void theMarkedManGetsTheBallLess() {
        assertTrue(with.touches < without.touches,
                "marked man's receptions: stopper " + with.touches + " vs none " + without.touches);
        assertTrue(with.deep < without.deep,
                "his receptions in the last third: stopper " + with.deep + " vs none " + without.deep);
    }

    @Test
    void theMarkerStaysOnHisMan() {
        assertTrue(with.gap() < without.gap(), "slot 2 to his man: stopper " + with.gap() + " vs " + without.gap());
    }

    @Test
    void theStrengthIsDated() {
        SweeperKnobs k = BrainProfiles.loadDefault().sweeper();
        assertEquals(0, k.markStrength(1950), "no man-marking before the first row");
        assertTrue(k.markStrength(1960) > 0 && k.markStrength(1960) <= k.markStrength(1970));
    }

    @Test
    void aMarkerMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac66-24-replay", true), RandomSource.seeded(24L));
        EcsMatchResult b = engine().play(input("tac66-24-replay", true), RandomSource.seeded(24L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
    }
}
