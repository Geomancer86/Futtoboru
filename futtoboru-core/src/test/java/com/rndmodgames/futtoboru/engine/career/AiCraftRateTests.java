package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Kind;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Pattern;
import com.rndmodgames.futtoboru.engine.career.CareerBots.Run;

/** CAL-CAREER2: an AI secretary learns at his club's rate, on the player's rules, never faster than a hands-on player. */
class AiCraftRateTests {

    private static final List<String> JUDGING_TACTICS = List.of(CraftLearning.PHYSICAL, CraftLearning.TECHNICAL,
            CraftLearning.MENTAL, CraftLearning.KEEPER, CraftLearning.TACTICS);

    private static double sum(Map<String, Double> practice) {
        double s = 0;
        for (String skill : JUDGING_TACTICS) {
            s += practice.getOrDefault(skill, 0.0);
        }
        return s;
    }

    @Test
    void aBusyClubsDeskTeachesMoreThanAVillageClubs() {
        CraftRates normal = CraftRates.normal();
        Map<String, Double> top = CraftLearning.aiPractice("leading", normal);
        Map<String, Double> mid = CraftLearning.aiPractice("middling", normal);
        Map<String, Double> small = CraftLearning.aiPractice("small", normal);
        for (String skill : CraftLearning.SKILLS) {
            assertTrue(top.get(skill) >= mid.get(skill) && mid.get(skill) >= small.get(skill), skill);
        }
        assertTrue(top.get(CraftLearning.ADMINISTRATION) > small.get(CraftLearning.ADMINISTRATION));
        assertEquals(small, CraftLearning.aiPractice(null, normal), "an unknown standing is a small club");
    }

    @Test
    void noAiDeskOutTeachesAHandsOnPlayerOnAverage() {
        CraftRates normal = CraftRates.normal();
        Map<String, Double> mid = CraftLearning.aiPractice("middling", normal);
        for (String skill : CraftLearning.SKILLS) {
            assertTrue(mid.get(skill) <= CraftLearning.HANDS_ON_SEASON.get(skill) + 1e-9,
                    "the default preset hands desks over: " + skill);
        }
        double average = (sum(CraftLearning.aiPractice("leading", normal)) + sum(mid)
                + sum(CraftLearning.aiPractice("small", normal))) / 3;
        assertTrue(average < sum(CraftLearning.HANDS_ON_SEASON),
                "judging and tactics: " + average + " vs " + sum(CraftLearning.HANDS_ON_SEASON));
    }

    @Test
    void inASeededCareerTheAverageAiManLearnsNoFasterThanAHandsOnPlayer() {
        int seasons = 10;
        Run player = CareerBots.run(new Pattern("player", Kind.HONEST, CareerBots.middlingStaff()), seasons);
        Run top = CareerBots.run(new Pattern("top", Kind.AI, CareerBots.strongStaff(), "leading"), seasons);
        Run mid = CareerBots.run(new Pattern("mid", Kind.AI, CareerBots.middlingStaff(), "middling"), seasons);
        Run village = CareerBots.run(new Pattern("village", Kind.AI, CareerBots.villageStaff(), "small"), seasons);
        int last = seasons - 1;
        int me = CareerPatternReport.judgingTactics(player, last);
        double ai = (CareerPatternReport.judgingTactics(top, last) + CareerPatternReport.judgingTactics(mid, last)
                + CareerPatternReport.judgingTactics(village, last)) / 3.0;
        assertTrue(ai <= me, "average AI judging + tactics gain " + ai + " vs the player's " + me);
        assertTrue(CareerPatternReport.judgingTactics(mid, last) <= me, "the same club and staff: not above him");
        assertTrue(CareerPatternReport.judgingTactics(top, last) > CareerPatternReport.judgingTactics(village, last),
                "a leading club's man grows faster than a village club's");
        assertTrue(top.level(last, CraftLearning.ADMINISTRATION) > village.level(last, CraftLearning.ADMINISTRATION));
    }

    @Test
    void theClubsStandingSetsTheRateAndTheWhyLineSaysSo() {
        Club club = new Club();
        club.setId(7L);
        club.setCommittee(new ClubCommittee());
        club.getCommittee().setStanding("leading");
        Person top = man();
        Person plain = man();
        for (int season = 0; season < 4; season++) {
            LocalDate d = LocalDate.of(1889 + season, 5, 1);
            CraftLearning.aiSeason(null, top, club, d);
            CraftLearning.aiSeason(null, plain, d); // no club: a middling desk
        }
        assertTrue(CraftLearning.level(top, CraftLearning.ADMINISTRATION)
                >= CraftLearning.level(plain, CraftLearning.ADMINISTRATION));
        assertEquals("season_leading", top.craft().getLastKind().get(CraftLearning.ADMINISTRATION));
        assertTrue(CraftLearning.whyLines(top, 6).stream().anyMatch(w -> w.contains("craft_kind_season_leading")),
                "the why line names his club's desk: " + CraftLearning.whyLines(top, 6));
    }

    private static Person man() {
        return CareerBots.clerk();
    }
}
