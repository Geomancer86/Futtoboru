package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-14: a decision against the vision lowers the mandate and draws an editorial, one for it raises it, an AI president has one that feeds his re-election. */
class MandateTests {

    private static final String BODY = "assoc";
    private static final LocalDate DAY = LocalDate.of(1969, 2, 10);

    private static void state(SaveGame g, String option) {
        for (VisionQuiz.Question q : VisionQuiz.questions()) {
            VisionQuiz.answer(g, BODY, q.id(), option);
        }
    }

    @Test
    void aDecisionAgainstTheVisionLowersTheMandate() {
        SaveGame g = new SaveGame();
        state(g, VisionQuiz.A); // lower levels, a fairer game
        assertEquals(50, Mandate.points(g, BODY, Presidency.CAST_PLAYER));
        Mandate.Judgement j = Mandate.decide(g, BODY, Presidency.CAST_PLAYER, 1969, "tv", "tv.yes", DAY);
        assertNotNull(j);
        assertTrue(j.delta() < 0 && !j.serves());
        assertEquals(50 + j.delta(), Mandate.points(g, BODY, Presidency.CAST_PLAYER));
        assertNull(Mandate.decide(g, BODY, Presidency.CAST_PLAYER, 1969, "tv", "tv.yes", DAY), "judged once");
        assertTrue(Mandate.factor(g, BODY, Presidency.CAST_PLAYER) < 1.0);
    }

    @Test
    void aDecisionForTheVisionRaisesIt() {
        SaveGame g = new SaveGame();
        state(g, VisionQuiz.A);
        Mandate.Judgement j = Mandate.decide(g, BODY, Presidency.CAST_PLAYER, 1969, "tv", "tv.no", DAY);
        assertTrue(j.serves());
        assertTrue(Mandate.points(g, BODY, Presidency.CAST_PLAYER) > 50);
        assertTrue(Mandate.factor(g, BODY, Presidency.CAST_PLAYER) > 1.0);
        assertEquals(1.0, Mandate.factor(new SaveGame(), BODY, Presidency.CAST_PLAYER), "no decision, no change");
    }

    @Test
    void theChairsCastingVoteAgainstTheVisionDrawsAnEditorial() {
        SaveGame g = PresidencyTests.elected(PresidencyTests.winningSeed());
        LocalDate put = LocalDate.of(1969, 2, 10);
        int season = Committee.season(put);
        PoliticsState.of(g).motions().put(Presidency.motionKey(BODY, "executive", season, "tv"), put + "|yes,no,abstain||1");
        Presidency.daily(g, put, RandomSource.seeded(2), null, PresidencyTests.DATA); // the vision letter resets the answers once
        state(g, VisionQuiz.A);
        assertTrue(Presidency.cast(g, PresidencyTests.DATA, BODY, "executive", season, "tv", "yes"));
        List<Message> sent = Presidency.daily(g, put.plusDays(1), RandomSource.seeded(2), null, PresidencyTests.DATA);
        Message editorial = sent.stream().filter(m -> Presidency.MSG_MANDATE.equals(m.getMessageType())).findFirst()
                .orElse(null);
        assertNotNull(editorial, "straying from the vision draws an editorial");
        assertTrue(editorial.getPlainTextMessage().contains(Mandate.last(g, BODY, Presidency.CAST_PLAYER).why()),
                "the why line names the decision and the axis");
        assertTrue(Mandate.points(g, BODY, Presidency.CAST_PLAYER) < 50);
    }

    @Test
    void anAiPresidentsMandateFeedsHisReElection() {
        SaveGame g = new SaveGame();
        g.setSeed(11L);
        assertFalse(VisionQuiz.aiVision(g, BODY, "Don Pedro").isEmpty());
        Mandate.aiTerm(g, BODY, "Don Pedro", LocalDate.of(1971, 1, 1), 2, RandomSource.seeded(3));
        assertTrue(Mandate.judged(g, BODY, "Don Pedro"), "his term's decisions were judged against his vision");
        double f = Mandate.factor(g, BODY, "Don Pedro");
        SaveGame same = new SaveGame();
        same.setSeed(11L);
        Mandate.aiTerm(same, BODY, "Don Pedro", LocalDate.of(1971, 1, 1), 2, RandomSource.seeded(3));
        assertEquals(f, Mandate.factor(same, BODY, "Don Pedro"), "same seed, same mandate");
        Map<String, Double> offer = Map.of("safety", 0.0);
        assertEquals(Math.max(-1, Math.min(1, f - 1.0)), Mandate.lift(offer, f).get("safety"), 1e-9);
        Mandate.endTerm(g, BODY);
        assertEquals(1.0, Mandate.factor(g, BODY, "Don Pedro"), "a new term starts again");
    }

    private static void assertFalse(boolean b) {
        org.junit.jupiter.api.Assertions.assertFalse(b);
    }
}
