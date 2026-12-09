package com.rndmodgames.futtoboru.engine.career;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-17 (D83 Q-11, docs/design/SUCCESSION_V2.md 11): visible XP and levels for the player's own man. A pure view of
 * what {@link CraftLearning} already keeps; nothing is stored and nothing is drawn, so no seeded digest moves:
 * <ul>
 * <li>a skill's <b>level</b> follows its points (3..23) by the curve in {@code succession.json} (group
 * {@code xp-level}, key {@code n}: the points at which level n starts; placeholders, D30);</li>
 * <li>its <b>XP</b> is {@code (points - 3 + progress) x per-point} (group {@code xp}, key {@code per-point}), so the
 * part of a point CraftLearning's growth has earned shows as progress toward the next level;</li>
 * <li>the <b>manager XP</b> is the sum over the skills he has (the four judging groups only with a judgement);</li>
 * <li>a <b>level-up</b> (a point that crosses a threshold in {@link CraftLearning#weekly}) gives the player's man one
 * short inbox line; AI men level silently by the same numbers (D31: same model, no letters on an AI desk).</li>
 * </ul>
 * The curve is not dated: the latest rows hold. Words + stars stay the form for judging other people (D46).
 */
public final class CareerLevels {

    /** the inbox kind of a level-up line */
    public static final String MSG_LEVEL_UP = "CAREER_LEVEL_UP";

    static final String GROUP_LEVEL = "xp-level";
    static final String GROUP_XP = "xp";
    /** the curve is not dated: ask for the rows that hold last */
    private static final int LATEST = Integer.MAX_VALUE;
    /** fallback when no rows load: a level every two points, 100 XP a point */
    private static final double DEFAULT_PER_POINT = 100;

    private static final DatedRules TABLE = SuccessionRules.table();
    private static volatile int[] curve;

    /**
     * One skill's level and XP.
     *
     * @param skill      the skill id ({@link CraftLearning#SKILLS})
     * @param points     his points (3..23)
     * @param level      his level (1..{@link #maxLevel()})
     * @param xp         his XP in the skill
     * @param levelXp    the XP at which his level started
     * @param nextXp     the XP at which the next level starts, or -1 at the top level
     */
    public record SkillLevel(String skill, int points, int level, int xp, int levelXp, int nextXp) {

        /** @return true at the top level (nothing more to earn) */
        public boolean top() {
            return nextXp < 0;
        }

        /** @return XP earned into the running level */
        public int into() {
            return xp - levelXp;
        }

        /** @return XP still wanted for the next level (0 at the top) */
        public int toNext() {
            return top() ? 0 : nextXp - xp;
        }

        /** @return the bar's fill toward the next level, 0..1 (1 at the top) */
        public double fraction() {
            return top() ? 1 : Math.max(0, Math.min(1, (xp - levelXp) / (double) (nextXp - levelXp)));
        }
    }

    /** One level crossed: the skill, the level he left and the one he reached. */
    public record LevelUp(String skill, int from, int to) {
    }

    /**
     * What a succession does to one skill's level and XP (SUCC-04's cards).
     *
     * @param oldLevel  the old man's level
     * @param keptLevel the successor's level after the hand-over
     * @param ownLevel  the successor's own level before it
     * @param oldXp     the old man's XP
     * @param keptXp    the successor's XP after it
     * @param lostXp    the old man's XP the successor does not have after it (0 when he already had more)
     * @param relearnXp the part of the lost XP that sits in the relearn pool (grown back faster)
     */
    public record LevelPass(String skill, int oldLevel, int ownLevel, int keptLevel, int oldXp, int keptXp, int lostXp,
            int relearnXp) {

        /** @return the old man's levels the successor does not reach */
        public int levelsLost() {
            return Math.max(0, oldLevel - keptLevel);
        }

        /** @return the XP lost for good (not in the relearn pool) */
        public int goneXp() {
            return Math.max(0, lostXp - relearnXp);
        }
    }

    private CareerLevels() {
    }

    // ------------------------------------------------------------------------------------------------ the curve

    /** @return the points at which each level starts, index 0 = level 1 */
    static int[] curve() {
        int[] c = curve;
        if (c == null) {
            List<Integer> starts = new ArrayList<>();
            for (int n = 1; TABLE.has(GROUP_LEVEL, "" + n, null, LATEST); n++) {
                starts.add((int) TABLE.value(GROUP_LEVEL, "" + n, null, LATEST, 0));
            }
            if (starts.isEmpty()) {
                for (int p = StaffJudgement.MIN; p <= StaffJudgement.MAX; p += 2) {
                    starts.add(p);
                }
            }
            c = starts.stream().mapToInt(Integer::intValue).toArray();
            curve = c;
        }
        return c;
    }

    /** @return XP a whole skill point is worth */
    public static double perPoint() {
        return TABLE.value(GROUP_XP, "per-point", null, LATEST, DEFAULT_PER_POINT);
    }

    /** @return the highest level */
    public static int maxLevel() {
        return curve().length;
    }

    /** @return the level a number of skill points gives (1..{@link #maxLevel()}) */
    public static int levelOf(int points) {
        int[] c = curve();
        int level = 1;
        for (int i = 0; i < c.length; i++) {
            if (points >= c[i]) {
                level = i + 1;
            }
        }
        return level;
    }

    /** @return the XP of points and the part of the next point ({@code progress}, 0..1; none at the top) */
    public static int xpOf(int points, double progress) {
        int p = Math.max(StaffJudgement.MIN, Math.min(StaffJudgement.MAX, points));
        double part = p >= StaffJudgement.MAX ? 0 : Math.max(0, Math.min(Inheritance.PROGRESS_CAP, progress));
        return (int) Math.floor((p - StaffJudgement.MIN + part) * perPoint() + 1e-9);
    }

    /** @return the level and XP of points and progress */
    public static SkillLevel of(String skill, int points, double progress) {
        int level = levelOf(points);
        int[] c = curve();
        int levelXp = xpOf(c[level - 1], 0);
        int nextXp = level < c.length ? xpOf(c[level], 0) : -1;
        return new SkillLevel(skill, points, level, xpOf(points, progress), levelXp, nextXp);
    }

    // ------------------------------------------------------------------------------------------------ a man

    /** @return one skill of a man, or null when he has no judgement for a judging skill */
    public static SkillLevel of(Person man, String skill) {
        int points = CraftLearning.level(man, skill);
        if (points < 0) {
            return null;
        }
        SecretaryCraft c = man.getCraft();
        double progress = c != null ? c.getProgress().getOrDefault(skill, 0.0) : 0;
        return of(skill, points, progress);
    }

    /** @return every skill he has, in {@link CraftLearning#SKILLS} order */
    public static Map<String, SkillLevel> levels(Person man) {
        Map<String, SkillLevel> out = new LinkedHashMap<>();
        if (man == null) {
            return out;
        }
        for (String skill : CraftLearning.SKILLS) {
            SkillLevel s = of(man, skill);
            if (s != null) {
                out.put(skill, s);
            }
        }
        return out;
    }

    /** @return the manager XP: the sum of his skills' XP */
    public static int managerXp(Person man) {
        int total = 0;
        for (SkillLevel s : levels(man).values()) {
            total += s.xp();
        }
        return total;
    }

    // ------------------------------------------------------------------------------------------------ level-ups

    /** @return a man's levels per skill (the snapshot before growth) */
    static Map<String, Integer> snapshot(Person man) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (SkillLevel s : levels(man).values()) {
            out.put(s.skill(), s.level());
        }
        return out;
    }

    /** @return the levels crossed since the snapshot */
    static List<LevelUp> since(Map<String, Integer> before, Person man) {
        List<LevelUp> ups = new ArrayList<>();
        for (SkillLevel s : levels(man).values()) {
            Integer was = before.get(s.skill());
            if (was != null && s.level() > was) {
                ups.add(new LevelUp(s.skill(), was, s.level()));
            }
        }
        return ups;
    }

    /** one short inbox line per level crossed, the player's own man only */
    static void announce(SaveGame game, Person man, List<LevelUp> ups, MessageManager messages) {
        if (game == null || man == null || man != game.getOwner() || messages == null) {
            return;
        }
        for (LevelUp up : ups) {
            SkillLevel s = of(man, up.skill());
            String skill = LanguageModLoader.getValue(CraftLearning.skillKey(up.skill()));
            Message m = new Message();
            m.setCategory(MessageCategory.SYSTEM);
            m.setMessageType(MSG_LEVEL_UP);
            m.setPriority(MessagePriority.LOW);
            m.setTitle(LanguageModLoader.format("level_up_title", skill, "" + up.to()));
            m.setPlainTextMessage(s != null && !s.top()
                    ? LanguageModLoader.format("level_up_text", skill, "" + up.to(), "" + s.toNext(), "" + (up.to() + 1))
                    : LanguageModLoader.format("level_up_text_top", skill, "" + up.to()));
            m.setRemitent(null);
            m.setIsRead(false);
            m.setIsDeleted(false);
            messages.deliverMessage(m);
        }
    }

    // ------------------------------------------------------------------------------------------------ succession

    /** @return the levels and XP a hand-over keeps, loses and pools for one craft skill */
    static LevelPass pass(Inheritance.SkillPass s) {
        int oldXp = xpOf((int) s.old(), s.oldProgress());
        int keptXp = xpOf((int) s.kept(), s.keptProgress());
        int lostXp = Math.max(0, oldXp - keptXp);
        int relearnXp = Math.min(lostXp, (int) Math.floor(s.pool() * perPoint() + 1e-9));
        return new LevelPass(s.skill(), levelOf((int) s.old()), levelOf((int) s.own()), levelOf((int) s.kept()), oldXp,
                keptXp, lostXp, relearnXp);
    }
}
