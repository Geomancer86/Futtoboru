package com.rndmodgames.futtoboru.engine.training;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StaffJudgement;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.team.MatchFitness;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRN-03a: the trainer's methods. On top of the week's days the secretary (with the trainer's advice) sets a
 * <b>regime</b>: one method in each of five kinds, from what the era has: the roads (walks, long walks, runs), the
 * ball (little, some, much; "much" only from {@link #ballFrom}), baths (brine, Turkish), the table (plain, the
 * trainer's table) and the drink rule (beer allowed, temperance). Every method has a cost per man a week, an effect
 * on condition, sharpness (match fitness) and spirits, a risk and a why line (bundle key
 * {@code training_method_why_<id>}). A better trainer gets more from the same regime ({@link #scale}), and a man who
 * does not know a method ({@code minSkill}) gets half of it. AI clubs take the trainer's advice ({@link #advise})
 * within their purse, by the same rules (D31). Every number is a <b>placeholder</b> (D30); baths, the table and the
 * drink rule rest on RECRUITMENT_1888-1900.md 6.3 and 6.6 only in kind (Turkish and brine baths of the 1880s are a
 * 6.6 gap; the Villa week of 1887 had walks, sprints, bed by 10).
 */
public final class TrainingMethods {

    public static final String ROADS = "roads";
    public static final String BALL = "ball";
    public static final String BATHS = "baths";
    public static final String TABLE = "table";
    public static final String DRINK = "drink";
    /** the kinds, in the order the screen shows them */
    public static final List<String> KINDS = List.of(ROADS, BALL, BATHS, TABLE, DRINK);

    /** placeholder (D30): ball practice in earnest is not done before this year (Needham 1901 keeps ball work light) */
    public static int ballFrom() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.on(null, null).getInt("league.ballTrainingFromYear");
    }
    /** placeholder (D30): the lost day's wage a working man is made good for, pence per man per day away */
    public static final int WAGE_PENCE_PER_MAN_DAY = 24;
    /** placeholder (D30): an AI club spends at most this share of its balance a week on its regime */
    public static final double AI_PURSE_SHARE = 0.01;
    private static final int PENCE_A_POUND = 240;
    /** placeholder (D30): a man who does not know a method gets this share of it */
    public static final double UNKNOWN_SHARE = 0.5;
    /** placeholder (D30): condition a man loses on the spree */
    public static final double SPREE_COST = 10;
    /** placeholder (D30): spirits a man loses on the spree */
    public static final double SPREE_SPIRITS = -1.5;
    /** placeholder (D30): spirits a day away gives (the change of air), scaled by the trainer */
    public static final double AWAY_SPIRITS_PER_DAY = 0.3;
    /** placeholder (D30): match-fitness days a day away gives */
    public static final double AWAY_SHARP_PER_DAY = 1.0;
    /** placeholder (D30): the trainer at his best takes this share off the spree chance (his eye on the men) */
    public static final double SPREE_WATCH = 0.4;
    /** the cuts of the regime's stars: how many of the five kinds are as the trainer advises (0..5) */
    public static final double[] FIT_CUTS = { 1, 2, 3, 4 };

    /**
     * One method.
     *
     * @param costPence per man a week
     * @param condition condition points a day, flat, on every fit man
     * @param sharp     match-fitness days a day (a man short of match fitness gets them back)
     * @param spirits   spirits a week
     * @param gain      times a session's condition gain (roads: physical sessions, ball: technical)
     * @param drift     times the session's trained share
     * @param injury    times the session's injury chance
     * @param spree     times the chance of a man going on the spree on a week away
     * @param minSkill  the judging skill (3..23) a trainer needs to know the method
     */
    public record Method(String id, String kind, int from, int costPence, double condition, double sharp,
            double spirits, double gain, double drift, double injury, double spree, int minSkill) {
        boolean neutral() {
            return costPence == 0 && condition == 0 && sharp == 0 && spirits == 0 && gain == 1 && drift == 1
                    && injury == 1 && spree == 1;
        }
    }

    /** What a day's regime does: flat condition, match-fitness days, weekly spirits and the session multipliers. */
    public record Day(double condition, double sharp, double spirits, double physicalGain, double technicalGain,
            double physicalDrift, double technicalDrift, double physicalInjury, double technicalInjury,
            double spree) {
    }

    private static final String G = "methods";
    private static final String R = "regime";
    /** TR-1: the code defaults; {@code training/tuning.json} (group methods) overrides them by era. */
    static final Map<String, List<Method>> DEFAULTS = methods();
    private static volatile long builtAt = -1;
    private static volatile Map<String, List<Method>> built = DEFAULTS;

    private TrainingMethods() {
    }

    private static Map<String, List<Method>> methods() {
        Map<String, List<Method>> m = new LinkedHashMap<>();
        m.put(ROADS, List.of(
                new Method("walks", ROADS, 1880, 0, 0, 0, 0, 1, 1, 1, 1, 3),
                new Method("long-walks", ROADS, 1880, 0, 0, 0, -0.3, 1.3, 1.15, 1.1, 1, 6),
                new Method("runs", ROADS, 1880, 0, 0, 0.3, -0.5, 1.2, 1.25, 1.3, 1, 12),
                // TR-7a placeholders (D30, for the research review): the drill of the gymnasts, from the 1890s
                new Method("swedish-drill", ROADS, 1891, 6, 0, 0.2, -0.3, 1.35, 1.3, 1.2, 1, 10)));
        m.put(BALL, List.of(
                new Method("ball-little", BALL, 1880, 0, 0, 0, 0, 0.8, 0.7, 0.8, 1, 3),
                new Method("ball-some", BALL, 1880, 0, 0, 0, 0, 1, 1, 1, 1, 3),
                new Method("ball-much", BALL, ballFrom(), 0, 0, 0.3, 0.2, 1.15, 1.4, 1.4, 1, 12)));
        m.put(BATHS, List.of(
                new Method("baths-none", BATHS, 1880, 0, 0, 0, 0, 1, 1, 1, 1, 3),
                new Method("brine-baths", BATHS, 1880, 12, 0.8, 0, 0.2, 1, 1, 1, 1, 6),
                new Method("turkish-baths", BATHS, 1880, 36, 1.4, 0, 0.3, 1, 1, 1, 1, 14),
                // TR-7a placeholder (D30): the rubbing-down by a masseur
                new Method("massage", BATHS, 1890, 20, 1.0, 0.1, 0.2, 1, 1, 1, 1, 8)));
        m.put(TABLE, List.of(
                new Method("table-plain", TABLE, 1880, 0, 0, 0, 0, 1, 1, 1, 1, 3),
                new Method("table-trainers", TABLE, 1880, 18, 0.5, 0, 0.2, 1, 1, 1, 1, 9),
                // TR-7a placeholder (D30): the dietary rules of the 'scientific' trainer
                new Method("scientific-diet", TABLE, 1893, 24, 0.8, 0.1, 0.2, 1.05, 1.05, 1, 1, 13)));
        m.put(DRINK, List.of(
                new Method("drink-allowed", DRINK, 1880, 0, 0, 0, 0, 1, 1, 1, 1, 3),
                new Method("temperance", DRINK, 1880, 0, 0.4, 0.1, -0.6, 1, 1, 1, 0.4, 6)));
        return m;
    }

    private static Method tuned(Method d) {
        String i = d.id();
        return new Method(i, d.kind(), (int) Math.round(TrainingTuning.num(G, i + "-from", d.from())),
                (int) Math.round(TrainingTuning.num(G, i + "-cost-pence", d.costPence())),
                TrainingTuning.num(G, i + "-condition", d.condition()), TrainingTuning.num(G, i + "-sharp", d.sharp()),
                TrainingTuning.num(G, i + "-spirits", d.spirits()), TrainingTuning.num(G, i + "-gain", d.gain()),
                TrainingTuning.num(G, i + "-drift", d.drift()), TrainingTuning.num(G, i + "-injury", d.injury()),
                TrainingTuning.num(G, i + "-spree", d.spree()),
                (int) Math.round(TrainingTuning.num(G, i + "-min-skill", d.minSkill())));
    }

    private static Map<String, List<Method>> table() {
        long now = TrainingTuning.stamp();
        if (now != builtAt) {
            Map<String, List<Method>> m = new LinkedHashMap<>();
            for (Map.Entry<String, List<Method>> e : DEFAULTS.entrySet()) {
                List<Method> l = new ArrayList<>();
                for (Method d : e.getValue()) {
                    l.add(tuned(d));
                }
                m.put(e.getKey(), List.copyOf(l));
            }
            built = m;
            builtAt = now;
        }
        return built;
    }

    /** @return the methods of that kind in data order (the neutral one is the one the era's week already is) */
    public static List<Method> of(String kind) {
        return table().getOrDefault(kind, List.of());
    }

    /** @return the ids of every method (the code's list; the data tunes their numbers, not which exist) */
    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (List<Method> l : DEFAULTS.values()) {
            for (Method m : l) {
                out.add(m.id());
            }
        }
        return out;
    }

    /** @return the placeholder of the regime group: wage per man a day away, pence */
    public static int wagePencePerManDay() {
        return (int) Math.round(TrainingTuning.num(R, "wage-pence-per-man-day", WAGE_PENCE_PER_MAN_DAY));
    }

    private static double aiPurseShare() {
        return TrainingTuning.num(R, "ai-purse-share", AI_PURSE_SHARE);
    }

    private static double unknownShare() {
        return TrainingTuning.num(R, "unknown-share", UNKNOWN_SHARE);
    }

    private static double spreeCost() {
        return TrainingTuning.num(R, "spree-cost", SPREE_COST);
    }

    private static double spreeSpirits() {
        return TrainingTuning.num(R, "spree-spirits", SPREE_SPIRITS);
    }

    private static double awaySpiritsPerDay() {
        return TrainingTuning.num(R, "away-spirits-per-day", AWAY_SPIRITS_PER_DAY);
    }

    private static double awaySharpPerDay() {
        return TrainingTuning.num(R, "away-sharp-per-day", AWAY_SHARP_PER_DAY);
    }

    private static double spreeWatch() {
        return TrainingTuning.num(R, "spree-watch", SPREE_WATCH);
    }

    /** @return the method with that id, or null */
    public static Method byId(String id) {
        for (List<Method> list : table().values()) {
            for (Method m : list) {
                if (m.id().equals(id)) {
                    return m;
                }
            }
        }
        return null;
    }

    /** @return the methods of that kind that have reached this club by that year (TR-7a: later the further it is) */
    public static List<Method> available(Club club, String kind, int year) {
        List<Method> out = new ArrayList<>();
        for (Method m : of(kind)) {
            if (MethodArrivals.has(club, m, year)) {
                out.add(m);
            }
        }
        return out;
    }

    /** @return the methods of that kind the era has in that year (where they began; no district lag) */
    public static List<Method> available(String kind, int year) {
        List<Method> out = new ArrayList<>();
        for (Method m : of(kind)) {
            if (year >= m.from()) {
                out.add(m);
            }
        }
        return out;
    }

    /** @return the neutral method of a kind (what nothing chosen means) */
    public static Method neutral(String kind) {
        for (Method m : of(kind)) {
            if (m.neutral()) {
                return m;
            }
        }
        return of(kind).get(0);
    }

    /** @return the method the club has set in that kind (the neutral one when none, or not in the era yet) */
    public static Method methodOf(Club club, String kind, int year) {
        ClubTraining t = club != null ? club.getTraining() : null;
        Method m = t != null ? byId(t.getRegime().get(kind)) : null;
        return m != null && kind.equals(m.kind()) && MethodArrivals.has(club, m, year) ? m : neutral(kind);
    }

    /** The secretary sets a method (its kind is the key); false when the era does not have it yet. */
    public static boolean set(Club club, String id, int year) {
        Method m = byId(id);
        if (m == null || !MethodArrivals.has(club, m, year)) {
            return false;
        }
        ClubTraining t = Training.of(club);
        t.getRegime().put(m.kind(), m.id());
        t.setTrainerRegime(false); // SHEET-METHODS: his own from now on
        t.setRegimeLapsed(false);
        return true;
    }

    /** The regime goes back to the neutral methods. */
    public static void clear(Club club) {
        Training.of(club).getRegime().clear();
        Training.of(club).setTrainerRegime(false); // SHEET-METHODS: none, by his word
    }

    // ---------------------------------------------------------------------------------------------- the trainer

    /** @return the trainer's judging skill for that kind (physical, or technical for the ball), -1 without one */
    static int skillFor(SaveGame game, Club club, String kind) {
        return Training.trainerSkill(game, club, BALL.equals(kind) ? TrainingRules.TECHNICAL : TrainingRules.PHYSICAL);
    }

    /** @return true when the club's trainer knows the method (the neutral ones everybody knows) */
    public static boolean knows(SaveGame game, Club club, Method m) {
        return m.neutral() || skillFor(game, club, m.kind()) >= m.minSkill();
    }

    /**
     * @return how much of the method the club gets: the trainer's scale (trainer-scale-min..max by his skill, the
     *         no-trainer scale without one), halved when he does not know the method; 1 for a neutral method
     */
    public static double scale(SaveGame game, Club club, Method m, TrainingRules rules) {
        if (m.neutral()) {
            return 1;
        }
        double s = Training.trainerScale(game, club,
                BALL.equals(m.kind()) ? TrainingRules.TECHNICAL : TrainingRules.PHYSICAL, rules);
        return knows(game, club, m) ? s : s * unknownShare();
    }

    /** @return the club's regime in that year, scaled by its trainer (the same for every man, every day) */
    public static Day day(SaveGame game, Club club, int year, TrainingRules rules) {
        double cond = 0;
        double sharp = 0;
        double spirits = 0;
        double spree = 1;
        double pg = 1;
        double tg = 1;
        double pd = 1;
        double td = 1;
        double pi = 1;
        double ti = 1;
        for (String kind : KINDS) {
            Method m = methodOf(club, kind, year);
            if (m.neutral()) {
                continue;
            }
            double s = scale(game, club, m, rules);
            cond += m.condition() * s;
            sharp += m.sharp() * s;
            spirits += m.spirits() > 0 ? m.spirits() * s : m.spirits();
            spree *= m.spree();
            // a better man gets more of the gain and less of the harm
            double g = 1 + (m.gain() - 1) * s;
            double d = 1 + (m.drift() - 1) * s;
            double i = 1 + (m.injury() - 1) * (1.5 - 0.5 * s);
            if (BALL.equals(kind)) {
                tg *= g;
                td *= d;
                ti *= i;
            } else if (ROADS.equals(kind)) {
                pg *= g;
                pd *= d;
                pi *= i;
            }
        }
        return new Day(cond, sharp, spirits, pg, tg, pd, td, pi, ti, spree);
    }

    /** @return the pence a week of one method costs a squad of that size */
    public static int weekCostPence(Method m, int men) {
        return m.costPence() * men;
    }

    /** @return the pence a week the club's regime costs (per man in the squad) */
    public static int weekCostPence(Club club, int year) {
        int perMan = 0;
        for (String kind : KINDS) {
            perMan += methodOf(club, kind, year).costPence();
        }
        return perMan * squadSize(club);
    }

    public static int squadSize(Club club) {
        int men = 0;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                men++;
            }
        }
        return men;
    }

    // -------------------------------------------------------------------------------------------- the Monday step

    /**
     * Monday: the regime of the new week is paid (one off, the club's other expenses); a club that cannot pay drops
     * back to the neutral methods and says so ({@code regimeLapsed}); then every man takes the week's spirits.
     */
    static void startWeek(SaveGame game, Club club, ClubTraining t, LocalDateTime today, TrainingRules rules) {
        int year = today.getYear();
        int cost = weekCostPence(club, year);
        if (cost > 0) {
            BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
            if (balance.compareTo(Shortlists.pounds(cost)) < 0) {
                t.getRegime().clear();
                t.setRegimeLapsed(true);
            } else {
                Training.bookCost(club, cost, today, today.plusDays(7)); // a week's record, not a single day's one-off
            }
        }
        Day fx = day(game, club, year, rules);
        if (fx.spirits() != 0) {
            for (Player p : club.getPlayers()) {
                if (p != null) {
                    Spirits.shift(p, fx.spirits());
                }
            }
        }
    }

    /** One day's regime on a man: a little match fitness back for a fit man short of it (never past that day). */
    static void applyDay(Day fx, Player p, LocalDate day) {
        sharpen(p, fx.sharp(), day);
    }

    static void sharpen(Player p, double days, LocalDate day) {
        if (p == null || days <= 0 || p.getLastGameOn() == null || !Availability.isAvailable(p)
                || MatchFitness.of(p, day) >= 100) {
            return;
        }
        LocalDateTime moved = p.getLastGameOn().plusMinutes(Math.round(days * 24 * 60));
        LocalDateTime cap = day.atStartOfDay();
        p.setLastGameOn(moved.isAfter(cap) ? cap : moved);
    }

    /** A day of a week away: the change of air gives a fit man spirits and match fitness, by his trainer's scale. */
    static void applyAway(SaveGame game, Club club, Player p, LocalDate day, TrainingRules rules) {
        applyAway(game, club, p, day, rules, 1);
    }

    /** TR-4b: as above, the venue's tier scaling the spirits of the change of air. */
    static void applyAway(SaveGame game, Club club, Player p, LocalDate day, TrainingRules rules,
            double spiritsMul) {
        if (p == null || !Availability.isAvailable(p)) {
            return;
        }
        double s = Training.trainerScale(game, club, TrainingRules.PHYSICAL, rules);
        Spirits.shift(p, awaySpiritsPerDay() * s * spiritsMul);
        sharpen(p, awaySharpPerDay() * s, day);
    }

    /**
     * A day of a week away: each fit man may go on the spree ({@link #spreeChance}, one draw per man in squad order
     * from {@code rng}): he loses {@link #SPREE_COST} condition and {@code SPREE_SPIRITS} spirits.
     *
     * @return the men who did
     */
    static List<Player> spree(SaveGame game, Club club, String weekId, LocalDate day,
            com.rndmodgames.futtoboru.engine.random.RandomSource rng, TrainingRules rules) {
        List<Player> out = new ArrayList<>();
        double chance = spreeChance(game, club, weekId, day.getYear(), rules);
        for (Player p : club.getPlayers()) {
            if (p != null && Availability.isAvailable(p) && rng.nextDouble() < chance) {
                Training.setCondition(p, Training.conditionOf(p, rules) - spreeCost());
                Spirits.shift(p, spreeSpirits());
                out.add(p);
            }
        }
        return out;
    }

    // -------------------------------------------------------------------------------------------- the spree

    /** @return the chance a man goes on the spree on a day away (placeholder per week id; the drink rule and the trainer move it) */
    public static double spreeChance(SaveGame game, Club club, String weekId, int year, TrainingRules rules) {
        double base = AwayVenues.spreeBase(weekId); // placeholder (D30) per tier: the seaside tempts more, the spa steadies
        double drink = day(game, club, year, rules).spree();
        int skill = Training.trainerSkill(game, club, TrainingRules.PHYSICAL);
        double f = skill < 0 ? 0 : Math.max(0, Math.min(1, (skill - StaffJudgement.MIN)
                / (double) (StaffJudgement.MAX - StaffJudgement.MIN)));
        return base * drink * (1 - spreeWatch() * f);
    }

    // ------------------------------------------------------------------------------------------------ the advice

    /** the trainer's reading of a method's worth (placeholder weights, D30) */
    static double value(Method m) {
        return m.condition() * 10 + m.sharp() * 5 + m.spirits() * 3 + (m.gain() - 1) * 10 + (m.drift() - 1) * 10
                - (m.injury() - 1) * 6;
    }

    /**
     * The trainer's advice: in each kind the method he knows that is worth most by his reading, within
     * {@code purseWeeklyPence} for the whole regime. A club without a trainer is advised nothing (the neutral methods).
     */
    public static Map<String, String> advise(SaveGame game, Club club, int year, long purseWeeklyPence) {
        return advise(game, club, year, purseWeeklyPence, java.util.Set.of());
    }

    /** TR-6a: as {@link #advise(SaveGame, Club, int, long)}, skipping {@code skip} kinds (the neutral method stays). */
    public static Map<String, String> advise(SaveGame game, Club club, int year, long purseWeeklyPence,
            java.util.Set<String> skip) {
        return advise(game, club, year, purseWeeklyPence, skip, null);
    }

    /**
     * TR-7a: as above for an AI club of {@code profile}, which takes a method up only {@link MethodArrivals#delay}
     * years after it has reached the club (null: the player's advice, every open method counts).
     */
    public static Map<String, String> advise(SaveGame game, Club club, int year, long purseWeeklyPence,
            java.util.Set<String> skip, String profile) {
        Map<String, String> out = new LinkedHashMap<>();
        boolean trainer = StaffRoles.trainerOf(game, club) != null;
        int men = squadSize(club);
        long left = purseWeeklyPence;
        for (String kind : KINDS) {
            Method best = neutral(kind);
            if (trainer && !skip.contains(kind)) {
                double bestValue = value(best);
                for (Method m : available(club, kind, year)) {
                    long cost = (long) m.costPence() * men;
                    if (m == best || !knows(game, club, m) || cost > left
                            || !MethodArrivals.adopted(club, m, year, profile)) {
                        continue;
                    }
                    double v = value(m);
                    if (v > bestValue + 1e-9) {
                        best = m;
                        bestValue = v;
                    }
                }
            }
            left -= (long) best.costPence() * men;
            out.put(kind, best.id());
        }
        return out;
    }

    /** @return the advice for the purse of the club's balance ({@link #AI_PURSE_SHARE} of it a week) */
    public static Map<String, String> adviceFor(SaveGame game, Club club, int year) {
        return adviceFor(game, club, year, null);
    }

    /** TR-6a: the advice for the purse and the kinds a profile spends on (null: the plain advice). */
    public static Map<String, String> adviceFor(SaveGame game, Club club, int year, String profile) {
        double balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).doubleValue();
        // FIX-AIDEBT3: a pound is 240 pence (it was reckoned at 100, a purse of 0.42 % of the balance)
        return advise(game, club, year, Math.max(0, Math.round(balance * PENCE_A_POUND * aiPurseShare()
                * TrainingProfiles.purseTimes(profile))), TrainingProfiles.skipKinds(profile), profile);
    }

    /** AI clubs: the regime is the trainer's advice within the purse (the player's own rules, D31). */
    static void aiSet(SaveGame game, Club club, int year) {
        ClubTraining t = Training.of(club);
        t.getRegime().clear();
        for (Map.Entry<String, String> e : adviceFor(game, club, year, TrainingProfiles.of(club)).entrySet()) {
            if (!neutral(e.getKey()).id().equals(e.getValue())) {
                t.getRegime().put(e.getKey(), e.getValue());
            }
        }
    }

    /**
     * SHEET-METHODS (D31): an untouched player's club: its trainer sets the methods as an AI club's does ({@link #aiSet}:
     * its profile and purse), until the player picks or clears one. Without it his men never had the table, the baths and the drink
     * rule every rival's had, and their condition stood points lower all season.
     */
    static void trainerSet(SaveGame game, Club club, int year) {
        ClubTraining t = Training.of(club);
        if (!t.isTrainerRegime()) {
            return;
        }
        aiSet(game, club, year);
        t.setTrainerRegime(true);
    }

    /** @return the kinds in which the club's regime is not what the trainer would advise (his Monday note) */
    public static List<String> changesHeWouldMake(SaveGame game, Club club, int year) {
        List<String> out = new ArrayList<>();
        if (StaffRoles.trainerOf(game, club) == null) {
            return out;
        }
        // SHEET-METHODS: methods he set himself are judged as he chose them (he never argues with his own work)
        boolean his = Training.of(club).isTrainerRegime() && !Training.of(club).getRegime().isEmpty();
        Map<String, String> advice = adviceFor(game, club, year, his ? TrainingProfiles.of(club) : null);
        for (String kind : KINDS) {
            if (!methodOf(club, kind, year).id().equals(advice.get(kind))) {
                out.add(kind);
            }
        }
        return out;
    }

    /** @return how many of the five kinds are set as the trainer would advise */
    public static int agreeing(SaveGame game, Club club, int year) {
        return KINDS.size() - changesHeWouldMake(game, club, year).size();
    }

    /** @return the bundle key of the word for a regime that agrees with the advice in this many kinds */
    public static String fitKey(int agreeing) {
        return "training_regime_fit_" + Math.max(1, Math.min(5, agreeing));
    }

    /** @return the trainer who gives this club's advice, or null */
    public static Person trainer(SaveGame game, Club club) {
        return StaffRoles.trainerOf(game, club);
    }
}
