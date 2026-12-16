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
    /** DEPTH-INDIV: the narrower focuses (a man's own dribbling, his kicking, his heading and charging) */
    public static final String EXTRA_DRIBBLING = "extra-dribbling";
    public static final String EXTRA_KICKING = "extra-kicking";
    public static final String HEADING_CHARGING = "heading-charging";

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

    /** placeholder (D30), DEPTH-INDIV: what a man takes from work of his own by age (to 21, 25, 29, 32, older) */
    static final int[] AGE_CUTS = { 21, 25, 29, 32 };
    static final double[] AGE_GAIN = { 1.25, 1.1, 1.0, 0.8, 0.6 };
    /** placeholder (D30): the strain of his own session by the same ages (an older man's legs pay more) */
    static final double[] AGE_STRAIN = { 0.9, 1.0, 1.0, 1.15, 1.3 };
    /** placeholder (D30): a hot head sticks less at lone work: temper 0 x(1+s), 50 x1, 100 x(1-s) */
    static final double TEMPER_SPREAD = 0.2;
    /** placeholder (D30): the step (sum of the kind's attributes) that counts as a week's progress */
    static final double NOTE_STEP = 1.0;
    /** placeholder (D30): weeks without a step before the trainer calls a man stale */
    static final int STALE_WEEKS = 3;
    /** placeholder (D30): the progress since the work began (attribute points summed) cut into five words */
    static final double[] PROGRESS_CUTS = { 1, 2, 4, 6 };
    /** placeholder (D30): the doubt of the progress stars (attribute points either side) without a trainer / at the
     * worst trainer; the best trainer sees it exactly */
    static final double PROGRESS_SPREAD_NONE = 3;
    static final double PROGRESS_SPREAD_WORST = 2;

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
            new Kind(EXTRA_DRIBBLING, TrainingRules.TECHNICAL, "ball-practice", "normal",
                    List.of("dribbling", "oneTwos"), true, false),
            new Kind(EXTRA_KICKING, TrainingRules.TECHNICAL, "ball-practice", "normal",
                    List.of("kicking", "longShots"), true, false),
            new Kind(HEADING_CHARGING, TrainingRules.TECHNICAL, "ball-practice", "normal",
                    List.of("heading", "jumping", "strength"), true, false),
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

    /**
     * UXP-18: why this work cannot be given to this man now (the one check {@link #set} and the Training screen's
     * greyed Set button both use), or null when it can: not his club's man, goalkeeping practice for a man not in goal,
     * or {@link #maxMen()} other men already at work of their own.
     */
    public static Outcome whyNot(Club club, Player p, String kindId) {
        Kind k = kind(kindId);
        if (club == null || p == null || p.getId() == null || k == null || club.getPlayers() == null
                || !club.getPlayers().contains(p)) {
            return Outcome.NOT_HIS;
        }
        if (k.keeper() && !isKeeper(p)) {
            return Outcome.KEEPER_ONLY;
        }
        int others = 0;
        for (IndividualWork w : Training.of(club).getIndividual()) {
            others += p.getId().equals(w.getPlayer()) ? 0 : 1;
        }
        return others >= maxMen() ? Outcome.FULL : null;
    }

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
        Outcome no = whyNot(club, p, kindId);
        if (no != null) {
            return no;
        }
        Kind k = kind(kindId);
        ClubTraining t = Training.of(club);
        LocalDateTime start = today.toLocalDate().atStartOfDay();
        IndividualWork w = new IndividualWork(p.getId(), kindId, start, weeks > 0 ? start.plusWeeks(weeks) : null);
        IndividualWork old = t.workOf(p.getId());
        if (old != null && kindId.equals(old.getKind()) && old.getBase() != null) {
            w.setBase(old.getBase()); // the same work again: his progress runs on
            w.setLast(old.getLast());
            w.setStill(old.getStill());
        } else if (!k.attributes().isEmpty()) {
            w.setBase((float) sum(p, k.attributes()));
        }
        t.putWork(p.getId(), w);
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
        double strain = in.injury() * ("sprints".equals(a.id()) ? Fatigue.sprintLoad() : 1.0) * strainMul()
                * ageStrain(p, day);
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
    static TrainingDrift drift(SaveGame game, Club club, Player p, LocalDate day, TrainingRules rules,
            Fatigue.Ground ground, Kind k, TrainingDrift team) {
        if (!k.extra()) {
            return team;
        }
        TrainingRules.Intensity in = rules.intensity(k.pace());
        double add = in.trainedShare() * Training.trainerScale(game, club, k.group(), rules) * driftMul()
                * manGain(p, day)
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

    /** SHEET-INDIV: the player sets a man's work himself: from now on the trainer gives none. Refused: nothing changes. */
    public static Outcome setByPlayer(Club club, Player p, String kindId, int weeks, LocalDateTime today) {
        Outcome o = set(club, p, kindId, weeks, today);
        if (o == Outcome.SET) {
            Training.of(club).setOwnIndividual(true);
        }
        return o;
    }

    /** SHEET-INDIV: the player stops a man's work: the trainer does not give it back the next Monday. */
    public static void stopByPlayer(Club club, Player p) {
        stop(club, p);
        Training.of(club).setOwnIndividual(true);
    }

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
                    // DEPTH-INDIV: the weaker of his dribbling and his kicking
                    bestKind = mean(p, "dribbling") <= mean(p, "kicking") ? EXTRA_DRIBBLING : EXTRA_KICKING;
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
                        * driftMul() * manGain(p, day);
            }
            load = Math.max(load, dayLoad);
        }
        return new Forecast(k, days, paused, load, risk, focus);
    }

    // ----------------------------------------------------------------------------------- DEPTH-INDIV: the man

    private static int ageBand(Player p, LocalDate day) {
        int age = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.age(p, day);
        int b = 0;
        while (b < AGE_CUTS.length && age > AGE_CUTS[b]) {
            b++;
        }
        return b;
    }

    /**
     * DEPTH-INDIV: how much of his own work a man takes in: a young man more, an old one less; a steady man sticks at
     * lone work, a hot head less (VH-3a temperament). About 1 for a man of 25 to 29 and average temper. No draw.
     */
    public static double manGain(Player p, LocalDate day) {
        if (p == null) {
            return 1;
        }
        double temper = p.getId() != null || p.getTemperament() != null
                ? com.rndmodgames.futtoboru.engine.discipline.Temperament.of(p) : 50;
        return AGE_GAIN[ageBand(p, day)] * (1 - TEMPER_SPREAD * (temper - 50) / 50.0);
    }

    /** DEPTH-INDIV: the strain of his own session by age (older legs pay more). */
    static double ageStrain(Player p, LocalDate day) {
        return p == null ? 1 : AGE_STRAIN[ageBand(p, day)];
    }

    static double sum(Player p, List<String> attributes) {
        double s = 0;
        for (String a : attributes) {
            Float v = TrainingDrift.get(p, a);
            s += v != null ? v : 0;
        }
        return s;
    }

    /** @return the man's progress at his work since it began (attribute points summed; 0 for a recovery kind) */
    public static double progress(Player p, IndividualWork w) {
        Kind k = w != null ? kind(w.getKind()) : null;
        if (p == null || k == null || k.attributes().isEmpty() || w.getBase() == null) {
            return 0;
        }
        return sum(p, k.attributes()) - w.getBase();
    }

    /** @return the band (1 nothing yet .. 5 transformed) of his progress */
    public static int progressBand(Player p, IndividualWork w) {
        return PerceptionStars.band(progress(p, w), PROGRESS_CUTS);
    }

    /**
     * D46: his progress in stars as the club's trainer sees it: exact for the best trainer, doubtful for a poor one,
     * more so without a trainer. No draw.
     */
    public static PerceptionStars.Rating progressStars(SaveGame game, Club club, Player p, IndividualWork w) {
        Kind k = w != null ? kind(w.getKind()) : null;
        String group = k != null && TrainingRules.TECHNICAL.equals(k.group()) ? TrainingRules.TECHNICAL
                : TrainingRules.PHYSICAL;
        int skill = game != null ? Training.trainerSkill(game, club, group) : -1;
        return PerceptionStars.around(progress(p, w), PROGRESS_CUTS, progressSpread(skill));
    }

    /** @return the doubt (attribute points either side) of an observer of that trainer skill (-1: no trainer) */
    static double progressSpread(int skill) {
        return skill < 0 ? PROGRESS_SPREAD_NONE
                : PROGRESS_SPREAD_WORST * (1 - Math.max(0, Math.min(1, (skill - Training.SKILL_MIN)
                        / (double) Training.SKILL_SPAN)));
    }

    /**
     * DEPTH-INDIV: the weekly look at every man on work with attributes to gain (every club, no draw): a step since
     * last week is a note "up"; {@link #STALE_WEEKS} weeks without one, a note "stale" (once, then the count starts
     * again). Notes go on the closing week's report as "man id|kind id|up/stale".
     */
    public static void weeklyLook(Club club, com.rndmodgames.futtoboru.data.TrainingWeekReport report) {
        if (off || club == null || club.getTraining() == null || club.getTraining().getIndividual().isEmpty()
                || club.getPlayers() == null) {
            return;
        }
        for (IndividualWork w : club.getTraining().getIndividual()) {
            Kind k = kind(w.getKind());
            Player p = null;
            for (Player q : club.getPlayers()) {
                if (q != null && w.getPlayer() != null && w.getPlayer().equals(q.getId())) {
                    p = q;
                }
            }
            if (k == null || p == null || k.attributes().isEmpty()) {
                continue;
            }
            double now = sum(p, k.attributes());
            if (w.getBase() == null) {
                w.setBase((float) now);
            }
            double before = w.getLast() != null ? w.getLast() : w.getBase();
            if (now - before >= NOTE_STEP) {
                w.setStill(0);
                if (report != null) {
                    report.addNote(p.getId() + "|" + k.id() + "|up");
                }
            } else {
                w.setStill(w.getStill() + 1);
                if (w.getStill() >= STALE_WEEKS) {
                    w.setStill(0);
                    if (report != null) {
                        report.addNote(p.getId() + "|" + k.id() + "|stale");
                    }
                }
            }
            w.setLast((float) now);
        }
    }
}
