package com.rndmodgames.futtoboru.engine.training;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.IndividualWork;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TR-IND (D60 P5): individual work on the TR-2 grid. The secretary gives a man work of his own for some weeks or
 * until he stops it; on a training day he does it in the afternoon instead of his part of the team's second session
 * (the extra kinds), or it takes him off the team's work (the recovery kinds):
 * <ul>
 * <li><b>extra sprints</b>, <b>extra ball practice</b> with the trainer, a <b>walking cure</b>, <b>goalkeeping
 * practice</b> (a keeper only: keepers handled and fisted the ball in their own half): an afternoon session of his
 * own. It shifts his trained drift toward the kind's attributes (the group's list becomes the kind's and the share
 * grows by the kind's trained share x the trainer's scale x {@code drift}), and costs its own condition drain,
 * fatigue strain and knock chance (a separate draw, {@code fork("training-ind:<club>:<man>:<day>")}, only for a man
 * on such work, so a club without any draws as before).</li>
 * <li><b>off the roads</b> (a weak leg): he skips the team's runs, sprints and skipping and rests instead; ball work
 * as usual. <b>Rest</b>: he skips every session and rests.</li>
 * <li>Limits: at most {@link #maxMen()} men at once; none on a match day, its eve, a Sunday or a week away.</li>
 * <li>AI clubs (D31) give work by the same rules from their TR-6a profile on Mondays: a man short of condition gets a
 * walking cure; a careful club rests a man whose legs are gone; a hard club gives a regular his weak side's work.</li>
 * </ul>
 * Every number is a placeholder (D30), in {@code training/tuning.json} group {@code individual}.
 */
public final class IndividualTraining {

    public static final String EXTRA_SPRINTS = "extra-sprints";
    public static final String EXTRA_BALL = "extra-ball";
    public static final String WALKING_CURE = "walking-cure";
    public static final String GOALKEEPING = "goalkeeping";
    public static final String OFF_THE_ROADS = "off-the-roads";
    public static final String REST = "rest";

    /** The lengths offered, in weeks (0 = until stopped). */
    public static final int[] LENGTHS = { 1, 2, 4, 0 };

    /** placeholder (D30): men on individual work at once */
    static final double MAX_MEN = 3;
    /** placeholder (D30): the condition an extra session gives, x a session's (on top of his morning) */
    static final double GAIN = 0.6;
    /** placeholder (D30): an extra session's condition drain x a session's */
    static final double DRAIN = 1.0;
    /** placeholder (D30): an extra session's fatigue strain x a session's (alone, worked harder) */
    static final double STRAIN = 1.2;
    /** placeholder (D30): an extra session's knock chance x a session's */
    static final double KNOCK = 1.0;
    /** placeholder (D30): the trained share an extra session adds, x its pace's share x the trainer's scale */
    static final double DRIFT = 1.0;
    /** placeholder (D30): a rested man's condition back, x a rest day's */
    static final double REST_GAIN = 1.0;
    /** placeholder (D30): the week's focus (trained share summed over his days) cut into five words */
    static final double[] FOCUS_CUTS = { 0.3, 0.7, 1.2, 1.8 };
    /** placeholder (D30): AI men on work at once by profile (hard, careful, thrifty) */
    static final double AI_MEN_HARD = 2;
    static final double AI_MEN_CAREFUL = 2;
    static final double AI_MEN_THRIFTY = 1;
    /** placeholder (D30): below this condition an AI man gets a walking cure (back from a knock) */
    static final double AI_LOW_CONDITION = 60;
    /** placeholder (D30): above this fatigue a careful AI club rests a man */
    static final double AI_TIRED = 70;
    /** placeholder (D30): the points his weak side lies under his strong side before a hard club works on it */
    static final double AI_WEAK_GAP = 3;
    /** placeholder (D30): weeks of the AI's work: a cure, a rest, a weak side */
    static final double AI_WEEKS_CURE = 2;
    static final double AI_WEEKS_REST = 1;
    static final double AI_WEEKS_WEAK = 3;

    private static final String G = "individual";

    /** Test hook (TrainingGridPinTests): true runs the path before TR-IND (no man has work of his own). */
    static boolean off;

    /** A kind of individual work. {@code extra}: a session of his own; else he skips the team's (some or all). */
    public record Kind(String id, String group, String activity, String pace, List<String> attributes,
            boolean extra, boolean keeper) {

        /** @return true when he skips that team session (an activity of the grid) for this work */
        public boolean skips(TrainingRules.Activity a) {
            if (a == null || TrainingRules.REST.equals(a.group())) {
                return false;
            }
            if (REST.equals(id)) {
                return true;
            }
            return OFF_THE_ROADS.equals(id) && TrainingRules.PHYSICAL.equals(a.group());
        }

        public boolean recovery() {
            return !extra;
        }
    }

    private static final List<Kind> KINDS = List.of(
            new Kind(EXTRA_SPRINTS, TrainingRules.PHYSICAL, "sprints", "normal", List.of("speed", "acceleration"),
                    true, false),
            new Kind(EXTRA_BALL, TrainingRules.TECHNICAL, "ball-practice", "normal",
                    List.of("passing", "dribbling", "kicking"), true, false),
            new Kind(WALKING_CURE, TrainingRules.PHYSICAL, "walking", "light", List.of("stamina", "endurance"), true,
                    false),
            new Kind(GOALKEEPING, TrainingRules.TECHNICAL, "ball-practice", "normal",
                    List.of("shotStopping", "handToHand", "punching", "rushingOut"), true, true),
            new Kind(OFF_THE_ROADS, TrainingRules.REST, "rest", "light", List.of(), false, false),
            new Kind(REST, TrainingRules.REST, "rest", "light", List.of(), false, false));

    private IndividualTraining() {
    }

    // ---------------------------------------------------------------------------------------------- numbers

    public static int maxMen() {
        return (int) Math.round(TrainingTuning.num(G, "max-men", MAX_MEN));
    }

    static double gainMul() {
        return TrainingTuning.num(G, "gain", GAIN);
    }

    static double drainMul() {
        return TrainingTuning.num(G, "drain", DRAIN);
    }

    static double strainMul() {
        return TrainingTuning.num(G, "strain", STRAIN);
    }

    static double knockMul() {
        return TrainingTuning.num(G, "knock", KNOCK);
    }

    static double driftMul() {
        return TrainingTuning.num(G, "drift", DRIFT);
    }

    static double restGainMul() {
        return TrainingTuning.num(G, "rest-gain", REST_GAIN);
    }

    static double focusCut(int i) {
        return TrainingTuning.num(G, "focus-cut-" + (i + 1), FOCUS_CUTS[i]);
    }

    /** @return an AI number of the group (its code default when nothing is loaded) */
    static double aiNum(String key) {
        double code = switch (key) {
        case "ai-men-hard" -> AI_MEN_HARD;
        case "ai-men-careful" -> AI_MEN_CAREFUL;
        case "ai-men-thrifty" -> AI_MEN_THRIFTY;
        case "ai-low-condition" -> AI_LOW_CONDITION;
        case "ai-tired" -> AI_TIRED;
        case "ai-weak-gap" -> AI_WEAK_GAP;
        case "ai-weeks-cure" -> AI_WEEKS_CURE;
        case "ai-weeks-rest" -> AI_WEEKS_REST;
        case "ai-weeks-weak" -> AI_WEEKS_WEAK;
        default -> throw new IllegalArgumentException("individual/" + key);
        };
        return TrainingTuning.num(G, key, code);
    }

    static int aiMen(String profile) {
        if (TrainingProfiles.HARD.equals(profile)) {
            return (int) Math.round(aiNum("ai-men-hard"));
        }
        if (TrainingProfiles.CAREFUL.equals(profile)) {
            return (int) Math.round(aiNum("ai-men-careful"));
        }
        if (TrainingProfiles.THRIFTY.equals(profile)) {
            return (int) Math.round(aiNum("ai-men-thrifty"));
        }
        return 0;
    }

    // ------------------------------------------------------------------------------------------------ kinds

    /** @return every kind, the extra ones first */
    public static List<Kind> kinds() {
        return KINDS;
    }

    /** @return the kind of that id, or null */
    public static Kind kind(String id) {
        for (Kind k : KINDS) {
            if (k.id().equals(id)) {
                return k;
            }
        }
        return null;
    }

    /** @return the kinds a man may be given (goalkeeping practice only for a keeper) */
    public static List<Kind> kindsFor(Player p) {
        List<Kind> out = new ArrayList<>();
        for (Kind k : KINDS) {
            if (!k.keeper() || isKeeper(p)) {
                out.add(k);
            }
        }
        return out;
    }

    static boolean isKeeper(Player p) {
        return p != null && p.getPosition() == Position.GOALKEEPER;
    }

    /** @return the bundle key part of a kind id */
    public static String keyOf(String id) {
        return id.replace('-', '_');
    }

    // -------------------------------------------------------------------------------------------- set, stop

    /** What became of a request for individual work. */
    public enum Outcome {
        SET, FULL, KEEPER_ONLY, NOT_HIS
    }

    /**
     * Gives the man that work from {@code today} for {@code weeks} weeks (0: until stopped); replaces his own. Refused
     * when {@link #maxMen()} other men are already at it, when goalkeeping practice is asked of a man not in goal, or
     * when he is not the club's.
     */
    public static Outcome set(Club club, Player p, String kindId, int weeks, LocalDateTime today) {
        Kind k = kind(kindId);
        if (club == null || p == null || p.getId() == null || k == null || club.getPlayers() == null
                || !club.getPlayers().contains(p)) {
            return Outcome.NOT_HIS;
        }
        if (k.keeper() && !isKeeper(p)) {
            return Outcome.KEEPER_ONLY;
        }
        ClubTraining t = Training.of(club);
        int others = 0;
        for (IndividualWork w : t.getIndividual()) {
            others += p.getId().equals(w.getPlayer()) ? 0 : 1;
        }
        if (others >= maxMen()) {
            return Outcome.FULL;
        }
        LocalDateTime start = today.toLocalDate().atStartOfDay();
        t.putWork(p.getId(), new IndividualWork(p.getId(), kindId, start, weeks > 0 ? start.plusWeeks(weeks) : null));
        return Outcome.SET;
    }

    /** Stops the man's individual work (none: nothing). */
    public static void stop(Club club, Player p) {
        if (club != null && club.getTraining() != null && p != null) {
            club.getTraining().putWork(p.getId(), null);
        }
    }

    /** @return the man's work as it stands (even on a day it rests), or null */
    public static IndividualWork workOf(Club club, Player p) {
        return club != null && club.getTraining() != null && p != null ? club.getTraining().workOf(p.getId()) : null;
    }

    /** Drops work that has ended or whose man has left the club (no draw; nothing when none). */
    public static void tidy(Club club, LocalDate today) {
        ClubTraining t = club.getTraining();
        if (t == null || t.getIndividual().isEmpty()) {
            return;
        }
        List<Long> here = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getId() != null) {
                here.add(p.getId());
            }
        }
        t.dropWork(w -> !here.contains(w.getPlayer()) || kind(w.getKind()) == null
                || (w.getUntil() != null && !today.isBefore(w.getUntil().toLocalDate())));
    }

    // ------------------------------------------------------------------------------------------------ a day

    /**
     * @return the kind of work the man does that day, or null: none set, not running, the hook off, a Sunday, a match
     *         day or its eve, a week away, or ball work on a frozen ground
     */
    public static Kind kindOn(Club club, Player p, LocalDate day, Fatigue.Ground ground, TrainingRules rules) {
        if (off || TrainingGrids.legacy || p == null) {
            return null;
        }
        IndividualWork w = workOf(club, p);
        if (w == null || !w.runsOn(day) || day.getDayOfWeek() == DayOfWeek.SUNDAY || Training.weekOn(club, day) != null
                || Training.hasMatchOn(club, day) || Training.hasMatchOn(club, day.plusDays(1))) {
            return null;
        }
        Kind k = kind(w.getKind());
        if (k == null || (k.keeper() && !isKeeper(p))) {
            return null;
        }
        if (k.extra() && ground == Fatigue.Ground.FROST && TrainingRules.TECHNICAL.equals(k.group())) {
            return null;
        }
        return k;
    }

    /**
     * A man's day on his own work: whether he skips the team's morning or afternoon, what a skipped morning gives back
     * (a rest's condition), and his own session's gain, drain, strain and knock chance (0 for the recovery kinds).
     */
    public record Plan(Kind kind, boolean skipAm, boolean skipPm, double restGain, double gain, double drain,
            double strain, double chance) {
    }

    /** @return the man's plan that day, or null (no work runs): see {@link #kindOn} */
    static Plan plan(SaveGame game, Club club, Player p, LocalDate day, TrainingRules.Activity am,
            TrainingRules.Activity pm, Fatigue.Ground ground, TrainingRules rules) {
        Kind k = kindOn(club, p, day, ground, rules);
        if (k == null || am == null) {
            return null;
        }
        double restGain = rules.activity("rest").condition() / 100.0 * restGainMul();
        if (!k.extra()) {
            return new Plan(k, k.skips(am), k.skips(pm), restGain, 0, 0, 0, 0);
        }
        TrainingRules.Activity a = rules.activity(k.activity());
        TrainingRules.Intensity in = rules.intensity(k.pace());
        double gain = a.condition() / 100.0 * in.condition() * Training.trainerScale(game, club, k.group(), rules)
                * gainMul();
        double drain = rules.value("condition-session-drain") * in.drain() * drainMul();
        double strain = in.injury() * ("sprints".equals(a.id()) ? Fatigue.sprintLoad() : 1.0) * strainMul();
        double chance = a.injury() * in.injury() * knockMul();
        if (TrainingRules.PHYSICAL.equals(k.group()) && ground == Fatigue.Ground.FROST) {
            gain *= Fatigue.frostRunGain();
            drain *= Fatigue.frostRunStrain();
            strain *= Fatigue.frostRunStrain();
        } else if (TrainingRules.PHYSICAL.equals(k.group()) && ground == Fatigue.Ground.HEAVY) {
            strain *= 1 + Fatigue.heavyExtra();
        }
        return new Plan(k, false, pm != null, restGain, gain, drain, strain, chance);
    }

    /**
     * @return the man's drift that day with his extra work on top of the team's ({@code team}, already without what
     *         he skipped): the kind's group trains the kind's attributes, the share grows; recovery kinds: the team's
     */
    static TrainingDrift drift(SaveGame game, Club club, LocalDate day, TrainingRules rules, Fatigue.Ground ground,
            Kind k, TrainingDrift team) {
        if (!k.extra()) {
            return team;
        }
        TrainingRules.Intensity in = rules.intensity(k.pace());
        double add = in.trainedShare() * Training.trainerScale(game, club, k.group(), rules) * driftMul()
                * (TrainingRules.PHYSICAL.equals(k.group()) && ground == Fatigue.Ground.FROST
                        ? Fatigue.frostRunGain() : 1.0);
        List<String> physical = team != null ? new ArrayList<>(team.physical()) : new ArrayList<>();
        List<String> technical = team != null ? new ArrayList<>(team.technical()) : new ArrayList<>();
        if (TrainingRules.PHYSICAL.equals(k.group())) {
            physical = new ArrayList<>(k.attributes());
        } else {
            technical = new ArrayList<>(k.attributes());
        }
        double share = Math.min(1, (team != null ? team.share() : 0) + add);
        return new TrainingDrift(share, team != null ? team.up() : in.up(), team != null ? team.down() : in.down(),
                physical, technical);
    }

    // ---------------------------------------------------------------------------------------------------- AI

    /**
     * D31: an AI club's individual work on a Monday, by its profile and the same rules (limits, keeper, length): a man
     * short of condition (back from a knock) gets a walking cure; a careful club rests a man whose legs are gone; a
     * hard club works on a regular's weak side (sprints for the slow, ball practice for the clumsy). No draw.
     */
    public static void aiPick(SaveGame game, Club club, LocalDate day, TrainingRules rules) {
        if (off || TrainingGrids.legacy || club.getPlayers() == null) {
            return;
        }
        String profile = TrainingProfiles.of(club);
        int room = Math.min(maxMen(), aiMen(profile)) - Training.of(club).getIndividual().size();
        if (room <= 0) {
            return;
        }
        LocalDateTime today = day.atStartOfDay();
        double low = aiNum("ai-low-condition");
        double tired = aiNum("ai-tired");
        int cure = (int) Math.round(aiNum("ai-weeks-cure"));
        int rest = (int) Math.round(aiNum("ai-weeks-rest"));
        for (Player p : club.getPlayers()) {
            if (room <= 0) {
                return;
            }
            if (p == null || p.getId() == null || !Availability.isAvailable(p) || workOf(club, p) != null) {
                continue;
            }
            String kind = null;
            int weeks = 0;
            if (TrainingProfiles.CAREFUL.equals(profile) && Fatigue.of(p) > tired) {
                kind = REST;
                weeks = rest;
            } else if (Training.conditionOf(p, rules) < low) {
                kind = WALKING_CURE;
                weeks = cure;
            }
            if (kind != null && set(club, p, kind, Math.max(1, weeks), today) == Outcome.SET) {
                room--;
            }
        }
        if (!TrainingProfiles.HARD.equals(profile) || room <= 0) {
            return;
        }
        TeamSheet sheet = club.getTeamSheet();
        double gap = aiNum("ai-weak-gap");
        int weak = (int) Math.round(aiNum("ai-weeks-weak"));
        while (room > 0) {
            Player best = null;
            String bestKind = null;
            double bestGap = gap;
            for (Player p : club.getPlayers()) {
                if (p == null || p.getId() == null || !Availability.isAvailable(p) || workOf(club, p) != null
                        || isKeeper(p) || sheet == null || !sheet.isSelected(p.getId())) {
                    continue;
                }
                double legs = mean(p, "speed", "acceleration");
                double feet = mean(p, "passing", "dribbling", "kicking");
                if (feet - legs > bestGap) {
                    best = p;
                    bestKind = EXTRA_SPRINTS;
                    bestGap = feet - legs;
                } else if (legs - feet > bestGap) {
                    best = p;
                    bestKind = EXTRA_BALL;
                    bestGap = legs - feet;
                }
            }
            if (best == null || set(club, best, bestKind, Math.max(1, weak), today) != Outcome.SET) {
                return;
            }
            room--;
        }
    }

    private static double mean(Player p, String... attributes) {
        double sum = 0;
        int n = 0;
        for (String a : attributes) {
            Float v = TrainingDrift.get(p, a);
            if (v != null) {
                sum += v;
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }

    // ----------------------------------------------------------------------------------------------- forecast

    /**
     * What a man's work is likely to do in the week of {@code monday}: the days it runs, his heaviest day's load (the
     * team morning he keeps plus his own session), the week's knock chance per thousand, and the focus (trained share
     * of his own sessions summed). No draw.
     */
    public record Forecast(Kind kind, int days, int paused, double load, double riskPerThousand, double focus) {

        public int legsBand() {
            return 6 - PerceptionStars.band(load, new double[] { TrainingGrids.cut("load", 0),
                    TrainingGrids.cut("load", 1), TrainingGrids.cut("load", 2), TrainingGrids.cut("load", 3) });
        }

        public int riskBand() {
            return PerceptionStars.band(riskPerThousand / Math.max(1, days), new double[] {
                    TrainingGrids.cut("risk", 0), TrainingGrids.cut("risk", 1), TrainingGrids.cut("risk", 2),
                    TrainingGrids.cut("risk", 3) });
        }

        public int focusBand() {
            return PerceptionStars.band(focus, new double[] { focusCut(0), focusCut(1), focusCut(2), focusCut(3) });
        }
    }

    /** @return the forecast of the man's work for the week of {@code monday}, or null (he has none) */
    public static Forecast forecast(SaveGame game, Club club, Player p, LocalDate monday, TrainingRules rules) {
        IndividualWork w = workOf(club, p);
        Kind k = w != null ? kind(w.getKind()) : null;
        if (k == null) {
            return null;
        }
        TrainingGrid grid = TrainingGrids.gridOn(club, monday, rules);
        int days = 0;
        int paused = 0;
        double load = 0;
        double risk = 0;
        double focus = 0;
        for (int d = 0; d < ClubTraining.DAYS; d++) {
            LocalDate day = monday.plusDays(d);
            if (!w.runsOn(day)) {
                continue;
            }
            String s = Training.sessionOn(club, day, rules);
            Kind on = kindOn(club, p, day, Fatigue.Ground.FINE, rules);
            if (on == null || s == null) {
                paused++;
                continue;
            }
            days++;
            TrainingRules.Activity am = rules.activity(s);
            String pmId = TrainingGrids.afternoonOn(club, day, rules);
            TrainingRules.Activity pm = pmId != null ? rules.activity(pmId) : null;
            Plan plan = plan(game, club, p, day, am, pm, Fatigue.Ground.FINE, rules);
            double dayLoad = 0;
            if (plan != null && !plan.skipAm() && !TrainingRules.REST.equals(am.group())) {
                TrainingRules.Intensity in = rules.intensity(TrainingGrids.amPace(grid, d, club, day.getYear(), rules));
                dayLoad += in.injury() * ("sprints".equals(am.id()) ? Fatigue.sprintLoad() : 1.0);
                risk += am.injury() * in.injury() * 1000;
            }
            if (plan != null && !plan.skipPm() && pm != null && !TrainingRules.REST.equals(pm.group())) {
                TrainingRules.Intensity in = rules.intensity(TrainingGrids.pmPace(grid, d, club, day.getYear(), rules));
                dayLoad += in.injury() * ("sprints".equals(pm.id()) ? Fatigue.sprintLoad() : 1.0)
                        * TrainingGrids.pmStrain();
                risk += pm.injury() * in.injury() * TrainingGrids.pmKnock() * 1000;
            }
            if (plan != null && k.extra()) {
                dayLoad += plan.strain();
                risk += plan.chance() * 1000;
                focus += rules.intensity(k.pace()).trainedShare() * Training.trainerScale(game, club, k.group(), rules)
                        * driftMul();
            }
            load = Math.max(load, dayLoad);
        }
        return new Forecast(k, days, paused, load, risk, focus);
    }
}
