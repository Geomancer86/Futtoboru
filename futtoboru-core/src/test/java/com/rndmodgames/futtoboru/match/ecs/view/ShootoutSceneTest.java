package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.PenaltyShootout;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.watch.ShootoutPlan;

/**
 * ER66-09b: a level tie of 1970-71 plays its shoot-out phase on the ECS pitch, and the kicks shown are the kicks the
 * record keeps ({@code Match.shootout*}, played once by {@link PenaltyShootout} on {@code shootout:<match id>}): the same
 * takers in the same order, each ball in the net, saved or wide as recorded, the running score ending at the record's.
 * The phase is view only: no tick runs and the state hash does not move.
 */
class ShootoutSceneTest {

    private static final long MATCH_ID = 4242L;
    private static final long HOME = 1L;
    private static final long AWAY = 2L;
    /** The home substitute who came on at 70' for the man in slot 9. */
    private static final long SUB_ID = 1200L;

    private final PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());

    private static Club club(long id) {
        Club c = new Club();
        c.setId(id);
        List<Player> men = new ArrayList<>();
        TeamSheet sheet = new TeamSheet(id, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = man(id * 1000 + 100 + s, "Man" + id + "_" + s, 6 + s);
            men.add(p);
            sheet.setPlayerId(s, p.getId());
        }
        if (id == HOME) {
            men.add(man(SUB_ID, "Sub", 20)); // the best from the spot: first on the list once he is on
            sheet.setBench(List.of(SUB_ID));
        }
        c.setPlayers(men);
        c.setTeamSheet(sheet);
        return c;
    }

    private static Player man(long id, String surname, float penalties) {
        Person person = new Person();
        person.setId(id + 50_000);
        person.setLastname(surname);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPenaltyKicks(penalties);
        return p;
    }

    /** A 1970-71 European tie level at the whistle, its shoot-out played and recorded as the resolver does. */
    private static Match levelTie(Club home, Club away, long seed) {
        Match m = new Match();
        m.setId(MATCH_ID);
        m.setHomeClubId(HOME);
        m.setAwayClubId(AWAY);
        m.setMatchType(Match.CUP_MATCH);
        m.setMatchDateTime(LocalDateTime.of(1970, 10, 21, 19, 30));
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        m.setHomeSheet(home.getTeamSheet());
        m.setAwaySheet(away.getTeamSheet());
        m.addSubstitution(new Substitution(HOME, 70, HOME * 1000 + 109, SUB_ID, Substitution.Reason.TACTICAL));
        PenaltyShootout.OnPitch homeOn = PenaltyShootout.onPitch(m.getHomeSheet(), m.getSubstitutions(), HOME);
        PenaltyShootout.OnPitch awayOn = PenaltyShootout.onPitch(m.getAwaySheet(), m.getSubstitutions(), AWAY);
        PenaltyShootout.Side h = PenaltyShootout.side(
                PenaltyShootout.takers(m.getHomeSheet(), homeOn, TeamSheets.squadById(home)),
                PenaltyShootout.keeperSkill(awayOn, TeamSheets.squadById(away)));
        PenaltyShootout.Side a = PenaltyShootout.side(
                PenaltyShootout.takers(m.getAwaySheet(), awayOn, TeamSheets.squadById(away)),
                PenaltyShootout.keeperSkill(homeOn, TeamSheets.squadById(home)));
        PenaltyShootout.record(m, PenaltyShootout.play(h, a,
                RandomSource.seeded(seed).fork(PenaltyShootout.STREAM + MATCH_ID)));
        return m;
    }

    /** What the drawn ball says became of a kick, by the goal frame alone. */
    private ShootoutScene.Outcome seen(ShootoutScene s, double x, double y, double z) {
        if (s.inGoal(x, y, z)) {
            return ShootoutScene.Outcome.SCORED;
        }
        boolean wideOrOver = Math.abs(y) >= pitch.goalMouthHalfWidth() || z >= pitch.crossbarUndersideZ();
        return wideOrOver ? ShootoutScene.Outcome.MISSED : ShootoutScene.Outcome.SAVED;
    }

    @Test
    void theKicksShownAreTheRecordsKicksTakerForTakerAndOutcomeForOutcome() {
        Club home = club(HOME);
        Club away = club(AWAY);
        for (long seed = 1; seed <= 12; seed++) {
            Match m = levelTie(home, away, seed);
            List<PenaltyShootout.Kick> record = PenaltyShootout.decode(m.getShootoutKicks());
            List<ShootoutScene.Kick> shown = ShootoutPlan.of(m, home, away);
            assertEquals(record.size(), shown.size(), "seed " + seed);
            ShootoutScene s = new ShootoutScene(pitch, shown);
            PenaltyShootout.OnPitch homeOn = PenaltyShootout.onPitch(m.getHomeSheet(), m.getSubstitutions(), HOME);
            double[] ball = new double[3];
            for (int i = 0; i < record.size(); i++) {
                PenaltyShootout.Kick k = record.get(i);
                ShootoutScene.Kick v = shown.get(i);
                assertEquals(k.home() ? Team.HOME : Team.AWAY, v.side());
                Club club = k.home() ? home : away;
                Long playerId = club.getTeamSheet().getPlayerId(v.takerSlot());
                if (k.home()) {
                    playerId = homeOn.ids().get(v.takerSlot()); // the man in that slot at the whistle
                }
                assertEquals(k.takerId(), TeamSheets.squadById(club).get(playerId).getPerson().getId(),
                        "the record's taker stands in the slot shown");
                assertEquals(0, v.keeperSlot(), "the other side's keeper in goal");
                assertTrue(s.ballAt(ShootoutScene.kickLands(i) + 0.3, ball));
                assertEquals(ShootoutPlanOutcome.of(k), seen(s, ball[0], ball[1], ball[2]), "seed " + seed + " kick " + i);
            }
            assertArrayEquals(new int[] { m.getShootoutHome(), m.getShootoutAway() }, s.score(s.totalSeconds()),
                    "the running score ends at the record's");
            assertEquals(record.size() - 1, s.lastShown(s.totalSeconds()), "the scene ends at the deciding kick");
        }
    }

    private static final class ShootoutPlanOutcome {
        static ShootoutScene.Outcome of(PenaltyShootout.Kick k) {
            return ShootoutScene.Outcome.valueOf(k.result().name());
        }
    }

    @Test
    void theSubstituteWhoCameOnTakesHisKickAndTheManTakenOffNever() {
        Club home = club(HOME);
        Club away = club(AWAY);
        Match m = levelTie(home, away, 3L);
        List<PenaltyShootout.Kick> record = PenaltyShootout.decode(m.getShootoutKicks());
        long subPerson = SUB_ID + 50_000;
        long offPerson = HOME * 1000 + 109 + 50_000;
        PenaltyShootout.Kick firstHome = record.stream().filter(PenaltyShootout.Kick::home).findFirst().orElseThrow();
        assertEquals(subPerson, firstHome.takerId(), "the substitute, best from the spot, kicks first");
        assertTrue(record.stream().noneMatch(k -> Long.valueOf(offPerson).equals(k.takerId())), "the man taken off");
        List<ShootoutScene.Kick> shown = ShootoutPlan.of(m, home, away);
        int at = record.indexOf(firstHome);
        assertEquals(9, shown.get(at).takerSlot(), "shown in the place he took");
        assertEquals("Sub", ShootoutPlan.takerNames(m, home, away).get(at));
    }

    @Test
    void anEcsMatchLevelAtTheWhistlePlaysThePhaseWithoutATickOrAMovedBit() {
        Club home = club(HOME);
        Club away = club(AWAY);
        Match m = levelTie(home, away, 5L);
        EcsMatchEngine.Live live = null;
        for (long seed = 1; seed <= 20 && live == null; seed++) { // a short match left level at the whistle
            EcsMatchEngine.Live l = new EcsMatchEngine().start(new EcsMatchInput("so" + seed,
                    new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1),
                    RandomSource.seeded(seed).fork("match:so" + seed));
            while (!l.finished()) {
                l.tick();
            }
            if (l.homeGoals() == l.awayGoals()) {
                live = l;
            }
        }
        assertNotNull(live, "a level match");
        MatchWorld world = live.world();
        MatchViewer viewer = new MatchViewer(world, MatchViewerTest.frame(), MatchViewerTest.clock(world));
        viewer.frame(0.1);
        long hash = world.stateHash();
        long tick = world.tickCount();
        int recorded = viewer.recorder().size();
        ShootoutScene s = new ShootoutScene(pitch, ShootoutPlan.of(m, home, away));
        viewer.setShootout(s);
        int kicks = s.kicks().size();
        ShootoutScene.Outcome[] drawn = new ShootoutScene.Outcome[kicks];
        boolean[] takerAtSpot = new boolean[kicks];
        int ticks = 0;
        for (int f = 0; f < 10_000 && s.active(); f++) {
            ticks += viewer.frame(0.05);
            double t = s.time();
            int k = s.kickAt(t);
            if (k < 0 || drawn[k] != null || t < ShootoutScene.kickLands(k) + 0.3) {
                continue;
            }
            ShootoutScene.Kick kick = s.kicks().get(k);
            InterpolationPass pass = viewer.interpolation();
            for (int i = 0; i < pass.size(); i++) {
                ViewTransform vt = pass.get(i);
                IdentityComponent id = vt.entity.getComponent(IdentityComponent.class);
                BodyComponent body = vt.entity.getComponent(BodyComponent.class);
                if (id != null && id.role == SpawnRole.BALL) {
                    drawn[k] = seen(s, vt.x, vt.y, vt.z);
                } else if (body != null && body.team == kick.side() && body.slot == kick.takerSlot()) {
                    takerAtSpot[k] = Math.abs(vt.x - (s.spotX() + 0.4)) < 0.01 && Math.abs(vt.y) < 0.01;
                }
            }
        }
        assertFalse(s.active(), "the phase ends");
        List<PenaltyShootout.Kick> record = PenaltyShootout.decode(m.getShootoutKicks());
        for (int k = 0; k < kicks; k++) {
            assertEquals(ShootoutPlanOutcome.of(record.get(k)), drawn[k], "kick " + k + " drawn as recorded");
            assertTrue(takerAtSpot[k], "kick " + k + ": the taker at the spot");
        }
        assertEquals(0, ticks, "no tick runs while the kicks are shown");
        assertEquals(tick, world.tickCount());
        assertEquals(hash, world.stateHash());
        assertEquals(recorded, viewer.recorder().size(), "nothing is recorded while it plays");
    }

    @Test
    void phasesRunInOrderAndSkipEndsIt() {
        List<ShootoutScene.Kick> kicks = List.of(
                new ShootoutScene.Kick(Team.HOME, 10, 0, ShootoutScene.Outcome.SCORED),
                new ShootoutScene.Kick(Team.AWAY, 10, 0, ShootoutScene.Outcome.SAVED));
        ShootoutScene s = new ShootoutScene(pitch, kicks);
        assertEquals(ShootoutScene.Phase.GATHER, s.phaseAt(0.1));
        double k0 = ShootoutScene.kickStart(0);
        assertEquals(ShootoutScene.Phase.WALK, s.phaseAt(k0 + 0.1));
        assertEquals(ShootoutScene.Phase.RUN_UP, s.phaseAt(k0 + ShootoutScene.WALK_SECONDS + 0.1));
        assertEquals(ShootoutScene.Phase.FLIGHT, s.phaseAt(ShootoutScene.kickLands(0) - 0.1));
        assertEquals(ShootoutScene.Phase.HOLD, s.phaseAt(ShootoutScene.kickLands(0) + 0.1));
        assertArrayEquals(new int[] { 0, 0 }, s.score(ShootoutScene.kickLands(0) - 0.01), "not before it lands");
        assertArrayEquals(new int[] { 1, 0 }, s.score(ShootoutScene.kickLands(0)));
        assertEquals(ShootoutScene.Phase.DONE, s.phaseAt(s.totalSeconds()));
        s.advance(1);
        assertTrue(s.active());
        s.skip();
        assertFalse(s.active());
        assertFalse(s.override(0, new ActorSprites.Pose()));
    }
}
