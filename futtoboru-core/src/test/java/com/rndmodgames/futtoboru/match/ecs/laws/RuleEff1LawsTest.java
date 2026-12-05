package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Restart;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.pitch.Vec3;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.RuleEff1Fixture;

/**
 * RULE-EFF1: the 1889-1893 laws with effects in the ECS engine, each the season before and the season it comes in:
 * the referee's free kick for dangerous play without appeal (1889), no goal from a goal kick (1890), the referee
 * acting without appeal (1891), the 1891 markings, the kicker's second touch and dangerous play (1892), pushing a
 * penalty offence (1893), and the 1889 ball weight. No officials in these worlds: the truth decides an appeal. The
 * 1891 markings, 1892 and 1893 laws still wait in staging (D42), so the era here is core plus {@link RuleEff1Fixture}.
 */
class RuleEff1LawsTest {

    private static final EraProfile ERA = RuleEff1Fixture.profile();
    private static final EraProfile SHIPPED = EraProfile.loadDefault();
    private static final double HL = Laws.PITCH.halfLength();

    private static EraProfile.Resolved at(int y, int m, int d) {
        return ERA.at(LocalDate.of(y, m, d));
    }

    private static RulesProfile on(int y, int m, int d) {
        return RulesProfile.fromEra(at(y, m, d), m >= 7 ? y : y - 1);
    }

    /** {@link Laws#params} with the laws of {@code season} from the era with the staged laws (a March day). */
    private static PhysicsParams params(int season) {
        PhysicsParams p = Laws.params(season);
        p.rules = on(season + 1, 3, 1);
        return p;
    }

    // ---- era data to RulesProfile ----------------------------------------------------------------------------------

    @Test
    void eachLawReachesTheEngineOnItsDay() {
        assertFalse(on(1889, 8, 31).refereeFreeKickWithoutAppeal());
        assertTrue(on(1889, 9, 1).refereeFreeKickWithoutAppeal());
        assertTrue(on(1890, 8, 31).goalDirectFromGoalKick());
        assertFalse(on(1890, 9, 1).goalDirectFromGoalKick());
        assertFalse(on(1891, 8, 31).refereeActsWithoutAppeal());
        assertTrue(on(1891, 9, 1).refereeActsWithoutAppeal());
        assertTrue(on(1892, 8, 31).penaltyKickerSecondTouch());
        assertFalse(on(1892, 9, 1).penaltyKickerSecondTouch());
        assertFalse(on(1892, 8, 31).dangerousPlay());
        assertTrue(on(1892, 9, 1).dangerousPlay());
        assertFalse(on(1893, 8, 31).penaltyForPushing());
        assertTrue(on(1893, 9, 1).penaltyForPushing());
        assertEquals(RulesProfile.season1888(), on(1889, 3, 2), "1888-89 reads the 1888 laws");
        for (int y = 1888; y <= 1896; y++) {
            RulesProfile shipped = RulesProfile.fromEra(SHIPPED.at(LocalDate.of(y, 10, 1)), y);
            assertEquals(RulesProfile.forSeason(y), shipped, "season " + y);
            assertTrue(shipped.penaltyKickerSecondTouch() && !shipped.dangerousPlay() && !shipped.penaltyForPushing(),
                    "the staged laws are not in core before 15 Dec (D42)");
        }
    }

    @Test
    void the1891MarkingsComeWithThePenaltyLaw() {
        assertEquals("NONE", at(1891, 8, 31).getString("rules.penaltyArea"));
        assertEquals("LINE_1891", at(1891, 9, 1).getString("rules.penaltyArea"));
        assertTrue(new PitchGeometry(PitchParams.forEra(at(1891, 9, 1), 110, 70))
                .penaltyLineX(com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd.WEST).isPresent());
        assertTrue(new PitchGeometry(PitchParams.forEra(at(1891, 8, 31), 110, 70))
                .penaltyLineX(com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd.WEST).isEmpty());
    }

    @Test
    void theBallIsHeldInsideThe1889WeightLimits() {
        assertEquals(0, at(1889, 8, 31).getDouble("ball.massMinG"));
        assertEquals(369, at(1889, 9, 1).getDouble("ball.massMinG"));
        assertEquals(425, at(1889, 9, 1).getDouble("ball.massMaxG"));
        // the 400 g ball of the day was already lawful: it plays the same before and after
        assertEquals(400, PhysicsParams.legalBallMassG(at(1889, 8, 31)), 1e-9);
        assertEquals(400, PhysicsParams.legalBallMassG(at(1889, 9, 1)), 1e-9);
        assertEquals(0.400, new PhysicsParams().withEra(at(1889, 9, 1), 1889).ballDryMassKg, 1e-12);
        assertEquals(400, PhysicsParams.legalBallMassG(at(1937, 9, 1)), 1e-9, "inside 397-454 g too");
    }

    // ---- 1889: the referee's free kick for dangerous play ----------------------------------------------------------

    /** A charge from behind nobody appeals; the referee's danger share sure; {@code dangerAt} the danger impulse. */
    private static LawRecord unappealedCharge(int season, double dangerAt, Entity[] e) {
        PhysicsParams p = params(season);
        p.laws.appealFoul = 0;
        p.laws.refereeDangerShare = 1;
        p.laws.refereeDiscretionShare = 0;
        p.laws.dangerousImpulseNs = dangerAt;
        MatchWorld w = AppealTest.chargeScene(p, Position.HALF_BACK, 0, e);
        return AppealTest.runToFoulAppeal(w);
    }

    @Test
    void from1889TheRefereeGivesADangerousFoulNobodyAppealed() {
        Entity[] e = new Entity[3];
        assertNull(unappealedCharge(1888, 0, e), "1888-89: no appeal, no free kick");
        assertEquals(0, Laws.state(e[2]).foulsGiven);
        LawRecord r = unappealedCharge(1889, 0, e);
        assertNotNull(r, "1889-90: the referee stops play himself");
        assertTrue(r.given);
        assertEquals(1, Laws.state(e[2]).foulsGiven);
        assertNull(unappealedCharge(1889, 1e9, e), "1889-90: a foul not dangerous still waits for an appeal");
    }

    // ---- 1891: the referee acts without appeal ---------------------------------------------------------------------

    private static LawRecord unappealedOrdinaryCharge(int season, Entity[] e) {
        PhysicsParams p = params(season);
        p.laws.appealFoul = 0;
        p.laws.refereeDangerShare = 0;
        p.laws.refereeDiscretionShare = 1;
        MatchWorld w = AppealTest.chargeScene(p, Position.HALF_BACK, 0, e);
        LawRecord r = AppealTest.runToFoulAppeal(w);
        if (r != null) {
            assertEquals(1, Laws.laws(w).ownCalls());
        }
        return r;
    }

    @Test
    void from1891TheRefereeOnTheFieldTakesUpAFoulHimself() {
        Entity[] e = new Entity[3];
        assertNull(unappealedOrdinaryCharge(1890, e), "1890-91: no appeal, play on");
        LawRecord r = unappealedOrdinaryCharge(1891, e);
        assertNotNull(r, "1891-92: the referee gives it unappealed");
        assertEquals(LawRecord.FOUL_FROM_BEHIND, r.foulKind);
        assertTrue(r.given);
    }

    // ---- 1892: dangerous play --------------------------------------------------------------------------------------

    /** A fair charge face on, hard enough to floor the man; dangerous from impulse 0. */
    private static LawRecord fairChargeFaceOn(int season, Entity[] e) {
        PhysicsParams p = params(season);
        p.laws.dangerousImpulseNs = 0;
        p.laws.refereeDangerShare = 0;
        p.laws.refereeDiscretionShare = 0;
        MatchWorld w = Laws.world(p, 11);
        Entity a = Laws.player(w, Team.HOME, Position.CENTRE_FORWARD, -1.0, 0, 0);
        Entity b = Laws.player(w, Team.AWAY, Position.INSIDE_LEFT, 0, 0, StrictMath.PI);
        Entity ball = Laws.ball(w, 20, 20, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        Laws.body(a).vx = 9;
        a.getComponent(MoveCommand.class).set(9, 0).charge = true;
        e[0] = a;
        e[1] = b;
        e[2] = ball;
        return AppealTest.runToFoulAppeal(w);
    }

    @Test
    void from1892ADangerousFairChargeIsAFoul() {
        Entity[] e = new Entity[3];
        LawRecord before = fairChargeFaceOn(1891, e);
        assertNotNull(before, "the man went down and his side claimed it");
        assertEquals(LawRecord.FOUL_ROUGH, before.foulKind);
        assertFalse(before.given, "1891-92: a fair charge, however hard");
        LawRecord after = fairChargeFaceOn(1892, e);
        assertNotNull(after);
        assertEquals(LawRecord.FOUL_ROUGH, after.foulKind);
        assertTrue(after.given, "1892-93: dangerous play is a foul");
        assertEquals(RestartType.FREE_KICK.ordinal(), after.restartType);
    }

    // ---- 1893: pushing a penalty offence ---------------------------------------------------------------------------

    /** An away forward pushed from behind by a home back near the west goal (home defends west), ball at his feet. */
    private static LawRecord pushInTheZone(int season) {
        PhysicsParams p = params(season);
        p.laws.appealPush = 1;
        p.laws.appealTrip = 1;
        p.laws.penaltyAwardShare = 1;
        MatchWorld w = Laws.world(p, 11);
        Laws.laws(w).setPitch(new PitchGeometry(PitchParams.forSeason(season, 110, 70)));
        Entity a = Laws.player(w, Team.HOME, Position.FULL_BACK, -HL + 7, 0, StrictMath.PI);
        Laws.player(w, Team.AWAY, Position.CENTRE_FORWARD, -HL + 6, 0, StrictMath.PI);
        Entity ball = Laws.ball(w, 0, 20, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        Laws.place(ball, -HL + 5, 0);
        Laws.body(a).vx = -6;
        a.getComponent(MoveCommand.class).set(-6, 0);
        for (int t = 0; t < 30; t++) {
            w.tick();
            LawRecord r = Laws.find(w, LawRecord.FOUL);
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    @Test
    void from1893APushInTheZoneIsAPenalty() {
        LawRecord before = pushInTheZone(1892);
        assertNotNull(before);
        assertEquals(LawRecord.FOUL_PUSH, before.foulKind);
        assertTrue(before.given);
        assertEquals(RestartType.FREE_KICK.ordinal(), before.restartType, "1892-93: a free kick, not a penalty");
        LawRecord after = pushInTheZone(1893);
        assertNotNull(after);
        assertEquals(LawRecord.FOUL_PUSH, after.foulKind);
        assertEquals(RestartType.PENALTY_KICK.ordinal(), after.restartType, "1893-94: a penalty");
    }

    // ---- 1892: the penalty kicker may not play the ball twice ------------------------------------------------------

    /** Home takes a penalty, then the taker plays the ball again before anyone else. */
    private static MatchWorld secondTouchScene(int season, Entity[] out) {
        PhysicsParams p = params(season);
        MatchWorld w = Laws.world(p, 7);
        double spot = HL - 12 * PitchParams.YARD;
        Entity taker = Laws.player(w, Team.HOME, Position.CENTRE_FORWARD, spot - 0.6, 0, 0);
        Laws.player(w, Team.AWAY, Position.GOALKEEPER, HL - 0.5, 8, StrictMath.PI);
        Entity ball = Laws.ball(w, 0, 0, 45);
        w.tick();
        Laws.laws(w).award(new Restart(RestartType.PENALTY_KICK, Team.HOME, new Vec3(spot, 0, 0), false, true, false));
        Laws.cmd(taker).set(ActionIntent.DRIBBLE_TOUCH, spot + 3, 0, 0, 0.2, 15);
        w.tick();
        assertNotNull(Laws.find(w, LawRecord.RESTART_TAKEN), "the kick is taken");
        assertTrue(Laws.state(ball).inPlay());
        // the ball comes back to him with nobody else touching it
        Laws.place(ball, Laws.body(taker).x + 0.5, Laws.body(taker).y);
        Laws.cmd(taker).set(ActionIntent.DRIBBLE_TOUCH, HL, 0, 0, 0.3, 15);
        w.tick();
        out[0] = taker;
        out[1] = ball;
        return w;
    }

    @Test
    void from1892ThePenaltyTakersSecondTouchIsAFreeKick() {
        Entity[] e = new Entity[2];
        MatchWorld before = secondTouchScene(1891, e);
        assertNull(Laws.find(before, LawRecord.SECOND_TOUCH), "1891-92: he may follow up");
        assertTrue(Laws.state(e[1]).inPlay());
        assertEquals(0, Laws.laws(before).secondTouches());

        MatchWorld after = secondTouchScene(1892, e);
        LawRecord r = Laws.find(after, LawRecord.SECOND_TOUCH);
        assertNotNull(r, "1892-93: the second touch is an offence");
        assertEquals(Laws.index(e[0]), r.offender);
        assertEquals(Team.AWAY.ordinal(), r.restartTeam);
        assertEquals(RestartType.FREE_KICK.ordinal(), r.restartType);
        assertTrue(Laws.state(e[1]).stopped());
        assertEquals(1, Laws.laws(after).secondTouches());
    }
}
