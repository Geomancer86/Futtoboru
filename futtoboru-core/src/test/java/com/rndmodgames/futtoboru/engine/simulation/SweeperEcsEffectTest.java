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
 * TAC66-23 (D86): the ECS libero. The same home 4-2-4 plays seeded 1967 matches against the same 4-2-4, once with its
 * right centre half (slot 2) given the sweeper's role and once without. With the libero:
 * <ul>
 * <li>fewer away passes get behind the whole defence (the next touch goal-side of every home outfielder);</li>
 * <li>fewer chances come from balls played behind the line: an away man reaching such a ball clean through, or an
 * away shot after a ball behind the back line or a through ball ({@code PossessionComponent.throughBalls}) before the
 * home side touches it again;</li>
 * <li>slot 2 picks up more of those balls himself;</li>
 * <li>his carries into midfield (dribble touches short of halfway plus {@code sweeperCarryToM}) are made with no
 * opponent near (the season's free radius, less a margin for what he sees against where they are), where the plain
 * centre half dribbles with men on him.</li>
 * </ul>
 * Small N (the chance counts are low; 12 pairs keep the sign), placeholder knobs (D30).
 */
@Tag("slow")
class SweeperEcsEffectTest {

    /**
     * FIX-FOULS65 (ecs-0.70): 12 to 24 (fewer free kicks after 1895 left 12 seeds at 30 v 18 behind; 24: 50 v 55).
     * MATCHREV-06 (ecs-0.71, neutral linesmen lean to no club): 24 to 48 (24 stood 50 v 49 behind, 32 85 v 74).
     */
    private static final int SEEDS = Integer.getInteger("tac66.seeds", 48);
    private static final int HALF = 20;
    private static final int SEASON = 1967;
    private static final int LIBERO = 2;
    /** The home back line (the libero's slot left out in both runs). */
    private static final int[] BACKS = {1, 3, 4};
    /** What he sees against where they are: a carry counts as pressed with a man inside this share of the radius. */
    private static final double SEEN_SHARE = 0.6;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Stats with;
    private static Stats without;

    private static final class Stats {
        /** Away passes whose next touch lands goal-side of every home outfielder. */
        int behindAll;
        /** Of those, reached by an away man (clean through). */
        int clean;
        /** Away shots after a ball behind the back line or a through ball, before a home touch. */
        int shots;
        /** Balls behind the back line or through balls whose next touch was slot 2's. */
        int picks;
        int carries;
        int pressedCarries;
        double nearestOnCarry = Double.POSITIVE_INFINITY;

        int chances() {
            return clean + shots;
        }
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1967, 10, 1)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static EcsMatchInput input(String key, boolean sweeper) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        if (sweeper) {
            home.setRole(LIBERO, "sweeper");
        }
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home,
                TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT), CAT);
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
    }

    private static Stats play(boolean sweeper) {
        Stats st = new Stats();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-23-" + s;
            observe(engine().start(input(key, sweeper), RandomSource.seeded(1967L + s).fork("match:" + key)), st,
                    sweeper);
        }
        System.out.println(String.format(Locale.ROOT, "TAC66-23 %s: behind everyone %d, chances %d (clean through %d,"
                + " shots %d), slot-2 picks %d, slot-2 carries %d (pressed %d, nearest man %.1f m), %d matches",
                sweeper ? "libero" : "no libero", st.behindAll, st.chances(), st.clean, st.shots, st.picks, st.carries,
                st.pressedCarries, st.nearestOnCarry, SEEDS));
        return st;
    }

    private static void observe(EcsMatchEngine.Live live, Stats st, boolean sweeper) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        BallComponent ball = ballE.getComponent(BallComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        if (sweeper) {
            assertTrue(home.anchors().duty(LIBERO).sweeps(), "slot 2 plays as the libero");
        }
        BodyComponent[] men = new BodyComponent[11];
        List<BodyComponent> away = new java.util.ArrayList<>();
        Map<Integer, BodyComponent> byIndex = new java.util.HashMap<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            byIndex.put(e.getComponent(IdentityComponent.class).index, b);
            if (b.team == Team.HOME) {
                men[b.slot] = b;
            } else if (b.slot != 0) {
                away.add(b);
            }
        }
        SweeperKnobs k = BrainProfiles.loadDefault().sweeper();
        double free = k.carryFreeM(SEASON);
        int awayTeam = Team.AWAY.ordinal();
        long touches = -1;
        boolean armed = false;
        boolean pendingThrough = false;
        int thrown = 0;
        PossessionComponent poss = null;
        while (!live.finished()) {
            live.tick();
            if (poss == null) {
                poss = ballE.getComponent(PossessionComponent.class);
                if (poss == null) {
                    continue;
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
            int hs = home.attackSign;
            double depth = hs * ball.x;
            boolean behind = false;
            if (poss.prevTouchTeam == awayTeam && poss.prevTouchIntent == ActionIntent.PASS.ordinal() && depth < 0) {
                double line = Double.POSITIVE_INFINITY;
                for (int b : BACKS) {
                    line = Math.min(line, hs * men[b].x);
                }
                behind = depth < line;
                if (depth < Math.min(line, hs * men[LIBERO].x)) {
                    st.behindAll++;
                    if (by.team == Team.AWAY) {
                        st.clean++;
                    }
                }
            }
            boolean through = pendingThrough;
            pendingThrough = false;
            int now = poss.throughBalls[awayTeam];
            if (now != thrown) {
                thrown = now;
                pendingThrough = true; // this touch was an away through ball: who has the next one?
            }
            if (behind || through) {
                if (by.team == Team.AWAY) {
                    armed = true;
                } else if (by.slot == LIBERO) {
                    st.picks++;
                }
            }
            if (by.team == Team.HOME) {
                armed = false;
                if (by.slot == LIBERO && poss.lastTouchIntent == ActionIntent.DRIBBLE_TOUCH.ordinal()
                        && depth <= k.carryToM()) {
                    st.carries++;
                    double nearest = Double.POSITIVE_INFINITY;
                    for (BodyComponent o : away) {
                        nearest = Math.min(nearest, Math.hypot(o.x - by.x, o.y - by.y));
                    }
                    st.nearestOnCarry = Math.min(st.nearestOnCarry, nearest);
                    if (nearest < free * SEEN_SHARE) {
                        st.pressedCarries++;
                    }
                }
            } else if (armed && poss.lastTouchIntent == ActionIntent.SHOT.ordinal()) {
                st.shots++;
                armed = false;
            }
        }
    }

    @BeforeAll
    static void playBoth() {
        with = play(true);
        without = play(false);
    }

    @Test
    void theLiberoConcedesFewerChancesFromBallsBehindTheLine() {
        assertTrue(with.behindAll < without.behindAll,
                "balls behind everyone: libero " + with.behindAll + " vs none " + without.behindAll);
        assertTrue(with.chances() < without.chances(),
                "chances from balls behind the line: libero " + with.chances() + " vs none " + without.chances());
        assertTrue(with.picks > without.picks,
                "slot 2 picks up balls behind the line: libero " + with.picks + " vs " + without.picks);
    }

    @Test
    void theLiberoCarriesOnlyWhenFree() {
        assertTrue(with.carries > 0, "the libero steps into midfield with the ball");
        assertTrue(with.pressedCarries * 10 <= with.carries, "libero carries with a man near: " + with.pressedCarries
                + " of " + with.carries + " (nearest " + with.nearestOnCarry + " m)");
        assertTrue(without.pressedCarries * 2 > without.carries, "the plain centre half dribbles with men on him: "
                + without.pressedCarries + " of " + without.carries);
    }

    @Test
    void theCarryIsDated() {
        SweeperKnobs k = BrainProfiles.loadDefault().sweeper();
        assertEquals(0, k.carryFreeM(1950), "no carry before the first row");
        assertTrue(k.carryFreeM(1960) > k.carryFreeM(1970), "the later libero steps out sooner");
        assertTrue(k.claimS() > 0);
    }

    @Test
    void aLiberoMatchReplaysBitForBit() {
        EcsMatchResult a = engine().play(input("tac66-23-replay", true), RandomSource.seeded(23L));
        EcsMatchResult b = engine().play(input("tac66-23-replay", true), RandomSource.seeded(23L));
        assertEquals(a.finalStateHash(), b.finalStateHash());
    }
}
