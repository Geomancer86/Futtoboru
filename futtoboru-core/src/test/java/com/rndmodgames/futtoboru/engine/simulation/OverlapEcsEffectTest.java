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
import com.rndmodgames.futtoboru.data.Position;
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
import com.rndmodgames.futtoboru.match.ecs.ai.brain.OverlapKnobs;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-25 (D86): the overlapping full back on ECS. The same home 4-2-4 plays seeded 1967 matches against the same
 * 4-2-4, once with {@code fullBacks} overlap and once with stay. With the overlap the full backs (slots 1 and 4)
 * receive the ball more often in the last third and cross more, and while a home half or forward has the ball wide in
 * the other half, the space his full back left (the back line's depth at the full back's width) has a team-mate other
 * than the full back nearer to it (the holding man drops in). Small N (12 pairs keep the sign; {@code -Dtac66.seeds=30}
 * for a wider look), placeholder strength (D30).
 */
@Tag("slow")
class OverlapEcsEffectTest {

    private static final int SEEDS = Integer.getInteger("tac66.seeds", 12);
    private static final int HALF = 20;
    private static final int SEASON = 1967;
    /** Metres past halfway where the last third starts (a pitch about 100 m long). */
    private static final double DEEP_M = 17;
    /** Metres from the middle the full backs' space is measured at (0.6 x 0.9 of a half width of about 34 m). */
    private static final double FLANK_M = 18;
    /** The carrier is wide when at least this far from the middle (brains.json {@code overlap.wideM}). */
    private static final double WIDE_M = 10;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Stats with;
    private static Stats without;

    private static final class Stats {
        /** Receptions of the home full backs in the last third. */
        int deep;
        /** Crosses by the home full backs. */
        int crosses;
        /** All receptions of the home full backs. */
        int touches;
        /** Home goals and shots, for the report. */
        int shots;
        int awayShots;
        double coverSum;
        int coverSamples;

        double cover() {
            return coverSum / Math.max(1, coverSamples);
        }
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1967, 10, 1)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static EcsMatchInput input(String key, boolean overlap) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        home.setStep("fullBacks", overlap ? "overlap" : "stay");
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home,
                TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT), CAT);
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
    }

    private static Stats play(boolean overlap) {
        Stats st = new Stats();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-25-" + s;
            observe(engine().start(input(key, overlap), RandomSource.seeded(2566L + s).fork("match:" + key)), st,
                    overlap);
        }
        System.out.println(String.format(Locale.ROOT, "TAC66-25 %s: full backs' receptions %d (in the last third %d),"
                + " crosses %d, nearest team-mate to the full back's space %.1f m (%d samples), home shots %d, away"
                + " shots %d, %d matches", overlap ? "overlap" : "stay", st.touches, st.deep, st.crosses, st.cover(),
                st.coverSamples, st.shots, st.awayShots, SEEDS));
        return st;
    }

    private static void observe(EcsMatchEngine.Live live, Stats st, boolean overlap) {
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
        if (overlap) {
            assertTrue(home.anchors().duty(1).overlaps() && home.anchors().duty(4).overlaps(), "full backs overlap");
        }
        Map<Integer, BodyComponent> byIndex = new HashMap<>();
        BodyComponent[] homeBySlot = new BodyComponent[11];
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            byIndex.put(e.getComponent(IdentityComponent.class).index, b);
            if (b.team == Team.HOME) {
                homeBySlot[home.slotOf[b.slot]] = b;
            }
        }
        long touches = -1;
        long ticks = 0;
        int last = -1;
        PossessionComponent poss = null;

        while (!live.finished()) {
            live.tick();
            int s = home.attackSign;
            if (poss == null) {
                poss = ballE.getComponent(PossessionComponent.class);
                if (poss == null) {
                    continue;
                }
            }
            BodyComponent by = byIndex.get(poss.lastTouchIndex);
            if (++ticks % 10 == 0 && play.inPlay() && by != null && by.team == Team.HOME) {
                int cs = home.slotOf[by.slot];
                Position.Line line = home.slot(cs).position().getLine();
                double cx = s * by.x;
                double cy = s * by.y;
                if (cx > 0 && Math.abs(cy) >= WIDE_M && Math.hypot(by.x - ball.x, by.y - ball.y) < 3
                        && (line == Position.Line.HALF || line == Position.Line.FORWARD)) {
                    int fb = cy < 0 ? 1 : 4; // slot 1 plays on the negative lateral, slot 4 on the positive
                    double lineX = (s * homeBySlot[2].x + s * homeBySlot[3].x) / 2;
                    double zy = Math.signum(cy) * FLANK_M;
                    double nearest = Double.MAX_VALUE;
                    for (int q = 1; q < 11; q++) {
                        if (q == fb || q == cs) {
                            continue;
                        }
                        BodyComponent b = homeBySlot[q];
                        nearest = Math.min(nearest, Math.hypot(s * b.x - lineX, s * b.y - zy));
                    }
                    st.coverSum += nearest;
                    st.coverSamples++;
                }
            }
            if (poss.touches == touches) {
                continue;
            }
            touches = poss.touches;
            if (by == null) {
                continue;
            }
            boolean shot = poss.lastTouchIntent == ActionIntent.SHOT.ordinal();
            if (shot) {
                if (by.team == Team.HOME) {
                    st.shots++;
                } else {
                    st.awayShots++;
                }
            }
            boolean fresh = poss.lastTouchIndex != last; // a reception, not his next dribble touch
            last = poss.lastTouchIndex;
            if (by.team != Team.HOME) {
                continue;
            }
            int slot = home.slotOf[by.slot];
            if (slot != 1 && slot != 4) {
                continue;
            }
            if (poss.lastTouchIntent == ActionIntent.CROSS.ordinal()) {
                st.crosses++;
            }
            if (fresh) {
                st.touches++;
                if (s * by.x > DEEP_M) {
                    st.deep++;
                }
            }
        }
    }

    @BeforeAll
    static void playBoth() {
        with = play(true);
        without = play(false);
    }

    @Test
    void theOverlappingFullBackGetsTheBallInTheLastThird() {
        assertTrue(with.deep > without.deep, "last-third receptions: overlap " + with.deep + " vs " + without.deep);
        assertTrue(with.crosses > without.crosses, "crosses: overlap " + with.crosses + " vs " + without.crosses);
    }

    @Test
    void aHoldingManCoversHisSpace() {
        assertTrue(with.cover() < without.cover(),
                "nearest team-mate to the full back's space: overlap " + with.cover() + " vs " + without.cover());
    }

    @Test
    void theStrengthIsDated() {
        OverlapKnobs k = BrainProfiles.loadDefault().overlap();
        assertEquals(0, k.strength(1950), "no overlap pattern before the first row");
        assertTrue(k.strength(1960) > 0 && k.strength(1960) <= k.strength(1970));
    }

    @Test
    void anOverlapMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac66-25-replay", true), RandomSource.seeded(25L));
        EcsMatchResult b = engine().play(input("tac66-25-replay", true), RandomSource.seeded(25L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
    }
}
