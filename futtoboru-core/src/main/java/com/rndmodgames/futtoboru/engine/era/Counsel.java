package com.rndmodgames.futtoboru.engine.era;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ASM-16 (D89, AUTHORITY_POLITICS 7): what each hired advisor ({@link Advisors}) tells his president before a decision
 * (an executive question, a casting vote, the agenda; ASM-17's format proposals add rows to the data). A man weighs the
 * answers' tags ({@link Mandate#tags}) by his alignment: the ethic sets which vision axes he cares about (a selfish
 * treasurer weighs earnings, a good one fairness and the lower levels), the law how much he keeps to the vision the
 * president stated; the portfolio that owns the question speaks as an expert, the others as outsiders. His skill is his
 * chance of being right: a low-skill man can advise the wrong answer (a seeded draw per man, season and question, the
 * same every time it is asked). {@link #warnings} says when an answer strays from the stated vision or hurts an axis
 * whose indicator ({@link VisionIndicators}) is already low. An AI president takes his advisor's advice with a chance
 * that grows with the man's skill ({@link #follow}, D31). Numbers are data ({@code rules/advisor-counsel.json},
 * placeholder, D30); no body, country or year is named here (D80).
 */
public final class Counsel {

    private static final String RESOURCE = "rules/advisor-counsel.json";
    public static final String YES = "yes";
    public static final String NO = "no";

    /** one advisor's word on a decision: {@code option} is the answer he advises (or the question he would put first) */
    public record Voice(String portfolio, Advisors.Advisor man, String option, int sureStars, boolean expert) {
        public String sayKey() {
            return "asm16_say_" + portfolio + "_" + man.law() + "_" + man.ethic();
        }
    }

    /** an answer that strays from the stated vision ({@code kind} "vision") or hurts a low axis ({@code kind} "indicator") */
    public record Warning(String option, String kind, String axis, int stars) {
    }

    private record Table(int outsider, double wrongLo, double wrongHi, double followLo, double followHi,
            Map<String, String> portfolios, Map<String, Map<String, Integer>> ethic, Map<String, Integer> lawful,
            Map<String, String> tie) {
    }

    private static Table shipped;

    private Counsel() {
    }

    private static synchronized Table data() {
        if (shipped == null) {
            shipped = load();
        }
        return shipped;
    }

    private static Table load() {
        Map<String, String> portfolios = new LinkedHashMap<>();
        Map<String, Map<String, Integer>> ethic = new LinkedHashMap<>();
        Map<String, Integer> lawful = new LinkedHashMap<>();
        Map<String, String> tie = new LinkedHashMap<>();
        int outsider = 4;
        double wl = 0.35;
        double wh = 0.02;
        double fl = 0.3;
        double fh = 0.9;
        try (InputStream in = Counsel.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in != null) {
                JsonValue root = new JsonReader().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
                outsider = root.getInt("outsider", outsider);
                wl = root.getDouble("wrongAtLo", wl);
                wh = root.getDouble("wrongAtHi", wh);
                fl = root.getDouble("followAtLo", fl);
                fh = root.getDouble("followAtHi", fh);
                for (JsonValue p = root.get("portfolios").child; p != null; p = p.next) {
                    portfolios.put(p.name, p.asString());
                }
                for (JsonValue e = root.get("ethic").child; e != null; e = e.next) {
                    Map<String, Integer> w = new LinkedHashMap<>();
                    for (JsonValue a = e.child; a != null; a = a.next) {
                        w.put(a.name, a.asInt());
                    }
                    ethic.put(e.name, w);
                }
                for (JsonValue l = root.get("lawfulVision").child; l != null; l = l.next) {
                    lawful.put(l.name, l.asInt());
                }
                for (JsonValue l = root.get("tie").child; l != null; l = l.next) {
                    tie.put(l.name, l.asString());
                }
            }
        } catch (IOException e) {
            // an unreadable file leaves no counsel
        }
        return new Table(outsider, wl, wh, fl, fh, portfolios, ethic, lawful, tie);
    }

    /** the portfolio whose man owns a question (null when no advisor does) */
    public static String portfolioOf(String questionId) {
        return data().portfolios().get(questionId);
    }

    // ------------------------------------------------------------------------------------------------ the advice

    private static double unit(double skill) {
        int lo = Advisors.data().skillLo();
        int hi = Advisors.data().skillHi();
        return Math.max(0, Math.min(1, (skill - lo) / Math.max(1, hi - lo)));
    }

    /** his 1-5 stars of skill (the observer knows a man he employs exactly, D46) */
    public static int stars(int skill) {
        return 1 + (int) Math.min(4, Math.floor(unit(skill) * 5));
    }

    private static long seed(Advisors.Advisor a) {
        return a.personId() == null ? 0L : a.personId();
    }

    /** the answer by his weights (before any slip), or null when the question is untagged */
    static String weighed(Advisors.Advisor a, String questionId, List<String> vision) {
        Map<String, Integer> yes = Mandate.tags(questionId + "." + YES);
        Map<String, Integer> no = Mandate.tags(questionId + "." + NO);
        if (yes.isEmpty() && no.isEmpty()) {
            return null;
        }
        Map<String, Integer> w = data().ethic().getOrDefault(a.ethic(), Map.of());
        int bonus = data().lawful().getOrDefault(a.law(), 0);
        int sy = 0;
        int sn = 0;
        for (String axis : VisionQuiz.axes()) {
            int weight = w.getOrDefault(axis, 0) + (vision.contains(axis) ? bonus : 0);
            sy += weight * yes.getOrDefault(axis, 0);
            sn += weight * no.getOrDefault(axis, 0);
        }
        return sy > sn ? YES : sn > sy ? NO : data().tie().getOrDefault(a.law(), NO);
    }

    /** true when this man slips on this decision: a seeded draw, likelier the lower his skill (an outsider's counts less) */
    static boolean slips(Advisors.Advisor a, boolean expert, String bodyId, int season, String key) {
        double skill = a.skill() - (expert ? 0 : data().outsider());
        double p = data().wrongLo() + (data().wrongHi() - data().wrongLo()) * unit(skill);
        return RandomSource.seeded(seed(a)).fork("counsel:" + bodyId + ":" + season + ":" + key).nextDouble() < p;
    }

    /** the answer one man advises on a question of a season, or null when it is untagged */
    public static String advise(Advisors.Advisor a, boolean expert, String bodyId, int season, String questionId,
            List<String> vision) {
        String o = weighed(a, questionId, vision);
        if (o == null) {
            return null;
        }
        return slips(a, expert, bodyId, season, questionId) ? (YES.equals(o) ? NO : YES) : o;
    }

    /** every hired man's word on a yes/no question, the owner of the question first */
    public static List<Voice> onQuestion(SaveGame game, String side, String bodyId, String questionId, int season,
            List<String> vision) {
        List<Voice> out = new ArrayList<>();
        String owner = portfolioOf(questionId);
        Map<String, Advisors.Advisor> held = Advisors.held(game, side, bodyId);
        List<String> order = new ArrayList<>();
        if (owner != null && held.containsKey(owner)) {
            order.add(owner);
        }
        for (String p : held.keySet()) {
            if (!p.equals(owner)) {
                order.add(p);
            }
        }
        for (String p : order) {
            Advisors.Advisor a = held.get(p);
            boolean expert = p.equals(owner);
            String o = advise(a, expert, bodyId, season, questionId, vision);
            if (o != null) {
                out.add(new Voice(p, a, o, stars(a.skill()), expert));
            }
        }
        return out;
    }

    /**
     * Every hired man's word on the agenda: the pending question he would put first, the strongest by his weights (his
     * own portfolio's counts one more); a slip puts a seeded pick first. {@code option} is the question id.
     */
    public static List<Voice> onAgenda(SaveGame game, String side, String bodyId, List<String> pending, int season,
            List<String> vision) {
        List<Voice> out = new ArrayList<>();
        if (pending.isEmpty()) {
            return out;
        }
        for (Map.Entry<String, Advisors.Advisor> e : Advisors.held(game, side, bodyId).entrySet()) {
            Advisors.Advisor a = e.getValue();
            String best = null;
            int bestScore = Integer.MIN_VALUE;
            for (String q : pending) {
                int score = strength(a, q, vision) + (e.getKey().equals(portfolioOf(q)) ? 1 : 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = q;
                }
            }
            boolean expert = e.getKey().equals(portfolioOf(best));
            if (slips(a, expert, bodyId, season, "agenda")) {
                best = pending.get(RandomSource.seeded(seed(a)).fork("counsel:agenda:" + bodyId + ":" + season)
                        .nextInt(pending.size()));
            }
            out.add(new Voice(e.getKey(), a, best, stars(a.skill()), expert));
        }
        return out;
    }

    private static int strength(Advisors.Advisor a, String questionId, List<String> vision) {
        Map<String, Integer> w = data().ethic().getOrDefault(a.ethic(), Map.of());
        int bonus = data().lawful().getOrDefault(a.law(), 0);
        int best = 0;
        for (String o : new String[] { YES, NO }) {
            int s = 0;
            for (Map.Entry<String, Integer> t : Mandate.tags(questionId + "." + o).entrySet()) {
                s += Math.abs(t.getValue()) * (w.getOrDefault(t.getKey(), 0) + (vision.contains(t.getKey()) ? bonus : 0));
            }
            best = Math.max(best, s);
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------------ the warnings

    /**
     * The answers of a question that stray from the vision the president stated (the tags' alignment is negative) or
     * hurt an axis whose indicator stands at two stars or less (a negative tag on it), in answer order.
     */
    public static List<Warning> warnings(SaveGame game, String questionId, List<String> vision) {
        List<Warning> out = new ArrayList<>();
        for (String o : new String[] { YES, NO }) {
            Map<String, Integer> tags = Mandate.tags(questionId + "." + o);
            int alignment = 0;
            String worst = null;
            int worstTag = 0;
            for (String axis : vision) {
                int t = tags.getOrDefault(axis, 0);
                alignment += t;
                if (t < worstTag) {
                    worstTag = t;
                    worst = axis;
                }
            }
            if (alignment < 0 && worst != null) {
                out.add(new Warning(o, "vision", worst, 0));
            }
            for (Map.Entry<String, Integer> t : tags.entrySet()) {
                if (t.getValue() < 0) {
                    VisionIndicators.Reading r = VisionIndicators.of(game, t.getKey());
                    if (r != null && r.stars() <= 2) {
                        out.add(new Warning(o, "indicator", t.getKey(), r.stars()));
                        break;
                    }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /**
     * An AI president's yes/no on a question: his advisor of the owning portfolio's advice when a draw (from {@code rng})
     * falls under his follow chance, which grows with the man's skill; otherwise {@code fallbackYes}. No advisor, no
     * change (D31).
     */
    public static boolean follow(SaveGame game, String bodyId, String holder, String questionId, int season,
            RandomSource rng, boolean fallbackYes) {
        String owner = portfolioOf(questionId);
        Advisors.Advisor a = owner == null ? null : Advisors.held(game, Advisors.AI, bodyId).get(owner);
        if (a == null) {
            return fallbackYes;
        }
        List<String> vision = VisionQuiz.aiVision(game, bodyId, holder);
        String advice = advise(a, true, bodyId, season, questionId, vision);
        double chance = data().followLo() + (data().followHi() - data().followLo()) * unit(a.skill());
        if (advice != null && rng.fork("counsel:follow:" + bodyId + ":" + season + ":" + questionId).nextDouble() < chance) {
            return YES.equals(advice);
        }
        return fallbackYes;
    }
}
