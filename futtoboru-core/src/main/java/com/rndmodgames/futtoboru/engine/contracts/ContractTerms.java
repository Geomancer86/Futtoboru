package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.career.CraftEffects;
import com.rndmodgames.futtoboru.engine.career.DressingRoom;
import com.rndmodgames.futtoboru.engine.fans.FanMeter;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * G-04: what a man is worth and what he costs, with no state: his ability, the wage he asks within his club's band,
 * a week's pay of an engagement (wage in the playing season, summer pay in the close season, expenses for an
 * amateur), and whether he accepts the terms offered (a seeded draw: wage against his value and age, a loyalty
 * placeholder).
 *
 * <p>Placeholders (D30 A3, listed in docs/STATUS.md for review): the ability scale, the age factors, the answer
 * curve, {@link #LOYALTY}, {@link #VETERAN_WILLING}, {@link #AMATEUR_ACCEPTS}; RET-02f's treatment terms
 * (spirits, place, crowd, summer cut, another club's approach).
 */
public final class ContractTerms {

    /** A man re-engaged by the club he played for is a little more willing (placeholder) */
    public static final double LOYALTY = 0.05;
    /** From this age a man has fewer clubs after him and is more willing (placeholder) */
    public static final int VETERAN_AGE = 30;
    public static final double VETERAN_WILLING = 0.05;
    /** An amateur asked to stay on his old terms (expenses only) (placeholder) */
    public static final double AMATEUR_ACCEPTS = 0.85;
    /** A fair offer (his asking wage) is accepted this often before loyalty (placeholder) */
    static final double FAIR_OFFER = 0.85;
    static final double MIN_CHANCE = 0.02;
    static final double MAX_CHANCE = 0.97;

    /** Ability from which the band's wage rises above its minimum, and the span to its maximum (placeholder) */
    static final double ABILITY_FLOOR = 0.25;
    static final double ABILITY_SPAN = 0.35;

    private ContractTerms() {
    }

    // ------------------------------------------------------------------------------------------------ value

    /**
     * A man's ability 0-1: the mean of the attributes his position uses most, on the 3-23 scale. Goalkeepers: shot
     * stopping, area control, punching, hand to hand, rushing out, area positioning, concentration, courage; everyone
     * else: acceleration, speed, stamina, strength, passing, kicking, dribbling, tackling, heading, positioning,
     * teamwork, determination. A missing attribute counts as the 3d6 mean.
     */
    public static double ability(Player p) {
        if (p == null) {
            return 0.375;
        }
        Float[] values;
        if (p.getPosition() == Position.GOALKEEPER) {
            values = new Float[] { p.getShotStopping(), p.getAreaControl(), p.getPunching(), p.getHandToHand(),
                    p.getRushingOut(), p.getAreaPositioning(), p.getConcentration(), p.getCourage() };
        } else {
            values = new Float[] { p.getAcceleration(), p.getSpeed(), p.getStamina(), p.getStrength(), p.getPassing(),
                    p.getKicking(), p.getDribbling(), p.getTackling(), p.getHeading(), p.getPositioning(),
                    p.getTeamwork(), p.getDetermination() };
            // FUT-03 IQ-05: halves and forwards are also judged on Football sense (as ClubJudges.idsFor)
            Position.Line line = p.getPosition() != null ? p.getPosition().getLine() : null;
            if (line == Position.Line.HALF || line == Position.Line.FORWARD) {
                values = java.util.Arrays.copyOf(values, values.length + 1);
                values[values.length - 1] = p.getFootballIq();
            }
        }
        double sum = 0;
        for (Float v : values) {
            sum += v == null ? 10.5 : v;
        }
        double mean = sum / values.length;
        return Math.max(0, Math.min(1, (mean - 3) / 20.0));
    }

    /** @return his age in whole years on {@code day} (25 when the birth date is unknown) */
    public static int age(Player p, LocalDate day) {
        if (p == null || p.getPerson() == null || p.getPerson().getBirthDate() == null || day == null) {
            return 25;
        }
        return (int) ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), day);
    }

    /** What age does to the wage he can ask (placeholder): youth and veterans ask less */
    public static double ageFactor(int age) {
        if (age <= 19) {
            return 0.85;
        }
        if (age <= 21) {
            return 0.95;
        }
        if (age <= 29) {
            return 1.0;
        }
        if (age <= 31) {
            return 0.95;
        }
        if (age <= 33) {
            return 0.85;
        }
        return 0.75;
    }

    /**
     * The weekly wage he asks for the playing season, in whole shillings inside his band: the band's minimum plus
     * the part of the band his ability reaches, times his age factor. An amateur band (no wage) asks nothing.
     */
    public static BigDecimal askingWage(Player p, ContractBand band, LocalDate day) {
        int min = ContractBand.shillings(band.getSeasonWageMin());
        int max = ContractBand.shillings(band.getSeasonWageMax());
        if (max <= 0) {
            return BigDecimal.ZERO;
        }
        double rel = Math.max(0, Math.min(1, (ability(p) - ABILITY_FLOOR) / ABILITY_SPAN));
        double raw = (min + (max - min) * rel) * ageFactor(age(p, day));
        int s = (int) Math.round(raw);
        return ContractBand.ofShillings(Math.max(min, Math.min(max, s)));
    }

    /** Summer pay for a season wage: the band's summer share of it, whole shillings inside the summer band */
    public static BigDecimal summerFor(BigDecimal wage, ContractBand band) {
        int min = ContractBand.shillings(band.getSummerWageMin());
        int max = ContractBand.shillings(band.getSummerWageMax());
        if (max <= 0 || wage == null || wage.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        int s = (int) Math.round(ContractBand.shillings(wage) * band.summerRatio());
        return ContractBand.ofShillings(Math.max(min, Math.min(max, s)));
    }

    // ------------------------------------------------------------------------------------------------- cost

    /**
     * What one week from {@code day} costs the club for this engagement: nothing outside its dates or when inactive;
     * in the close season (May-August) the summer pay; in the playing season the weekly wage plus an amateur's
     * expenses.
     */
    public static BigDecimal weeklyPay(PlayerContract c, LocalDate day) {
        return weeklyPay(null, c, day);
    }

    /** FIX-CAL-COUNTRY: the same at a club, its close season on its country's calendar (null = the career's) */
    public static BigDecimal weeklyPay(com.rndmodgames.futtoboru.data.Club club, PlayerContract c, LocalDate day) {
        if (c == null || day == null || !Boolean.TRUE.equals(c.getIsActive())) {
            return BigDecimal.ZERO;
        }
        if (c.getStartDate() != null && day.isBefore(c.getStartDate().toLocalDate())) {
            return BigDecimal.ZERO;
        }
        if (c.getEndDate() != null && day.isAfter(c.getEndDate().toLocalDate())) {
            return BigDecimal.ZERO;
        }
        if (ContractCalendar.isCloseSeason(club, day)) {
            return c.getSummerWage();
        }
        return c.getWeeklyWage().add(c.getWeeklyExpenses());
    }

    /** The club's weekly bill for its engagements, in the playing season ({@code summer} false) or the close season */
    public static BigDecimal wageBill(Club club, boolean summer) {
        BigDecimal total = BigDecimal.ZERO;
        if (club == null) {
            return total;
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !Boolean.TRUE.equals(c.getIsActive())) {
                continue;
            }
            total = total.add(summer ? c.getSummerWage() : c.getWeeklyWage().add(c.getWeeklyExpenses()));
        }
        return total;
    }

    // ----------------------------------------------------------------------------------------------- answer

    /*
     * RET-02f (RETAINED_LIST.md 5): how he was treated moves his answer. Each a small term added to the chance
     * (placeholders, D30, listed in docs/STATUS.md for review); the refusal names the largest term against.
     */
    /** Spirits (0-100) below which he is unhappy here, and what spirits of 0 take off the chance (placeholder) */
    public static final double SPIRITS_LOW = 35;
    public static final double SPIRITS_WEIGHT = 0.30;
    /** Spirits from which he is glad to stay, and what spirits of 100 add (placeholder) */
    public static final double SPIRITS_HIGH = 70;
    public static final double SPIRITS_GLAD = 0.05;
    /** A man never picked (share 0) loses this much; it falls to nothing at the trainer's seldom-picked share */
    public static final double PLACE_WEIGHT = 0.20;
    /** A regular of the side (the trainer's first-eleven share) is a little more willing (placeholder) */
    public static final double REGULAR_WILLING = 0.03;
    /** From this fan tier the town is his home: each tier above the one before adds this (placeholder) */
    public static final int CROWD_FROM_TIER = 3;
    public static final double CROWD_PER_TIER = 0.04;
    /** A cut in his summer pay: this times the share cut, at most {@link #SUMMER_CUT_MAX} (placeholder) */
    public static final double SUMMER_CUT_WEIGHT = 0.5;
    public static final double SUMMER_CUT_MAX = 0.25;
    /** Another club holds an open approach for him (placeholder) */
    public static final double COURTED = 0.15;
    /** A term this small is not a cause */
    static final double CAUSE_EPS = 1e-6;

    /** RET-01: a refusal of terms below what he asks: he wants more ({@link #wantsMore}) */
    public static final String REFUSED_WAGE = "wage";
    /** RET-01: a refusal of fair terms: he has terms elsewhere (the club named when an approach is why, RET-02f) */
    public static final String REFUSED_ELSEWHERE = "elsewhere";
    /** RET-02f: low spirits: "he has not been happy here" */
    public static final String REFUSED_SPIRITS = "spirits";
    /** RET-02f: seldom picked: "he wants his place in the side" */
    public static final String REFUSED_PLACE = "place";
    /** RET-02f: his summer pay cut: "he cannot live through the summer on that" */
    public static final String REFUSED_SUMMER = "summer";
    /** RET-02f: declined twice with the offer at the band's ceiling: "he will not stay on any terms we can pay" */
    public static final String REFUSED_WILL_NOT_STAY = "will-not-stay";

    /**
     * RET-02f: how the club treated him, as his answer weighs it. {@code picked} of {@code clubMatches} this season
     * on the frozen sheets (0 matches: his place is not known and counts nothing); {@code fanTier} the crowd's view
     * (0-5); {@code courtedBy} the club holding an open approach for him, or null.
     */
    public record Standing(double spirits, int picked, int clubMatches, int fanTier, String courtedBy) {
        /** No term moves: middling spirits, place unknown, no crowd, nobody after him */
        public static final Standing NEUTRAL = new Standing(50, 0, 0, 0, null);

        /** @return his share of the club's matches, or -1 when none was played */
        public double share() {
            return clubMatches > 0 ? picked / (double) clubMatches : -1;
        }
    }

    /**
     * RET-02f: his chance and the terms that make it. {@code terms} in a fixed order (wage, summer, spirits, place,
     * crowd, elsewhere): each the amount it adds to the chance (negative: against).
     */
    public record Odds(double chance, Map<String, Double> terms, String courtedBy) {
        public Odds {
            terms = Collections.unmodifiableMap(new LinkedHashMap<>(terms));
        }

        /**
         * @return the reason code of the largest term against him ({@link #REFUSED_WAGE}, {@link #REFUSED_SUMMER},
         *         {@link #REFUSED_SPIRITS}, {@link #REFUSED_PLACE}, {@link #REFUSED_ELSEWHERE}); with none against,
         *         fair terms turned down all the same: {@link #REFUSED_ELSEWHERE}
         */
        public String cause() {
            String worst = REFUSED_ELSEWHERE;
            double low = -CAUSE_EPS;
            for (Map.Entry<String, Double> e : terms.entrySet()) {
                if (!TERM_HAND.equals(e.getKey()) && !TERM_ROOM.equals(e.getKey())
                        && !TERM_YEARS.equals(e.getKey()) && e.getValue() < low) {
                    low = e.getValue();
                    worst = e.getKey();
                }
            }
            return worst;
        }
    }

    /** The term key of the crowd (never a cause: it only ever helps) */
    public static final String TERM_CROWD = "crowd";
    /** CAREER-04b: the term of the club secretary's negotiating (never a cause: it is no one's complaint) */
    public static final String TERM_HAND = "hand";
    /** CAREER-08: the term of his men's view of the secretary (never a cause either) */
    public static final String TERM_ROOM = "room";
    /** TRF-04: the term of a longer engagement offered (never a cause either) */
    public static final String TERM_YEARS = "years";

    /**
     * The chance he accepts under {@code standing} ({@link Standing#NEUTRAL}: treatment moves nothing): see
     * {@link #odds(PlayerContract, BigDecimal, BigDecimal, BigDecimal, int, Standing)}.
     */
    public static double acceptChance(PlayerContract current, BigDecimal offeredWage, BigDecimal offeredSummer,
            BigDecimal asking, int age, Standing standing) {
        return odds(current, offeredWage, offeredSummer, asking, age, standing).chance();
    }

    /**
     * The chance he accepts and why. An amateur: {@link #AMATEUR_ACCEPTS}. A professional compares the year's pay
     * offered (35 season weeks at the wage, 17 close-season weeks at the summer pay) with what he asks (his asking
     * wage and the summer pay he has now): a fair offer is accepted {@link #FAIR_OFFER} of the time, more for a better
     * one, and the chance falls fast below it (that fall is split between the wage and the summer pay by how short
     * each is). RET-02f: a summer cut, low spirits, a seldom-picked man and another club's approach take off; good
     * spirits, a regular place and a crowd favourite add a little. Loyalty and age add a little.
     */
    public static Odds odds(PlayerContract current, BigDecimal offeredWage, BigDecimal offeredSummer,
            BigDecimal asking, int age, Standing standing) {
        Standing s = standing != null ? standing : Standing.NEUTRAL;
        Map<String, Double> terms = new LinkedHashMap<>();
        double wageTerm = 0;
        double summerTerm = 0;
        double p;
        if (current != null && current.isAmateur()) {
            p = AMATEUR_ACCEPTS;
        } else {
            double askSeason = value(asking) * ContractCalendar.SEASON_WEEKS;
            double askSummer = value(current != null ? current.getSummerWage() : null) * ContractCalendar.SUMMER_WEEKS;
            double offerSeason = value(offeredWage) * ContractCalendar.SEASON_WEEKS;
            double offerSummer = value(offeredSummer) * ContractCalendar.SUMMER_WEEKS;
            double askAnnual = askSeason + askSummer;
            double r = askAnnual <= 0 ? 2 : (offerSeason + offerSummer) / askAnnual;
            p = FAIR_OFFER;
            double money = r >= 1 ? Math.min(0.1, (r - 1) * 0.5) : -(1 - r) * 2.0;
            if (money < 0) {
                double shortSeason = Math.max(0, askSeason - offerSeason);
                double shortSummer = Math.max(0, askSummer - offerSummer);
                double shortAll = shortSeason + shortSummer;
                double summerShare = shortAll <= 0 ? 0 : shortSummer / shortAll;
                summerTerm = money * summerShare;
                wageTerm = money - summerTerm;
            } else {
                wageTerm = money;
            }
            double had = value(current != null ? current.getSummerWage() : null);
            double cut = had <= 0 ? 0 : Math.max(0, had - value(offeredSummer)) / had;
            summerTerm -= Math.min(SUMMER_CUT_MAX, cut * SUMMER_CUT_WEIGHT);
        }
        terms.put(REFUSED_WAGE, wageTerm);
        terms.put(REFUSED_SUMMER, summerTerm);
        terms.put(REFUSED_SPIRITS, spiritsTerm(s.spirits()));
        terms.put(REFUSED_PLACE, placeTerm(s.share()));
        terms.put(TERM_CROWD, crowdTerm(s.fanTier()));
        terms.put(REFUSED_ELSEWHERE, s.courtedBy() != null ? -COURTED : 0.0);
        for (double t : terms.values()) {
            p += t;
        }
        p += LOYALTY;
        if (age >= VETERAN_AGE) {
            p += VETERAN_WILLING;
        }
        return new Odds(Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, p)), terms, s.courtedBy());
    }

    /** RET-02f: what his spirits do to the chance: nothing between {@link #SPIRITS_LOW} and {@link #SPIRITS_HIGH} */
    static double spiritsTerm(double spirits) {
        if (spirits < SPIRITS_LOW) {
            return -SPIRITS_WEIGHT * (SPIRITS_LOW - spirits) / SPIRITS_LOW;
        }
        if (spirits > SPIRITS_HIGH) {
            return SPIRITS_GLAD * Math.min(1, (spirits - SPIRITS_HIGH) / (100 - SPIRITS_HIGH));
        }
        return 0;
    }

    /** RET-02f: what his place does: a seldom-picked man wants his place, a regular is settled (-1: not known) */
    static double placeTerm(double share) {
        if (share < 0) {
            return 0;
        }
        Map<String, Double> w = RetainedAdvice.rules();
        double seldom = w.get("seldom-share");
        if (share < seldom && seldom > 0) {
            return -PLACE_WEIGHT * (1 - share / seldom);
        }
        return share >= w.get("first-eleven-share") ? REGULAR_WILLING : 0;
    }

    /** RET-02f: the crowd's view: a favourite (from {@link #CROWD_FROM_TIER}) is a little more willing */
    static double crowdTerm(int fanTier) {
        return fanTier >= CROWD_FROM_TIER ? CROWD_PER_TIER * (fanTier - CROWD_FROM_TIER + 1) : 0;
    }

    /**
     * RET-02f: how {@code club} treated {@code p} by {@code day}: his spirits, his share of this season's sheets
     * (as the trainer counts it), the crowd's tier and an open approach from another club.
     */
    public static Standing standingOf(SaveGame g, Club club, Player p, LocalDate day) {
        if (club == null || p == null || day == null) {
            return Standing.NEUTRAL;
        }
        RetainedAdvice.TrainerFacts f = RetainedAdvice.trainerFacts(club, p, day);
        return new Standing(f.spirits(), f.picked(), f.clubMatches(), FanMeter.tierOf(p, club), courtedBy(g, club, p));
    }

    /** @return the name of the club holding an open approach for him, or null */
    static String courtedBy(SaveGame g, Club club, Player p) {
        Long id = ContractManager.idOf(p);
        if (g == null || id == null || club.getId() == null) {
            return null;
        }
        for (Approach a : g.getApproaches()) {
            if (a != null && a.isOpen() && id.equals(a.getPlayer()) && club.getId().equals(a.getOwnClub())) {
                Club rival = g.getClubById(a.getClub());
                if (rival != null && rival.getName() != null) {
                    return rival.getName();
                }
            }
        }
        return null;
    }

    /**
     * RET-02f: the one function of a man's answer: his odds of taking the terms drafted for him (the wage and summer
     * pay offered, his present terms while none are drafted) as {@code club} treated him by {@code day}. The seeded
     * answer draws on its chance, and the terms panel's likely-answer word reads the same chance.
     */
    public static Odds odds(SaveGame g, Club club, Player p, PlayerContract c, BigDecimal asking, LocalDate day) {
        Odds base = odds(c, RetainedTerms.offeredWage(c), RetainedTerms.offeredSummer(c), asking, age(p, day),
                standingOf(g, club, p, day));
        Person secretary = StaffRoles.secretaryOf(g, club);
        return withYears(withRoom(withHand(base, secretary), secretary), c);
    }

    /**
     * CAREER-04b: the club secretary's negotiating added as a term of its own (the player's man and an AI secretary
     * alike); a man of the start level adds nothing and the odds come back as they were.
     */
    static Odds withHand(Odds base, Person secretary) {
        double hand = CraftEffects.handTerm(secretary)
                + com.rndmodgames.futtoboru.system.newgame.RpgPicks.acceptTerm(secretary); // DIFF-04: Silver tongue
        if (hand == 0) {
            return base;
        }
        Map<String, Double> terms = new LinkedHashMap<>(base.terms());
        terms.put(TERM_HAND, hand);
        double chance = Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, base.chance() + hand));
        return new Odds(chance, terms, base.courtedBy());
    }

    /**
     * CAREER-08: his men's view of the club secretary added as a term of its own ({@link DressingRoom#contractTerm});
     * a neutral standing adds nothing and the odds come back as they were. Never a cause of a refusal.
     */
    public static Odds withRoom(Odds base, Person secretary) {
        double room = DressingRoom.contractTerm(secretary);
        if (room == 0) {
            return base;
        }
        Map<String, Double> terms = new LinkedHashMap<>(base.terms());
        terms.put(TERM_ROOM, room);
        double chance = Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, base.chance() + room));
        return new Odds(chance, terms, base.courtedBy());
    }

    /**
     * TRF-04: a longer term offered at the retained list makes him likelier to accept, per extra year
     * ({@link ContractYears#ACCEPT_PER_YEAR}, placeholder, D30). A one-season term adds nothing: the odds come back as
     * they were. Never a cause of a refusal.
     */
    public static Odds withYears(Odds base, PlayerContract c) {
        int years = c != null ? c.getOfferedYears() : 1;
        if (years <= 1) {
            return base;
        }
        double bonus = ContractYears.ACCEPT_PER_YEAR * (years - 1);
        Map<String, Double> terms = new LinkedHashMap<>(base.terms());
        terms.put(TERM_YEARS, bonus);
        double chance = Math.max(MIN_CHANCE, Math.min(MAX_CHANCE, base.chance() + bonus));
        return new Odds(chance, terms, base.courtedBy());
    }

    /**
     * RET-01: why a man refused the terms with neutral treatment: below what he asks ({@link #REFUSED_WAGE}), his
     * summer pay cut ({@link #REFUSED_SUMMER}), or fair terms turned down all the same ({@link #REFUSED_ELSEWHERE};
     * an amateur asked to stay on expenses too).
     */
    public static String refusalReason(PlayerContract current, BigDecimal offeredWage, BigDecimal offeredSummer,
            BigDecimal asking) {
        return odds(current, offeredWage, offeredSummer, asking, 25, Standing.NEUTRAL).cause();
    }

    /**
     * RET-01: how much more a week (whole shillings, rounded up) the offer needs to reach his ask over the year
     * (the season wage and summer pay, as {@link #odds} weighs them); 0 when it reaches it or he is an amateur.
     */
    public static int wantsMore(PlayerContract current, BigDecimal offeredWage, BigDecimal offeredSummer,
            BigDecimal asking) {
        if (current != null && current.isAmateur()) {
            return 0;
        }
        double askAnnual = value(asking) * ContractCalendar.SEASON_WEEKS
                + value(current != null ? current.getSummerWage() : null) * ContractCalendar.SUMMER_WEEKS;
        double offerAnnual = value(offeredWage) * ContractCalendar.SEASON_WEEKS
                + value(offeredSummer) * ContractCalendar.SUMMER_WEEKS;
        double shortPounds = (askAnnual - offerAnnual) / ContractCalendar.SEASON_WEEKS;
        return shortPounds <= 1e-9 ? 0 : (int) Math.ceil(shortPounds * 20 - 1e-9);
    }

    /** One seeded answer: true when he accepts ({@code rng} is the fork of this offer) */
    public static boolean accepts(double chance, RandomSource rng) {
        return rng.nextDouble() < chance;
    }

    private static double value(BigDecimal n) {
        return n == null ? 0 : n.doubleValue();
    }
}
