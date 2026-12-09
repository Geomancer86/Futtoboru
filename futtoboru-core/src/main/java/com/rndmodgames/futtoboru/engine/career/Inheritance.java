package com.rndmodgames.futtoboru.engine.career;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.data.language.LanguageSkill;
import com.rndmodgames.futtoboru.engine.jobs.FameLog;
import com.rndmodgames.futtoboru.engine.jobs.SecretaryFame;

/**
 * SUCC-02 (D83, docs/design/SUCCESSION_V2.md 4 and 11 Q-2/Q-3): what a successor takes from the man he follows, by his
 * kind (heir, protégé, ex-player, local, stranger). One pure, draw-free function for the player and AI clubs alike (D31):
 * <ul>
 * <li>skills: {@code kept = own + floor(share x max(0, old - own))}, the share per kind and skill from
 * {@code succession.json} ({@code keep-share}); the part of a point ({@code progress}, the XP) passes in the same share;</li>
 * <li>the points lost go to a relearn pool, grown back at the kind's {@code relearn-rate} (x2 heir and protégé) by
 * {@link CraftLearning#grow}; a kind with rate 0 has no pool;</li>
 * <li>tactics: his style familiarity passes at the tactics share; the scouting network keeps the share of the old man's
 * regions he did not know (in the old man's order); the dressing room ({@code dressing-room}) at its share;</li>
 * <li>languages: per person (4.3), never a share;</li>
 * <li>legacy (4.4): a score from the old man's record (fame about 50, honours, seasons, how it ended), split into fame,
 * committee trust and fan standing by kind; a stained name passes as a negative legacy.</li>
 * </ul>
 * {@link #preview} says exactly what each skill and its XP keeps and loses (SUCC-04's cards), and in levels and XP
 * kept, lost and to relearn ({@link Preview#levels}, SUCC-17);
 * {@link #apply} does the same and writes it onto the successor. No country or year in code (D80): the caller passes them.
 */
public final class Inheritance {

    public static final String HEIR = "heir";
    public static final String PROTEGE = "protege";
    public static final String EX_PLAYER = "ex-player";
    public static final String LOCAL = "local";
    public static final String STRANGER = "stranger";
    public static final List<String> KINDS = List.of(HEIR, PROTEGE, EX_PLAYER, LOCAL, STRANGER);

    /** the share keys of succession.json beside the desk skills */
    static final String JUDGING = "judging";
    static final String DRESSING_ROOM = "dressing-room";
    static final String SCOUTING = "scouting-network";
    /** a style familiarity's skill id in the preview: {@code style:<key>} */
    public static final String STYLE_PREFIX = "style:";
    /** progress never reaches a whole point by inheritance */
    static final double PROGRESS_CAP = 0.99;

    /**
     * The rule context: where and when (the rows that hold), and the old man's record for the legacy and languages.
     *
     * @param country      the club's country id ({@code CountryContext}), or null for the rows of every country
     * @param year         the season year
     * @param end          how the old man went: {@code retired}, {@code died}, {@code dismissed}, {@code jobless},
     *                     {@code scandal} ({@code legacy-score} key {@code end.<end>})
     * @param seasons      seasons he served at the club
     * @param honours      honours he won at the club
     * @param clubLanguage the club's language id (the protégé's club-language step), may be null
     * @param yearsBeside  years the successor spent beside him (a protégé's years on the staff)
     * @param fanPoints    SUCC-08: the old man's fan standing points at the club ({@link ManagerStanding})
     * @param playerPoints SUCC-08: the successor's own playing standing points at the club (an ex-player's carry-over)
     * @param legacyPercent SUCC-04: the share of the legacy (fame, committee trust, fans) that passes: 100, or less for
     *        an early hand-over (SUCC-07)
     * @param trustBonus SUCC-06: committee trust points the man brings of his own, after the percent (a boyhood in the
     *        club; negative for a young heir, Q-6)
     * @param fansBonus SUCC-06: the same in fan standing points
     */
    public record Rules(String country, int year, String end, int seasons, int honours, String clubLanguage,
            int yearsBeside, double fanPoints, double playerPoints, int legacyPercent, int trustBonus, int fansBonus) {

        public Rules(String country, int year, String end, int seasons, int honours, String clubLanguage,
                int yearsBeside, double fanPoints, double playerPoints, int legacyPercent) {
            this(country, year, end, seasons, honours, clubLanguage, yearsBeside, fanPoints, playerPoints,
                    legacyPercent, 0, 0);
        }

        public Rules(String country, int year, String end, int seasons, int honours, String clubLanguage,
                int yearsBeside, double fanPoints, double playerPoints) {
            this(country, year, end, seasons, honours, clubLanguage, yearsBeside, fanPoints, playerPoints, 100);
        }

        public Rules(String country, int year, String end, int seasons, int honours, String clubLanguage,
                int yearsBeside) {
            this(country, year, end, seasons, honours, clubLanguage, yearsBeside, 0, 0);
        }

        /** @return these rules with {@code percent} of the legacy passing */
        public Rules withLegacyPercent(int percent) {
            return new Rules(country, year, end, seasons, honours, clubLanguage, yearsBeside, fanPoints, playerPoints,
                    percent, trustBonus, fansBonus);
        }

        /** @return these rules with the man's own trust and fan points added after the legacy share (SUCC-06) */
        public Rules withBonus(int trust, int fans) {
            return new Rules(country, year, end, seasons, honours, clubLanguage, yearsBeside, fanPoints, playerPoints,
                    legacyPercent, trust, fans);
        }
    }

    /** What one skill passes: the old man's value, the successor's own, the share and what is kept, lost and pooled. */
    public record SkillPass(String skill, double old, double own, double share, double kept, double lost, double pool,
            double oldProgress, double ownProgress, double keptProgress, double lostProgress) {
    }

    /** The whole hand-over: per skill, the network, the languages and the legacy. {@link #apply} returns the same. */
    public record Preview(String kind, Map<String, SkillPass> skills, double relearnRate, List<String> networkKept,
            List<String> networkLost, List<LanguageSkill> languages, String homeLanguage, double legacyScore, int fame,
            int committeeTrust, int fans, Map<String, CareerLevels.LevelPass> levels) {

        public SkillPass skill(String id) {
            return skills.get(id);
        }

        /** SUCC-17: the levels and XP one craft skill keeps, loses and pools */
        public CareerLevels.LevelPass level(String id) {
            return levels.get(id);
        }
    }

    private Inheritance() {
    }

    /** @return true for one of the five {@link #KINDS} */
    public static boolean isKind(String kind) {
        return kind != null && KINDS.contains(kind);
    }

    /** @return exactly what {@link #apply} would do, without touching either man */
    public static Preview preview(Person old, Person man, String kind, Rules rules) {
        String c = rules.country();
        int y = rules.year();
        Map<String, SkillPass> skills = new LinkedHashMap<>();
        double rate = SuccessionRules.relearnRate(kind, c, y);
        boolean pool = rate > 0;
        SecretaryCraft oc = old != null ? old.getCraft() : null;
        SecretaryCraft mc = man.getCraft();

        // the eight craft skills: four judging groups and the desk
        for (String skill : CraftLearning.SKILLS) {
            String key = StaffJudgement.GROUPS.contains(skill) ? JUDGING : skill;
            double share = SuccessionRules.keepShare(kind, key, c, y);
            int own = level(man, skill);
            int was = old != null && hasLevel(old, skill) ? level(old, skill) : own;
            int gap = Math.max(0, was - own);
            int gain = (int) Math.floor(share * gap + 1e-9);
            int lost = gap - gain;
            double op = oc != null ? oc.getProgress().getOrDefault(skill, 0.0) : 0;
            double mp = mc != null ? mc.getProgress().getOrDefault(skill, 0.0) : 0;
            double kp = Math.min(PROGRESS_CAP, mp + share * op);
            skills.put(skill, new SkillPass(skill, was, own, share, own + gain, lost, pool ? lost : 0, op, mp, kp,
                    op * (1 - share)));
        }

        // the dressing room (-100..100): only a better standing passes, at its share
        double drShare = SuccessionRules.keepShare(kind, DRESSING_ROOM, c, y);
        double drOwn = man.getDressingRoom();
        double drOld = old != null ? old.getDressingRoom() : drOwn;
        double drGap = Math.max(0, drOld - drOwn);
        skills.put(DRESSING_ROOM, new SkillPass(DRESSING_ROOM, drOld, drOwn, drShare, drOwn + drShare * drGap,
                drGap * (1 - drShare), 0, 0, 0, 0, 0));

        // style familiarity (0..100) at the tactics share
        double tShare = SuccessionRules.keepShare(kind, CraftLearning.TACTICS, c, y);
        Map<String, Double> oldStyles = oc != null && oc.hasStyles() ? oc.getStyles() : Map.of();
        Map<String, Double> ownStyles = mc != null && mc.hasStyles() ? mc.getStyles() : Map.of();
        for (String style : new java.util.TreeSet<>(oldStyles.keySet())) {
            double own = ownStyles.getOrDefault(style, 0.0);
            double gap = Math.max(0, oldStyles.get(style) - own);
            skills.put(STYLE_PREFIX + style, new SkillPass(STYLE_PREFIX + style, oldStyles.get(style), own, tShare,
                    own + tShare * gap, gap * (1 - tShare), 0, 0, 0, 0, 0));
        }

        // the scouting network: the share of the regions he did not know, the old man's first ones first
        List<String> kept = new ArrayList<>();
        List<String> lostRegions = new ArrayList<>();
        if (old != null && old.getJudgement() != null) {
            List<String> mine = man.getJudgement() != null ? man.getJudgement().getNetwork() : List.of();
            List<String> fresh = new ArrayList<>();
            for (String r : old.getJudgement().getNetwork()) {
                if (!mine.contains(r)) {
                    fresh.add(r);
                }
            }
            int n = (int) Math.floor(SuccessionRules.keepShare(kind, SCOUTING, c, y) * fresh.size() + 1e-9);
            kept.addAll(fresh.subList(0, n));
            lostRegions.addAll(fresh.subList(n, fresh.size()));
        }

        // languages, per person
        List<LanguageSkill> langs = new ArrayList<>();
        for (LanguageSkill s : man.getLanguages()) {
            langs.add(new LanguageSkill(s.getLanguage(), s.getSpeak(), s.getUnderstand(), s.getReadWrite()));
        }
        String home = man.getHomeLanguage();
        if (HEIR.equals(kind) && old != null) {
            int min = (int) SuccessionRules.language("heir.min-level", c, y);
            int step = (int) SuccessionRules.language("heir.step", c, y);
            for (LanguageSkill s : old.getLanguages()) {
                if (Math.max(s.getSpeak(), s.getUnderstand()) >= min) {
                    merge(langs, new LanguageSkill(s.getLanguage(), s.getSpeak() - step, s.getUnderstand() - step,
                            s.getReadWrite() - step));
                }
            }
            if (home == null) {
                home = old.getHomeLanguage();
            }
        } else if (PROTEGE.equals(kind) && rules.clubLanguage() != null
                && rules.yearsBeside() >= SuccessionRules.language("protege.club-years", c, y)) {
            int step = (int) SuccessionRules.language("protege.club-step", c, y);
            LanguageSkill had = find(langs, rules.clubLanguage());
            LanguageSkill up = had == null ? new LanguageSkill(rules.clubLanguage(), step, step, step)
                    : new LanguageSkill(had.getLanguage(), had.getSpeak() + step, had.getUnderstand() + step,
                            had.getReadWrite() + step);
            langs.remove(had);
            langs.add(up);
        }

        // the legacy score and its split; negative passes as negative
        double score = 0;
        if (old != null) {
            score = (old.getReputation() - 50) * SuccessionRules.legacyScore("fame-point", c, y)
                    + rules.honours() * SuccessionRules.legacyScore("honour", c, y)
                    + rules.seasons() * SuccessionRules.legacyScore("season", c, y)
                    + (rules.end() != null ? SuccessionRules.legacyScore("end." + rules.end(), c, y) : 0);
        }
        int fame = part(score, kind, "fame", c, y);
        int trust = part(score, kind, "committee", c, y);
        int fans = part(score, kind, "fans", c, y) + ManagerStanding.legacyFans(kind, rules);
        if (rules.legacyPercent() != 100) {
            // SUCC-04: an early hand-over (SUCC-07) pays a share of the whole legacy, whatever the kind
            fame = fame * rules.legacyPercent() / 100;
            trust = trust * rules.legacyPercent() / 100;
            fans = fans * rules.legacyPercent() / 100;
        }
        trust += rules.trustBonus(); // SUCC-06: his own: a boyhood in the club, or a young heir's doubts
        fans += rules.fansBonus();
        // SUCC-17: the same hand-over in levels and XP, per craft skill
        Map<String, CareerLevels.LevelPass> levels = new LinkedHashMap<>();
        for (String skill : CraftLearning.SKILLS) {
            levels.put(skill, CareerLevels.pass(skills.get(skill)));
        }
        return new Preview(kind, skills, pool ? rate : 0, kept, lostRegions, langs, home, score, fame, trust, fans,
                levels);
    }

    /**
     * Hands over from {@code old} to {@code man}: writes the kept skills, XP, pool, network, styles, dressing room,
     * languages and legacy onto the successor. The old man is not touched.
     *
     * @return what was done (equal to {@link #preview} before the call)
     */
    public static Preview apply(Person old, Person man, String kind, Rules rules) {
        Preview p = preview(old, man, kind, rules);
        SecretaryCraft mc = man.craft();
        for (String skill : CraftLearning.SKILLS) {
            SkillPass s = p.skill(skill);
            boolean judging = StaffJudgement.GROUPS.contains(skill);
            if (judging && man.getJudgement() == null) {
                if (s.kept() <= s.own() && s.keptProgress() <= 0 && s.pool() <= 0) {
                    continue; // nothing passes to a man who judges no one
                }
                man.setJudgement(blankJudgement());
            }
            CraftLearning.setLevel(man, skill, (int) s.kept());
            if (s.keptProgress() > 0) {
                mc.getProgress().put(skill, s.keptProgress());
            }
            if (s.pool() > 0) {
                mc.getRelearn().put(skill, s.pool());
            }
        }
        if (p.relearnRate() > 0 && !mc.getRelearn().isEmpty()) {
            mc.setRelearnRate(p.relearnRate());
        }
        SkillPass dr = p.skill(DRESSING_ROOM);
        if (dr.kept() != dr.own()) {
            man.setDressingRoom(dr.kept());
        }
        for (SkillPass s : p.skills().values()) {
            if (s.skill().startsWith(STYLE_PREFIX) && s.kept() > 0) {
                mc.getStyles().put(s.skill().substring(STYLE_PREFIX.length()), s.kept());
            }
        }
        if (!p.networkKept().isEmpty()) {
            if (man.getJudgement() == null) {
                man.setJudgement(blankJudgement());
            }
            man.getJudgement().getNetwork().addAll(p.networkKept());
        }
        man.setLanguages(new ArrayList<>(p.languages()));
        if (p.homeLanguage() != null) {
            man.setHomeLanguage(p.homeLanguage());
        }
        if (p.fame() != 0) {
            int made = SecretaryFame.move(man, p.fame());
            FameLog.add(man, rules.year(), made, List.of(LEGACY_WHY));
        }
        man.setLegacyTrust(p.committeeTrust());
        man.setLegacyFans(p.fans());
        return p;
    }

    /** the fame log's why key for an inherited name ({@code fame_why_predecessor}) */
    public static final String LEGACY_WHY = "predecessor";

    private static StaffJudgement blankJudgement() {
        return new StaffJudgement(StaffJudgement.MIN, StaffJudgement.MIN, StaffJudgement.MIN, StaffJudgement.MIN, null,
                List.of());
    }

    private static int part(double score, String kind, String part, String c, int y) {
        return (int) Math.round(score * SuccessionRules.legacySplit(kind, part, c, y)
                + SuccessionRules.legacyFlat(kind, part, c, y));
    }

    private static boolean hasLevel(Person p, String skill) {
        return CraftLearning.level(p, skill) >= 0;
    }

    private static int level(Person p, String skill) {
        int l = CraftLearning.level(p, skill);
        return l >= 0 ? l : StaffJudgement.MIN;
    }

    private static LanguageSkill find(List<LanguageSkill> langs, String id) {
        for (LanguageSkill s : langs) {
            if (id.equals(s.getLanguage())) {
                return s;
            }
        }
        return null;
    }

    /** keeps the better of each level */
    private static void merge(List<LanguageSkill> langs, LanguageSkill in) {
        LanguageSkill had = find(langs, in.getLanguage());
        if (had == null) {
            langs.add(in);
            return;
        }
        langs.set(langs.indexOf(had), new LanguageSkill(had.getLanguage(), Math.max(had.getSpeak(), in.getSpeak()),
                Math.max(had.getUnderstand(), in.getUnderstand()), Math.max(had.getReadWrite(), in.getReadWrite())));
    }

    /** @return the pools per skill a preview leaves (for tests and cards) */
    public static Map<String, Double> pools(Preview p) {
        Map<String, Double> out = new TreeMap<>();
        for (SkillPass s : p.skills().values()) {
            if (s.pool() > 0) {
                out.put(s.skill(), s.pool());
            }
        }
        return out;
    }
}
