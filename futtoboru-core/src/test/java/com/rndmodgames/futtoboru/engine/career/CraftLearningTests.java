package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;

/**
 * CAREER-04a: the growth core on Normal, without a game: deeds become practice, practice becomes growth on Mondays,
 * slower near the top and with age; the repeat rules, the weekly diminishing and the season cap; nothing drawn; the
 * difficulty rows read from data and from a fixture; the AI's season-end form.
 */
class CraftLearningTests {

    private static final LocalDate MONDAY = LocalDate.of(1889, 1, 7);
    private static final Map<String, Double> ADMIN = Map.of(CraftLearning.ADMINISTRATION, 1.0);

    private static Person man(int birthYear) {
        Person p = new Person();
        p.setName("Tom");
        p.setLastname("Watson");
        p.setBirthDate(LocalDateTime.of(birthYear, 3, 1, 0, 0));
        p.setJudgement(new StaffJudgement(6, 6, 6, 6, StaffJudgement.BIAS_LOCAL, List.of()));
        return p;
    }

    private static CraftLearning.Deed deed(String kind, String matter) {
        return new CraftLearning.Deed(kind, matter, 1.0, 1.0, ADMIN);
    }

    private static double practice(Person p, String skill) {
        return p.craft().getPractice().getOrDefault(skill, 0.0);
    }

    @Test
    void realChoicesBecomePracticeAndPracticeBecomesGrowth() {
        Person p = man(1859);
        assertEquals(8, CraftLearning.level(p, CraftLearning.ADMINISTRATION), "a clerk's start");
        double counted = CraftLearning.note(p, deed("letter_council", "p1"), 1, false, MONDAY);
        assertEquals(1.0, counted, 1e-9);
        // half now, half at the outcome
        assertEquals(0.5, CraftLearning.note(p, new CraftLearning.Deed("letter_unrest", "p2", 1.0, 1.0,
                Map.of(CraftLearning.NEGOTIATING, 1.0)), 1, true, MONDAY), 1e-9);
        // a big matter teaches more than a small one
        assertEquals(1.5, CraftLearning.note(p, new CraftLearning.Deed("talks", "man:9", 1.0, 1.5,
                Map.of(CraftLearning.NEGOTIATING, 1.0)), 1, false, MONDAY), 1e-9);
        // enough honest work for a point: 1 / K practice at full headroom
        p.craft().getPractice().put(CraftLearning.ADMINISTRATION, 1.0 / CraftLearning.K / CraftLearning.headroom(8) + 1);
        CraftLearning.grow(p, CraftRates.FALLBACK, MONDAY);
        assertEquals(9, CraftLearning.level(p, CraftLearning.ADMINISTRATION));
        assertTrue(p.craft().getPractice().isEmpty(), "the week's practice is spent");
        assertTrue(CraftLearning.whyLines(p, 3).get(0).startsWith("craft_why_grew"), "a why line says so");
        // judging groups grow on the man's StaffJudgement
        p.craft().getPractice().put(CraftLearning.MENTAL, 1.0 / CraftLearning.K / CraftLearning.headroom(6) + 1);
        CraftLearning.grow(p, CraftRates.FALLBACK, MONDAY);
        assertEquals(7, p.getJudgement().getMental());
    }

    @Test
    void repeatsWithinThirtyDaysAndTheWeeksExtraDeedsCountLess() {
        Person p = man(1859);
        assertEquals(1.0, CraftLearning.note(p, deed("letter_council", "p1"), 1, false, MONDAY), 1e-9);
        assertEquals(0, CraftLearning.note(p, deed("letter_signing", "p1"), 1, false, MONDAY.plusDays(29)), 1e-9,
                "the same correspondent within 30 days");
        assertEquals(1.0, CraftLearning.note(p, deed("letter_signing", "p1"), 1, false, MONDAY.plusDays(31)), 1e-9,
                "after 30 days he counts again");

        Person q = man(1859);
        double[] want = { 1, 1 / 2.0, 1 / 3.0, 1 / 4.0, 1 / 5.0, 1 / 6.0, 0 };
        for (int i = 0; i < want.length; i++) {
            assertEquals(want[i], CraftLearning.note(q, deed("letter_invitation", "club:" + i), 1, false,
                    MONDAY.plusDays(i % 7)), 1e-9, "deed " + (i + 1) + " of a kind in a week");
        }
        assertEquals(1.0, CraftLearning.note(q, deed("letter_invitation", "club:new"), 1, false, MONDAY.plusDays(7)),
                1e-9, "a new week counts afresh");
        assertEquals(1.0, CraftLearning.note(q, deed("statement", "paper:x"), 1, false, MONDAY.plusDays(7)), 1e-9,
                "another kind is not diminished");
    }

    @Test
    void aSkillLearnsAtMostTheSeasonCap() {
        Person p = man(1859);
        p.craft().getPractice().put(CraftLearning.ADMINISTRATION, 10_000.0);
        CraftLearning.grow(p, CraftRates.FALLBACK, MONDAY);
        assertEquals(8 + 3, CraftLearning.level(p, CraftLearning.ADMINISTRATION), "+3 a season on Normal");
        assertTrue(CraftLearning.whyLines(p, 1).get(0).startsWith("craft_why_cap"), "he is told why it stopped");
        p.craft().getPractice().put(CraftLearning.ADMINISTRATION, 10_000.0);
        CraftLearning.grow(p, CraftRates.FALLBACK, MONDAY.plusDays(7));
        assertEquals(11, CraftLearning.level(p, CraftLearning.ADMINISTRATION), "still capped in the same season");
        assertEquals(1, p.craft().getWhy().stream().filter(w -> w.startsWith("craft_why_cap")).count(),
                "the cap line is said once");
        // a new season from 1 July
        p.craft().getPractice().put(CraftLearning.ADMINISTRATION, 10_000.0);
        CraftLearning.grow(p, CraftRates.FALLBACK, LocalDate.of(1889, 7, 1));
        assertEquals(14, CraftLearning.level(p, CraftLearning.ADMINISTRATION));
        // an Easy cap from its row
        Person e = man(1859);
        e.craft().getPractice().put(CraftLearning.ADMINISTRATION, 10_000.0);
        CraftLearning.grow(e, CraftRates.of(Difficulty.EASY, null), MONDAY);
        assertEquals(8 + 5, CraftLearning.level(e, CraftLearning.ADMINISTRATION));
    }

    @Test
    void growthIsSlowerNearTheTopAndWithAge() {
        assertEquals(1.0, CraftLearning.headroom(8), 1e-9);
        assertTrue(CraftLearning.headroom(20) < CraftLearning.headroom(12));
        assertEquals(0.0, CraftLearning.headroom(23), 1e-9);
        assertEquals(1.0, CraftLearning.ageFactor(man(1859), MONDAY), 1e-9, "29 years old");
        assertEquals(0.75, CraftLearning.ageFactor(man(1838), MONDAY), 1e-9, "50: half way to 65");
        assertEquals(0.5, CraftLearning.ageFactor(man(1810), MONDAY), 1e-9, "past 65");

        Person young = man(1859);
        Person old = man(1829);
        young.craft().getPractice().put(CraftLearning.PRESS, 20.0);
        old.craft().getPractice().put(CraftLearning.PRESS, 20.0);
        CraftLearning.grow(young, CraftRates.FALLBACK, MONDAY);
        CraftLearning.grow(old, CraftRates.FALLBACK, MONDAY);
        assertTrue(old.craft().getProgress().get(CraftLearning.PRESS) < young.craft().getProgress()
                .get(CraftLearning.PRESS), "a man of 60 learns slower");
    }

    @Test
    void theSameChoicesGiveTheSameGrowth() {
        Person a = man(1859);
        Person b = man(1859);
        for (Person p : new Person[] { a, b }) {
            for (int week = 0; week < 20; week++) {
                LocalDate day = MONDAY.plusWeeks(week);
                CraftLearning.note(p, deed("letter_council", "p" + week), 1, false, day);
                CraftLearning.note(p, new CraftLearning.Deed("talks", "man:" + week, 1.3, 1.2,
                        Map.of(CraftLearning.NEGOTIATING, 1.0)), 1, false, day.plusDays(2));
                CraftLearning.note(p, new CraftLearning.Deed("letter_candidates", "c" + week, 0.6, 1.0,
                        Map.of(CraftLearning.PHYSICAL, 0.5, CraftLearning.TECHNICAL, 0.5)), 0.35, true, day.plusDays(3));
                CraftLearning.grow(p, CraftRates.FALLBACK, day.plusWeeks(1));
            }
        }
        for (String skill : CraftLearning.SKILLS) {
            assertEquals(CraftLearning.level(a, skill), CraftLearning.level(b, skill), skill);
        }
        assertEquals(a.craft().getProgress(), b.craft().getProgress());
        assertEquals(a.craft().getWhy(), b.craft().getWhy());
        assertEquals(a.craft().getDeeds(), b.craft().getDeeds());
    }

    @Test
    void theDifficultyRowsComeFromTheDataFile() {
        CraftRates normal = CraftRates.of(Difficulty.NORMAL, null);
        assertEquals(new CraftRates(0.35, 0.20, 1.0, 3), normal);
        assertEquals(new CraftRates(1.0, 1.0, 1.5, 5), CraftRates.of(Difficulty.EASY, null));
        assertEquals(new CraftRates(0.20, 0.10, 0.8, 2), CraftRates.of(Difficulty.HARD, null));
        assertEquals(normal, CraftRates.normal());
        assertEquals(normal, CraftRates.of(Difficulty.CUSTOM, null), "Custom is Normal until a row is set by hand");
        assertEquals(new CraftRates(0.35, 0.20, 1.25, 3),
                CraftRates.of(Difficulty.CUSTOM, Map.of(CraftRates.RATE, 1.25)), "a hand-set Custom row");
    }

    @Test
    void easyRowsFromAFixtureAreReadAsGiven() {
        Map<String, double[]> fixture = new HashMap<>();
        fixture.put(CraftRates.DELEGATED, new double[] { 90, 35, 20 });
        fixture.put(CraftRates.DELEGATED_POLICY, new double[] { 70, 20, 10 });
        fixture.put(CraftRates.RATE, new double[] { 2.0, 1, 0.8 });
        fixture.put(CraftRates.SEASON_CAP, new double[] { 6, 3, 2 });
        CraftRates easy = CraftRates.from(Difficulty.EASY, (id, level) -> {
            double[] v = fixture.get(id);
            return v == null ? null : v[level == Difficulty.EASY ? 0 : level == Difficulty.HARD ? 2 : 1];
        });
        assertEquals(new CraftRates(0.9, 0.7, 2.0, 6), easy);
        Person p = man(1859);
        p.craft().getPractice().put(CraftLearning.ADMINISTRATION, 10_000.0);
        CraftLearning.grow(p, easy, MONDAY);
        assertEquals(8 + 6, CraftLearning.level(p, CraftLearning.ADMINISTRATION), "the fixture's cap");
        // a missing row falls back to Normal's placeholders
        assertEquals(CraftRates.FALLBACK, CraftRates.from(Difficulty.EASY, (id, level) -> null));
    }

    @Test
    void anAiSecretaryGrowsBySeasonByTheSameModel() {
        Person ai = man(1859);
        CraftLearning.aiSeason(null, ai, LocalDate.of(1889, 5, 1));
        assertEquals(9, CraftLearning.level(ai, CraftLearning.ADMINISTRATION), "a season of honest desk work");
        assertEquals(7, CraftLearning.level(ai, CraftLearning.NEGOTIATING), "negotiating too");
        assertTrue(ai.craft().getProgress().get(CraftLearning.PRESS) > 0, "every skill learned a little");
        assertTrue(ai.craft().getPractice().isEmpty());
        for (int season = 1; season < 12; season++) {
            CraftLearning.aiSeason(null, ai, LocalDate.of(1889 + season, 5, 1));
        }
        int admin = CraftLearning.level(ai, CraftLearning.ADMINISTRATION);
        assertTrue(admin >= 15 && admin <= 20, "practised after twelve seasons, slowing near the top: " + admin);
        assertTrue(admin < 8 + 3 * 12, "the cap and the headroom hold him back");
        // the same seasons, the same man
        Person twin = man(1859);
        for (int season = 0; season < 12; season++) {
            CraftLearning.aiSeason(null, twin, LocalDate.of(1889 + season, 5, 1));
        }
        assertEquals(ai.craft().getProgress(), twin.craft().getProgress());
    }

    @Test
    void skillWordsFollowTheFiveBands() {
        assertEquals("craft_word_1", CraftLearning.wordKey(6));
        assertEquals("craft_word_2", CraftLearning.wordKey(7));
        assertEquals("craft_word_3", CraftLearning.wordKey(11));
        assertEquals("craft_word_4", CraftLearning.wordKey(18));
        assertEquals("craft_word_5", CraftLearning.wordKey(19));
        assertEquals("craft_share_third", CraftLearning.shareWord(0.35));
        assertEquals("craft_share_fifth", CraftLearning.shareWord(0.20));
        assertEquals("craft_share_all", CraftLearning.shareWord(1.0));
    }
}
