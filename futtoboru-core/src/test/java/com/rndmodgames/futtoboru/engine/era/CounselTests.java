package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-16 (D89): each hired advisor speaks once per decision, by portfolio and alignment, by skill; warnings; the AI follows by skill. */
class CounselTests {

    private static final LocalDate DAY = LocalDate.of(1969, 2, 1);

    private static Advisors.Advisor man(long id, int skill, String law, String ethic) {
        return new Advisors.Advisor(id, "Don " + id, skill, law, ethic, 100, DAY);
    }

    private static void hire(SaveGame g, String side, String portfolio, Advisors.Advisor a) {
        PoliticsState.of(g).advisors().put(side + "/assoc/" + portfolio, a.encode());
    }

    @Test
    void everyHiredAdvisorGivesOneLinePerDecisionAndNoneWhenNoneHired() {
        SaveGame g = new SaveGame();
        assertTrue(Counsel.onQuestion(g, Advisors.PLAYER, "assoc", "tv", 1968, List.of("fair")).isEmpty());
        long id = 1;
        for (String p : Advisors.portfolios()) {
            hire(g, Advisors.PLAYER, p, man(id++, 14, "lawful", "neutral"));
        }
        List<Counsel.Voice> voices = Counsel.onQuestion(g, Advisors.PLAYER, "assoc", "tv", 1968, List.of("fair"));
        assertEquals(Advisors.portfolios().size(), voices.size(), "one line per advisor");
        assertEquals("treasurer", voices.get(0).portfolio(), "the owner of the question speaks first");
        assertEquals(Advisors.portfolios().size(),
                Counsel.onAgenda(g, Advisors.PLAYER, "assoc", List.of("fixtures", "tv", "referees"), 1968, List.of("fair")).size());
        assertEquals(voices, Counsel.onQuestion(g, Advisors.PLAYER, "assoc", "tv", 1968, List.of("fair")), "the same every time");
    }

    @Test
    void aSelfishTreasurerAdvisesDifferentlyFromALawfulGoodOne() {
        List<String> vision = List.of("fair");
        Advisors.Advisor selfish = man(1, 20, "chaotic", "selfish");
        Advisors.Advisor good = man(2, 20, "lawful", "good");
        assertEquals("yes", Counsel.weighed(selfish, "tv", vision), "he sees the money in the television deal");
        assertEquals("no", Counsel.weighed(good, "tv", vision), "he sees the clubs and the crowds it costs");
        assertNotEquals(Counsel.weighed(selfish, "referees", List.of()), Counsel.weighed(good, "referees", List.of()));
    }

    @Test
    void aLowSkillManSlipsMoreOftenThanAnExpert() {
        Advisors.Advisor low = man(3, 6, "neutral", "neutral");
        Advisors.Advisor high = man(4, 20, "neutral", "neutral");
        int wrongLow = 0;
        int wrongHigh = 0;
        for (int season = 1900; season < 2100; season++) {
            wrongLow += Counsel.slips(low, true, "assoc", season, "tv") ? 1 : 0;
            wrongHigh += Counsel.slips(high, true, "assoc", season, "tv") ? 1 : 0;
        }
        assertTrue(wrongLow > wrongHigh + 20, "low " + wrongLow + " vs high " + wrongHigh);
        assertTrue(Counsel.stars(6) < Counsel.stars(20), "his sureness shows in stars");
    }

    @Test
    void anAnswerThatStraysFromTheStatedVisionIsWarnedOf() {
        SaveGame g = new SaveGame();
        List<Counsel.Warning> w = Counsel.warnings(g, "tv", List.of("fair"));
        assertTrue(w.contains(new Counsel.Warning("yes", "vision", "fair", 0)), w.toString());
        assertTrue(w.stream().noneMatch(x -> "no".equals(x.option()) && "vision".equals(x.kind())), "keeping to it draws none");
        assertTrue(Counsel.warnings(g, "tv", List.of()).stream().noneMatch(x -> "vision".equals(x.kind())), "no vision, no stray");
    }

    @Test
    void anAiPresidentFollowsAMoreSkilledAdvisorMoreOftenAndSeeded() {
        int followedHigh = 0;
        int followedLow = 0;
        SaveGame none = new SaveGame();
        assertTrue(Counsel.follow(none, "assoc", "Don Pedro", "tv", 1968, RandomSource.seeded(1), true), "no advisor, no change");
        for (int season = 1900; season < 2100; season++) {
            for (int skill : new int[] { 6, 20 }) {
                SaveGame g = new SaveGame();
                Advisors.Advisor a = man(5, skill, "neutral", "good");
                hire(g, Advisors.AI, "treasurer", a);
                String advice = Counsel.advise(a, true, "assoc", season, "tv", VisionQuiz.aiVision(g, "assoc", "Don Pedro"));
                boolean fallback = !"yes".equals(advice); // the opposite of what he advises
                boolean took = Counsel.follow(g, "assoc", "Don Pedro", "tv", season, RandomSource.seeded(9), fallback) != fallback;
                assertEquals(took, Counsel.follow(g, "assoc", "Don Pedro", "tv", season, RandomSource.seeded(9), fallback) != fallback,
                        "seeded");
                if (skill == 20) {
                    followedHigh += took ? 1 : 0;
                } else {
                    followedLow += took ? 1 : 0;
                }
            }
        }
        assertTrue(followedHigh > followedLow + 40, "high " + followedHigh + " vs low " + followedLow);
    }
}
