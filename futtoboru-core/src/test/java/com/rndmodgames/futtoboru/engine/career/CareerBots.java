package com.rndmodgames.futtoboru.engine.career;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.system.newgame.Difficulty;

/**
 * CAL-CAREER: headless career-pattern bots. They drive {@link CraftLearning} through its deed and growth entry points
 * ({@code note}, {@code grow}, {@code aiSeason}, {@code forget}) and {@link StaffSchool#effects}, one week at a time, so
 * ten seasons run in milliseconds. The letters of a week are the game's supply (the same for every pattern); a pattern
 * decides how it answers them. Everything is Normal, draw-free and deterministic.
 */
final class CareerBots {

    static final LocalDate START = LocalDate.of(1889, 7, 1).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    static final Map<String, Double> ADMIN = Map.of(CraftLearning.ADMINISTRATION, 1.0);
    static final Map<String, Double> NEG = Map.of(CraftLearning.NEGOTIATING, 1.0);
    static final Map<String, Double> THIRDS = Map.of(CraftLearning.PHYSICAL, 1 / 3.0, CraftLearning.TECHNICAL, 1 / 3.0,
            CraftLearning.MENTAL, 1 / 3.0);
    static final List<String> SKILLS = CraftLearning.SKILLS;

    enum Kind { HONEST, DESK_PRESET, FARM, FLOOD, AI }

    /** one pattern: how it answers, with which mentors; {@code standing} is the AI club's (CAL-CAREER2) */
    record Pattern(String name, Kind kind, List<StaffSchool.Mentor> mentors, String standing) {
        Pattern(String name, Kind kind, List<StaffSchool.Mentor> mentors) {
            this(name, kind, mentors, "middling");
        }
    }

    /** a village club: a trainer and captain no better than a clerk, so nobody teaches him */
    static List<StaffSchool.Mentor> villageStaff() {
        return List.of(new StaffSchool.Mentor("trainer", "Mr Pratt", StaffSchool.TRAINER, j(6, 6, 6, 6), null, 0),
                new StaffSchool.Mentor("c1", "Mr Ash", StaffSchool.COMMITTEE, j(6, 6, 7, 6), CommitteeMember.MEMBER, 0));
    }

    /** the result: season-end levels per skill, plus counters the rule checks read */
    static final class Run {
        final String name;
        final List<Map<String, Integer>> seasonEnd = new ArrayList<>();
        /** practice the repeat tricks managed to add (must be 0: rules 3 and 7) */
        double trickPractice;
        /** the largest gain of any skill in one season (rule 4) */
        int maxSeasonGain;
        Person man;

        Run(String name) {
            this.name = name;
        }

        int level(int season, String skill) {
            return seasonEnd.get(season).get(skill);
        }
    }

    private CareerBots() {
    }

    static Person clerk() {
        Person p = new Person();
        p.setName("Tom");
        p.setLastname("Watson");
        p.setBirthDate(LocalDateTime.of(1859, 3, 1, 0, 0));
        p.setJudgement(new StaffJudgement(6, 6, 6, 6, StaffJudgement.BIAS_LOCAL, List.of()));
        return p;
    }

    private static StaffJudgement j(int physical, int technical, int mental, int keeper) {
        return new StaffJudgement(physical, technical, mental, keeper, StaffJudgement.BIAS_LOCAL, List.of());
    }

    /** a middling club: a trainer and a captain a little above a clerk, two ordinary committee men */
    static List<StaffSchool.Mentor> middlingStaff() {
        return List.of(new StaffSchool.Mentor("trainer", "Mr Pratt", StaffSchool.TRAINER, j(10, 9, 9, 10), null, 0),
                new StaffSchool.Mentor("captain", "Jack", StaffSchool.CAPTAIN, j(9, 10, 10, 9), null, 0),
                new StaffSchool.Mentor("c1", "Mr Ash", StaffSchool.COMMITTEE, j(9, 9, 10, 9), CommitteeMember.MEMBER, 0),
                new StaffSchool.Mentor("c2", "Mr Birch", StaffSchool.COMMITTEE, j(9, 9, 9, 9), CommitteeMember.TREASURER, 0));
    }

    /** a leading club with strong staff: good men and a friendly paper */
    static List<StaffSchool.Mentor> strongStaff() {
        return List.of(new StaffSchool.Mentor("trainer", "Mr Pratt", StaffSchool.TRAINER, j(18, 14, 14, 17), null, 0),
                new StaffSchool.Mentor("captain", "Jack", StaffSchool.CAPTAIN, j(14, 17, 17, 12), null, 0),
                new StaffSchool.Mentor("c1", "Mr Ash", StaffSchool.COMMITTEE, j(9, 9, 16, 9), CommitteeMember.PRESIDENT, 0),
                new StaffSchool.Mentor("c2", "Mr Birch", StaffSchool.COMMITTEE, j(9, 9, 15, 9), CommitteeMember.TREASURER, 0),
                new StaffSchool.Mentor("paper:gazette", "Gazette", StaffSchool.PAPER, null, null, 80));
    }

    static Run run(Pattern pattern, int seasons) {
        Run run = new Run(pattern.name());
        Person man = clerk();
        run.man = man;
        CraftRates rates = CraftRates.of(Difficulty.NORMAL, null);
        double cap = StaffSchool.cap(Difficulty.NORMAL, null);
        Map<String, String> since = new TreeMap<>();
        for (StaffSchool.Mentor m : pattern.mentors()) {
            since.put(m.key(), START.toString());
        }
        Map<String, Integer> startOfSeason = levels(man);
        int season = CraftLearning.seasonOf(START);
        int counter = 0;
        int last = seasons * 52;
        for (int week = 0; week <= last; week++) {
            LocalDate monday = START.plusWeeks(week);
            if (pattern.kind() == Kind.AI) {
                if (monday.getMonthValue() == 5 && monday.getDayOfMonth() <= 7) { // the season review
                    Person ai = man; // his club's school, every mentor settled (StaffSchool.forAi)
                    Map<String, StaffSchool.Effect> school = StaffSchool.effects(null, pattern.mentors(),
                            s -> CraftLearning.level(ai, s), m -> true, cap);
                    CraftLearning.aiSeason(man, pattern.standing(), school, monday);
                }
            } else {
                if (pattern.kind() == Kind.FARM || pattern.kind() == Kind.FLOOD) {
                    since.clear(); // churn: every week another man is hired, so nobody is ever eight weeks old
                    for (StaffSchool.Mentor m : pattern.mentors()) {
                        since.put(m.key(), monday.toString());
                    }
                }
                Person me = man;
                Map<String, StaffSchool.Effect> school = StaffSchool.effects(null, pattern.mentors(),
                        s -> CraftLearning.level(me, s), m -> StaffSchool.settled(since, m, monday), cap);
                CraftLearning.grow(man, rates, monday, school);
            }
            if (CraftLearning.seasonOf(monday.plusWeeks(1)) != season || week == last) {
                Map<String, Integer> now = levels(man); // the last Monday of a season, after its growth
                for (String s : SKILLS) {
                    if (now.get(s) >= 0) {
                        run.maxSeasonGain = Math.max(run.maxSeasonGain, now.get(s) - startOfSeason.get(s));
                    }
                }
                run.seasonEnd.add(now);
                startOfSeason = now;
                season = CraftLearning.seasonOf(monday.plusWeeks(1));
            }
            int wk = week % 52;
            if (pattern.kind() != Kind.AI && week < last && wk >= 5 && wk <= 46) {
                counter = deedsOf(run, man, pattern.kind(), monday, wk, counter, rates);
            }
        }
        while (run.seasonEnd.size() > seasons) {
            run.seasonEnd.remove(run.seasonEnd.size() - 1);
        }
        return run;
    }

    private static Map<String, Integer> levels(Person man) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String s : SKILLS) {
            out.put(s, CraftLearning.level(man, s));
        }
        return out;
    }

    private static CraftLearning.Deed d(String kind, String matter, double weight, Map<String, Double> skills) {
        return new CraftLearning.Deed(kind, matter, weight, 1.0, skills);
    }

    private static Object[] item(CraftLearning.Deed deed, boolean outcome, boolean preset) {
        return new Object[] { deed, outcome, preset };
    }

    /** the week's letters and choices, answered the way the pattern answers them; @return the next matter number */
    private static int deedsOf(Run run, Person man, Kind kind, LocalDate monday, int wk, int start, CraftRates rates) {
        int n = start;
        List<Object[]> supply = new ArrayList<>(); // {deed, outcome pending, handed over by the default desk preset}
        for (int i = 0; i < 2; i++) {
            supply.add(item(d("letter_council", "c" + n++, CraftLearning.W_LETTER, ADMIN), false, false));
            supply.add(item(d("letter_invitation", "club:" + n++, CraftLearning.W_TRIVIAL, ADMIN), false, true));
        }
        supply.add(item(d("letter_ground", "g" + n++, CraftLearning.W_TRIVIAL, ADMIN), false, false));
        supply.add(item(d("letter_signing", "s" + n++, CraftLearning.W_LETTER, NEG), false, false));
        supply.add(item(d("letter_unrest", "u" + n++, CraftLearning.W_LETTER, NEG), true, false));
        if (wk >= 10 && wk < 20) { // the retained list is open: terms answered the next day
            supply.add(item(d("talks", "man:" + n++, CraftLearning.W_TALKS, NEG), false, false));
        }
        if (wk % 2 == 0) {
            supply.add(item(d("letter_candidates", "cand" + n++, CraftLearning.W_MEN, THIRDS), true, true));
        }
        if (wk % 8 == 0) {
            supply.add(item(d("letter_trainer", "t" + n++, CraftLearning.W_MEN, Map.of(CraftLearning.PHYSICAL, 1.0)),
                    true, false));
        }
        if (wk % 4 == 1) {
            supply.add(item(d("letter_discipline", "d" + n++, CraftLearning.W_LETTER, Map.of(CraftLearning.MENTAL, 1.0)),
                    true, false));
        }
        if (wk % 4 == 3) {
            supply.add(item(d("letter_rumour", "r" + n++, CraftLearning.W_LETTER, Map.of(CraftLearning.MENTAL, 1.0)),
                    false, false));
        }
        if (wk % 2 == 1) {
            supply.add(item(d("letter_injury", "i" + n++, CraftLearning.W_LETTER, Map.of(CraftLearning.PHYSICAL, 1.0)),
                    false, false));
        }
        if (wk % 4 == 2) {
            supply.add(item(d("letter_petition", "p" + n++, CraftLearning.W_LETTER, Map.of(CraftLearning.PRESS, 1.0)),
                    true, true));
        }
        if (wk % 4 == 0) {
            supply.add(item(d("statement", "paper:" + (wk / 4) % 3, CraftLearning.W_STATEMENT,
                    Map.of(CraftLearning.PRESS, 1.0)), false, false));
        }
        supply.add(item(new CraftLearning.Deed("match", "match:" + n++, CraftLearning.W_MATCH, wk % 5 == 0 ? 0.5 : 1.0,
                Map.of(CraftLearning.TACTICS, 1.0)), false, false));

        int day = 1;
        for (Object[] s : supply) {
            CraftLearning.Deed deed = (CraftLearning.Deed) s[0];
            boolean outcome = (boolean) s[1];
            boolean preset = (boolean) s[2];
            LocalDate on = monday.plusDays(Math.min(day++, 6));
            double share = kind == Kind.DESK_PRESET && preset ? rates.policyShare() : 1.0;
            double counted = CraftLearning.note(man, deed, share, outcome, on);
            if (outcome && counted > 0) { // the outcome is plain: the second half
                CraftLearning.add(man.craft(), deed.skills(), counted, deed.kind());
            }
            if (kind == Kind.FARM || kind == Kind.FLOOD) {
                // rules 3 and 7: the same matter again (by himself, under another kind, after a delegate) counts nothing
                run.trickPractice += CraftLearning.note(man, deed, 1.0, false, on.plusDays(1));
                run.trickPractice += CraftLearning.note(man, new CraftLearning.Deed("letter_other", deed.matter(), 1, 1,
                        deed.skills()), 1.0, false, on.plusDays(2));
            }
        }
        if (kind == Kind.FLOOD) { // a hypothetical flood of distinct trivial letters (the game does not send them)
            for (int i = 0; i < 10; i++) {
                CraftLearning.note(man, d("letter_invitation", "flood" + n++, CraftLearning.W_TRIVIAL, ADMIN), 1, false,
                        monday.plusDays(1 + i % 5));
            }
        }
        return n;
    }
}
