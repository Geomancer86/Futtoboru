package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FUT-03 B-19 V6/V7 (MATCH_VOICES section 5): appeals decided only when heard, the home crowd's pressure on the
 * umpires' lean, the referee's era, and the counterfactual that tells the report when the lean decided it.
 */
class VoiceAppealsTest {

    /** A voice layer with a fixed answer and pressure. */
    private static final class Fixed implements Adjudicator.Voice {
        boolean heard;
        final double pressure;
        int lean;
        int crowd;

        Fixed(boolean heard, double pressure) {
            this.heard = heard;
            this.pressure = pressure;
        }

        @Override
        public boolean heard(OfficialComponent[] officials, int count, double x, double y, int appealingTeam) {
            return heard;
        }

        @Override
        public double homePressure(double x, double y) {
            return pressure;
        }

        @Override
        public void decided(boolean leanDecided, boolean crowdSwayed) {
            lean += leanDecided ? 1 : 0;
            crowd += crowdSwayed ? 1 : 0;
        }
    }

    private static final Adjudicator.Noise OFFSIDE = new Adjudicator.Noise(0.4, 0.03, 0.05, 1.5);

    /** Referee off the field, the two club umpires on it (1888), or the referee alone (1891). */
    private static OfficialComponent[] officials(boolean refereeOnField) {
        OfficialComponent ref = new OfficialComponent(OfficialComponent.REFEREE, null, 0.7, 0, 0,
                refereeOnField ? -10 : -36);
        if (refereeOnField) {
            return new OfficialComponent[] {ref};
        }
        return new OfficialComponent[] {ref,
            new OfficialComponent(OfficialComponent.UMPIRE, Team.HOME, 1, 0.5, -25, -30),
            new OfficialComponent(OfficialComponent.UMPIRE, Team.AWAY, 1, 0.5, 25, 30)};
    }

    private static Adjudicator adjudicator(long seed, Adjudicator.Voice v) {
        Adjudicator a = new Adjudicator(RandomSource.seeded(seed).fork("officials:noise"));
        if (v != null) {
            a.setVoice(v, 1.0, 0.25, 1.0);
        }
        return a;
    }

    /** Upheld count of {@code trials} home appeals of {@code evidence} metres at (x, y). */
    private static int upheld(double evidence, Fixed v, boolean refereeOnField, int trials, int appealing) {
        int given = 0;
        OfficialComponent[] o = officials(refereeOnField);
        for (int k = 0; k < trials; k++) {
            LawRecord r = new LawRecord();
            if (adjudicator(1000 + k, v).judge(o, o.length, refereeOnField, r, appealing, evidence, OFFSIDE, 20, 0,
                    20 - evidence)) {
                given++;
            }
        }
        return given;
    }

    @Test
    void anUnheardAppealDecidesNothingAndKeepsTheStream() {
        OfficialComponent[] o = officials(false);
        Fixed deafVoice = new Fixed(false, 0);
        Adjudicator deaf = adjudicator(7, deafVoice);
        LawRecord r = new LawRecord();
        assertFalse(deaf.judge(o, 3, false, r, 0, 5, OFFSIDE, 20, 0, 15), "a clear offside, but nobody heard");
        assertTrue(r.unheard);
        assertFalse(r.appealed, "not a refused appeal: play went on");
        assertEquals(LawRecord.NO_VOTE, r.homeUmpireVote);
        // the next appeal sees the same draws as if the first had been heard: three numbers either way
        Adjudicator hearing = adjudicator(7, new Fixed(true, 0));
        assertTrue(hearing.judge(o, 3, false, new LawRecord(), 0, 5, OFFSIDE, 20, 0, 15));
        deafVoice.heard = true;
        for (int k = 0; k < 20; k++) {
            LawRecord a = new LawRecord();
            LawRecord b = new LawRecord();
            assertEquals(hearing.judge(o, 3, false, b, 1, 0.1, OFFSIDE, 20, 0, 19.9),
                    deaf.judge(o, 3, false, a, 1, 0.1, OFFSIDE, 20, 0, 19.9));
            assertEquals(b.homeUmpireVote, a.homeUmpireVote);
            assertEquals(b.awayUmpireVote, a.awayUmpireVote);
        }
    }

    @Test
    void aClearCallIsNeverTurnedByTheCrowd() {
        assertEquals(upheld(4, new Fixed(true, 0), false, 300, 0), upheld(4, new Fixed(true, 1), false, 300, 0));
        assertEquals(upheld(-4, new Fixed(true, 0), false, 300, 0), upheld(-4, new Fixed(true, 1), false, 300, 0));
        assertEquals(upheld(4, new Fixed(true, 0), false, 300, 1), upheld(4, new Fixed(true, 1), false, 300, 1),
                "a plain offside against the home side stands, whatever the noise");
    }

    @Test
    void aCloseCallTipsHomeMoreOftenInAHotGround() {
        int calm = upheld(0.1, new Fixed(true, 0), false, 400, 0);
        int hot = upheld(0.1, new Fixed(true, 1), false, 400, 0);
        assertTrue(hot > calm, "home appeals upheld " + calm + " calm vs " + hot + " hot");
        int awayCalm = upheld(0.1, new Fixed(true, 0), false, 400, 1);
        int awayHot = upheld(0.1, new Fixed(true, 1), false, 400, 1);
        assertTrue(awayHot <= awayCalm, "away appeals " + awayCalm + " calm vs " + awayHot + " hot");
    }

    @Test
    void fromEighteenNinetyOneTheClubLeanIsGone() {
        Fixed calm = new Fixed(true, 0);
        upheld(0.05, calm, true, 300, 0);
        assertEquals(0, calm.lean, "a neutral referee in a quiet ground: no lean decides anything");
        Fixed loud = new Fixed(true, 1);
        int hot = upheld(0.05, loud, true, 300, 0);
        int quiet = upheld(0.05, new Fixed(true, 0), true, 300, 0);
        assertTrue(hot >= quiet, "only the noise sways him, a little: " + quiet + " vs " + hot);
        Fixed umpires = new Fixed(true, 0);
        upheld(0.05, umpires, false, 300, 0);
        assertTrue(umpires.lean > loud.lean, "club umpires lean far more than a swayed referee: " + umpires.lean
                + " vs " + loud.lean);
    }

    @Test
    void theLineAppearsOnlyWhenTheLeanChangedTheOutcome() {
        OfficialComponent[] o = officials(false);
        int flagged = 0;
        for (int k = 0; k < 400; k++) {
            Fixed v = new Fixed(true, 1);
            LawRecord r = new LawRecord();
            boolean given = adjudicator(5000 + k, v).judge(o, 3, false, r, 0, 0.1, OFFSIDE, 20, 0, 19.9);
            // the same appeal judged with no lean at all: officials with no partisanship and no pressure
            OfficialComponent[] fair = {new OfficialComponent(OfficialComponent.REFEREE, null, 0.7, 0, 0, -36),
                new OfficialComponent(OfficialComponent.UMPIRE, Team.HOME, 1, 0, -25, -30),
                new OfficialComponent(OfficialComponent.UMPIRE, Team.AWAY, 1, 0, 25, 30)};
            boolean neutral = adjudicator(5000 + k, new Fixed(true, 0)).judge(fair, 3, false, new LawRecord(), 0, 0.1,
                    OFFSIDE, 20, 0, 19.9);
            assertEquals(given != neutral, r.leanDecided, "seed " + k);
            if (r.crowdSwayed) {
                assertTrue(r.leanDecided, "the crowd decides only through a lean");
            }
            flagged += r.leanDecided ? 1 : 0;
        }
        assertTrue(flagged > 0 && flagged < 200, "close calls only, now and then: " + flagged);
    }

    @Test
    void withoutTheVoiceLayerAppealsAreJudgedAsBefore() {
        OfficialComponent[] o = officials(false);
        for (int k = 0; k < 200; k++) {
            LawRecord a = new LawRecord();
            LawRecord b = new LawRecord();
            boolean before = adjudicator(9000 + k, null).judge(o, 3, false, a, 0, 0.2, OFFSIDE, 20, 0, 19.8);
            boolean quiet = adjudicator(9000 + k, new Fixed(true, 0)).judge(o, 3, false, b, 0, 0.2, OFFSIDE, 20, 0,
                    19.8);
            assertEquals(before, quiet, "a heard appeal in a quiet ground decides as before B-19, seed " + k);
            assertEquals(a.homeUmpireVote, b.homeUmpireVote);
            assertFalse(a.leanDecided, "no flags without the layer");
        }
    }
}
