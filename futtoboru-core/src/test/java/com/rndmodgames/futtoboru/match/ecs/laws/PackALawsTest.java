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
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ERA-94: the Pack A law epoch (1891-1902) as dated era rules, each law the day before and the day it comes in: the
 * referee on the field with linesmen (1891), nets (1891-92), the referee's full control (1895), the penalty area and
 * spot (1902), and the keeper's hands anywhere in his own half until 1912.
 */
class PackALawsTest {

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final double YD = PitchParams.YARD;

    private static EraProfile.Resolved at(int y, int m, int d) {
        return ERA.at(LocalDate.of(y, m, d));
    }

    @Test
    void refereeOnTheFieldWithLinesmenFrom1891() {
        assertFalse(RulesProfile.fromEra(at(1891, 8, 31), 1890).refereeOnField());
        assertTrue(RulesProfile.fromEra(at(1891, 9, 1), 1891).refereeOnField());
        assertEquals("REFEREE_AND_LINESMEN", at(1891, 9, 1).getString("rules.officials"));
    }

    @Test
    void goalNetsFrom1891() {
        assertFalse(PitchParams.forEra(at(1891, 8, 31), 110, 70).nets());
        assertTrue(PitchParams.forEra(at(1891, 9, 1), 110, 70).nets());
    }

    @Test
    void refereesFullControlFrom1895() {
        assertFalse(at(1895, 8, 31).getBoolean("rules.refereeFullControl"));
        assertTrue(at(1895, 9, 1).getBoolean("rules.refereeFullControl"));
        assertFalse(RulesProfile.fromEra(at(1895, 8, 31), 1894).refereeFullControl());
        assertTrue(RulesProfile.fromEra(at(1895, 9, 1), 1895).refereeFullControl());
        assertFalse(RulesProfile.forSeason(1894).refereeFullControl());
        assertTrue(RulesProfile.forSeason(1895).refereeFullControl());
        assertFalse(RulesProfile.season1888().refereeFullControl());
    }

    @Test
    void underFullControlTheRefereeWhistlesWhatNobodyAppealed() {
        for (int season : new int[] {1894, 1895}) {
            PhysicsParams p = Laws.params(season);
            p.laws.appealFoul = 0; // nobody appeals
            p.laws.refereeOwnCallShare = 1;
            Entity[] e = new Entity[3];
            MatchWorld w = AppealTest.chargeScene(p, Position.HALF_BACK, 0, e);
            LawRecord r = AppealTest.runToFoulAppeal(w);
            if (season < 1895) {
                assertNull(r, "1894-95: no appeal, no foul");
                assertEquals(0, Laws.state(e[2]).foulsGiven);
            } else {
                assertNotNull(r, "1895-96: the referee stops play himself");
                assertEquals(LawRecord.FOUL_FROM_BEHIND, r.foulKind);
                assertTrue(r.given);
            }
        }
    }

    /** A voice layer where nobody hears anything. */
    private static final class Deaf implements Adjudicator.Voice {
        @Override
        public boolean heard(OfficialComponent[] officials, int count, double x, double y, int appealingTeam) {
            return false;
        }

        @Override
        public double homePressure(double x, double y) {
            return 0;
        }

        @Override
        public void decided(boolean leanDecided, boolean crowdSwayed) {
        }
    }

    @Test
    void underFullControlAnAppealNeedNotBeHeard() {
        OfficialComponent[] o = {new OfficialComponent(OfficialComponent.REFEREE, null, 0.7, 0, 0, -10)};
        Adjudicator.Noise n = new Adjudicator.Noise(0.4, 0.03, 0.05, 1.5);
        for (boolean full : new boolean[] {false, true}) {
            Adjudicator a = new Adjudicator(RandomSource.seeded(7).fork("officials:noise"));
            a.setVoice(new Deaf(), 1.0, 0.25, 1.0);
            a.setFullControl(full);
            LawRecord r = new LawRecord();
            boolean given = a.judge(o, 1, true, r, 0, 5, n, 20, 0, 15);
            assertEquals(full, given, "a clear offside: decided only under full control");
            assertEquals(!full, r.unheard);
        }
    }

    @Test
    void penaltyZoneFromTheDate() {
        assertEquals("NONE", at(1891, 8, 31).getString("rules.penaltyArea"));
        assertEquals("LINE_1891", at(1891, 9, 1).getString("rules.penaltyArea"));
        assertEquals("LINE_1891", at(1902, 8, 31).getString("rules.penaltyArea"));
        assertEquals("BOX_1902", at(1902, 9, 1).getString("rules.penaltyArea"));

        PitchGeometry none = new PitchGeometry(PitchParams.forEra(at(1891, 8, 31), 110, 70));
        PitchGeometry line = new PitchGeometry(PitchParams.forEra(at(1902, 8, 31), 110, 70));
        PitchGeometry box = new PitchGeometry(PitchParams.forEra(at(1902, 9, 1), 110, 70));
        double hl = box.halfLength();
        // 10 yd out, 30 yd wide of the goal: inside the 1891 line (it runs the width), outside the 44 yd box
        assertFalse(none.inPenaltyZone(PitchEnd.WEST, -hl + 10 * YD, 30 * YD));
        assertTrue(line.inPenaltyZone(PitchEnd.WEST, -hl + 10 * YD, 30 * YD));
        assertFalse(box.inPenaltyZone(PitchEnd.WEST, -hl + 10 * YD, 30 * YD));
        // 16 yd out in front of goal: beyond the twelve-yard line, inside the 18 yd box
        assertFalse(line.inPenaltyZone(PitchEnd.WEST, -hl + 16 * YD, 0));
        assertTrue(box.inPenaltyZone(PitchEnd.WEST, -hl + 16 * YD, 0));
        // markings: line and arcs until 1902, the box, goal area and the 12 yd spot after
        assertTrue(line.penaltyLineX(PitchEnd.WEST).isPresent() && line.goalAreaArcRadius().isPresent());
        assertTrue(line.penaltySpot(PitchEnd.WEST).isEmpty() && line.penaltyArea(PitchEnd.WEST).isEmpty());
        assertTrue(box.penaltyLineX(PitchEnd.WEST).isEmpty() && box.goalAreaArcRadius().isEmpty());
        assertTrue(box.goalAreaBox(PitchEnd.EAST).isPresent());
        assertEquals(hl - 12 * YD, box.penaltySpot(PitchEnd.EAST).get().x(), 1e-9);
        assertTrue(box.centreCircleRadius().isPresent() && line.centreCircleRadius().isPresent());
    }

    @Test
    void theEraGroundMatchesTheSeasonGroundOnLeagueDays() {
        assertEquals(PitchParams.forSeason(1888, 110, 70), PitchParams.forEra(at(1888, 9, 8), 110, 70));
        assertEquals(PitchParams.forSeason(1890, 104, 66), PitchParams.forEra(at(1891, 3, 7), 104, 66));
        assertEquals(PitchParams.forSeason(1891, 110, 70), PitchParams.forEra(at(1891, 9, 5), 110, 70));
        assertEquals(PitchParams.forSeason(1901, 110, 70), PitchParams.forEra(at(1902, 4, 26), 110, 70));
        assertEquals(PitchParams.forSeason(1902, 110, 70), PitchParams.forEra(at(1902, 9, 6), 110, 70));
    }

    @Test
    void keeperHandlesAnywhereInHisOwnHalfUntil1912() {
        for (int y = 1888; y <= 1911; y++) {
            RulesProfile r = RulesProfile.fromEra(at(y + 1, 3, 1), y);
            assertEquals(ActionParams.KeeperHandling.OWN_HALF, r.keeperHandling(), "season " + y);
            assertTrue(r.keeperHandsOwnHalf());
        }
        assertEquals(ActionParams.KeeperHandling.OWN_HALF, RulesProfile.fromEra(at(1912, 8, 31), 1911).keeperHandling());
        assertEquals(ActionParams.KeeperHandling.PENALTY_AREA,
                RulesProfile.fromEra(at(1912, 9, 1), 1912).keeperHandling());
    }

    @Test
    void theKeeperMayHandleFortyYardsOutInHisOwnHalfIn1902() {
        PhysicsParams p = Laws.params(1902);
        MatchWorld w = Laws.world(p, 3);
        Laws.player(w, Team.HOME, Position.GOALKEEPER, -40, 0, 0);
        Laws.ball(w, 0, 0, 45);
        w.tick();
        com.rndmodgames.futtoboru.match.ecs.action.ActionSystem actions = w.engine()
                .getSystem(com.rndmodgames.futtoboru.match.ecs.action.ActionSystem.class);
        double hl = Laws.PITCH.halfLength();
        // home defends west (x < 0): far outside the 18 yd box but in his own half, his hands are lawful until 1912
        assertTrue(actions.handsAllowed(Team.HOME, -hl + 40 * YD, 20 * YD));
        assertFalse(actions.handsAllowed(Team.HOME, 5, 0), "never in the other half");
        MatchWorld w1912 = Laws.world(Laws.params(1912), 3);
        Laws.player(w1912, Team.HOME, Position.GOALKEEPER, -40, 0, 0);
        Laws.ball(w1912, 0, 0, 45);
        w1912.tick();
        assertFalse(w1912.engine().getSystem(com.rndmodgames.futtoboru.match.ecs.action.ActionSystem.class)
                .handsAllowed(Team.HOME, -hl + 40 * YD, 20 * YD), "1912: only in the penalty area");
    }
}
