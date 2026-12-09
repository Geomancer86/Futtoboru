package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.generators.NameSex;

/**
 * SUCC-06 (D83, docs/design/SUCCESSION_V2.md 3, 3.1, 11 Q-1/Q-6): the old man's family as a source of heirs, and what
 * the schooling choice of a child seeds into his start profile. Pure and data-driven (every number from
 * {@link FamilyRules}, no country or year in code, D80); the only draw is the nephews, a named fork of the offer's seed.
 * <ul>
 * <li>sons and daughters from {@link Family#getChildren}, alive and at least {@code heir-youngest-age};</li>
 * <li>nephews of his brothers and sisters ({@code nephew} kin), one drawn per sibling by a seeded chance;</li>
 * <li>an heir under {@code heir-min-age} is allowed, with the young-heir penalty ({@link SuccessionRules#youngHeir}).</li>
 * </ul>
 */
public final class Heirs {

    /** a nephew's relation, beside {@link Kin#CHILD} */
    public static final String NEPHEW = "nephew";

    /** the schooling paths, in the order the letter offers them: the club's ground staff, more schooling, a trade */
    public static final String GROUND_STAFF = "ground-staff";
    public static final String GRAMMAR = "grammar";
    public static final String TRADE = "trade";
    public static final List<String> PATHS = List.of(GROUND_STAFF, GRAMMAR, TRADE);

    /** the desk skills a path may seed (the judging groups are seeded together, as {@code judging}) */
    private static final List<String> SEED_SKILLS = List.of(CraftLearning.NEGOTIATING,
            CraftLearning.ADMINISTRATION, CraftLearning.PRESS, CraftLearning.TACTICS);

    /** placeholder (D30): the chance that a brother or sister has a son old enough to be an heir */
    static final double NEPHEW_CHANCE = 0.5;
    /** placeholder (D30): the years between a sibling's birth and his or her son's (low, span) */
    static final int NEPHEW_PARENT_AGE_MIN = 22;
    static final int NEPHEW_PARENT_AGE_SPAN = 10;

    private Heirs() {
    }

    /**
     * @return the family members who may be offered as heirs on {@code day}: children (sons and daughters) and
     *         nephews, alive and at least the youngest age the data allows; the same call, the same kin
     */
    public static List<Kin> kin(Person old, String country, int year, LocalDate day, RandomSource rng) {
        List<Kin> out = new ArrayList<>();
        Family f = old != null ? old.getFamily() : null;
        if (f == null || day == null) {
            return out;
        }
        int youngest = FamilyRules.heirYoungestAge(country, year);
        for (Kin k : f.getChildren()) {
            if (k.isAlive() && k.getBirthDate() != null && k.ageOn(day) >= youngest) {
                out.add(k);
            }
        }
        for (Kin s : f.getSiblings()) {
            Kin nephew = nephew(s, country, year, day, rng);
            if (nephew != null && nephew.ageOn(day) >= youngest) {
                out.add(nephew);
            }
        }
        return out;
    }

    private static Kin nephew(Kin sibling, String country, int year, LocalDate day, RandomSource rng) {
        if (sibling == null || !sibling.isAlive() || sibling.getBirthDate() == null) {
            return null;
        }
        RandomSource r = rng.fork("heir-nephew:" + sibling.fullName() + ":" + sibling.getBirthDate());
        if (r.fork("has").nextDouble() >= NEPHEW_CHANCE) {
            return null;
        }
        LocalDate born = sibling.getBirthDate().plusYears(NEPHEW_PARENT_AGE_MIN + r.fork("gap").nextInt(NEPHEW_PARENT_AGE_SPAN))
                .plusDays(r.fork("days").nextInt(365));
        if (born.isAfter(day)) {
            return null;
        }
        String[] n = FamilyLife.name(country, born.getYear(), NameSex.MALE, r.fork("name"));
        return new Kin(NEPHEW, n[0], sibling.getLastname(), born, NameSex.MALE);
    }

    /**
     * Seeds a child's start profile from his schooling path ({@code ground-staff}, {@code grammar}, {@code trade}; null
     * or another word seeds nothing): the craft skills the path teaches, the dressing room, and what growing up in the
     * club leaves ({@link #trustBonus}, {@link #fansBonus}). A judging seed needs a judgement, a blank one is made.
     */
    public static void seed(Person man, String path, String country, int year) {
        if (man == null || path == null || !PATHS.contains(path)) {
            return;
        }
        man.setSchooling(path);
        int judging = FamilyRules.schoolingSeed(path, "judging", country, year);
        if (judging != 0) {
            if (man.getJudgement() == null) {
                man.setJudgement(new StaffJudgement(StaffJudgement.MIN, StaffJudgement.MIN, StaffJudgement.MIN,
                        StaffJudgement.MIN, null, List.of()));
            }
            for (String g : StaffJudgement.GROUPS) {
                CraftLearning.setLevel(man, g, Math.max(0, CraftLearning.level(man, g)) + judging);
            }
        }
        for (String skill : SEED_SKILLS) {
            int add = FamilyRules.schoolingSeed(path, skill, country, year);
            if (add != 0) {
                CraftLearning.setLevel(man, skill, CraftLearning.level(man, skill) + add);
            }
        }
        int room = FamilyRules.schoolingSeed(path, "dressing-room", country, year);
        if (room != 0) {
            man.setDressingRoom(man.getDressingRoom() + room);
        }
    }

    /** @return the committee trust a boyhood in the club leaves him (the ground-staff path), else 0 */
    public static int trustBonus(Person man, String country, int year) {
        return man == null || man.getSchooling() == null ? 0
                : FamilyRules.schoolingSeed(man.getSchooling(), "committee", country, year);
    }

    /** @return the fan standing a boyhood in the club leaves him, in fan points ({@code fan-tiers} x the band) */
    public static int fansBonus(Person man, String country, int year) {
        if (man == null || man.getSchooling() == null) {
            return 0;
        }
        int tiers = FamilyRules.schoolingSeed(man.getSchooling(), "fan-tiers", country, year);
        return (int) Math.round(tiers * SuccessionRules.fanStanding("band", country, year));
    }

    /** @return true when a man of this age is under the heir minimum age of the data (Q-6) */
    public static boolean young(int age, String country, int year) {
        return age < FamilyRules.heirMinAge(country, year);
    }

    /** @return the committee trust points a young heir loses (negative), from the data */
    public static int youngTrust(String country, int year) {
        return (int) Math.round(SuccessionRules.youngHeir("committee-trust", country, year));
    }

    /** @return the fan standing a young heir loses, in fan points (negative): {@code fan-tiers} x the fan band */
    public static int youngFans(String country, int year) {
        return (int) Math.round(SuccessionRules.youngHeir("fan-tiers", country, year)
                * SuccessionRules.fanStanding("band", country, year));
    }

    /** @return the percent of the name that still passes to a young heir (the data's {@code legacy-share}) */
    public static int youngLegacyPercent(String country, int year) {
        return (int) Math.round(SuccessionRules.youngHeir("legacy-share", country, year) * 100);
    }
}
