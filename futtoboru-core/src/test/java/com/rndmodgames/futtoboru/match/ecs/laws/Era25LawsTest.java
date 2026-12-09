package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartLaws;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ERA-25: the law epoch 1903-1925 as dated era rules the ECS engine reads from the match's day, each law the day before
 * and the day it comes in: goal direct from a free kick (1903), no offside in the own half (1907), the keeper's hands
 * only in his penalty area (1912), ten yards at a free kick (1913), no offside from a throw-in (1920), goal direct from
 * a corner (1924), offside with two opponents instead of three (1925). The 1888-89 day reads exactly the 1888 Laws.
 */
class Era25LawsTest {

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final double YD = PitchParams.YARD;
    private static final double HL = Laws.PITCH.halfLength();

    private static RulesProfile on(int y, int m, int d) {
        LocalDate day = LocalDate.of(y, m, d);
        int season = m >= 7 ? y : y - 1;
        return RulesProfile.fromEra(ERA.at(day), season);
    }

    @Test
    void the1888DayReadsThe1888Laws() {
        assertEquals(RulesProfile.season1888(), on(1888, 9, 8));
        assertEquals(RulesProfile.forSeason(1888), on(1889, 3, 2));
    }

    @Test
    void restartLawsOfTheEraDayMatchTheSeasonOnLeagueDays() {
        for (int y = 1888; y <= 1930; y++) {
            assertEquals(RestartLaws.forSeason(y), on(y, 10, 1).restartLaws(), "season " + y);
            assertEquals(RulesProfile.forSeason(y).restartDistanceYd(), on(y, 10, 1).restartDistanceYd(), "season " + y);
            assertEquals(RulesProfile.forSeason(y).offsideOpponents(), on(y, 10, 1).offsideOpponents(), "season " + y);
        }
    }

    @Test
    void goalDirectFromAFreeKickFrom1903() {
        assertFalse(on(1903, 8, 31).directFreeKicks());
        assertFalse(on(1903, 8, 31).restartLaws().goalDirectFrom(RestartType.FREE_KICK));
        assertTrue(on(1903, 9, 1).directFreeKicks());
        assertTrue(on(1903, 9, 1).restartLaws().goalDirectFrom(RestartType.FREE_KICK));
    }

    @Test
    void noOffsideInTheOwnHalfFrom1907() {
        RulesProfile before = on(1907, 8, 31);
        RulesProfile after = on(1907, 9, 1);
        assertFalse(before.offsideOwnHalfExempt());
        assertTrue(after.offsideOwnHalfExempt());
        // home attacks east; a forward 5 m inside his own half, the ball behind him, the defenders all behind him too
        double[] defenders = { -20, -25, -30 };
        double before1907 = OffsideRule.margin(-5, -15, defenders, 3, 1, before, HL);
        double after1907 = OffsideRule.margin(-5, -15, defenders, 3, 1, after, HL);
        assertTrue(before1907 > 0, "1906-07: offside anywhere: " + before1907);
        assertTrue(after1907 <= 0, "1907-08: never offside in his own half: " + after1907);
    }

    @Test
    void keeperHandlesOnlyInHisPenaltyAreaFrom1912() {
        assertEquals(ActionParams.KeeperHandling.OWN_HALF, on(1912, 8, 31).keeperHandling());
        assertEquals(ActionParams.KeeperHandling.PENALTY_AREA, on(1912, 9, 1).keeperHandling());
        // in the engine: 30 yd out in front of his goal is lawful the day before, handball the day of
        for (int d : new int[] { 31, 1 }) {
            PhysicsParams p = Laws.params(1911);
            p.rules = d == 31 ? on(1912, 8, 31) : on(1912, 9, 1);
            MatchWorld w = Laws.world(p, 3);
            Laws.player(w, Team.HOME, Position.GOALKEEPER, -40, 0, 0);
            Laws.ball(w, 0, 0, 45);
            w.tick();
            boolean hands = w.engine().getSystem(ActionSystem.class).handsAllowed(Team.HOME, -HL + 30 * YD, 0);
            assertEquals(d == 31, hands, d == 31 ? "31 Aug 1912: anywhere in his half" : "1 Sep 1912: only in the area");
            assertTrue(w.engine().getSystem(ActionSystem.class).handsAllowed(Team.HOME, -HL + 10 * YD, 0));
        }
    }

    @Test
    void tenYardsAtAFreeKickFrom1913() {
        assertEquals(6, on(1913, 8, 31).restartDistanceYd());
        assertEquals(10, on(1913, 9, 1).restartDistanceYd());
        assertEquals(6, RulesProfile.season1888().restartDistanceYd());
    }

    @Test
    void noOffsideFromAThrowInFrom1920() {
        // FIX-DIV3: in force from the 1920-21 opening day, Sat 28 August (was 1 September)
        assertTrue(on(1920, 8, 27).offsideFrom(RestartType.THROW_IN));
        assertFalse(on(1920, 8, 28).offsideFrom(RestartType.THROW_IN));
        assertTrue(on(1920, 8, 28).offsideFrom(RestartType.FREE_KICK), "free kicks still");
    }

    @Test
    void goalDirectFromACornerFrom1924() {
        // FIX-DIV3: in force from the 1924-25 opening day, Sat 30 August (was 1 September)
        assertFalse(on(1924, 8, 29).goalDirectFromCorner());
        assertTrue(on(1924, 8, 30).goalDirectFromCorner());
    }

    @Test
    void offsideNeedsTwoOpponentsFrom1925() {
        RulesProfile three = on(1925, 8, 28); // PACK-25: in force from the 1925-26 opening day, Sat 29 August
        RulesProfile two = on(1925, 8, 29);
        assertEquals(3, three.offsideOpponents());
        assertEquals(2, two.offsideOpponents());
        // home attacks east; the forward 20 m from goal, the ball behind him; the keeper and one back nearer the goal
        // line, the other back level with the ball: offside with three needed, onside with two
        double x = HL - 20;
        double[] opponents = { HL - 1, HL - 12, HL - 35 };
        double m3 = OffsideRule.margin(x, HL - 40, opponents, 3, 1, three, HL);
        double m2 = OffsideRule.margin(x, HL - 40, opponents, 3, 1, two, HL);
        assertTrue(m3 > 0, "1924-25: only two opponents nearer the goal line: offside by " + m3);
        assertTrue(m2 <= 0, "1925-26: two are enough: onside by " + (-m2));
        // and in the engine's offside line: the laws system counts the n-th nearest from the day's rules
        OffsideRule.NthSmallest n3 = new OffsideRule.NthSmallest(three.offsideOpponents());
        OffsideRule.NthSmallest n2 = new OffsideRule.NthSmallest(two.offsideOpponents());
        for (double o : opponents) {
            n3.add(OffsideRule.depth(o, 1, HL));
            n2.add(OffsideRule.depth(o, 1, HL));
        }
        assertEquals(35, n3.value(), 1e-9);
        assertEquals(12, n2.value(), 1e-9);
    }
}
