package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;

/**
 * SUCC-02 (D83): one case per successor kind: the keep shares, the relearn pool, the legacy (a negative one too), and
 * that {@link Inheritance#preview} is exactly what {@link Inheritance#apply} does. Numbers are the placeholder rows of
 * {@code succession.json}; the country and year below only pick rows (test data, not game code).
 */
class InheritanceTests {

    private static final String COUNTRY = "england";
    private static final int YEAR = 1888;

    /** a good old man: fame 80, retired after 10 seasons with 2 honours: legacy score 6 + 4 + 2.5 = 12.5 */
    private static final Inheritance.Rules GOOD = new Inheritance.Rules(COUNTRY, YEAR, "retired", 10, 2, "english", 6);
    /** a stained one (fame 20, dismissed after 2 seasons): score -6 + 0.5 - 4 = -9.5 */
    private static final Inheritance.Rules STAINED = new Inheritance.Rules(COUNTRY, YEAR, "dismissed", 2, 0, "english",
            6);

    private static Person old(int fame) {
        Person p = new Person();
        p.setReputation(fame);
        SecretaryCraft c = p.craft();
        c.setNegotiating(18);
        c.setAdministration(20);
        c.setPress(14);
        c.setTactics(16);
        c.getProgress().put(CraftLearning.NEGOTIATING, 0.8);
        c.getStyles().put("passing", 80.0);
        p.setJudgement(new StaffJudgement(15, 15, 15, 15, null, List.of("a", "b", "c", "d")));
        p.setDressingRoom(40.0);
        p.setLanguages(new ArrayList<>(List.of(new LanguageSkill("english", 4, 4, 4),
                new LanguageSkill("french", 3, 3, 2))));
        p.setHomeLanguage("english");
        return p;
    }

    private static Person man() {
        Person p = new Person();
        p.setReputation(40);
        p.craft(); // defaults: negotiating 6, administration 8, press 6, tactics 6
        p.setJudgement(new StaffJudgement(5, 5, 5, 5, null, List.of("a")));
        p.setLanguages(new ArrayList<>(List.of(new LanguageSkill("spanish", 4, 4, 4))));
        p.setBirthDate(LocalDateTime.of(1850, 1, 1, 0, 0));
        return p;
    }

    /** preview before == apply's result, and the man then holds exactly what the preview said */
    private static Inheritance.Preview checked(Person old, Person man, String kind, Inheritance.Rules rules) {
        Inheritance.Preview before = Inheritance.preview(old, man, kind, rules);
        Inheritance.Preview done = Inheritance.apply(old, man, kind, rules);
        assertEquals(before, done, "preview equals apply");
        for (String skill : CraftLearning.SKILLS) {
            Inheritance.SkillPass s = done.skill(skill);
            assertEquals((int) s.kept(), CraftLearning.level(man, skill), skill);
            assertEquals(s.own() + Math.floor(s.share() * Math.max(0, s.old() - s.own()) + 1e-9), s.kept(), 1e-9);
            assertEquals(s.old() - s.own() - (s.kept() - s.own()), s.lost(), 1e-9, skill + " lost");
            assertEquals(s.pool(), man.craft().getRelearn().getOrDefault(skill, 0.0), 1e-9, skill + " pool");
        }
        assertEquals(done.committeeTrust(), man.getLegacyTrust());
        assertEquals(done.fans(), man.getLegacyFans());
        assertEquals(done.languages(), man.getLanguages());
        return done;
    }

    @Test
    void heirKeepsHisShareWithADoubleRelearnPoolAndTheName() {
        Person man = man();
        Inheritance.Preview p = checked(old(80), man, Inheritance.HEIR, GOOD);
        assertEquals(9, man.craft().getNegotiating(), "6 + floor(0.3 x 12)");
        assertEquals(14, man.craft().getAdministration(), "8 + 0.5 x 12");
        assertEquals(7, man.getJudgement().getPhysical(), "5 + floor(0.25 x 10)");
        assertEquals(9, p.skill(CraftLearning.NEGOTIATING).pool(), 1e-9, "the points lost wait in the pool");
        assertEquals(2, p.relearnRate(), 1e-9);
        assertEquals(2, man.craft().relearnFactor(CraftLearning.NEGOTIATING), 1e-9, "x2 while the pool lasts");
        assertEquals(0.24, man.craft().getProgress().get(CraftLearning.NEGOTIATING), 1e-9, "XP at the same share");
        assertEquals(16, man.getDressingRoom(), 1e-9);
        assertEquals(16, man.craft().getStyles().get("passing"), 1e-9, "styles at the tactics share");
        assertEquals(List.of("a", "b"), man.getJudgement().getNetwork(), "half of b, c, d: one region");
        assertEquals(12.5, p.legacyScore(), 1e-9);
        assertEquals(46, man.getReputation(), "fame 40 + round(0.5 x 12.5)");
        assertEquals(6, man.getLegacyTrust());
        assertEquals(new LanguageSkill("english", 3, 3, 3), man.getLanguage("english"), "the household's tongue, -1");
        assertEquals(new LanguageSkill("french", 2, 2, 1), man.getLanguage("french"));
        assertEquals("english", man.getHomeLanguage());
    }

    @Test
    void heirOfAStainedManCarriesANegativeLegacy() {
        Person man = man();
        Inheritance.Preview p = checked(old(20), man, Inheritance.HEIR, STAINED);
        assertEquals(-9.5, p.legacyScore(), 1e-9);
        assertEquals(-5, p.fame());
        assertEquals(35, man.getReputation(), "the name costs him");
        assertEquals(-5, man.getLegacyTrust());
        assertEquals(-5, man.getLegacyFans());
    }

    @Test
    void protegeKeepsMostTacticsAndGainsTheClubsLanguage() {
        Person man = man();
        Inheritance.Preview p = checked(old(80), man, Inheritance.PROTEGE, GOOD);
        assertEquals(13, man.craft().getTactics(), "6 + 0.7 x 10");
        assertEquals(10, man.getJudgement().getMental(), "5 + 0.5 x 10");
        assertEquals(3, p.skill(CraftLearning.TACTICS).pool(), 1e-9);
        assertEquals(2, p.relearnRate(), 1e-9);
        assertEquals(new LanguageSkill("english", 1, 1, 1), man.getLanguage("english"), "5+ years at the club");
        assertNull(man.getLanguage("french"), "the old man's other tongues are his own");
        Inheritance.Preview neg = Inheritance.preview(old(20), man(), Inheritance.PROTEGE, STAINED);
        assertEquals(-2, neg.fame());
        assertEquals(-4, neg.committeeTrust());
        assertEquals(-2, neg.fans());
    }

    @Test
    void exPlayerKeepsATacticsShareWithASlowerPool() {
        Person man = man();
        Inheritance.Preview p = checked(old(80), man, Inheritance.EX_PLAYER, GOOD);
        assertEquals(6, man.craft().getNegotiating(), "no desk share");
        assertEquals(12, p.skill(CraftLearning.NEGOTIATING).pool(), 1e-9);
        assertEquals(9, man.craft().getTactics(), "6 + 0.3 x 10");
        assertEquals(1.5, p.relearnRate(), 1e-9);
        assertEquals(0, p.fame());
        assertEquals(40, man.getReputation());
        assertEquals(-2, Inheritance.preview(old(20), man(), Inheritance.EX_PLAYER, STAINED).committeeTrust());
    }

    @Test
    void localKeepsALittleWithNoPoolAndHisSeat() {
        Person man = man();
        Inheritance.Preview p = checked(old(80), man, Inheritance.LOCAL, GOOD);
        assertEquals(10, man.craft().getAdministration(), "8 + floor(0.2 x 12)");
        assertEquals(10, p.skill(CraftLearning.ADMINISTRATION).lost(), 1e-9);
        assertTrue(Inheritance.pools(p).isEmpty(), "no relearn pool");
        assertEquals(1, man.craft().relearnFactor(CraftLearning.ADMINISTRATION), 1e-9);
        assertEquals(5, man.getLegacyTrust(), "his own seat, not the old man's name");
        Inheritance.Preview neg = Inheritance.preview(old(20), man(), Inheritance.LOCAL, STAINED);
        assertEquals(5, neg.committeeTrust(), "no stain on him");
        assertEquals(0, neg.fame());
    }

    @Test
    void strangerTakesNothingAndNoStain() {
        Person man = man();
        Inheritance.Preview p = checked(old(80), man, Inheritance.STRANGER, GOOD);
        for (String skill : CraftLearning.SKILLS) {
            assertEquals(p.skill(skill).own(), p.skill(skill).kept(), 1e-9, skill);
        }
        assertTrue(Inheritance.pools(p).isEmpty());
        assertEquals(List.of("a"), man.getJudgement().getNetwork());
        assertEquals(0, man.getDressingRoom(), 1e-9);
        assertEquals(List.of(new LanguageSkill("spanish", 4, 4, 4)), man.getLanguages());
        Inheritance.Preview neg = Inheritance.preview(old(20), man(), Inheritance.STRANGER, STAINED);
        assertEquals(0, neg.fame());
        assertEquals(0, neg.committeeTrust());
        assertEquals(0, neg.fans());
    }

    @Test
    void thePoolSpeedsGrowthUntilSpent() {
        Person pooled = man();
        Inheritance.apply(old(80), pooled, Inheritance.HEIR, GOOD);
        Person plain = man();
        plain.craft().setNegotiating(pooled.craft().getNegotiating());
        plain.craft().getProgress().put(CraftLearning.NEGOTIATING, 0.24);
        LocalDate day = LocalDate.of(YEAR, 9, 3);
        for (Person p : List.of(pooled, plain)) {
            p.craft().getPractice().put(CraftLearning.NEGOTIATING, 20.0);
            CraftLearning.grow(p, CraftRates.normal(), day);
        }
        double gotPooled = pooled.craft().getNegotiating() + pooled.craft().getProgress().get(CraftLearning.NEGOTIATING);
        double gotPlain = plain.craft().getNegotiating() + plain.craft().getProgress().get(CraftLearning.NEGOTIATING);
        assertEquals(2 * (gotPlain - 9.24), gotPooled - 9.24, 1e-9, "twice the growth while the pool lasts");
        Map<String, Double> pool = pooled.craft().getRelearn();
        assertEquals(9 - (pooled.craft().getNegotiating() - 9), pool.get(CraftLearning.NEGOTIATING), 1e-9,
                "each point grown spends one point of the pool");
    }
}
