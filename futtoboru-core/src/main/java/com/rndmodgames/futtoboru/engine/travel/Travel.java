package com.rndmodgames.futtoboru.engine.travel;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.GroundPlaces;
import com.rndmodgames.futtoboru.engine.training.Fatigue;


import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * TRAVEL-01 (D60 P5): a side's journey to an away match. The distance is the great-circle distance between the two
 * grounds ({@link GroundPlaces}) times a rail factor; the plan (means, same day or the night before) sets the cost,
 * which the away club pays into its expenses, and the freshness the men arrive with: a long same-day trip tires them
 * (added to each man's {@link Fatigue}, so the instant result and the ECS engine read it as they read any tiredness),
 * a night at a hotel removes most of it. A long same-day trip may also run late (one line in the report; kick-off is
 * never moved). Pure apart from {@link #atKickOff}; it draws only from the stream it is given, so a match always reads
 * the same. Home and neutral matches never come here. Every number is a placeholder (D30, {@link TravelRules}).
 */
public final class Travel {

    /** FIX-PINS41: the tag of a journey's fare ({@code TRAVEL}, or {@code TRAVEL:<match id>} when booked for a match). */
    public static final String TAG = "TRAVEL";

    /** The fare's tag for {@code match} (null or without an id: the bare {@link #TAG}). */
    public static String tagOf(Match match) {
        return match == null || match.getId() == null ? TAG : TAG + ":" + match.getId();
    }

    private Travel() {
    }

    /**
     * The way between two grounds.
     *
     * @param km     track distance
     * @param known  false when a ground has no known place (the rules' default length is used)
     * @param season the season's start year (rail)
     * @param sea    SEA-LEG-01: the water between the grounds (a ferry, an ocean crossing), or null
     */
    public record Journey(double km, boolean known, int season, SeaLeg sea) {

        public Journey(double km, boolean known, int season) {
            this(km, known, season, null);
        }

        /** @return the hours on land, without the sea leg */
        public double landHours(TravelRules rules, TravelPlan.Mode mode) {
            if (mode == TravelPlan.Mode.BRAKE) {
                return km / rules.get("brake-kmh");
            }
            return km / rules.get("train-kmh") + 0.5; // the walk and the wait at the stations
        }

        /** @return true when the rail reaches the towns this season (all League towns by 1888) */
        public boolean rail(TravelRules rules) {
            return season >= rules.get("rail-from-season");
        }

        /** @return the hours on the road by a means */
        public double hours(TravelRules rules, TravelPlan.Mode mode) {
            return landHours(rules, mode) + (sea != null ? sea.hours() : 0);
        }
    }

    /**
     * One plan weighed for one journey.
     *
     * @param plan        the plan
     * @param hours       hours on the road, one way
     * @param costPence   the whole party's cost, pence (there and back, and the night)
     * @param fatigueAdd  fatigue each man arrives with on top of his own
     * @param lateChance  the chance of arriving late, 0..1
     */
    public record Option(TravelPlan plan, double hours, int costPence, double fatigueAdd, double lateChance,
            SeaLeg sea) {

        public Option(TravelPlan plan, double hours, int costPence, double fatigueAdd, double lateChance) {
            this(plan, hours, costPence, fatigueAdd, lateChance, null);
        }
    }

    /**
     * SEA-LEG-01: the water on a journey, one way.
     *
     * @param ocean     true for an ocean crossing (days at sea), false for a short ferry (hours)
     * @param days      days at sea (0 for a ferry)
     * @param hours     hours on the water
     * @param farePence the fare of one man, one way, pence
     */
    public record SeaLeg(boolean ocean, int days, double hours, int farePence) {
    }

    /** the landmass a place lies on, for the sea leg: "ireland", "sa" (South America) or "gb" (Great Britain and the rest) */
    static String zone(GroundPlaces.Place p) {
        if (p == null) {
            return "gb";
        }
        if (p.lat() < 15 && p.lon() < -30) {
            return "sa";
        }
        if (p.lat() > 51.3 && p.lat() < 55.5 && p.lon() < -5.4) {
            return "ireland";
        }
        return "gb";
    }

    /** @return days at sea UK to South America in a season (the two anchors, straight between, kept within the bounds) */
    public static int oceanDays(TravelRules rules, int season) {
        double y1 = rules.get("sea-anchor-year-1");
        double y2 = rules.get("sea-anchor-year-2");
        double d1 = rules.get("sea-days-1");
        double d2 = rules.get("sea-days-2");
        double d = d1 + (season - y1) * (d2 - d1) / (y2 - y1);
        return (int) Math.round(Math.max(rules.get("sea-days-min"), Math.min(rules.get("sea-days-max"), d)));
    }

    /** @return the one-way ocean crossing of a season */
    public static SeaLeg ocean(TravelRules rules, int season) {
        int days = oceanDays(rules, season);
        return new SeaLeg(true, days, days * 24.0, (int) Math.round(rules.get("sea-fare-pounds-per-man") * 240));
    }

    /** @return the water between two zones in a season, or null when they share a landmass */
    static SeaLeg seaBetween(TravelRules rules, String a, String b, int season) {
        if (a.equals(b)) {
            return null;
        }
        if (a.equals("sa") || b.equals("sa")) {
            return ocean(rules, season);
        }
        if (season < rules.get("ferry-from-season")) {
            return null;
        }
        return new SeaLeg(false, 0, rules.get("ferry-hours"), rules.whole("ferry-fare-pence-per-man"));
    }

    /** @return the journey between two grounds (data ids) in a season; unknown places count the rules' default length */
    public static Journey journey(TravelRules rules, String fromGround, String toGround, int season) {
        boolean known = GroundPlaces.of(fromGround) != null && GroundPlaces.of(toGround) != null;
        double km = known ? GroundPlaces.km(fromGround, toGround) * rules.get("rail-factor") : rules.get("unknown-km");
        SeaLeg sea = known
                ? seaBetween(rules, zone(GroundPlaces.of(fromGround)), zone(GroundPlaces.of(toGround)), season) : null;
        return new Journey(km, known, season, sea);
    }

    /** @return true when the club may go by this means: a brake only for a short trip (or where there is no rail) */
    public static boolean allowed(TravelRules rules, Journey j, TravelPlan.Mode mode) {
        if (mode == TravelPlan.Mode.BRAKE) {
            return j.km() <= rules.get("brake-max-km") || !j.rail(rules);
        }
        return j.rail(rules);
    }

    /** @return the plan weighed: cost, freshness and the chance of a late arrival */
    public static Option option(TravelRules rules, Journey j, TravelPlan plan) {
        double hours = j.landHours(rules, plan.mode());
        int party = rules.whole("party");
        double cost;
        double perHour;
        switch (plan.mode()) {
        case BRAKE -> {
            cost = rules.get("brake-hire-pence-per-km") * j.km() * 2;
            perHour = rules.get("fatigue-per-hour-brake");
        }
        case SALOON -> {
            cost = rules.get("fare-third-pence-per-km") * rules.get("fare-saloon-mul") * j.km() * 2 * party;
            perHour = rules.get("fatigue-per-hour-third") * rules.get("fatigue-saloon-mul");
        }
        default -> {
            cost = rules.get("fare-third-pence-per-km") * j.km() * 2 * party;
            perHour = rules.get("fatigue-per-hour-third");
        }
        }
        if (plan.overnight()) {
            cost += rules.get("hotel-pence-per-man") * party;
        }
        if (j.sea() != null) {
            cost += (double) j.sea().farePence() * 2 * party;
        }
        double tire = Math.min(rules.get("fatigue-max"), perHour * Math.max(0, hours - rules.get("fatigue-free-hours")));
        if (plan.overnight()) {
            tire *= rules.get("overnight-keep");
        }
        double late = 0;
        if (!plan.overnight() && hours >= rules.get("late-min-hours")) {
            late = Math.min(rules.get("late-cap"),
                    rules.get("late-base") + rules.get("late-per-hour") * (hours - rules.get("late-min-hours")));
            if (plan.mode() == TravelPlan.Mode.SALOON) {
                late *= rules.get("late-saloon-mul");
            }
        }
        if (j.sea() != null) {
            tire += j.sea().ocean()
                    ? Math.min(rules.get("sea-fatigue-max"), rules.get("sea-fatigue-per-day") * j.sea().days())
                    : rules.get("ferry-fatigue");
        }
        return new Option(plan, hours + (j.sea() != null ? j.sea().hours() : 0), (int) Math.round(cost),
                Math.round(tire * 100) / 100.0, late, j.sea());
    }

    /** @return the plans open to the club on this journey, with what each costs and gives */
    public static List<Option> options(TravelRules rules, Journey j) {
        List<Option> out = new ArrayList<>();
        for (TravelPlan p : TravelPlan.all()) {
            if (allowed(rules, j, p.mode())) {
                out.add(option(rules, j, p));
            }
        }
        return out;
    }

    /**
     * The standing policy of an AI club (and the player's club until he sets one): the brake for a short trip, the
     * train on the day for a middling one, the night before for a long one when the books bear it, a saloon when they
     * are rich.
     *
     * @param balancePence the club's balance, pence
     */
    public static TravelPlan aiPlan(TravelRules rules, Journey j, long balancePence) {
        if (allowed(rules, j, TravelPlan.Mode.BRAKE) && j.km() <= rules.get("brake-max-km")) {
            return new TravelPlan(TravelPlan.Mode.BRAKE, false);
        }
        if (!j.rail(rules)) {
            return new TravelPlan(TravelPlan.Mode.BRAKE, j.hours(rules, TravelPlan.Mode.BRAKE) > rules.get("ai-overnight-hours"));
        }
        boolean long_ = j.hours(rules, TravelPlan.Mode.THIRD) > rules.get("ai-overnight-hours");
        long comfort = Math.round(rules.get("ai-comfort-pounds") * 240);
        long rich = Math.round(rules.get("ai-rich-pounds") * 240);
        if (long_ && balancePence >= rich) {
            return new TravelPlan(TravelPlan.Mode.SALOON, true);
        }
        if (long_ && balancePence >= comfort) {
            return new TravelPlan(TravelPlan.Mode.THIRD, true);
        }
        return new TravelPlan(TravelPlan.Mode.THIRD, false);
    }

    /**
     * The plan a club travels by: the one chosen for this match, else its standing policy, else {@link #aiPlan}; a
     * plan not open on this journey (a brake for a long trip) gives way to the next.
     */
    public static TravelPlan planFor(TravelRules rules, Match match, Club club, Journey j) {
        TravelPlan chosen = TravelPlan.decode(match != null ? match.getAwayTravel() : null);
        if (chosen == null || !allowed(rules, j, chosen.mode())) {
            chosen = TravelPlan.decode(club != null ? club.getTravelPolicy() : null);
        }
        if (chosen == null || !allowed(rules, j, chosen.mode())) {
            long pence = club != null && club.getClubBalance() != null
                    ? com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club).multiply(BigDecimal.valueOf(240)).longValue() : 0;
            chosen = aiPlan(rules, j, pence);
        }
        return chosen;
    }

    /** @return true when the match is one the away side travels to: not neutral, both clubs known */
    public static boolean awayTrip(Match match, boolean neutral) {
        return match != null && !neutral && match.getHomeClubId() != null && match.getAwayClubId() != null;
    }

    /**
     * Makes the away side's journey once, at kick-off: books the cost, tires the men who play, rolls a late arrival
     * on {@code random}. Later calls on the same match do nothing.
     *
     * @param men    the away side's eleven
     * @param random the match's travel stream (always drawn from twice, so the stream does not depend on the plan)
     * @return the plan made, or null when it was already made or the match is not an away trip
     */
    public static Option atKickOff(TravelRules rules, Match match, boolean neutral, Club home, Club away,
            List<Player> men, RandomSource random, LocalDateTime now) {
        return atKickOff(rules, match, neutral, home, away, men, random, now, 1.0);
    }

    /** @param costMul CAREER-11: the cost of a journey abroad without the language (1 = as it was) */
    public static Option atKickOff(TravelRules rules, Match match, boolean neutral, Club home, Club away,
            List<Player> men, RandomSource random, LocalDateTime now, double costMul) {
        return atKickOff(rules, match, neutral, home, away, men, random, now, costMul, false);
    }

    /** @param aiMeans FIX-ARGMONEY: the away club is an AI club: the fare of its standing plan is cut to its means */
    public static Option atKickOff(TravelRules rules, Match match, boolean neutral, Club home, Club away,
            List<Player> men, RandomSource random, LocalDateTime now, double costMul, boolean aiMeans) {
        if (!awayTrip(match, neutral) || home == null || away == null || match.getAwayTravelPence() != null) {
            return null;
        }
        if (AirTravel.applies(rules, match)) { // CONT-13: a continental away leg in the air era is flown (null back)
            AirTravel.atKickOff(rules, match, home, away, men, now, costMul);
            return null;
        }
        String from = away.getStadium() != null ? away.getStadium().getDataId() : null;
        String to = home.getStadium() != null ? home.getStadium().getDataId() : null;
        int season = now != null ? SeasonWindow.yearOf(now, java.time.Month.JULY) : 1888; // ARG-PLAY-2
        Journey j = journey(rules, from, to, season);
        Option o = option(rules, j, planFor(rules, match, away, j));
        if (costMul != 1.0) {
            o = new Option(o.plan(), o.hours(), (int) Math.round(o.costPence() * costMul), o.fatigueAdd(), o.lateChance(), o.sea());
        }
        if (aiMeans && chosenByClub(match, away)) {
            // FIX-ARGMONEY (BIG67-06): an AI club's party and lodging scale to its means, not only to the distance
            o = new Option(o.plan(), o.hours(), affordable(o.costPence(), away), o.fatigueAdd(), o.lateChance(), o.sea());
        }
        double roll = random.nextDouble();
        int span = rules.whole("late-minutes-span");
        int extra = random.nextInt(span + 1);
        int late = roll < o.lateChance() ? rules.whole("late-minutes-min") + extra : 0;
        double add = o.fatigueAdd() + (late > 0 ? rules.get("late-fatigue") : 0);
        if (men != null) {
            for (Player p : men) {
                Fatigue.add(p, add);
            }
        }
        // DISMISS-CHECK: a friendly's visitors are paid a guarantee that covers the fares (the cost is shown, not booked):
        // booking it for every AI friendly drove 25 of 35 clubs into debt and a dozen secretaries out in a season
        if (match.getMatchType() == null || match.getMatchType() != Match.FRIENDLY_MATCH) {
            book(away, o.costPence(), now, match);
        }
        match.setAwayTravel(o.plan().encode());
        match.setAwayTravelPence(o.costPence());
        match.setAwayLateMinutes(late);
        return o;
    }

    /** FIX-ARGMONEY (BIG67-06): the most of its balance an AI club spends on one trip (placeholder, D30) */
    static final double AI_TRIP_SHARE = 0.05;
    /** FIX-ARGMONEY (BIG67-06): a trip never costs less than this share of its full cost: the smallest party (placeholder) */
    static final double AI_TRIP_FLOOR = 0.25;

    /** true when no plan was set by hand for this match or the club (so the standing AI rule made it) */
    static boolean chosenByClub(Match match, Club away) {
        return match.getAwayTravel() == null && (away.getTravelPolicy() == null || away.getTravelPolicy().isEmpty());
    }

    /** FIX-ARGMONEY (BIG67-06): {@code pence} cut to the club's means: a small party for a small balance, never below the floor */
    static int affordable(int pence, Club club) {
        long balance = BigDecimal.ZERO.max(com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club))
                .multiply(BigDecimal.valueOf(240)).longValue();
        double cap = Math.max(pence * AI_TRIP_FLOOR, balance * AI_TRIP_SHARE);
        return (int) Math.round(Math.min(pence, cap));
    }

    /** Books the cost once: off the balance, into the season's and month's expenditure and the expense history. */
    static void book(Club club, int pence, LocalDateTime now) {
        book(club, pence, now, null);
    }

    /**
     * As {@link #book(Club, int, LocalDateTime)}, the record tagged with its match ({@link #tagOf}). FIX-PINS41 (D31):
     * a match stopped for bad light and voided clears its journey ({@code DarkStops.clearPlay}) though the fare was
     * paid that day: the tag keeps the payment tied to its match, so the books never hold an unexplained one-off.
     */
    static void book(Club club, int pence, LocalDateTime now, Match match) {
        BigDecimal cost = com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, Shortlists.pounds(pence)); // ECO-06: in the club's own money
        ClubExpenses e = new ClubExpenses(club.getId(), now, now, Shortlists.ONE_OFF);
        e.setTag(tagOf(match));
        e.setOtherExpenses(cost);
        e.calculateTotal();
        club.addExpense(e);
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.subtract(cost));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(cost));
        club.setMonthExpenditure(club.getMonthExpenditure().add(cost));
    }
}
