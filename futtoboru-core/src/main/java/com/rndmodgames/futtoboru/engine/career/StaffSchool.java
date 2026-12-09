package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;
import com.rndmodgames.futtoboru.system.newgame.DifficultyMods;

/**
 * CAREER-04c (docs/design/DIFFICULTY.md section 2.3): the club as a school. A multiplier on the speed a skill learns:
 * {@code staff_school = 1 + min(cap, sum of ranked mentor bonuses)}, a mentor's bonus {@code 0.5 x max(0, his level -
 * your level) / 10}, the best mentor in full, the second at half, the third at a quarter, no more. You learn only from a
 * man who knows more than you.
 *
 * <p><b>Mentors by skill taught</b> and the level each brings (all on the 3..23 scale):
 * <ul>
 * <li>the trainer: judging physical and keeper, at his {@link StaffJudgement} in that group;</li>
 * <li>the best two committee men: negotiating and administration, at his judgement of character ("mental": a head for
 * men and money), plus 2 for the treasurer (administration: he keeps the books) or the president (negotiating);</li>
 * <li>the captain: judging technical and mental, at his judgement in that group (his own, or the one drawn from his own
 * fork, as the observers do). A "senior professional" has no separate role in the data: the captain stands for him;</li>
 * <li>the club's friendliest paper (relation above {@value #PAPER_RELATION}): press handling, at {@code 3 + (relation +
 * 100) / 10}, so +41 is 17 and +100 is 23;</li>
 * <li>an assistant secretary or clerk: the role does not exist yet; add a mentor kind here when it does.</li>
 * </ul>
 * <b>8-week rule:</b> a mentor counts after {@value #TENURE_DAYS} days with the club ({@link #refresh} keeps the day each
 * was first seen in {@link SecretaryCraft#getMentorSince}); one who goes (or a paper that cools) is forgotten at once.
 * <b>Cap:</b> the {@code learn.school} row of {@code difficulty.json} (percent; +50% Normal), else +50%. The AI
 * secretary's season-end aggregate ({@link CraftLearning#aiSeason}) uses the same multiplier at Normal, all mentors
 * counted as settled (D31). <b>Facilities</b> (office, press box, training ground, DIFFICULTY.md 2.3) wait for grounds
 * data fields (D67): {@link #facilityBonus} is the hook, 0 until then. Draw-free; all numbers placeholder (D30).
 */
public final class StaffSchool {

    /** placeholder (D30): a mentor counts after 8 weeks */
    public static final int TENURE_DAYS = 56;
    /** a paper teaches press handling when its relation with the club is above this */
    public static final int PAPER_RELATION = 40;
    public static final String ROW = "learn.school";
    static final double CAP_FALLBACK = 0.5;
    static final double PER_TEN_LEVELS = 0.5;
    static final double[] RANK = { 1.0, 0.5, 0.25 };
    static final int COMMITTEE_COUNT = 2;
    static final int ROLE_BONUS = 2;

    public static final String TRAINER = "trainer";
    public static final String COMMITTEE = "committee";
    public static final String CAPTAIN = "captain";
    public static final String PAPER = "paper";

    /** One man (or paper) who may teach: a key for the 8-week memory, his name, his kind and how he teaches. */
    public record Mentor(String key, String name, String kind, StaffJudgement judgement, String role, int relation) {

        /** @return his level in a skill he teaches (3..23), or -1 when he does not teach it */
        public int level(String skill) {
            switch (kind) {
            case TRAINER:
                return (CraftLearning.PHYSICAL.equals(skill) || CraftLearning.KEEPER.equals(skill)) && judgement != null
                        ? judgement.get(skill) : -1;
            case CAPTAIN:
                return (CraftLearning.TECHNICAL.equals(skill) || CraftLearning.MENTAL.equals(skill))
                        && judgement != null ? judgement.get(skill) : -1;
            case COMMITTEE:
                if (judgement == null || !(CraftLearning.NEGOTIATING.equals(skill)
                        || CraftLearning.ADMINISTRATION.equals(skill))) {
                    return -1;
                }
                boolean post = CraftLearning.ADMINISTRATION.equals(skill) ? CommitteeMember.TREASURER.equals(role)
                        : CommitteeMember.PRESIDENT.equals(role);
                return Math.min(StaffJudgement.MAX, judgement.getMental() + (post ? ROLE_BONUS : 0));
            case PAPER:
                return CraftLearning.PRESS.equals(skill) && relation > PAPER_RELATION
                        ? Math.min(StaffJudgement.MAX, 3 + (relation + 100) / 10) : -1;
            default:
                return -1;
            }
        }
    }

    /**
     * What the school does for a skill: the multiplier, the best mentor, and his share of the gain in percent.
     *
     * @param kind the best mentor's kind ({@link #TRAINER} ...)
     */
    public record Effect(double multiplier, String name, String kind, int percent) {
    }

    private static final Effect NONE = new Effect(1, "", "", 0);

    private StaffSchool() {
    }

    // ------------------------------------------------------------------------------------------------ mentors

    /** @return everyone at the club who may teach, in a stable order (the secretary himself is never one) */
    public static List<Mentor> mentors(SaveGame game, Club club) {
        List<Mentor> out = new ArrayList<>();
        if (game == null || club == null) {
            return out;
        }
        Person trainer = StaffRoles.trainerOf(game, club);
        if (trainer != null && trainer.getId() != null && trainer.getJudgement() != null) {
            out.add(new Mentor(Observers.personKey(trainer), name(trainer), TRAINER, trainer.getJudgement(), null, 0));
        }
        if (club.getCommittee() != null) {
            for (CommitteeMember m : club.getCommittee().getMembers()) {
                if (m != null && m.getJudgement() != null) {
                    out.add(new Mentor(Observers.committeeKey(club, m), m.getFullName(), COMMITTEE, m.getJudgement(),
                            m.getRole(), 0));
                }
            }
        }
        if (DatabaseLoader.getRandom() != null) {
            Observers.Observer captain = Observers.captain(club, club.getTeamSheet(), DatabaseLoader.getRandom());
            if (captain != null) {
                out.add(new Mentor(captain.key(), captain.name(), CAPTAIN, captain.judgement(), null, 0));
            }
        }
        if (club.getCommittee() != null && club.getCommittee().getPress() != null) {
            PressBook.Entry best = null;
            for (PressBook.Entry e : club.getCommittee().getPress().getPapers()) {
                if (e.getPaperId() != null && e.getRelation() > PAPER_RELATION && (best == null
                        || e.getRelation() > best.getRelation())) {
                    best = e;
                }
            }
            if (best != null) {
                out.add(new Mentor("paper:" + best.getPaperId(), best.getPaperId(), PAPER, null, null,
                        best.getRelation()));
            }
        }
        return out;
    }

    /**
     * The 8-week memory of the player's club: a mentor first seen today starts counting, one who is gone is forgotten.
     * Run every day for the player.
     */
    public static void refresh(SaveGame game, LocalDate today) {
        if (game == null || game.getOwner() == null || game.getCurrentClub() == null || today == null) {
            return;
        }
        Map<String, String> since = game.getOwner().craft().getMentorSince();
        Set<String> now = new HashSet<>();
        for (Mentor m : mentors(game, game.getCurrentClub())) {
            now.add(m.key());
            since.putIfAbsent(m.key(), today.toString());
        }
        since.keySet().retainAll(now);
    }

    /** @return true when the mentor has been at the club {@value #TENURE_DAYS} days or more */
    static boolean settled(Map<String, String> since, Mentor m, LocalDate today) {
        String s = since.get(m.key());
        return s != null && ChronoUnit.DAYS.between(LocalDate.parse(s), today) >= TENURE_DAYS;
    }

    // ------------------------------------------------------------------------------------------------ the formula

    /** @return the cap on the school, from the {@code learn.school} row (percent) and a Custom career's own rows */
    public static double cap(Difficulty level, Map<String, Double> custom) {
        if (custom != null && custom.containsKey(ROW)) {
            return Math.max(0, custom.get(ROW) / 100.0);
        }
        DifficultyMods.Row row = DifficultyMods.row(ROW);
        return row != null ? Math.max(0, row.value(level) / 100.0) : CAP_FALLBACK;
    }

    /** Facilities (office, press box, training ground): 0 until grounds data has the fields (D67). */
    static double facilityBonus(Club club, String skill) {
        return 0;
    }

    /**
     * The school's effect on each skill of a man.
     *
     * @param levels  the man's level in a skill (-1: he has none, so no effect)
     * @param settled which mentors count (the 8-week rule; all of them for an AI secretary)
     * @return skill id to its effect; a skill nobody teaches is absent
     */
    public static Map<String, Effect> effects(Club club, List<Mentor> mentors, java.util.function.ToIntFunction<String> levels,
            java.util.function.Predicate<Mentor> settled, double cap) {
        Map<String, Effect> out = new LinkedHashMap<>();
        for (String skill : CraftLearning.SKILLS) {
            int mine = levels.applyAsInt(skill);
            if (mine < 0) {
                continue;
            }
            List<Object[]> cands = new ArrayList<>(); // {bonus, mentor}
            List<Object[]> committee = new ArrayList<>();
            for (Mentor m : mentors) {
                int level = m.level(skill);
                if (level < 0 || !settled.test(m)) {
                    continue;
                }
                double bonus = PER_TEN_LEVELS * Math.max(0, level - mine) / 10.0;
                (COMMITTEE.equals(m.kind()) ? committee : cands).add(new Object[] { level, bonus, m });
            }
            committee.sort(byLevel());
            cands.addAll(committee.subList(0, Math.min(COMMITTEE_COUNT, committee.size()))); // the best two committee men
            cands.sort(Comparator.<Object[]>comparingDouble(a -> -(double) a[1])
                    .thenComparing(a -> ((Mentor) a[2]).key()));
            double sum = 0;
            double first = 0;
            Mentor best = null;
            for (int i = 0; i < Math.min(RANK.length, cands.size()); i++) {
                double b = (double) cands.get(i)[1];
                if (b <= 0) {
                    break; // no more to learn from this one, nor the ones below him
                }
                if (best == null) {
                    best = (Mentor) cands.get(i)[2];
                    first = b;
                }
                sum += b * RANK[i];
            }
            sum += facilityBonus(club, skill);
            if (sum <= 0 || best == null) {
                continue;
            }
            double gain = Math.min(cap, sum);
            int percent = (int) Math.round(100 * gain * first / sum);
            out.put(skill, new Effect(1 + gain, best.name(), best.kind(), percent));
        }
        return out;
    }

    private static Comparator<Object[]> byLevel() {
        return Comparator.<Object[]>comparingInt(a -> -(int) a[0]).thenComparing(a -> ((Mentor) a[2]).key());
    }

    /** @return the effects on the player's secretary now (the 8-week rule from his memory, his level's cap) */
    public static Map<String, Effect> forPlayer(SaveGame game, LocalDate today) {
        Person me = game != null ? game.getOwner() : null;
        Club club = game != null ? game.getCurrentClub() : null;
        if (me == null || club == null || today == null) {
            return Map.of();
        }
        Map<String, String> since = me.craft().getMentorSince();
        double cap = cap(com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.level(game),
                com.rndmodgames.futtoboru.system.newgame.DifficultyOptions.customMods(game));
        return effects(club, mentors(game, club), s -> CraftLearning.level(me, s), m -> settled(since, m, today), cap);
    }

    /** @return the effects on an AI secretary's season-end aggregate (Normal cap, every mentor settled; D31) */
    public static Map<String, Effect> forAi(SaveGame game, Club club, Person secretary) {
        if (game == null || club == null || secretary == null) {
            return Map.of();
        }
        return effects(club, mentors(game, club), s -> CraftLearning.level(secretary, s), m -> true,
                cap(Difficulty.NORMAL, null));
    }

    /** @return the multiplier of a skill (1 when nothing teaches it) */
    public static double multiplier(Map<String, Effect> school, String skill) {
        return school == null ? 1 : school.getOrDefault(skill, NONE).multiplier();
    }

    private static String name(Person p) {
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : "")).trim();
    }
}
