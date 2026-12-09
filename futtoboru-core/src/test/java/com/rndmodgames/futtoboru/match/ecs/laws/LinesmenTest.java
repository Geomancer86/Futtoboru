package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ENG-LINESMEN (FUT-03): from 1891-92 the club men are linesmen. The nearer one flags what he sees (his club's lean at
 * a tenth of the umpire-era weight), the referee (neutral, on the field) accepts or overrides the flag by his own view,
 * and the record says when the flag's lean decided the call. Before 1891 the umpires decide as before.
 */
class LinesmenTest {

    private static final Adjudicator.Noise OFFSIDE = new Adjudicator.Noise(0.4, 0.03, 0.05, 1.5);

    /** 1891: referee on the field at (rx, ry), home linesman on the south touchline (west half), away north (east). */
    private static OfficialComponent[] crew1891(double rx, double ry, double partisanship) {
        return new OfficialComponent[] {
            new OfficialComponent(OfficialComponent.REFEREE, null, 0.7, 0, rx, ry),
            new OfficialComponent(OfficialComponent.UMPIRE, Team.HOME, 1, partisanship, -25, -37),
            new OfficialComponent(OfficialComponent.UMPIRE, Team.AWAY, 1, partisanship, 25, 37)};
    }

    /** 1888: referee off the field, the two club umpires on it. */
    private static OfficialComponent[] crew1888(double partisanship) {
        return new OfficialComponent[] {
            new OfficialComponent(OfficialComponent.REFEREE, null, 0.7, 0, 0, -38),
            new OfficialComponent(OfficialComponent.UMPIRE, Team.HOME, 1, partisanship, -25, -30),
            new OfficialComponent(OfficialComponent.UMPIRE, Team.AWAY, 1, partisanship, 25, 30)};
    }

    private static Adjudicator adjudicator(long seed) {
        return new Adjudicator(RandomSource.seeded(seed).fork("officials:noise"));
    }

    /** Upheld count of home appeals of {@code evidence} m beyond the line at (x, y). */
    private static int upheld(OfficialComponent[] o, boolean refereeOnField, double evidence, double x, double y,
            int trials) {
        int given = 0;
        for (int k = 0; k < trials; k++) {
            if (adjudicator(5000 + k).judge(o, o.length, refereeOnField, new LawRecord(), Team.HOME.ordinal(),
                    evidence, OFFSIDE, x, y, x - evidence)) {
                given++;
            }
        }
        return given;
    }

    @Test
    void theNearerLinesmanFlagsAndTheRefereeRules() {
        OfficialComponent[] o = crew1891(0, -10, 0.5);
        for (int k = 0; k < 50; k++) {
            LawRecord east = new LawRecord();
            boolean given = adjudicator(k).judge(o, 3, true, east, Team.HOME.ordinal(), 0.3, OFFSIDE, 30, 20, 29.7);
            assertEquals(LawRecord.NO_VOTE, east.homeUmpireVote, "the far linesman does not flag");
            assertTrue(east.awayUmpireVote != LawRecord.NO_VOTE, "the away linesman covers the east half");
            assertTrue(east.refereeCalled, "the referee rules on the field");
            assertEquals(given ? LawRecord.VOTE_YES : LawRecord.VOTE_NO, east.refereeVote);
            LawRecord west = new LawRecord();
            adjudicator(k).judge(o, 3, true, west, Team.AWAY.ordinal(), 0.3, OFFSIDE, -30, -20, -29.7);
            assertTrue(west.homeUmpireVote != LawRecord.NO_VOTE);
            assertEquals(LawRecord.NO_VOTE, west.awayUmpireVote);
        }
    }

    @Test
    void theRefereeTakesTheFlagWhenTheLinesmanSeesBetterAndOverridesWhenHeDoes() {
        int trials = 400;
        int agreeFar = 0;
        int agreeNear = 0;
        int overruled = 0;
        for (int k = 0; k < trials; k++) {
            // the referee far from a play on the line the away linesman stands level with
            OfficialComponent[] far = crew1891(-40, -30, 0);
            LawRecord a = new LawRecord();
            adjudicator(k).judge(far, 3, true, a, Team.HOME.ordinal(), 0.2, OFFSIDE, 25, 30, 24.8);
            agreeFar += a.refereeVote == a.awayUmpireVote ? 1 : 0;
            // the referee at the incident, level with the line; the linesman far up his touchline
            OfficialComponent[] near = crew1891(0, 0, 0);
            near[2].x = 50;
            LawRecord b = new LawRecord();
            boolean given = adjudicator(k).judge(near, 3, true, b, Team.HOME.ordinal(), 0.2, OFFSIDE, 0, 1, 0);
            agreeNear += b.refereeVote == b.awayUmpireVote ? 1 : 0;
            overruled += b.refereeVote != b.awayUmpireVote ? 1 : 0;
            assertEquals(given, b.refereeVote == LawRecord.VOTE_YES);
        }
        assertTrue(agreeFar > trials * 0.9, "a far referee takes the flag: " + agreeFar + "/" + trials);
        assertTrue(agreeNear < agreeFar && overruled > 0,
                "a referee with the better view overrides the flag at times: " + overruled);
    }

    @Test
    void aLinesmansLeanIsMuchSmallerThanAnUmpiresAndTheRefereeHasNone() {
        int trials = 1000;
        double x = 25;
        double y = 30;
        // the default partisanship (LawsParams.umpirePartisanship 0.5)
        int umpNeutral = upheld(crew1888(0), false, 0.05, x, y, trials);
        int umpPartisan = upheld(crew1888(0.5), false, 0.05, x, y, trials);
        int lmNeutral = upheld(crew1891(-20, 10, 0), true, 0.05, x, y, trials);
        int lmPartisan = upheld(crew1891(-20, 10, 0.5), true, 0.05, x, y, trials);
        // a home appeal at the away linesman's end: his lean is against it
        int umpShift = umpNeutral - umpPartisan;
        int lmShift = lmNeutral - lmPartisan;
        assertTrue(lmShift >= 0, "the away linesman leans to his club: " + lmShift);
        assertTrue(umpShift > 0, "the 1888 umpires lean: " + umpShift);
        assertTrue(lmShift * 3 < umpShift, "a linesman's lean is much smaller: " + lmShift + " vs " + umpShift);
        // a clear call is never turned by a flag's lean
        for (int k = 0; k < 300; k++) {
            LawRecord r = new LawRecord();
            assertTrue(adjudicator(k).judge(crew1891(-20, 10, 1), 3, true, r, Team.HOME.ordinal(), 4, OFFSIDE, x, y,
                    x - 4));
            assertFalse(r.flagLeanDecided);
        }
    }

    @Test
    void theRecordSaysWhenTheFlagsLeanDecidedTheCall() {
        int flagged = 0;
        for (int k = 0; k < 2000; k++) {
            double e = ((k % 41) - 20) * 0.01;
            LawRecord partisan = new LawRecord();
            boolean given = adjudicator(k).judge(crew1891(-20, 10, 0.5), 3, true, partisan, Team.HOME.ordinal(), e,
                    OFFSIDE, 25, 30, 25 - e);
            LawRecord neutral = new LawRecord();
            boolean fair = adjudicator(k).judge(crew1891(-20, 10, 0), 3, true, neutral, Team.HOME.ordinal(), e,
                    OFFSIDE, 25, 30, 25 - e);
            assertEquals(given != fair, partisan.flagLeanDecided, "seed " + k);
            assertEquals(partisan.flagLeanDecided, partisan.leanDecided);
            assertFalse(partisan.crowdSwayed);
            assertFalse(neutral.flagLeanDecided, "a neutral linesman's flag has no lean to tell");
            flagged += partisan.flagLeanDecided ? 1 : 0;
        }
        assertTrue(flagged > 0 && flagged < 200, "close calls only, now and then: " + flagged);
        // the referee alone (no linesmen) and the 1888 umpires never mark a flag
        for (int k = 0; k < 200; k++) {
            OfficialComponent[] alone = { crew1891(-20, 10, 1)[0] };
            LawRecord r = new LawRecord();
            adjudicator(k).judge(alone, 1, true, r, Team.HOME.ordinal(), 0.01, OFFSIDE, 25, 30, 24.99);
            assertFalse(r.flagLeanDecided || r.leanDecided);
            LawRecord u = new LawRecord();
            adjudicator(k).judge(crew1888(1), 3, false, u, Team.HOME.ordinal(), 0.01, OFFSIDE, 25, 30, 24.99);
            assertFalse(u.flagLeanDecided || u.leanDecided, "1888 without the voices: as before");
        }
    }

    @Test
    void theUmpireEraIsUnchanged() {
        // 1888: both umpires vote with their full lean, the referee only on a disagreement (the pre-1891 formula)
        OfficialComponent[] o = crew1888(0.5);
        for (int k = 0; k < 300; k++) {
            double e = ((k % 21) - 10) * 0.05;
            LawRecord r = new LawRecord();
            boolean given = adjudicator(k).judge(o, 3, false, r, Team.AWAY.ordinal(), e, OFFSIDE, 10, 5, 10 + e);
            RandomSource rs = RandomSource.seeded(k).fork("officials:noise");
            double g0 = rs.nextGaussian();
            double g1 = rs.nextGaussian();
            double g2 = rs.nextGaussian();
            boolean vh = Adjudicator.vote(o[1], g0, 1, e, OFFSIDE, 10, 5, 10 + e);
            boolean va = Adjudicator.vote(o[2], g1, 1, e, OFFSIDE, 10, 5, 10 + e);
            boolean expected = vh == va ? vh : Adjudicator.vote(o[0], g2, 1, e, OFFSIDE, 10, 5, 10 + e);
            assertEquals(expected, given, "seed " + k);
            assertEquals(vh ? LawRecord.VOTE_YES : LawRecord.VOTE_NO, r.homeUmpireVote);
            assertEquals(va ? LawRecord.VOTE_YES : LawRecord.VOTE_NO, r.awayUmpireVote);
        }
    }
}
