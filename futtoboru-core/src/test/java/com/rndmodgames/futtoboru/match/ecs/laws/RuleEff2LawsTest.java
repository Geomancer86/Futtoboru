package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * RULE-EFF2: the 1898 added time and the 1903 advantage in the ECS engine, each the season before and the season it
 * comes in, from the shipped era data. Before its day neither draws a number nor touches the state hash, so 1888-89
 * (and every season to 1897-98) plays bit for bit as before. Both engines read the same era parameters; the laws are
 * the same for every club.
 */
class RuleEff2LawsTest {

    private static final EraProfile ERA = EraProfile.loadDefault();

    private static RulesProfile on(int y, int m, int d) {
        return RulesProfile.fromEra(ERA.at(LocalDate.of(y, m, d)), m >= 7 ? y : y - 1);
    }

    @Test
    void eachLawReachesTheEngineOnItsDay() {
        assertFalse(on(1898, 8, 31).addedTime());
        assertTrue(on(1898, 9, 1).addedTime());
        assertFalse(on(1903, 8, 31).advantage());
        assertTrue(on(1903, 9, 1).advantage());
        assertTrue(on(1903, 9, 1).directFreeKicks(), "the same event: direct free kicks");
        for (int y = 1888; y <= 1905; y++) {
            RulesProfile shipped = RulesProfile.fromEra(ERA.at(LocalDate.of(y, 10, 1)), y);
            assertEquals(y >= 1898, shipped.addedTime(), "added time " + y);
            assertEquals(y >= 1903, shipped.advantage(), "advantage " + y);
            assertEquals(RulesProfile.forSeason(y).addedTime(), shipped.addedTime(), "season table " + y);
            assertEquals(RulesProfile.forSeason(y).advantage(), shipped.advantage(), "season table " + y);
        }
    }

    /** PACK-98: IFAB 1898, only intentional handling is an offence (core ifab-1898-intentional-handling-pushing). */
    @Test
    void intentionalHandlingOnlyFromSeptember1898() {
        assertFalse(on(1898, 8, 31).handballIntentOnly());
        assertTrue(on(1898, 9, 1).handballIntentOnly());
        for (int y = 1888; y <= 1905; y++) {
            RulesProfile shipped = RulesProfile.fromEra(ERA.at(LocalDate.of(y, 10, 1)), y);
            assertEquals(y >= 1898, shipped.handballIntentOnly(), "intentional handling " + y);
            assertEquals(RulesProfile.forSeason(y).handballIntentOnly(), shipped.handballIntentOnly(), "table " + y);
        }
        double evidence = new LawsParams().instinctiveHandballEvidence;
        assertTrue(evidence > 0 && evidence < 1, "a reflex is weaker evidence than a clear handball");
    }

    // ---- 1903: the advantage ---------------------------------------------------------------------------------------

    /** A charge from behind on the away man while his side has the ball in the home half (home defends west). */
    private static LawRecord foulWithTheBall(int season, double ballX, Entity[] e) {
        PhysicsParams p = Laws.params(season);
        p.laws.advantageShare = 1;
        MatchWorld w = AppealTest.chargeScene(p, Position.HALF_BACK, 0, e);
        Laws.place(e[2], ballX, 20);
        PossessionComponent poss = e[2].getComponent(PossessionComponent.class);
        assertNotNull(poss, "the action system put possession on the ball");
        poss.lastTouchTeam = Team.AWAY.ordinal();
        return AppealTest.runToFoulAppeal(w);
    }

    @Test
    void from1903TheRefereeLetsAFouledAttackGoOn() {
        Entity[] e = new Entity[3];
        LawRecord before = foulWithTheBall(1902, -20, e);
        assertNotNull(before);
        assertTrue(before.given);
        assertEquals(RestartType.FREE_KICK.ordinal(), before.restartType, "1902-03: always a free kick");
        assertTrue(Laws.state(e[2]).stopped());

        LawRecord after = foulWithTheBall(1903, -20, e);
        assertNotNull(after);
        assertTrue(after.given, "the foul is upheld");
        assertEquals(-1, after.restartType, "1903-04: play goes on for the advantage");
        assertTrue(Laws.state(e[2]).inPlay());
        assertEquals(1, Laws.state(e[2]).foulsGiven);
    }

    @Test
    void noAdvantageForASideInItsOwnHalf() {
        Entity[] e = new Entity[3];
        LawRecord r = foulWithTheBall(1903, 20, e);
        assertNotNull(r);
        assertTrue(r.given);
        assertEquals(RestartType.FREE_KICK.ordinal(), r.restartType, "a free kick helps them more");
    }

    // ---- 1898: added time ------------------------------------------------------------------------------------------

    /** Ticks until half-time in a world with one-minute halves and a ball that is never kicked off (all dead time). */
    private static long ticksToHalfTime(int season, PlayStateComponent[] out) {
        PhysicsParams p = Laws.params(season);
        p.laws.addedTimeShare = 0.5;
        MatchWorld w = Laws.world(p, 3);
        Entity ball = Laws.ball(w, 0, 0, 1.0);
        PlayStateComponent s = Laws.state(ball);
        out[0] = s;
        for (long t = 1; t < 10_000; t++) {
            w.tick();
            if (s.half == 2) {
                return t;
            }
        }
        throw new AssertionError("no half-time");
    }

    @Test
    void from1898TheRefereeAddsTheTimeLost() {
        PlayStateComponent[] s = new PlayStateComponent[1];
        long before = ticksToHalfTime(1897, s);
        assertEquals(0, s[0].addedFirst, "1897-98: the half ends on the minute");
        assertEquals(0, s[0].deadTicksThisHalf, "nothing counted before 1898");
        long half = s[0].halfTicks;
        assertEquals(half, before);

        long after = ticksToHalfTime(1898, s);
        assertTrue(s[0].addedFirst > 0, "1898-99: time added");
        assertEquals(half + s[0].addedFirst, after);
        assertTrue(s[0].addedFirst <= Math.round(new LawsParams().addedTimeMaxSeconds * 30));
    }

    @Test
    void theLogCountsTheSecondHalfFromItsOwnKickOff() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        long half = 45L * 60 * 30;
        assertEquals(46, log.minuteOf(half));
        log.setFirstHalfAddedTicks(90 * 30);
        assertEquals(45, log.minuteOf(half + 60 * 30), "added time is the 45th minute");
        assertEquals(46, log.minuteOf(half + 90 * 30));
        MatchEventLog back = MatchEventLog.decode(log.encode());
        assertNotNull(back);
        assertEquals(90 * 30, back.firstHalfAddedTicks(), "saved and read back");
        MatchEventLog plain = new MatchEventLog(30, 45, -1, 0);
        assertEquals(0, MatchEventLog.decode(plain.encode()).firstHalfAddedTicks(), "the old form reads as none");
    }
}
