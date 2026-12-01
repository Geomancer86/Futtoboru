package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions.Favour;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions.Opinion;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions.Wage;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;

/** PT-C04: the candidate opinions are pure numbers over perceived ranges (fast tier). */
class CandidateOpinionTests {

    private static Map<Attr, Range> all(float value) {
        Map<Attr, Range> m = new LinkedHashMap<>();
        for (Attr a : Perception.ATTRIBUTES) {
            m.put(a, Perception.exact(value));
        }
        return m;
    }

    @Test
    void levelsFollowTheMeanAndUnseenIsZero() {
        assertEquals(0, CandidateOpinions.level(null));
        assertEquals(1, CandidateOpinions.level(5f));
        assertEquals(3, CandidateOpinions.level(11f));
        assertEquals(5, CandidateOpinions.level(16f));
        assertNull(CandidateOpinions.ability(new LinkedHashMap<>(), false));
        assertEquals(13f, CandidateOpinions.ability(all(13f), false), 0.01f);
    }

    @Test
    void wageAgainstTheBand() {
        assertEquals(Wage.AMATEUR, CandidateOpinions.wage(10, 0));
        assertEquals(Wage.WITHIN, CandidateOpinions.wage(10, 20));
        assertEquals(Wage.OVER, CandidateOpinions.wage(25, 20));
        assertEquals(1, CandidateOpinions.reputationBand(80));
        assertEquals(-1, CandidateOpinions.reputationBand(10));
        assertEquals(0, CandidateOpinions.reputationBand(null));
    }

    @Test
    void scoreRewardsFitAndRecommendationNeedsALevel() {
        Opinion good = new Opinion(4, "perceive_conf_sure", 13f);
        Opinion unseen = new Opinion(0, null, null);
        Favour fit = new Favour(Wage.WITHIN, true, 0);
        Favour dear = new Favour(Wage.OVER, false, 0);
        double a = CandidateOpinions.score(good, fit, false);
        assertTrue(a > CandidateOpinions.score(good, dear, false));
        assertTrue(CandidateOpinions.score(good, fit, true) > a);
        assertTrue(CandidateOpinions.score(unseen, fit, true) < a);

        double[] scores = { 14, 9, 13, 12, 11 };
        int[] levels = { 4, 4, 0, 3, 2 };
        // man 2 is unseen, man 4 rated too low; best of the rest by score
        assertEquals(List.of(0, 3, 1), CandidateOpinions.recommended(scores, levels));
    }

    @Test
    void twoJudgesDisagreeAndTheCommitteeFavoursTheTopEligibleMan() {
        var trainer = new CandidateOpinions.Judge("trainer", "Hill", 4, List.of("perceive_speed_high"));
        var captain = new CandidateOpinions.Judge("captain", "Ross", 2, List.of("perceive_ordinary"));
        var close = new CandidateOpinions.Judge("captain", "Ross", 3, List.of("perceive_ordinary"));
        assertTrue(CandidateOpinions.disagree(List.of(trainer, captain)));
        assertTrue(!CandidateOpinions.disagree(List.of(trainer, close)));
        assertTrue(!CandidateOpinions.disagree(List.of()));
        // man 0 scores best but asks over the band: the committee favours man 2
        assertEquals(2, CandidateOpinions.favoured(new double[] { 15, 9, 13 }, new boolean[] { false, true, true }));
        assertEquals(-1, CandidateOpinions.favoured(new double[] { 15 }, new boolean[] { false }));
    }
}
