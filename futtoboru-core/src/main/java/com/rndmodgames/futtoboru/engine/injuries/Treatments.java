package com.rndmodgames.futtoboru.engine.injuries;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.Treatment;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.vices.VicesTuning;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MED-01: the treatment of a man hurt in a match. The secretary chooses in the injury letter, for each man:
 * <ul>
 * <li>{@link Option#REST} the trainer's sponge and rest: free, the normal days out (the trainer's rubbing down,
 * RECRUITMENT_1888-1900.md 6.3, already cut them, G-09);</li>
 * <li>{@link Option#DOCTOR} a bone-setter or doctor: a fee by the injury, fewer days, with a chance the setting goes
 * wrong and he is out longer;</li>
 * <li>{@link Option#PLAY} playing him through it: no days off, with a chance (by the injury) that it gives way after
 * {@link #PLAY_BREAKS_AFTER_DAYS} days and he is out longer than if he had rested.</li>
 * </ul>
 * An unanswered letter takes the committee's choice after {@link #REPLY_DAYS} days ({@link #advise}); AI clubs choose at
 * once by the same rule (D31), weighing the fee against the club's money and the man's place in the best eleven. The
 * fee is booked as a one-off expense (other expenses, {@link Shortlists#ONE_OFF}). Whether a treatment goes wrong is
 * one draw taken when he is hurt ({@code treatment:<club>:<man>:<day>}), so the choice needs no dice and the same seed
 * gives the same game.
 *
 * <p>All numbers are <b>placeholders</b> (D30): VH-1 (docs/data/history/VICES_HEALTH_1888-92.md) found no sourced
 * treatment fees, rates or recovery times for 1888-92 (finding 14: durations are placeholder). The guinea and half
 * guinea follow the period's habit of quoting professional fees in guineas (unsourced for football).
 */
public final class Treatments {

    /**
     * The treatments. The first three are the 1888 ones and keep their names in saves; the later two are the 1946-on
     * additions (FIX-TREAT65). Which of them a club is offered on a day, and in which words, is the data of
     * {@code health/treatments.json} ({@link TreatmentOptions}).
     */
    public enum Option {
        REST, DOCTOR, PLAY,
        /** A cortisone injection: plays on like {@link #PLAY}, with the risk of it giving way. */
        CORTISONE,
        /** A cartilage operation: works like {@link #DOCTOR} (a fee, other days out, a chance it goes wrong). */
        OPERATION;

        /** @return the way this option works: REST, DOCTOR (a fee and other days) or PLAY (no days off, may give way) */
        public Option behaviour() {
            return switch (this) {
                case CORTISONE -> PLAY;
                case OPERATION -> DOCTOR;
                default -> this;
            };
        }

        /** @return the option saved under that name, or REST when the name is not one (an old or damaged save) */
        public static Option ofSaved(String name) {
            for (Option o : values()) {
                if (o.name().equals(name)) {
                    return o;
                }
            }
            return REST;
        }
    }

    /** The choice of a man no longer at his club when the treatment is settled. */
    public static final String VOID = "VOID";

    /** Days the injury letter waits; then the committee chooses (placeholder, D30). */
    public static final int REPLY_DAYS = 3;
    /** The bone-setter's days out, as a share of the rest's (placeholder). */
    static final double DOCTOR_DAYS_SHARE = 0.6;
    /** The chance the setting goes wrong (placeholder). */
    static final double DOCTOR_WRONG_CHANCE = 0.15;
    /** Days out when the setting goes wrong, as a share of the rest's (placeholder). */
    static final double DOCTOR_WRONG_SHARE = 1.4;
    /** Days a man played through it lasts before a bad injury gives way (placeholder). */
    public static final int PLAY_BREAKS_AFTER_DAYS = 7;
    /** Days out when it gives way, as a share of the rest's (placeholder). */
    static final double PLAY_WORSE_SHARE = 1.75;
    /** The AI and the committee rest a man with this many days left or fewer (placeholder). */
    static final int NEARLY_WELL_DAYS = 2;
    /** The AI and the committee: the best this many men by ability are "one of the eleven". */
    static final int BEST_ELEVEN = 11;
    /** The AI and the committee send for the bone-setter for a man out at least this long (placeholder). */
    static final int DOCTOR_MIN_DAYS = 14;
    /** The AI and the committee play a man through an injury of at most this many days left (placeholder). */
    static final int PLAY_MAX_DAYS = 7;
    /** ... and only when the risk is at most this (placeholder). */
    static final double PLAY_MAX_RISK = 0.35;
    /** The fee is affordable when the balance is at least this many fees (placeholder). */
    static final int AFFORD_TIMES = 20;
    /** Settled treatments are kept this many days, then dropped from the save. */
    static final int KEEP_DAYS = 120;

    /** What an option does for this man: days out from the match, fee, risk, and days out if it goes wrong. */
    public record Effect(Option option, int days, BigDecimal cost, double risk, int wrongDays) {
    }

    /** The rule's choice and the bundle key of its reason. */
    public record Advice(Option option, String whyKey) {
    }

    private Treatments() {
    }

    // ------------------------------------------------------------------------------------------------ numbers

    /** @return the bone-setter's fee for this injury, in pence (placeholder: half a guinea, a guinea, two guineas) */
    static int doctorFeePence(InjuryKind kind) {
        if (kind == InjuryKind.CARRIED_OFF) {
            return 504;
        }
        return kind == InjuryKind.PASSENGER ? 252 : 126;
    }

    /** @return the chance an injury played through gives way (placeholder) */
    static double playRisk(InjuryKind kind) {
        if (kind == InjuryKind.CARRIED_OFF) {
            return 0.6;
        }
        return kind == InjuryKind.PASSENGER ? 0.35 : 0.15;
    }

    /** @return what {@code option} does for the man of {@code t} (days counted from the match day) */
    /** VH-2a: the code defaults of the "treatments" tuning group (health/tuning.json overlays them per era). */
    public static Map<String, Double> codeDefaults() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("doctor-days-share", (double) DOCTOR_DAYS_SHARE);
        m.put("doctor-wrong-chance", (double) DOCTOR_WRONG_CHANCE);
        m.put("doctor-wrong-share", (double) DOCTOR_WRONG_SHARE);
        m.put("play-breaks-after-days", (double) PLAY_BREAKS_AFTER_DAYS);
        m.put("play-worse-share", (double) PLAY_WORSE_SHARE);
        m.put("nearly-well-days", (double) NEARLY_WELL_DAYS);
        m.put("doctor-min-days", (double) DOCTOR_MIN_DAYS);
        m.put("play-max-days", (double) PLAY_MAX_DAYS);
        m.put("play-max-risk", (double) PLAY_MAX_RISK);
        m.put("afford-times", (double) AFFORD_TIMES);
        m.put("keep-days", (double) KEEP_DAYS);
        m.put("reply-days", (double) REPLY_DAYS);
        return m;
    }

    private static int tuned(String key, int fallback) {
        return (int) Math.round(VicesTuning.num("treatments", key, fallback));
    }

    private static double tunedNum(String key, double fallback) {
        return VicesTuning.num("treatments", key, fallback);
    }

    /** @return the day the treatment's era follows: the day he was hurt */
    static LocalDate dayOf(Treatment t) {
        return t != null && t.getHurtOn() != null ? t.getHurtOn().toLocalDate() : null;
    }

    /** DC-05: the country of the man's club (a treatment's {@code countries} scope), or null when unknown */
    static String countryOf(Treatment t) {
        if (t == null || t.getClubId() == null) {
            return null;
        }
        com.rndmodgames.futtoboru.system.DatabaseLoader loader = com.rndmodgames.futtoboru.system.DatabaseLoader
                .getInstance();
        Club club = loader != null ? loader.getClubById(t.getClubId()) : null;
        return club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    /** @return the options a man hurt like this may be given, in letter order (the era's set, the injury's filter) */
    public static List<Option> options(Treatment t) {
        InjuryKind kind = t.getKindEnum();
        int base = t.getBaseDays() != null ? t.getBaseDays() : 0;
        boolean knee = isKnee(t);
        List<Option> out = new ArrayList<>();
        for (TreatmentOptions.Spec s : TreatmentOptions.on(dayOf(t), countryOf(t))) {
            if (s.offeredFor(kind, knee, base) && !out.contains(s.option())) {
                out.add(s.option());
            }
        }
        if (out.isEmpty()) {
            out.add(Option.REST);
        }
        return out;
    }

    /** @return the options of that day, whatever the injury (the era's set) */
    public static List<Option> options(LocalDate day) {
        List<Option> out = new ArrayList<>();
        for (TreatmentOptions.Spec s : TreatmentOptions.on(day)) {
            if (!out.contains(s.option())) {
                out.add(s.option());
            }
        }
        return out;
    }

    /**
     * @return true when his injury is a knee: a quarter of the men who are out at all, by the digits of the draw taken
     *         when he was hurt (placeholder, D30: no injury site is kept); a knock never is
     */
    public static boolean isKnee(Treatment t) {
        if (t == null || t.getLuck() == null || t.getKindEnum() == InjuryKind.KNOCK) {
            return false;
        }
        return (int) (t.getLuck() * 10000) % 4 == 0;
    }

    /** @return the era's words and numbers of {@code option} for this man */
    static TreatmentOptions.Spec spec(Treatment t, Option option) {
        return TreatmentOptions.specFor(option, dayOf(t), countryOf(t));
    }

    public static Effect effect(Treatment t, Option option) {
        int base = t.getBaseDays() != null ? t.getBaseDays() : 0;
        InjuryKind kind = t.getKindEnum();
        TreatmentOptions.Spec spec = spec(t, option);
        return switch (option.behaviour()) {
            case DOCTOR -> {
                double share = spec.daysShare() != null ? spec.daysShare() : tunedNum("doctor-days-share", DOCTOR_DAYS_SHARE);
                double wrongShare = spec.wrongShare() != null ? spec.wrongShare()
                        : tunedNum("doctor-wrong-share", DOCTOR_WRONG_SHARE);
                Integer fee = spec.feePence().get(kind);
                yield new Effect(option, Math.max(1, (int) Math.round(base * share)),
                        Shortlists.pounds(fee != null ? fee : doctorFeePence(kind)),
                        spec.wrongChance() != null ? spec.wrongChance() : tunedNum("doctor-wrong-chance", DOCTOR_WRONG_CHANCE),
                        Math.max(base + 1, (int) Math.round(base * wrongShare)));
            }
            case PLAY -> {
                Double risk = spec.risk().get(kind);
                double wrongShare = spec.wrongShare() != null ? spec.wrongShare()
                        : tunedNum("play-worse-share", PLAY_WORSE_SHARE);
                yield new Effect(option, 0, BigDecimal.ZERO, risk != null ? risk : playRisk(kind),
                        Math.max(base + 1, (int) Math.round(base * wrongShare)));
            }
            default -> new Effect(option, base, BigDecimal.ZERO, 0, base);
        };
    }

    /** @return the days left from {@code today} with this option when it goes right (never below 0) */
    public static int daysLeft(Treatment t, Option option, LocalDate today) {
        if (t.getHurtOn() == null || today == null) {
            return effect(t, option).days();
        }
        LocalDate back = t.getHurtOn().toLocalDate().plusDays(effect(t, option).days());
        return (int) Math.max(0, ChronoUnit.DAYS.between(today, back));
    }

    /** @return the risk as 1-5 stars of safety: 5 none, 4 small, 3 fair, 2 serious, 1 grave (D46) */
    public static int safetyStars(double risk) {
        if (risk <= 0) {
            return 5;
        }
        if (risk < 0.2) {
            return 4;
        }
        if (risk < 0.35) {
            return 3;
        }
        return risk < 0.5 ? 2 : 1;
    }

    /** @return the bundle key of the risk's word (the same bands as {@link #safetyStars}) */
    public static String riskKey(double risk) {
        return switch (safetyStars(risk)) {
            case 5 -> "treat_risk_none";
            case 4 -> "treat_risk_small";
            case 3 -> "treat_risk_fair";
            case 2 -> "treat_risk_serious";
            default -> "treat_risk_grave";
        };
    }

    /** @return days out in words: "none", "5 days", "about 3 weeks" */
    public static String daysText(int days) {
        if (days <= 0) {
            return LanguageModLoader.getValue("treat_days_none");
        }
        if (days < 14) {
            return LanguageModLoader.format("treat_days", days);
        }
        return LanguageModLoader.format("treat_weeks", (int) Math.round(days / 7.0));
    }

    /** @return the bundle key of the option's 1888 name (see {@link #nameKey(Treatment, Option)} for the era's) */
    public static String nameKey(Option o) {
        return TreatmentOptions.specFor(o, LocalDate.of(1888, 10, 1)).nameKey();
    }

    /** @return the bundle key of the option's name in the era this man was hurt in */
    public static String nameKey(Treatment t, Option o) {
        return spec(t, o).nameKey();
    }

    /** @return the option's "why" line for this man: what it gains and what it risks, with his numbers */
    public static String whyLine(Treatment t, Option o) {
        Effect e = effect(t, o);
        String key = spec(t, o).whyKey();
        return switch (o.behaviour()) {
            case DOCTOR -> LanguageModLoader.format(key, daysText(e.days()), daysText(e.wrongDays()));
            case PLAY -> LanguageModLoader.format(key, tuned("play-breaks-after-days", PLAY_BREAKS_AFTER_DAYS),
                    daysText(e.wrongDays()));
            default -> LanguageModLoader.format(key, daysText(e.days()));
        };
    }

    // ------------------------------------------------------------------------------------------------ the rule

    /** @return true when {@code p} is one of his club's best {@link #BEST_ELEVEN} men by ability (ties by id) */
    public static boolean oneOfTheEleven(Club club, Player p) {
        if (club == null || club.getPlayers() == null || p == null) {
            return false;
        }
        List<Player> men = new ArrayList<>();
        for (Player q : club.getPlayers()) {
            if (q != null && q.getId() != null) {
                men.add(q);
            }
        }
        men.sort(Comparator.comparingDouble((Player q) -> -ContractTerms.ability(q)).thenComparing(Player::getId));
        int rank = men.indexOf(p);
        return rank >= 0 && rank < BEST_ELEVEN;
    }

    /**
     * The committee's choice and every AI club's (D31): rest a man who is not one of the eleven or is nearly well;
     * send for the bone-setter for one of the eleven out {@link #DOCTOR_MIN_DAYS} days or more when the club can
     * afford {@link #AFFORD_TIMES} fees; play one of the eleven through an injury of {@link #PLAY_MAX_DAYS} days or
     * less when the risk is at most {@link #PLAY_MAX_RISK}; else rest. No dice.
     */
    public static Advice advise(SaveGame game, Treatment t, LocalDate today) {
        Club club = game.getClubById(t.getClubId());
        Player p = playerOf(game, t);
        int left = daysLeft(t, Option.REST, today);
        if (left <= tuned("nearly-well-days", NEARLY_WELL_DAYS) || p == null) {
            return new Advice(Option.REST, "treat_why_nearly_well");
        }
        if (!oneOfTheEleven(club, p)) {
            return new Advice(Option.REST, "treat_why_not_eleven");
        }
        List<Option> offered = options(t);
        Option surgeon = firstOf(offered, Option.OPERATION, Option.DOCTOR);
        if (left >= tuned("doctor-min-days", DOCTOR_MIN_DAYS) && surgeon != null) {
            BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club);
            BigDecimal fee = effect(t, surgeon).cost();
            return balance.compareTo(fee.multiply(BigDecimal.valueOf(tuned("afford-times", AFFORD_TIMES)))) >= 0
                    ? new Advice(surgeon, "treat_why_doctor_eleven")
                    : new Advice(Option.REST, "treat_why_cannot_afford");
        }
        Option playOn = firstOf(offered, Option.CORTISONE, Option.PLAY);
        if (playOn != null && left <= tuned("play-max-days", PLAY_MAX_DAYS)
                && effect(t, playOn).risk() <= tunedNum("play-max-risk", PLAY_MAX_RISK)) {
            return new Advice(playOn, "treat_why_play_short");
        }
        String rest = spec(t, Option.REST).whyRestKey();
        return new Advice(Option.REST, rest != null ? rest : "treat_why_rest");
    }

    /** @return the first of {@code wanted} that is offered, or null */
    private static Option firstOf(List<Option> offered, Option... wanted) {
        for (Option o : wanted) {
            if (offered.contains(o)) {
                return o;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ opening

    /**
     * Opens the treatment of a man just hurt ({@code baseDays} > 0). The player's club ({@code human}) waits for the
     * letter's answer until {@link #REPLY_DAYS} days after {@code today}; an AI club chooses at once.
     *
     * @return the record (in the save)
     */
    public static Treatment open(SaveGame game, Club club, Player p, InjuryKind kind, LocalDateTime hurtOn, int baseDays,
            Long matchId, RandomSource root, boolean human, LocalDateTime today, MessageManager messages) {
        Treatment t = new Treatment();
        t.setId(nextId(game));
        t.setClubId(club.getId());
        t.setPlayerId(p.getId());
        t.setMatchId(matchId);
        t.setKind(kind.dataId());
        t.setHurtOn(hurtOn.toLocalDate().atStartOfDay());
        t.setBaseDays(baseDays);
        RandomSource r = root != null
                ? root.fork("treatment:" + club.getId() + ":" + p.getId() + ":" + hurtOn.toLocalDate()) : null;
        t.setLuck(r != null ? r.nextDouble() : 1.0);
        game.getTreatments().add(t);
        if (human) {
            t.setDecideBy(today.toLocalDate().plusDays(tuned("reply-days", REPLY_DAYS)).atTime(23, 59, 59));
        } else {
            choose(game, t, advise(game, t, today.toLocalDate()).option(), today, false, messages);
        }
        return t;
    }

    private static long nextId(SaveGame game) {
        long max = 0;
        for (Treatment t : game.getTreatments()) {
            if (t.getId() != null) {
                max = Math.max(max, t.getId());
            }
        }
        return max + 1;
    }

    // ------------------------------------------------------------------------------------------------ choosing

    /**
     * Carries out the choice: the fee booked, his days out set (and the match record's, which says how long he is
     * really out), the chance of going wrong read from the draw taken when he was hurt.
     *
     * @return true when the treatment was open and is now settled
     */
    public static boolean choose(SaveGame game, Treatment t, Option option, LocalDateTime today, boolean byCommittee,
            MessageManager messages) {
        if (game == null || t == null || option == null || today == null || !t.isOpen()) {
            return false;
        }
        Club club = game.getClubById(t.getClubId());
        Player p = playerOf(game, t);
        String committeeWhy = byCommittee ? advise(game, t, today.toLocalDate()).whyKey() : null;
        t.setChosenOn(today);
        t.setByCommittee(byCommittee);
        if (club == null || p == null) {
            t.setChoice(VOID);
            return true;
        }
        t.setChoice(option.name());
        Effect e = effect(t, option);
        double luck = t.getLuck() != null ? t.getLuck() : 1.0;
        boolean wrong = luck < e.risk();
        t.setWentWrong(wrong);
        LocalDate hurt = t.getHurtOn().toLocalDate();
        switch (option.behaviour()) {
            case DOCTOR -> {
                book(club, e.cost(), today);
                t.setCost(e.cost());
                int days = wrong ? e.wrongDays() : e.days();
                LocalDate back = hurt.plusDays(days);
                if (back.isBefore(today.toLocalDate())) {
                    back = today.toLocalDate();
                }
                int out = (int) ChronoUnit.DAYS.between(hurt, back);
                t.setFinalDays(out);
                PlayerInjury injury = p.getInjury();
                if (injury != null && injury.getSince() != null && injury.getSince().toLocalDate().equals(hurt)) {
                    injury.setUntil(back.atStartOfDay());
                    injury.setDaysOut(out);
                }
                setRecordDays(club, t, out);
            }
            case PLAY -> {
                PlayerInjury injury = p.getInjury();
                if (injury != null && injury.getSince() != null && injury.getSince().toLocalDate().equals(hurt)) {
                    p.setInjury(null);
                }
                // he was out until today at most: the match record says so (a man the record says is out never plays)
                setRecordDays(club, t, (int) Math.max(0, ChronoUnit.DAYS.between(hurt, today.toLocalDate())));
                t.setFinalDays(0);
                if (wrong) {
                    t.setBreaksDownOn(today.toLocalDate().plusDays(tuned("play-breaks-after-days", PLAY_BREAKS_AFTER_DAYS)).atStartOfDay());
                }
            }
            default -> t.setFinalDays(e.days());
        }
        if (byCommittee && messages != null && club == game.getCurrentClub()) {
            messages.deliverMessage(letter(InjuryManager.MSG_TREATMENT,
                    LanguageModLoader.format("treat_committee_title", InjuryManager.nameOf(p)),
                    LanguageModLoader.format("treat_committee_text", InjuryManager.nameOf(p),
                            LanguageModLoader.getValue(nameKey(t, option)),
                            LanguageModLoader.getValue(committeeWhy)),
                    today));
        }
        return true;
    }

    /** @return the days out the match record should say for an AI club's man settled at once (0 when played through) */
    static int recordDays(Treatment t) {
        return Option.ofSaved(t.getChoice()).behaviour() == Option.PLAY ? 0 : t.getFinalDays() != null ? t.getFinalDays() : 0;
    }

    private static void setRecordDays(Club club, Treatment t, int days) {
        Match m = matchOf(club, t.getMatchId());
        if (m == null || t.getPlayerId() == null) {
            return;
        }
        Player p = null;
        for (Player q : club.getPlayers()) {
            if (q != null && t.getPlayerId().equals(q.getId())) {
                p = q;
            }
        }
        Long person = p != null && p.getPerson() != null ? p.getPerson().getId() : null;
        boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
        for (MatchInjury i : home ? m.getHomeInjuries() : m.getAwayInjuries()) {
            if (person != null && person.equals(i.getPersonId())) {
                i.setDaysOut(days);
            }
        }
    }

    private static Match matchOf(Club club, Long id) {
        if (id == null) {
            return null;
        }
        for (List<Match> list : java.util.Arrays.asList(club.getPlayedMatches(), club.getScheduledMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && id.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }

    /** Books the fee once: off the balance, into the season's and month's expenditure, a one-off record (other). */
    static void book(Club club, BigDecimal pounds, LocalDateTime now) {
        if (club == null || pounds == null || pounds.signum() <= 0) {
            return;
        }
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pounds); // ECO-06: in the club's own money
        ClubExpenses e = new ClubExpenses(club.getId(), now, now, Shortlists.ONE_OFF);
        e.setOtherExpenses(cost);
        e.setTag(com.rndmodgames.futtoboru.engine.vices.VicesForm.TAG_MEDICAL);
        e.calculateTotal();
        club.addExpense(e);
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.subtract(cost));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(cost));
        club.setMonthExpenditure(club.getMonthExpenditure().add(cost));
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * Once a day, before the recovery: unanswered letters take the committee's choice, a man played through a bad
     * injury breaks down on his day, and old settled records are dropped.
     */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null) {
            return;
        }
        LocalDate day = today.toLocalDate();
        VicesTuning.setDay(day);
        for (Treatment t : new ArrayList<>(game.getTreatments())) {
            if (t.isOpen() && t.getDecideBy() != null && day.isAfter(t.getDecideBy().toLocalDate())) {
                choose(game, t, advise(game, t, day).option(), today, true, messages);
            }
            if (t.getBreaksDownOn() != null && !day.isBefore(t.getBreaksDownOn().toLocalDate())) {
                breakDown(game, t, today, messages);
            }
        }
        game.getTreatments().removeIf(t -> !t.isOpen() && t.getBreaksDownOn() == null && t.getChosenOn() != null
                && ChronoUnit.DAYS.between(t.getChosenOn().toLocalDate(), day) > tuned("keep-days", KEEP_DAYS));
    }

    private static void breakDown(SaveGame game, Treatment t, LocalDateTime today, MessageManager messages) {
        LocalDate day = t.getBreaksDownOn().toLocalDate();
        t.setBreaksDownOn(null);
        Club club = game.getClubById(t.getClubId());
        Player p = playerOf(game, t);
        InjuryKind kind = t.getKindEnum();
        if (club == null || p == null || kind == null) {
            return;
        }
        int days = effect(t, Option.ofSaved(t.getChoice())).wrongDays();
        t.setFinalDays(days);
        PlayerInjury now = p.getInjury();
        if (now == null || now.getUntil() == null || now.getUntil().toLocalDate().isBefore(day.plusDays(days))) {
            p.setInjury(new PlayerInjury(kind, day.atStartOfDay(), days, t.getMatchId()));
        }
        if (messages != null && club == game.getCurrentClub()) {
            messages.deliverMessage(letter(InjuryManager.MSG_TREATMENT,
                    LanguageModLoader.format("treat_broke_title", InjuryManager.nameOf(p)),
                    LanguageModLoader.format("treat_broke_text", InjuryManager.nameOf(p), daysText(days),
                            GameFormat.mediumDate(day.plusDays(days))),
                    today));
        }
    }

    // ------------------------------------------------------------------------------------------------ lookups

    public static Player playerOf(SaveGame game, Treatment t) {
        Club club = game.getClubById(t.getClubId());
        if (club == null || club.getPlayers() == null || t.getPlayerId() == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && t.getPlayerId().equals(p.getId())) {
                return p;
            }
        }
        return null;
    }

    /** @return the treatments a letter asks about (the men of one injury letter), in order */
    public static List<Treatment> ofLetter(SaveGame game, Message letter) {
        List<Treatment> out = new ArrayList<>();
        if (game == null || letter == null || letter.getId() == null) {
            return out;
        }
        for (Treatment t : game.getTreatments()) {
            if (letter.getId().equals(t.getLetterId())) {
                out.add(t);
            }
        }
        return out;
    }

    /** @return true when every treatment of the letter is chosen (a letter with none is answered) */
    public static boolean answered(SaveGame game, Message letter) {
        for (Treatment t : ofLetter(game, letter)) {
            if (t.isOpen()) {
                return false;
            }
        }
        return true;
    }

    /** @return the settled treatment in words for the letter ("Sent for the bone-setter (£1 1s): back on 3 Oct.") */
    public static String doneText(SaveGame game, Treatment t) {
        Player p = playerOf(game, t);
        String name = p != null ? InjuryManager.nameOf(p) : "";
        if (VOID.equals(t.getChoice())) {
            return LanguageModLoader.format("treat_done_void", name);
        }
        Option o = Option.ofSaved(t.getChoice());
        TreatmentOptions.Spec spec = spec(t, o);
        String who = LanguageModLoader.getValue(t.isByCommittee() ? "treat_done_by_committee" : "treat_done_by_you");
        LocalDate hurt = t.getHurtOn() != null ? t.getHurtOn().toLocalDate() : null;
        int days = t.getFinalDays() != null ? t.getFinalDays() : 0;
        String back = hurt != null ? GameFormat.mediumDate(hurt.plusDays(days)) : "";
        return switch (o.behaviour()) {
            case DOCTOR -> LanguageModLoader.format(t.isWentWrong() && spec.doneWrongKey() != null
                    ? spec.doneWrongKey() : spec.doneKey(),
                    name, Money.format(t.getCost() != null ? t.getCost() : BigDecimal.ZERO), back, who);
            case PLAY -> LanguageModLoader.format(t.isWentWrong() && t.getBreaksDownOn() == null
                    && spec.doneWrongKey() != null ? spec.doneWrongKey() : spec.doneKey(), name, who);
            default -> LanguageModLoader.format(spec.doneKey(), name, back, who);
        };
    }

    private static Message letter(String type, String title, String text, LocalDateTime today) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(today);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
