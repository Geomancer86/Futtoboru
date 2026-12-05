package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;

/** CAREER-04c: the staff school: who teaches what, the ranking and the cap, the 8-week rule, the AI form, determinism. */
class StaffSchoolTests {

    private static final LocalDate DAY = LocalDate.of(1889, 1, 7);

    private static StaffJudgement j(int physical, int technical, int mental, int keeper) {
        return new StaffJudgement(physical, technical, mental, keeper, StaffJudgement.BIAS_LOCAL, List.of());
    }

    private static StaffSchool.Mentor trainer(int level) {
        return new StaffSchool.Mentor("trainer", "Mr Pratt", StaffSchool.TRAINER, j(level, 9, 9, level), null, 0);
    }

    private static StaffSchool.Mentor committee(String key, String role, int mental) {
        return new StaffSchool.Mentor(key, "Mr " + key, StaffSchool.COMMITTEE, j(9, 9, mental, 9), role, 0);
    }

    private static StaffSchool.Mentor captain(int level) {
        return new StaffSchool.Mentor("captain", "Jack", StaffSchool.CAPTAIN, j(9, level, level, 9), null, 0);
    }

    private static Map<String, StaffSchool.Effect> run(List<StaffSchool.Mentor> mentors, int mine, double cap) {
        return StaffSchool.effects(null, mentors, s -> mine, m -> true, cap);
    }

    private static Person man() {
        Person p = new Person();
        p.setName("Tom");
        p.setLastname("Watson");
        p.setBirthDate(LocalDateTime.of(1859, 3, 1, 0, 0));
        p.setJudgement(new StaffJudgement(6, 6, 6, 6, StaffJudgement.BIAS_LOCAL, List.of()));
        return p;
    }

    @Test
    void eachMentorTeachesOnlyHisSkills() {
        assertEquals(Set.of(CraftLearning.PHYSICAL, CraftLearning.KEEPER), run(List.of(trainer(20)), 6, 0.5).keySet());
        assertEquals(Set.of(CraftLearning.NEGOTIATING, CraftLearning.ADMINISTRATION),
                run(List.of(committee("a", CommitteeMember.MEMBER, 20)), 6, 0.5).keySet());
        assertEquals(Set.of(CraftLearning.TECHNICAL, CraftLearning.MENTAL), run(List.of(captain(20)), 6, 0.5).keySet());
        StaffSchool.Mentor paper = new StaffSchool.Mentor("paper:gazette", "Gazette", StaffSchool.PAPER, null, null, 80);
        assertEquals(Set.of(CraftLearning.PRESS), run(List.of(paper), 6, 0.5).keySet());
        // a paper at +40 or below teaches nothing; +41 is level 17
        assertEquals(-1, new StaffSchool.Mentor("p", "P", StaffSchool.PAPER, null, null, 40).level(CraftLearning.PRESS));
        assertEquals(17, new StaffSchool.Mentor("p", "P", StaffSchool.PAPER, null, null, 41).level(CraftLearning.PRESS));
        // the treasurer keeps the books (+2 administration only)
        StaffSchool.Mentor treasurer = committee("t", CommitteeMember.TREASURER, 12);
        assertEquals(14, treasurer.level(CraftLearning.ADMINISTRATION));
        assertEquals(12, treasurer.level(CraftLearning.NEGOTIATING));
        assertEquals(-1, treasurer.level(CraftLearning.PHYSICAL));
    }

    @Test
    void youLearnOnlyFromAManWhoKnowsMore() {
        assertTrue(run(List.of(trainer(8)), 8, 0.5).isEmpty(), "an equal teaches nothing");
        assertTrue(run(List.of(trainer(7)), 8, 0.5).isEmpty(), "a lesser man teaches nothing");
        assertEquals(1.5, run(List.of(trainer(18)), 8, 0.5).get(CraftLearning.PHYSICAL).multiplier(), 1e-9,
                "ten levels up is +50%");
        StaffSchool.Effect e = run(List.of(trainer(11)), 8, 0.5).get(CraftLearning.PHYSICAL);
        assertEquals(1.15, e.multiplier(), 1e-9, "three levels up is +15%");
        assertEquals(15, e.percent());
        assertEquals("Mr Pratt", e.name());
    }

    @Test
    void rankedFullHalfQuarterThenTheCap() {
        // negotiating, mine 6: committee men at 8, 10 and 12 (+10%, +20%, +30%): only the best two count, 30 + half of 20
        List<StaffSchool.Mentor> men = List.of(committee("a", CommitteeMember.MEMBER, 8),
                committee("b", CommitteeMember.MEMBER, 10), committee("c", CommitteeMember.MEMBER, 12));
        StaffSchool.Effect e = run(men, 6, 5).get(CraftLearning.NEGOTIATING);
        assertEquals(1 + 0.30 + 0.5 * 0.20, e.multiplier(), 1e-9);
        assertEquals("Mr c", e.name());
        // administration: a treasurer (+2) leads the ranking
        List<StaffSchool.Mentor> admin = List.of(committee("a", CommitteeMember.MEMBER, 12),
                committee("b", CommitteeMember.TREASURER, 12), committee("c", CommitteeMember.MEMBER, 8));
        StaffSchool.Effect a = run(admin, 6, 5).get(CraftLearning.ADMINISTRATION);
        assertEquals(1 + 0.4 + 0.5 * 0.3, a.multiplier(), 1e-9);
        assertEquals("Mr b", a.name());
        // three kinds on mental: the captain full, a second committee-less mentor does not teach it
        // judging physical: trainer 15 (+22.5% at 6 -> 0.45), nobody else teaches it
        assertEquals(1 + 0.5 * 9 / 10.0, run(List.of(trainer(15)), 6, 5).get(CraftLearning.PHYSICAL).multiplier(), 1e-9);
        // full, half, quarter on one skill: three men of one kind cannot (one trainer, one captain), so use the paper
        // and a fixture of technical: captain (+30%) alone, then the cap
        assertEquals(1.3, run(List.of(captain(12)), 6, 5).get(CraftLearning.TECHNICAL).multiplier(), 1e-9);
        assertEquals(1.5, run(List.of(trainer(23)), 3, 0.5).get(CraftLearning.PHYSICAL).multiplier(), 1e-9);
        assertEquals(1.2, run(List.of(trainer(23)), 3, 0.2).get(CraftLearning.PHYSICAL).multiplier(), 1e-9,
                "a lower cap row");
        assertEquals(1.0, StaffSchool.multiplier(Map.of(), CraftLearning.PHYSICAL));
        assertEquals(0.5, StaffSchool.cap(Difficulty.NORMAL, null), 1e-9, "the learn.school row at Normal");
        assertEquals(0.3, StaffSchool.cap(Difficulty.NORMAL, Map.of(StaffSchool.ROW, 30.0)), 1e-9);
    }

    @Test
    void aMentorCountsOnlyAfterEightWeeks() {
        Map<String, String> since = new TreeMap<>();
        StaffSchool.Mentor m = trainer(18);
        assertFalse(StaffSchool.settled(since, m, DAY), "never seen");
        since.put("trainer", DAY.toString());
        assertFalse(StaffSchool.settled(since, m, DAY.plusDays(55)));
        assertTrue(StaffSchool.settled(since, m, DAY.plusDays(56)));
        Map<String, StaffSchool.Effect> early = StaffSchool.effects(null, List.of(m), s -> 8,
                x -> StaffSchool.settled(since, x, DAY.plusDays(20)), 0.5);
        assertTrue(early.isEmpty(), "a new man teaches nothing yet");
    }

    @Test
    void theSchoolSpeedsGrowthAndLeavesAWhyLine() {
        Person p = man();
        Person q = man();
        Map<String, StaffSchool.Effect> school = run(List.of(trainer(18)), 6, 0.5);
        double need = 1.0 / CraftLearning.K / CraftLearning.headroom(6);
        p.craft().getPractice().put(CraftLearning.PHYSICAL, need / 1.4);
        q.craft().getPractice().put(CraftLearning.PHYSICAL, need / 1.4);
        CraftLearning.grow(p, CraftRates.normal(), DAY, school);
        CraftLearning.grow(q, CraftRates.normal(), DAY);
        assertEquals(7, p.getJudgement().getPhysical(), "the school made the point");
        assertEquals(6, q.getJudgement().getPhysical(), "without it he is short");
        assertTrue(CraftLearning.whyLines(p, 5).stream().anyMatch(w -> w.startsWith("craft_why_school_trainer|Mr Pratt|")),
                "the why line names the man");
        assertTrue(CraftLearning.whyLines(q, 5).stream().noneMatch(w -> w.startsWith("craft_why_school")));
    }

    @Test
    void anAiSecretaryGetsTheSameSchoolAndNothingIsDrawn() {
        List<StaffSchool.Mentor> men = List.of(trainer(18), captain(16));
        Person ai = man();
        Person twin = man();
        Person plain = man();
        for (int season = 0; season < 6; season++) {
            LocalDate d = LocalDate.of(1889 + season, 5, 1);
            CraftLearning.aiSeason(null, plain, d);
            for (Person p : List.of(ai, twin)) {
                // what aiSeason does with the school of his club (Normal cap, every mentor settled)
                Map<String, StaffSchool.Effect> school = StaffSchool.effects(null, men, s -> CraftLearning.level(p, s),
                        m -> true, StaffSchool.cap(Difficulty.NORMAL, null));
                for (String s : CraftLearning.SKILLS) {
                    if (CraftLearning.level(p, s) >= 0) {
                        p.craft().getPractice().merge(s, CraftLearning.AI_SEASON.get(s), Double::sum);
                    }
                }
                CraftLearning.grow(p, CraftRates.normal(), d, school);
            }
        }
        assertEquals(ai.craft().getProgress(), twin.craft().getProgress(), "deterministic");
        assertEquals(ai.getJudgement().getPhysical(), twin.getJudgement().getPhysical());
        assertTrue(ai.getJudgement().getPhysical() > plain.getJudgement().getPhysical(), "the school helps the AI too");
        assertNull(StaffSchool.forAi(null, null, ai).get(CraftLearning.PHYSICAL), "no club, no school");
    }
}
