package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Kind;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Pattern;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Run;

/**
 * CAL-CAREER, the hard guard (DIFFICULTY.md 2.4/2.5): the farm bot (repeats the same matters, opens and breaks talks,
 * delegates and takes back, churns staff) is never above the honest clerk at any season end, on any skill, over ten
 * seasons; and the anti-exploit rules 1-8 hold inside that run. The year bands are advisory
 * ({@link CareerPatternReport}); this one is not.
 */
class FarmBotGuardTest {

    private static final int SEASONS = 10;
    private static final LocalDate DAY = LocalDate.of(1889, 1, 7);

    private static Run honest() {
        return CareerBots.run(new Pattern("honest", Kind.HONEST, CareerBots.middlingStaff()), SEASONS);
    }

    @Test
    void theFarmBotIsNeverAboveTheHonestClerkAtAnySeasonEnd() {
        Run honest = honest();
        Run farm = CareerBots.run(new Pattern("farm", Kind.FARM, CareerBots.middlingStaff()), SEASONS);
        assertEquals(SEASONS, farm.seasonEnd.size());
        for (int season = 0; season < SEASONS; season++) {
            for (String skill : CareerBots.SKILLS) {
                assertTrue(farm.level(season, skill) <= honest.level(season, skill),
                        "season " + (season + 1) + " " + skill + ": farm " + farm.level(season, skill) + " > honest "
                                + honest.level(season, skill));
            }
        }
        // the churn is not free: the honest man's mentors taught him something the farm bot never gets
        boolean taught = false;
        for (int season = 0; season < SEASONS; season++) {
            taught |= honest.level(season, CraftLearning.MENTAL) > farm.level(season, CraftLearning.MENTAL);
        }
        assertTrue(taught, "staff churn cost the farm bot its school");
    }

    @Test
    void rule1NoChoiceNoLearning() {
        Message notice = new Message();
        notice.setMessageType("some_notice");
        assertNull(CraftLearning.kindOf(null, notice), "a notice has no choice in it");
        CraftLearning.answered(null, null, notice, DAY, false);
        assertEquals(CraftLearning.DONE, notice.getCraftNote(), "marked done, nothing counted");
    }

    @Test
    void rule2TheWeeksExtraDeedsCountLessAndSixAtMost() {
        Person p = CareerBots.clerk();
        double sum = 0;
        for (int i = 0; i < 12; i++) {
            sum += CraftLearning.note(p, new CraftLearning.Deed("letter_invitation", "club:" + i, 0.2, 1.0,
                    CareerBots.ADMIN), 1, false, DAY.plusDays(i % 7));
        }
        assertEquals(0.2 * (1 + 1 / 2.0 + 1 / 3.0 + 1 / 4.0 + 1 / 5.0 + 1 / 6.0), sum, 1e-9, "six counted, harmonic");
    }

    @Test
    void rules3And7RepeatsAndDoubleCountsAddNothing() {
        Run farm = CareerBots.run(new Pattern("farm", Kind.FARM, CareerBots.middlingStaff()), SEASONS);
        assertEquals(0, farm.trickPractice, 1e-12, "the same matter again, under any kind, counts nothing");
        // delegate, take back, answer himself: the delegate's deed came first, the second counts 0 within 30 days
        Person p = CareerBots.clerk();
        CraftLearning.Deed deed = new CraftLearning.Deed("letter_council", "club:x", 0.5, 1.0, CareerBots.ADMIN);
        assertEquals(0.5 * 0.35, CraftLearning.note(p, deed, 0.35, false, DAY), 1e-9);
        assertEquals(0, CraftLearning.note(p, deed, 1.0, false, DAY.plusDays(2)), 1e-9);
        // talks opened and broken within a day are never answered, so never noted (the deed is the answer)
        assertTrue(p.craft().getPractice().getOrDefault(CraftLearning.NEGOTIATING, 0.0) == 0);
    }

    @Test
    void rule4TheSeasonCapHolds() {
        for (Kind kind : List.of(Kind.HONEST, Kind.FARM, Kind.FLOOD)) {
            Run run = CareerBots.run(new Pattern(kind.name(), kind, CareerBots.strongStaff()), SEASONS);
            assertTrue(run.maxSeasonGain <= 3, kind + " learned " + run.maxSeasonGain + " in one season");
        }
    }

    @Test
    void rule5ChurningStaffNeverSettlesAMentor() {
        Run farm = CareerBots.run(new Pattern("farm", Kind.FARM, CareerBots.strongStaff()), SEASONS);
        Run bare = CareerBots.run(new Pattern("bare", Kind.HONEST, List.of()), SEASONS);
        for (String skill : CareerBots.SKILLS) {
            assertEquals(bare.level(SEASONS - 1, skill), farm.level(SEASONS - 1, skill),
                    skill + ": a strong staff that is changed every week teaches nothing");
        }
    }

    @Test
    void rule6AnAnswerTakenBackTeachesNothing() {
        Message letter = new Message();
        letter.setCraftNote(CraftLearning.AWAIT + "0.3:0.1");
        CraftLearning.forget(letter);
        assertNull(letter.getCraftNote(), "the note of the practice is dropped");
        assertNull(letter.getHandledByPolicy());
    }

    @Test
    void rule8NothingIsDrawn() {
        Run a = honest();
        Run b = honest();
        assertEquals(a.seasonEnd, b.seasonEnd);
        assertEquals(a.man.craft().getProgress(), b.man.craft().getProgress());
        Map<String, Integer> last = a.seasonEnd.get(SEASONS - 1);
        assertTrue(last.get(CraftLearning.ADMINISTRATION) > 8, "and the honest man did learn");
    }
}
