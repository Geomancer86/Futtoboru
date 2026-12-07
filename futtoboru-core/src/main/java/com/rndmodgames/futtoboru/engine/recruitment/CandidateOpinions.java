package com.rndmodgames.futtoboru.engine.recruitment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Group;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.ObserverView;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;

/**
 * PT-C04: what the staff think of a candidate, pure numbers over what the engine already models (R-04 perceived
 * ranges, the wage he wants against the committee's band, local man, reputation, R-05 tip). No new system: the
 * Candidates screen shows the verdict and a recommended order. Everything here is the club's view, never the truth.
 */
public final class CandidateOpinions {

    /** mean attribute centre under which a man is level 1..4 (above the last, level 5) */
    static final float[] LEVELS = { 8f, 10f, 12f, 14f };
    /** D46: the level cuts as doubles, the cuts of the stars of a level's word (a star and its word never disagree) */
    public static final double[] LEVEL_CUTS = { 8, 10, 12, 14 };
    /** how many men carry the "Recommended" marker, at most */
    public static final int RECOMMENDED_MAX = 3;
    /** the lowest trainer level a man needs to be recommended */
    public static final int RECOMMENDED_MIN_LEVEL = 3;
    /** the ability assumed for a man nobody has seen */
    static final float UNSEEN_ABILITY = 8f;
    static final int REPUTATION_HIGH = 65;
    static final int REPUTATION_LOW = 35;

    /** Whether the committee will pay what he wants. */
    public enum Wage {
        /** the club's band pays no professionals: he plays for expenses */
        AMATEUR,
        WITHIN,
        /** above the band: the committee votes first (G-05) */
        OVER
    }

    /**
     * The trainer's word on a man.
     *
     * @param level 0 = not seen, else 1 (poor) .. 5 (rare talent)
     * @param confidenceKey {@code perceive_conf_*} bundle key, null when not seen
     * @param ability the mean estimate, null when not seen
     */
    public record Opinion(int level, String confidenceKey, Float ability) {
        public boolean seen() {
            return level > 0;
        }
    }

    /** The committee's side: wage against the band, local man, how well known (-1 little, 0, 1 well). */
    public record Favour(Wage wage, boolean local, int reputationBand) {
    }

    /** One man's whole verdict; {@code score} orders the list, {@code recommended} marks the picks. */
    public record Verdict(Opinion trainer, Favour committee, boolean tipped, double score, boolean recommended) {
    }

    private CandidateOpinions() {
    }

    /** @return the mean estimate of the attributes that matter for the man (keeper group for a keeper), or null */
    public static Float ability(Map<Attr, Range> ranges, boolean keeper) {
        double sum = 0;
        int n = 0;
        for (Map.Entry<Attr, Range> e : ranges.entrySet()) {
            Range r = e.getValue();
            boolean counts = keeper ? e.getKey().group() == Group.KEEPER : e.getKey().group() != Group.KEEPER;
            if (counts && r != null && r.seen()) {
                sum += r.centre();
                n++;
            }
        }
        return n == 0 ? null : (float) (sum / n);
    }

    /**
     * D46: the range of the ability an observer holds of a man: the mean of the lows, highs and centres of the
     * attributes that matter (keeper group for a keeper); {@link Perception#UNSEEN} when he has seen none. Its width is
     * the observer's doubt, so the stars of the level follow his certainty.
     */
    public static Range abilityRange(Map<Attr, Range> ranges, boolean keeper) {
        double lo = 0;
        double hi = 0;
        double centre = 0;
        int n = 0;
        for (Map.Entry<Attr, Range> e : ranges.entrySet()) {
            Range r = e.getValue();
            boolean counts = keeper ? e.getKey().group() == Group.KEEPER : e.getKey().group() != Group.KEEPER;
            if (counts && r != null && r.seen()) {
                lo += r.lo();
                hi += r.hi();
                centre += r.centre();
                n++;
            }
        }
        return n == 0 ? Perception.UNSEEN : Perception.seen((float) (lo / n), (float) (hi / n), (float) (centre / n));
    }

    /** @return 0 for null (not seen), else 1..5 */
    public static int level(Float ability) {
        if (ability == null) {
            return 0;
        }
        int level = 1;
        for (float b : LEVELS) {
            if (ability >= b) {
                level++;
            }
        }
        return level;
    }

    /** @return the ranges the trainer's opinion reads: his own when he has watched the man, else the club view */
    public static Map<Attr, Range> trainerRanges(Perception.Report report) {
        for (ObserverView v : report.observers()) {
            if (Observers.TRAINER.equals(v.observer().role()) && v.minutes() > 0) {
                return v.ranges();
            }
        }
        return report.consensus();
    }

    /** @return the trainer's own view when he has watched the man, else the club view */
    public static Opinion trainer(Perception.Report report, boolean keeper) {
        Map<Attr, Range> ranges = trainerRanges(report);
        Float a = ability(ranges, keeper);
        return new Opinion(level(a), Perception.confidenceKey(ranges, keeper), a);
    }

    /**
     * @param wantedShillings the weekly wage he asks (whole shillings)
     * @param bandMaxShillings the committee's band top for the club (0 = pays no professionals)
     */
    public static Wage wage(int wantedShillings, int bandMaxShillings) {
        if (bandMaxShillings <= 0) {
            return Wage.AMATEUR;
        }
        return wantedShillings > bandMaxShillings ? Wage.OVER : Wage.WITHIN;
    }

    /** @return -1 little known, 0 ordinary, 1 well known */
    public static int reputationBand(Integer reputation) {
        int r = reputation == null ? 50 : reputation;
        return r >= REPUTATION_HIGH ? 1 : r <= REPUTATION_LOW ? -1 : 0;
    }

    /** attribute points in one unit of the 0-1 ability scale (the span {@code ClubJudges.ability} divides by) */
    static final double ABILITY_SPAN = 20.0;

    /**
     * RG-10b (D31): what the talk about the man adds to the player's ranking: the very same
     * {@code HypeEffects.interest} an AI club adds to its estimate, scaled from the 0-1 ability scale to the
     * attribute scale this score runs on. 0 with hype off or nothing heard.
     */
    public static double talk(com.rndmodgames.futtoboru.system.SaveGame game, com.rndmodgames.futtoboru.data.Club club,
            com.rndmodgames.futtoboru.data.Player man, com.rndmodgames.futtoboru.engine.random.RandomSource root) {
        return talk(game, club, man, null, root);
    }

    /** RG-17: as {@link #talk}, with the following the club holds on a boy turned candidate ({@code c}) on top */
    public static double talk(com.rndmodgames.futtoboru.system.SaveGame game, com.rndmodgames.futtoboru.data.Club club,
            com.rndmodgames.futtoboru.data.Player man, com.rndmodgames.futtoboru.data.recruitment.Candidate c,
            com.rndmodgames.futtoboru.engine.random.RandomSource root) {
        return (com.rndmodgames.futtoboru.engine.regen.HypeEffects.interest(game, club, man, root)
                + com.rndmodgames.futtoboru.engine.regen.BoyPromotion.interest(c, club)) * ABILITY_SPAN;
    }

    /** The ordering score: his estimated ability, then the committee's and the staff's leanings. */
    public static double score(Opinion trainer, Favour committee, boolean tipped) {
        return score(trainer, committee, tipped, 0);
    }

    /** the score with the talk he has heard (RG-10b, {@link #talk}) on top */
    public static double score(Opinion trainer, Favour committee, boolean tipped, double talk) {
        double s = trainer.ability() != null ? trainer.ability() : UNSEEN_ABILITY;
        if ("perceive_conf_hearsay".equals(trainer.confidenceKey())) {
            s -= 0.5;
        }
        s += committee.local() ? 1 : 0;
        s += committee.reputationBand() * 0.5;
        s += committee.wage() == Wage.OVER ? -2 : committee.wage() == Wage.WITHIN ? 0.5 : 0;
        s += tipped ? 1 : 0;
        return s + talk;
    }

    /**
     * @return the indexes (into the given scores/levels) of the men to mark "Recommended": the best
     *         {@link #RECOMMENDED_MAX} by score among those the trainer rates {@link #RECOMMENDED_MIN_LEVEL}+
     */
    public static List<Integer> recommended(double[] scores, int[] levels) {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            if (levels[i] >= RECOMMENDED_MIN_LEVEL) {
                idx.add(i);
            }
        }
        idx.sort(Comparator.comparingDouble((Integer i) -> -scores[i]));
        return new ArrayList<>(idx.subList(0, Math.min(RECOMMENDED_MAX, idx.size())));
    }

    /** One judge's word on a man: who, how high he rates him, the period phrases ({@code perceive_*} keys). */
    public record Judge(String role, String name, int level, List<String> phraseKeys, Range ability) {
        /** a judge whose range is not kept (no stars) */
        public Judge(String role, String name, int level, List<String> phraseKeys) {
            this(role, name, level, phraseKeys, Perception.UNSEEN);
        }
    }

    /** @return each observer who has watched or heard of the man, with his own words */
    public static List<Judge> judges(Perception.Report report, boolean keeper) {
        List<Judge> out = new ArrayList<>();
        for (ObserverView v : report.observers()) {
            if (v.minutes() <= 0) {
                continue;
            }
            Float a = ability(v.ranges(), keeper);
            out.add(new Judge(v.observer().role(), v.observer().name(), level(a),
                    Perception.phraseKeys(v.ranges(), keeper), abilityRange(v.ranges(), keeper)));
        }
        return out;
    }

    /** @return true when two judges rate the man two levels or more apart (the consensus names the doubt) */
    public static boolean disagree(List<Judge> judges) {
        int lo = Integer.MAX_VALUE;
        int hi = 0;
        for (Judge j : judges) {
            if (j.level() > 0) {
                lo = Math.min(lo, j.level());
                hi = Math.max(hi, j.level());
            }
        }
        return lo != Integer.MAX_VALUE && hi - lo >= 2;
    }

    /**
     * @param eligible true for a man the committee would pay and the trainer has seen
     * @return the index of the man "the committee favours" (best score among the eligible), or -1
     */
    public static int favoured(double[] scores, boolean[] eligible) {
        int best = -1;
        for (int i = 0; i < scores.length; i++) {
            if (eligible[i] && (best < 0 || scores[i] > scores[best])) {
                best = i;
            }
        }
        return best;
    }
}
