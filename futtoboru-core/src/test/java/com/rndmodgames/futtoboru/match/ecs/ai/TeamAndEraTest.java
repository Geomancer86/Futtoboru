package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.MarkingDuties;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.KitParams;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.laws.Officials;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FUT-03 wave "team and era" part 1 (lane ENG-TEAM1): B-08 defending as a unit (marking duties, jockey or commit,
 * the cover man), B-09 support spots and runs (with S3-07: the plans read the spots), B-11 heading and the aerial duel
 * by era, B-10 crosses, the goalmouth and rushing the keeper. Drills in a whole match world; the numbers they print
 * are advisory (the wave's CAL pass tunes them).
 */
@Tag("slow")
class TeamAndEraTest {

    /** A world like {@code EcsMatchEngine.play}'s, both sides 2-3-5, the given styles and ratings. */
    private static final class World {
        final MatchWorld w;
        final Entity[] players;
        final PlayStateComponent play;
        final PossessionComponent poss;
        final TeamPhaseComponent[] phases = new TeamPhaseComponent[2];
        final DecisionSystem ds;

        World(long seed, TeamStyle hs, TeamStyle as, double halfMinutes, PhysicsParams params, TeamSheet home,
                TeamSheet away) {
            w = new MatchWorld(params, new UniformPitch(Surface.DRY, PitchConditions.DRY),
                    RandomSource.seeded(seed).fork("match:team"));
            MatchSystems.installSimulation(w, AiSystemsTest.PITCH);
            MatchEnds ends = new MatchEnds(Team.HOME);
            players = BodySpawner.spawnTeams(w, AiSystemsTest.PITCH, home, away, KitParams.season1888(), ends,
                    Team.HOME);
            Entity be = w.spawn(SpawnRole.BALL);
            be.add(BallComponent.atRest(0, 0, params.ballDryMassKg));
            Officials.spawn(w, AiSystemsTest.PITCH, ends);
            play = PlayStateComponent.attach(be, ends, Team.HOME, halfMinutes, params.tickHz);
            AiSetup.install(w, new AiSetup.Side(Shape.TWO_THREE_FIVE, hs), new AiSetup.Side(Shape.TWO_THREE_FIVE, as),
                    ends);
            poss = be.getComponent(PossessionComponent.class);
            ImmutableArray<Entity> teams = w.engine().getEntitiesFor(Family.all(TeamPhaseComponent.class).get());
            for (int t = 0; t < teams.size(); t++) {
                TeamPhaseComponent ph = teams.get(t).getComponent(TeamPhaseComponent.class);
                phases[ph.team] = ph;
            }
            ds = w.engine().getSystem(DecisionSystem.class);
        }

        World(long seed, TeamStyle hs, TeamStyle as, double halfMinutes) {
            this(seed, hs, as, halfMinutes, new PhysicsParams(), TeamSheet.stub(Shape.TWO_THREE_FIVE),
                    TeamSheet.stub(Shape.TWO_THREE_FIVE));
        }

        ActionSystem actions() {
            return w.engine().getSystem(ActionSystem.class);
        }

        void play() {
            while (!play.fullTime()) {
                w.tick();
            }
        }
    }

    /** A 2-3-5 side whose men all have these heading, jumping and courage ratings (3..23). */
    private static TeamSheet aerialSheet(double heading, double jumping, double courage) {
        double[] t = Traits.AVERAGE.toArray();
        t[0] = jumping;
        t[1] = courage;
        Traits traits = Traits.of(t);
        List<AthleteInputs> list = new ArrayList<>();
        for (Shape.Slot s : Shape.TWO_THREE_FIVE.slots()) {
            list.add(AthleteInputs.stub(s.position()).withSkills(AthleteInputs.AVERAGE, AthleteInputs.AVERAGE, heading,
                    AthleteInputs.AVERAGE, AthleteInputs.AVERAGE).withTraits(traits));
        }
        return new TeamSheet(Shape.TWO_THREE_FIVE, list);
    }

    // ---- B-08 ----------------------------------------------------------------------------------------------------

    @Test
    void theShippedTableGivesEachMarkerHisMan() {
        MarkingDuties m = BrainProfiles.loadDefault().marking();
        assertEquals(2, m.size(), "halves and backs have duties: " + m);
        assertEquals(Position.HALF_BACK.ordinal(), m.position(0), "halves first");
        World s = new World(7, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 1);
        s.w.runTicks(3);
        // 2-3-5 against 2-3-5: wing halves on the wingers of their side, the centre half on the centre forward, the
        // full backs on the inside forwards of their side (slots: 1-2 backs, 3-5 halves, 6-10 RW IR CF IL LW)
        for (int t = 0; t < 2; t++) {
            assertEquals(10, s.ds.dutySlot(t, 3), "right half takes their left wing");
            assertEquals(8, s.ds.dutySlot(t, 4), "centre half takes the centre forward");
            assertEquals(6, s.ds.dutySlot(t, 5), "left half takes their right wing");
            assertEquals(9, s.ds.dutySlot(t, 1), "right back takes their inside left");
            assertEquals(7, s.ds.dutySlot(t, 2), "left back takes their inside right");
            assertEquals(-1, s.ds.dutySlot(t, 8), "forwards have no duty");
            assertEquals(-1, s.ds.dutySlot(t, 0), "nor the keeper");
        }
    }

    @Test
    void aMarkingBlockWithAnUnknownPositionIsRefused() {
        String json = "{'version': 1, 'marking': {'duties': {'HALF_BACK': ['WINGER']}}}".replace('\'', '"');
        assertThrows(IllegalArgumentException.class, () -> BrainProfiles.parse(json));
        String ok = "{'version': 1, 'marking': {'lateralShare': 0.5, 'duties': {'FULL_BACK': ['CENTRE_FORWARD']}}}"
                .replace('\'', '"');
        assertEquals(0.5, BrainProfiles.parse(ok).marking().lateralShare);
    }

    @Test
    void theFirstDefenderJockeysAndTheCoverManHoldsTheBallGoalLine() {
        World s = new World(1888, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 10);
        int jockeys = 0;
        int coverTicks = 0;
        int coverGoalSide = 0;
        while (!s.play.fullTime()) {
            s.w.tick();
            long tick = s.w.tickCount();
            BallComponent ball = s.w.engine().getEntitiesFor(Family.all(BallComponent.class).get()).get(0)
                    .getComponent(BallComponent.class);
            for (Entity e : s.players) {
                BrainComponent br = e.getComponent(BrainComponent.class);
                if (br.jockeyUntil > tick) {
                    jockeys++;
                }
                if (br.role == Role.COVER.ordinal() && s.play.inPlay() && ball.z < 0.5
                        && tick - br.roleSince > s.w.params().tickHz) {
                    BodyComponent b = e.getComponent(BodyComponent.class);
                    if (!carried(s, b.team, ball)) {
                        continue; // a loose ball is a race, not a cover
                    }
                    int sign = s.play.attackSign(b.team);
                    coverTicks++;
                    coverGoalSide += sign * b.x < sign * ball.x ? 1 : 0;
                }
            }
        }
        System.out.println("B-08 jockey man-ticks " + jockeys + ", cover goal-side " + coverGoalSide + "/" + coverTicks);
        assertTrue(jockeys > 100, "first defenders jockey: " + jockeys);
        assertTrue(coverTicks > 0 && coverGoalSide > coverTicks * 0.6, "the cover man is goal-side of the ball: "
                + coverGoalSide + "/" + coverTicks);
    }

    /** An opponent of {@code team} has the ball at his feet (within 1.5 m, true positions). */
    private static boolean carried(World s, Team team, BallComponent ball) {
        for (Entity e : s.players) {
            BodyComponent o = e.getComponent(BodyComponent.class);
            double dx = o.x - ball.x;
            double dy = o.y - ball.y;
            if (o.team != team && dx * dx + dy * dy < 1.5 * 1.5) {
                return true;
            }
        }
        return false;
    }

    // ---- B-09 / S3-07 ----------------------------------------------------------------------------------------------

    @Test
    void aSideOnTheBallSendsItsForwardsToSpacedSupportSpots() {
        World s = new World(1888, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 10);
        int[] most = new int[2];
        int live = 0;
        while (!s.play.fullTime()) {
            s.w.tick();
            for (int t = 0; t < 2; t++) {
                TeamPhaseComponent ph = s.phases[t];
                boolean support = ph.spotCount > 0 && ph.spotKind[0] == TeamPhaseComponent.SPOT_SUPPORT;
                if (!support) {
                    continue;
                }
                live++;
                most[t] = Math.max(most[t], ph.spotCount);
                assertTrue(ph.owner() == 1, "only the side on the ball has spots");
                for (int k = 0; k < ph.spotCount; k++) {
                    BodyComponent b = s.ds.bodyOf(ph.spotMan[k]);
                    assertEquals(t, b.team.ordinal(), "a spot goes to a man of the side");
                    assertTrue(b.slot >= 6 || ph.spotCount < 3, "forwards first: slot " + b.slot);
                    for (int q = 0; q < k; q++) {
                        double dx = ph.spotX[k] - ph.spotX[q];
                        double dy = ph.spotY[k] - ph.spotY[q];
                        assertTrue(Math.sqrt(dx * dx + dy * dy) >= s.w.params().ai.spotSepM - 1e-9, "spots apart");
                        assertTrue(ph.spotMan[k] != ph.spotMan[q], "one man a spot");
                    }
                }
            }
        }
        System.out.println("B-09 support-spot side-ticks " + live + ", most spots home/away " + most[0] + "/" + most[1]);
        assertEquals(3, most[0], "a combination side uses three spots");
        assertEquals(1, most[1], "a dribbling side one (its backers-up stay)");
    }

    @Test
    void plansStillComeOffWithTheSpotsFeedingTheSymbols() {
        World s = new World(1888, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 15);
        s.play();
        long made = s.phases[0].board.made + s.phases[1].board.made;
        System.out.println("S3-07 plans made with support spots: " + made);
        assertTrue(made > 10, "plans are made around the spot men: " + made);
    }

    @Test
    void withoutSupportSpotsNoSideHasSpots() {
        PhysicsParams params = new PhysicsParams();
        params.ai.supportSpots = false;
        World s = new World(1888, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 2, params,
                TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamSheet.stub(Shape.TWO_THREE_FIVE));
        while (!s.play.fullTime()) {
            s.w.tick();
            assertEquals(0, s.phases[0].spotCount + s.phases[1].spotCount);
        }
    }

    // ---- B-11 ------------------------------------------------------------------------------------------------------

    @Test
    void headingReadinessGrowsWithTheEra() {
        assertEquals(0.45, RulesProfile.season1888().headingReadiness(), 1e-12);
        assertTrue(RulesProfile.forSeason(1900).headingReadiness() > 0.75);
        assertEquals(0.85, RulesProfile.forSeason(1925).headingReadiness(), 1e-12);
    }

    @Test
    void menWhoHeadWinTheAirAndMenWhoDoNotBringItDown() {
        World headers = new World(1888, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 15, new PhysicsParams(),
                aerialSheet(21, 21, 21), aerialSheet(21, 21, 21));
        headers.play();
        World ground = new World(1888, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 15, new PhysicsParams(),
                aerialSheet(5, 5, 5), aerialSheet(5, 5, 5));
        ground.play();
        ActionSystem h = headers.actions();
        ActionSystem g = ground.actions();
        String line = "headers " + h.headers() + " (duels " + h.aerialDuels() + ", chest " + h.chestControls()
                + ") vs " + g.headers() + " (chest " + g.chestControls() + ")";
        System.out.println("B-11 " + line);
        assertTrue(h.headers() > 3 * Math.max(1, g.headers()), "men who head, head: " + line);
        assertTrue(g.chestControls() > g.headers(), "men who do not bring it down on the chest: " + line);
    }

    /**
     * ENG-FIX1: two sides of headers contest high balls: the marker and the cover man jump with the man going for it,
     * and a header the other side's man jumps for (within his reach plus {@code duelReachM}) is an aerial duel, won by
     * jumping, heading (era-weighted), strength, courage and reach. With the duel and the contest off (the
     * pre-ENG-FIX1 play) the duels nearly vanish.
     */
    @Test
    void headersAreContestedInTheAir() {
        PhysicsParams offParams = new PhysicsParams();
        offParams.action.duelReachM = 0;
        offParams.ai.aerialContestM = 0;
        long[] on = new long[2];
        long[] off = new long[2];
        for (long seed : new long[] { 1888, 1889, 1890 }) {
            for (boolean duel : new boolean[] { true, false }) {
                World w = new World(seed, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 20,
                        duel ? new PhysicsParams() : offParams, aerialSheet(21, 21, 21), aerialSheet(21, 21, 21));
                w.play();
                long[] sum = duel ? on : off;
                sum[0] += w.actions().aerialDuels();
                sum[1] += w.actions().headers();
            }
        }
        String line = "duels " + on[0] + " of " + on[1] + " headers vs " + off[0] + " of " + off[1]
                + " with the duel off, 3 matches";
        System.out.println("ENG-FIX1 " + line);
        assertTrue(on[0] >= 4, "headers are contested: " + line);
        assertTrue(on[0] >= 2 * Math.max(1, off[0]), "the duel and the contest make them: " + line);
    }

    // ---- B-10 ------------------------------------------------------------------------------------------------------

    @Test
    void wideInTheLastThirdTwoMenRunForThePostsAndOneRushesTheKeeper() {
        World s = new World(1888, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 15);
        int nearPost = 0;
        int farPost = 0;
        int rush = 0;
        while (!s.play.fullTime()) {
            s.w.tick();
            for (TeamPhaseComponent ph : s.phases) {
                for (int k = 0; k < ph.spotCount; k++) {
                    nearPost += ph.spotKind[k] == TeamPhaseComponent.SPOT_NEAR_POST ? 1 : 0;
                    farPost += ph.spotKind[k] == TeamPhaseComponent.SPOT_FAR_POST ? 1 : 0;
                    rush += ph.spotKind[k] == TeamPhaseComponent.SPOT_RUSH ? 1 : 0;
                    if (ph.spotKind[k] != TeamPhaseComponent.SPOT_SUPPORT) {
                        assertTrue(s.ds.bodyOf(ph.spotMan[k]).slot >= 6, "goalmouth runs are forwards'");
                    }
                }
            }
        }
        System.out.println("B-10 near/far/rush side-ticks " + nearPost + "/" + farPost + "/" + rush + ", crosses "
                + s.actions().crosses());
        assertTrue(nearPost > 0 && farPost > 0 && rush > 0, nearPost + "/" + farPost + "/" + rush);
    }

    // ---- determinism -----------------------------------------------------------------------------------------------

    @Test
    void theSameSeedPlaysTheSameMatch() {
        long[] h = new long[2];
        for (int run = 0; run < 2; run++) {
            World s = new World(42, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 3);
            s.play();
            h[run] = s.w.stateHash();
        }
        assertEquals(h[0], h[1]);
    }
}
