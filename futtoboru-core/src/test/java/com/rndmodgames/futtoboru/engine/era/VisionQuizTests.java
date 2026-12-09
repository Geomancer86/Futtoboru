package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-12: five answers weight the axes into a stated vision; an AI president's is seeded; the letter comes once per term. */
class VisionQuizTests {

    private static final String BODY = "assoc";

    private static void answerAll(SaveGame g, String option) {
        for (VisionQuiz.Question q : VisionQuiz.questions()) {
            assertTrue(VisionQuiz.answer(g, BODY, q.id(), option));
        }
    }

    @Test
    void fiveAnswersStateTheVisionFromTheDataWeights() {
        assertEquals(5, VisionQuiz.questions().size());
        assertEquals(5, VisionQuiz.axes().size());
        SaveGame g = new SaveGame();
        assertFalse(VisionQuiz.answer(g, BODY, "places", VisionQuiz.A), "the questions go in order");
        assertFalse(VisionQuiz.answer(g, BODY, "wages", "c"));
        answerAll(g, VisionQuiz.A);
        assertTrue(VisionQuiz.complete(g, BODY));
        assertEquals(List.of("lower", "fair"), VisionQuiz.stated(g, BODY), "lower 5, fair 4: one apart");
        SaveGame h = new SaveGame();
        answerAll(h, VisionQuiz.B);
        assertEquals(List.of("earning", "competitive"), VisionQuiz.stated(h, BODY), "earning 5, competitive 4");
    }

    @Test
    void anAiPresidentGetsASeededVisionKeptOnTheSave() {
        SaveGame g = new SaveGame();
        g.setSeed(77L);
        List<String> a = VisionQuiz.aiVision(g, BODY, "Don Pedro");
        assertFalse(a.isEmpty());
        assertEquals(a, VisionQuiz.aiVision(g, BODY, "Don Pedro"), "kept once drawn");
        assertEquals("ai:Don Pedro", PoliticsState.AI_PREFIX + "Don Pedro");
        assertEquals(String.join(",", a), PoliticsState.read(g).visions().get(BODY + "/ai:Don Pedro"));
        SaveGame same = new SaveGame();
        same.setSeed(77L);
        assertEquals(a, VisionQuiz.aiVision(same, BODY, "Don Pedro"), "same seed, same vision");
    }

    @Test
    void theChairIsAskedOncePerTermAndTheLineNamesTheVision() {
        SaveGame g = PresidencyTests.elected(PresidencyTests.winningSeed());
        LocalDate day = LocalDate.of(1969, 1, 2);
        List<Message> sent = Presidency.daily(g, day, RandomSource.seeded(3), null, PresidencyTests.DATA);
        Message letter = sent.stream().filter(m -> Presidency.MSG_VISION.equals(m.getMessageType())).findFirst()
                .orElseThrow();
        assertEquals("assoc|president", letter.getActionData());
        assertFalse(Presidency.answered(g, letter));
        assertNull(VisionQuiz.line(g, PresidencyTests.DATA, PresidencyTests.BODY, day), "no vision until he answers");
        answerAll(g, VisionQuiz.A);
        assertTrue(Presidency.answered(g, letter));
        assertNotNull(VisionQuiz.line(g, PresidencyTests.DATA, PresidencyTests.BODY, day));
        sent = Presidency.daily(g, day.plusDays(1), RandomSource.seeded(3), null, PresidencyTests.DATA);
        assertTrue(sent.stream().noneMatch(m -> Presidency.MSG_VISION.equals(m.getMessageType())), "once a term");
    }
}
