package com.rndmodgames.futtoboru.system.newgame;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.career.CraftLearning;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DIFF-04 (docs/design/DIFFICULTY.md section 3.2, D67 Q5): the RPG picks, game aids chosen at New Career on the Custom
 * level only (no other level offers or applies one; AI men never have any). Each pick states its benefit and its cost
 * in words and is fixed once chosen. One pick, a second paid for by a flaw; on Custom a milestone (a League title, a
 * cup won, every fifth season served) allows one more, taken from the profile card ({@link #takeMilestone}).
 *
 * <p>An entry is {@code id} or, for Quick study, {@code quick-study:<boost skill>:<cost skill>}. The career keeps them in
 * {@link DifficultyOptions#RPG_PICKS} (the record) and on the man's {@link SecretaryCraft#getPicks()} (the readers on a
 * man). A pick whose system does not exist yet is {@linkplain #available unavailable}: the "poor hand" flaw
 * (administration slips: the {@code desk.slips} row is not built).
 */
public final class RpgPicks {

    public static final String QUICK_STUDY = "quick-study";
    public static final String OLD_PROS_EYE = "old-pros-eye";
    public static final String SILVER_TONGUE = "silver-tongue";
    public static final String PATRONS_FRIEND = "patrons-friend";
    public static final String BORN_LINGUIST = "born-linguist";
    public static final String THICK_SKIN = "thick-skin";
    public static final String SHORT_TEMPER = "short-temper";
    public static final String POOR_HAND = "poor-hand";

    /** the pick ids in table order (DIFFICULTY.md 3.2) */
    public static final List<String> ALL = List.of(QUICK_STUDY, OLD_PROS_EYE, SILVER_TONGUE, PATRONS_FRIEND,
            BORN_LINGUIST, THICK_SKIN, SHORT_TEMPER, POOR_HAND);
    /** the skills Quick study may name */
    public static final List<String> STUDY_SKILLS = List.of(CraftLearning.NEGOTIATING, CraftLearning.ADMINISTRATION,
            CraftLearning.PRESS, CraftLearning.TACTICS);

    /** the numbers of the table (placeholders, D30) */
    public static final double STUDY_UP = 1.25, STUDY_DOWN = 0.9, THICK_RATE = 0.9, TEMPER = 1.5, LINGUIST = 2.0;
    public static final int EYE_UP = 3, EYE_ADMIN = -2, SILVER_PRESS = -10, PATRON_CONFIDENCE = 10, PATRON_FAME = -5,
            LINGUIST_PHYSICAL = -2, THICK_WARNING_DAYS = 7;
    public static final double SILVER_ACCEPT = 0.03;
    /** world key: milestone picks earned (a count); the taken ones are counted from the picks themselves */
    public static final String MILESTONES = "rpgMilestones";
    /** world key: the cause of the last milestone, for the card's why line */
    public static final String MILESTONE_WHY = "rpgMilestoneWhy";
    /** every fifth season served earns a milestone pick */
    public static final int SEASONS_PER_MILESTONE = 5;

    private RpgPicks() {
    }

    // ------------------------------------------------------------------------------------------------ the table

    /** the id of an entry ({@code quick-study:a:b} is {@code quick-study}) */
    public static String idOf(String entry) {
        int c = entry == null ? -1 : entry.indexOf(':');
        return c < 0 ? entry : entry.substring(0, c);
    }

    public static boolean isFlaw(String id) {
        return SHORT_TEMPER.equals(id) || POOR_HAND.equals(id);
    }

    /** false for a pick whose system is not built yet (shown as unavailable, never takeable) */
    public static boolean available(String id) {
        return !POOR_HAND.equals(id); // desk.slips (administration slips) does not exist yet
    }

    /** the entry of Quick study that boosts {@code up} and costs {@code down} */
    public static String quickStudy(String up, String down) {
        return QUICK_STUDY + ":" + up + ":" + down;
    }

    /** @return the skill Quick study boosts (null for another entry) */
    public static String studyUp(String entry) {
        String[] p = entry == null ? new String[0] : entry.split(":");
        return p.length == 3 && QUICK_STUDY.equals(p[0]) ? p[1] : null;
    }

    public static String studyDown(String entry) {
        String[] p = entry == null ? new String[0] : entry.split(":");
        return p.length == 3 && QUICK_STUDY.equals(p[0]) ? p[2] : null;
    }

    public static String name(String id) {
        return LanguageModLoader.getValue(switch (id) {
        case QUICK_STUDY -> "rpg_quick_study";
        case OLD_PROS_EYE -> "rpg_old_pros_eye";
        case SILVER_TONGUE -> "rpg_silver_tongue";
        case PATRONS_FRIEND -> "rpg_patrons_friend";
        case BORN_LINGUIST -> "rpg_born_linguist";
        case THICK_SKIN -> "rpg_thick_skin";
        case SHORT_TEMPER -> "rpg_short_temper";
        default -> "rpg_poor_hand";
        });
    }

    public static String benefit(String entry) {
        String id = idOf(entry);
        if (QUICK_STUDY.equals(id) && studyUp(entry) != null) {
            return LanguageModLoader.format("rpg_quick_study_benefit", skillName(studyUp(entry)));
        }
        return LanguageModLoader.getValue(switch (id) {
        case QUICK_STUDY -> "rpg_quick_study_benefit";
        case OLD_PROS_EYE -> "rpg_old_pros_eye_benefit";
        case SILVER_TONGUE -> "rpg_silver_tongue_benefit";
        case PATRONS_FRIEND -> "rpg_patrons_friend_benefit";
        case BORN_LINGUIST -> "rpg_born_linguist_benefit";
        case THICK_SKIN -> "rpg_thick_skin_benefit";
        case SHORT_TEMPER -> "rpg_short_temper_benefit";
        default -> "rpg_poor_hand_benefit";
        });
    }

    public static String cost(String entry) {
        String id = idOf(entry);
        if (QUICK_STUDY.equals(id) && studyDown(entry) != null) {
            return LanguageModLoader.format("rpg_quick_study_cost", skillName(studyDown(entry)));
        }
        return LanguageModLoader.getValue(switch (id) {
        case QUICK_STUDY -> "rpg_quick_study_cost";
        case OLD_PROS_EYE -> "rpg_old_pros_eye_cost";
        case SILVER_TONGUE -> "rpg_silver_tongue_cost";
        case PATRONS_FRIEND -> "rpg_patrons_friend_cost";
        case BORN_LINGUIST -> "rpg_born_linguist_cost";
        case THICK_SKIN -> "rpg_thick_skin_cost";
        case SHORT_TEMPER -> "rpg_short_temper_cost";
        default -> "rpg_poor_hand_cost";
        });
    }

    public static String skillName(String skill) {
        return LanguageModLoader.getValue(switch (skill) {
        case CraftLearning.NEGOTIATING -> "rpg_skill_negotiating";
        case CraftLearning.ADMINISTRATION -> "rpg_skill_administration";
        case CraftLearning.PRESS -> "rpg_skill_press";
        default -> "rpg_skill_tactics";
        });
    }

    /** the why line of the last milestone, one sentence */
    public static String milestoneText(SaveGame game) {
        String cause = lastMilestone(game);
        return LanguageModLoader.getValue("title".equals(cause) ? "rpg_milestone_title"
                : "cup".equals(cause) ? "rpg_milestone_cup" : "rpg_milestone_seasons");
    }

    /** "Born linguist, Thick skin": the names of the entries */
    public static String names(List<String> entries) {
        List<String> out = new ArrayList<>();
        for (String e : entries) {
            out.add(name(idOf(e)));
        }
        return String.join(", ", out);
    }

    /** "Game aid: Born linguist" (the record, profile and save details), "" with none */
    public static String recordLine(List<String> entries) {
        return entries == null || entries.isEmpty() ? "" : LanguageModLoader.format("rpg_record", names(entries));
    }

    // ------------------------------------------------------------------------------------------------ what may be taken

    /** true when {@code level} offers picks at all: Custom only (Normal, Easy and Hard never do) */
    public static boolean offered(Difficulty level) {
        return level == Difficulty.CUSTOM;
    }

    /** how many plain picks the entries may hold: one, one more for a flaw, one more for each milestone earned */
    public static int plainAllowed(List<String> entries, int milestones) {
        boolean flaw = false;
        for (String e : entries) {
            flaw |= isFlaw(idOf(e));
        }
        return 1 + (flaw ? 1 : 0) + milestones;
    }

    public static int plainCount(List<String> entries) {
        int n = 0;
        for (String e : entries) {
            if (!isFlaw(idOf(e))) {
                n++;
            }
        }
        return n;
    }

    /** true when {@code id} may be added to the entries now (offered, available, new, and a free place for it) */
    public static boolean canTake(Difficulty level, List<String> entries, String id, int milestones) {
        if (!offered(level) || !ALL.contains(id) || !available(id)) {
            return false;
        }
        for (String e : entries) {
            if (idOf(e).equals(id)) {
                return false;
            }
        }
        if (isFlaw(id)) {
            return entries.stream().noneMatch(e -> isFlaw(idOf(e))); // one flaw pays for one second pick
        }
        return plainCount(entries) < plainAllowed(entries, milestones);
    }

    /** the entries a New Career may keep: only offered picks, each once, within the places (Normal and AI lists are empty) */
    public static List<String> valid(Difficulty level, List<String> entries, int milestones) {
        List<String> out = new ArrayList<>();
        if (!offered(level) || entries == null) {
            return out;
        }
        for (int pass = 0; pass < 2; pass++) { // flaws first, so the pick they pay for fits
            for (String e : entries) {
                if (isFlaw(idOf(e)) == (pass == 0) && canTake(level, out, idOf(e), milestones)) {
                    out.add(fixStudy(e));
                }
            }
        }
        return out;
    }

    private static String fixStudy(String entry) {
        if (!QUICK_STUDY.equals(idOf(entry))) {
            return entry;
        }
        String up = studyUp(entry);
        String down = studyDown(entry);
        boolean ok = up != null && down != null && !up.equals(down) && STUDY_SKILLS.contains(up)
                && STUDY_SKILLS.contains(down);
        return ok ? entry : quickStudy(STUDY_SKILLS.get(0), STUDY_SKILLS.get(2));
    }

    // ------------------------------------------------------------------------------------------------ the readers

    /** the career's pick entries, or none unless the level is Custom (Normal, Easy and Hard never apply one) */
    public static List<String> of(SaveGame game) {
        return game != null && offered(DifficultyOptions.level(game)) ? DifficultyOptions.rpgPicks(game)
                : new ArrayList<>();
    }

    /** true when the man has the pick (his craft carries the entries; an AI man never does) */
    public static boolean has(Person man, String id) {
        if (man == null || man.getCraft() == null || !man.getCraft().hasPicks()) {
            return false;
        }
        for (String e : man.getCraft().getPicks()) {
            if (idOf(e).equals(id)) {
                return true;
            }
        }
        return false;
    }

    /** how fast a man learns {@code skill}: Quick study +25% in one skill, -10% in another; 1 without it */
    public static double growthFactor(Person man, String skill) {
        if (man == null || man.getCraft() == null || !man.getCraft().hasPicks()) {
            return 1;
        }
        double f = 1;
        for (String e : man.getCraft().getPicks()) {
            if (skill.equals(studyUp(e))) {
                f *= STUDY_UP;
            }
            if (skill.equals(studyDown(e))) {
                f *= STUDY_DOWN;
            }
        }
        return f;
    }

    /** Thick skin: the learning rate factor of the player's own man (0.9) */
    public static double rateFactor(Person man) {
        return has(man, THICK_SKIN) ? THICK_RATE : 1;
    }

    /** Thick skin: days later the committee's warnings come */
    public static int warningDelay(Person man) {
        return has(man, THICK_SKIN) ? THICK_WARNING_DAYS : 0;
    }

    /** Patron's friend: confidence points the committee starts with */
    public static int committeeStart(Person man) {
        return has(man, PATRONS_FRIEND) ? PATRON_CONFIDENCE : 0;
    }

    /** Silver tongue: the chance a man adds to a contract acceptance */
    public static double acceptTerm(Person man) {
        return has(man, SILVER_TONGUE) ? SILVER_ACCEPT : 0;
    }

    /** Silver tongue: the relation every paper starts at with his club */
    public static int pressStart(Person man) {
        return has(man, SILVER_TONGUE) ? SILVER_PRESS : 0;
    }

    /** Short temper: the factor on every move of his dressing room */
    public static double swingFactor(Person man) {
        return has(man, SHORT_TEMPER) ? TEMPER : 1;
    }

    /** the judging of a man with the picks {@code entries} applied to {@code base} (Old pro's eye, Born linguist's cost) */
    public static StaffJudgement judging(StaffJudgement base, List<String> entries) {
        if (base == null || entries == null) {
            return base;
        }
        int physical = base.getPhysical();
        int technical = base.getTechnical();
        int mental = base.getMental();
        boolean changed = false;
        for (String e : entries) {
            if (OLD_PROS_EYE.equals(idOf(e))) {
                technical += EYE_UP;
                mental += EYE_UP;
                changed = true;
            } else if (BORN_LINGUIST.equals(idOf(e))) {
                physical += LINGUIST_PHYSICAL;
                changed = true;
            }
        }
        return !changed ? base : new StaffJudgement(clamp(physical), clamp(technical), clamp(mental), base.getKeeper(),
                base.getBias(), base.getNetwork());
    }

    /** the judging a man is made with: his picks applied (the base for a man with none) */
    public static StaffJudgement judging(Person man, StaffJudgement base) {
        return man == null || man.getCraft() == null || !man.getCraft().hasPicks() ? base
                : judging(base, man.getCraft().getPicks());
    }

    private static int clamp(int x) {
        return Math.max(StaffJudgement.MIN, Math.min(StaffJudgement.MAX, x));
    }

    // ------------------------------------------------------------------------------------------------ the writers

    /**
     * Writes the picks of a new career: the world key (the record) and the owner's craft, with their start costs
     * (administration, fame, language rate). Anything but Custom writes nothing. The judging changes are read by
     * {@link #judging(Person, StaffJudgement)} when his judgement is made, or applied here when he already has one.
     */
    public static void applyAtStart(SaveGame game, List<String> chosen) {
        if (game == null) {
            return;
        }
        List<String> picks = valid(DifficultyOptions.level(game), chosen, 0);
        DifficultyOptions.recordRpgPicks(game, picks);
        Person owner = game.getOwner();
        if (picks.isEmpty() || owner == null) {
            return;
        }
        owner.craft().getPicks().clear();
        if (owner.getJudgement() != null) {
            owner.setJudgement(judging(owner.getJudgement(), picks));
        }
        for (String e : picks) {
            applyOne(owner, e);
        }
    }

    /** the start effects of one pick on the owner (his judging is made separately) */
    private static void applyOne(Person owner, String entry) {
        SecretaryCraft craft = owner.craft();
        craft.getPicks().add(entry);
        switch (idOf(entry)) {
        case OLD_PROS_EYE -> craft.setAdministration(Math.max(StaffJudgement.MIN, craft.getAdministration() + EYE_ADMIN));
        case PATRONS_FRIEND -> owner.setReputation(Math.max(0, (owner.getReputation() == null ? 50 : owner.getReputation()) + PATRON_FAME));
        case BORN_LINGUIST -> craft.setLanguageRate(LINGUIST);
        default -> {
        }
        }
    }

    // ------------------------------------------------------------------------------------------------ milestones

    /** milestone picks earned so far (Custom only; 0 for every other level and every older save) */
    public static int milestonesEarned(SaveGame game) {
        if (game == null || !offered(DifficultyOptions.level(game))) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(game.getWorld().getOrDefault(MILESTONES, "0")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** milestone picks taken (plain picks beyond the New Career places) */
    public static int milestonesTaken(SaveGame game) {
        List<String> picks = of(game);
        boolean flaw = picks.stream().anyMatch(e -> isFlaw(idOf(e)));
        return Math.max(0, plainCount(picks) - (flaw ? 2 : 1));
    }

    /** milestone picks waiting to be taken */
    public static int pending(SaveGame game) {
        return Math.max(0, milestonesEarned(game) - milestonesTaken(game));
    }

    /** a milestone reached ({@code title}, {@code cup}, {@code seasons}): a Custom career earns one more pick, others nothing */
    public static boolean milestone(SaveGame game, String why) {
        if (game == null || !offered(DifficultyOptions.level(game))) {
            return false;
        }
        game.getWorld().put(MILESTONES, Integer.toString(milestonesEarned(game) + 1));
        game.getWorld().put(MILESTONE_WHY, why);
        return true;
    }

    /** the cause of the last milestone, or null */
    public static String lastMilestone(SaveGame game) {
        return game == null ? null : game.getWorld().get(MILESTONE_WHY);
    }

    /** true when {@code seasonsServed} is a fifth season */
    public static boolean fifthSeason(int seasonsServed) {
        return seasonsServed > 0 && seasonsServed % SEASONS_PER_MILESTONE == 0;
    }

    /**
     * Takes a milestone pick: refused (false) off Custom, with none waiting, for a flaw or for a pick that cannot be
     * taken. The pick is fixed from then on, like the first ones.
     */
    public static boolean takeMilestone(SaveGame game, String entry) {
        if (game == null || pending(game) <= 0) {
            return false;
        }
        List<String> picks = DifficultyOptions.rpgPicks(game);
        String id = idOf(entry);
        if (isFlaw(id) || !canTake(DifficultyOptions.level(game), picks, id, milestonesEarned(game))) {
            return false;
        }
        String e = fixStudy(entry);
        picks.add(e);
        DifficultyOptions.recordRpgPicks(game, picks);
        Person owner = game.getOwner();
        if (owner != null) {
            owner.setJudgement(judging(owner.getJudgement(), List.of(e)));
            applyOne(owner, e);
        }
        return true;
    }
}
