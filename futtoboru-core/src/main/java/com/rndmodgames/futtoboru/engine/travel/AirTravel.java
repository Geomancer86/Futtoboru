package com.rndmodgames.futtoboru.engine.travel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.GroundPlaces;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CONT-13 (CONTINENTAL_CUPS 6.1, D76 Q5): the away leg of a continental tie by air, beside {@link Travel.SeaLeg}. From
 * {@code air-from-season} (the 1950s) a club flies to a continental away leg; before that the tie goes by rail and sea
 * like any journey ({@link Travel#journey}). The club flies the day before or two days before: the earlier flight
 * rests the men (less fatigue on arrival) and costs a hotel night more, and keeps them a day longer away. The player's
 * club is asked by letter a few days before ({@link #dated}); an AI club flies early when its books bear it
 * ({@link #aiChoice}). Pure apart from {@link #atKickOff} and {@link #dated}; every number is a placeholder (D30,
 * {@link TravelRules}).
 */
public final class AirTravel {

    /** The travel-choice letter's message type (action data: the match id). */
    public static final String MSG_LETTER = "CONT_TRAVEL_CHOICE";

    private AirTravel() {
    }

    /** When the party flies out. */
    public enum Departure {
        DAY_BEFORE(1), TWO_DAYS_BEFORE(2);

        private final int days;

        Departure(int days) {
            this.days = days;
        }

        /** @return days between the flight out and the match */
        public int days() {
            return days;
        }

        /** @return the code kept on the match ("air:1") */
        public String code() {
            return "air:" + days;
        }

        /** @return the bundle key of the plan's name */
        public String nameKey() {
            return "cont_travel_fly_" + days;
        }

        /** @return the departure of a code, or null */
        public static Departure decode(String code) {
            for (Departure d : values()) {
                if (d.code().equals(code)) {
                    return d;
                }
            }
            return null;
        }
    }

    /**
     * The flight one way.
     *
     * @param km        the distance flown
     * @param hours     hours from ground to ground (the flight and the airports)
     * @param farePence one man's fare one way, pence
     */
    public record AirLeg(double km, double hours, int farePence) {
    }

    /**
     * One departure weighed.
     *
     * @param departure  when the party flies
     * @param leg        the flight
     * @param daysAway   days the party is away (out, the match, home the day after)
     * @param costPence  the party's whole cost (fares there and back, the hotel nights), pence
     * @param fatigueAdd fatigue each man arrives with on top of his own
     */
    public record Trip(Departure departure, AirLeg leg, int daysAway, int costPence, double fatigueAdd) {
    }

    /** @return the season (start year) of a match */
    static int season(Match m) {
        return m != null && m.getMatchDateTime() != null ? SeasonWindow.yearOf(m.getMatchDateTime(), Month.JULY) : 1888;
    }

    /** @return true when the match is a continental tie played in the air era (the away side flies) */
    public static boolean applies(TravelRules rules, Match m) {
        return m != null && m.isContinental() && m.getMatchDateTime() != null
                && season(m) >= rules.get("air-from-season");
    }

    /** @return the distance flown between two grounds (straight; the rules' default when a place is unknown) */
    public static double km(TravelRules rules, String fromGround, String toGround) {
        return GroundPlaces.of(fromGround) != null && GroundPlaces.of(toGround) != null
                ? GroundPlaces.km(fromGround, toGround) : rules.get("air-unknown-km");
    }

    /** @return the flight over {@code km} */
    public static AirLeg leg(TravelRules rules, double km) {
        return new AirLeg(km, km / rules.get("air-kmh") + rules.get("air-airport-hours"),
                (int) Math.round(rules.get("air-fare-pounds-per-man") * 240));
    }

    /** @return the trip by one departure */
    public static Trip trip(TravelRules rules, AirLeg leg, Departure d) {
        int party = rules.whole("air-party");
        int nights = d.days() + 1; // the nights before the match and the night of it
        double cost = (double) leg.farePence() * 2 * party + rules.get("air-hotel-pounds-per-man-night") * 240 * party * nights;
        double flight = Math.min(rules.get("air-fatigue-max"),
                rules.get("air-fatigue-base") + rules.get("air-fatigue-per-hour") * leg.hours());
        double keep = d == Departure.DAY_BEFORE ? rules.get("air-keep-day-before") : rules.get("air-keep-two-days");
        return new Trip(d, leg, d.days() + 2, (int) Math.round(cost), Math.round(flight * keep * 100) / 100.0);
    }

    /** @return the trip of a match's away club by a departure */
    public static Trip trip(TravelRules rules, Club home, Club away, Departure d) {
        return trip(rules, leg(rules, km(rules, groundOf(away), groundOf(home))), d);
    }

    private static String groundOf(Club c) {
        return c != null && c.getStadium() != null ? c.getStadium().getDataId() : null;
    }

    /** The AI rule: two days before when the books hold {@code air-ai-early-pounds}, else the day before. */
    public static Departure aiChoice(TravelRules rules, long balancePence) {
        return balancePence >= Math.round(rules.get("air-ai-early-pounds") * 240) ? Departure.TWO_DAYS_BEFORE
                : Departure.DAY_BEFORE;
    }

    /** @return the departure chosen for the match (the letter's answer), else the club's rule */
    public static Departure planFor(TravelRules rules, Match m, Club away) {
        Departure chosen = Departure.decode(m != null ? m.getAwayTravel() : null);
        if (chosen != null) {
            return chosen;
        }
        long pence = away != null && away.getClubBalance() != null
                ? com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(away)
                        .multiply(BigDecimal.valueOf(240)).longValue()
                : 0;
        return aiChoice(rules, pence);
    }

    /**
     * Flies the away side once, at kick-off: books the cost, tires the men who play (no late arrival by air). Called
     * by {@link Travel#atKickOff} for a tie {@link #applies}.
     */
    static Trip atKickOff(TravelRules rules, Match match, Club home, Club away, List<Player> men, LocalDateTime now,
            double costMul) {
        Departure d = planFor(rules, match, away);
        Trip t = trip(rules, home, away, d);
        int cost = (int) Math.round(t.costPence() * costMul);
        if (men != null) {
            for (Player p : men) {
                Fatigue.add(p, t.fatigueAdd());
            }
        }
        Travel.book(away, cost, now, match);
        match.setAwayTravel(d.code());
        match.setAwayTravelPence(cost);
        match.setAwayLateMinutes(0);
        return new Trip(d, t.leg(), t.daysAway(), cost, t.fatigueAdd());
    }

    // ------------------------------------------------------------------------------------------------ the letter

    /**
     * The one hook: a continental away leg was dated. When the away club is the player's and the leg goes by air, the
     * travel-choice letter is scheduled {@code air-letter-days} before the match (never before today).
     *
     * @return the letter scheduled, or null
     */
    public static Message dated(SaveGame game, Match m) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (mine == null || m == null || !m.isContinental() || !java.util.Objects.equals(mine.getId(), m.getAwayClubId())) {
            return null; // not the player's continental away leg: the game data is never touched
        }
        return dated(game, m, TravelRules.of(gameData()));
    }

    /** {@link #dated(SaveGame, Match)} with given rules. */
    public static Message dated(SaveGame game, Match m, TravelRules rules) {
        Club mine = game != null ? game.getCurrentClub() : null;
        if (mine == null || m == null || m.getId() == null || mine.getId() == null
                || !mine.getId().equals(m.getAwayClubId()) || !applies(rules, m) || letterOf(game, m.getId()) != null) {
            return null;
        }
        Club home = game.getClubById(m.getHomeClubId());
        LocalDate day = m.getMatchDateTime().toLocalDate();
        LocalDateTime when = day.minusDays(rules.whole("air-letter-days")).atTime(9, 0);
        if (game.getGameDate() != null && when.isBefore(game.getGameDate())) {
            when = game.getGameDate();
        }
        Message letter = new Message();
        letter.setId(game.getIdAllocator().nextId());
        letter.setCategory(MessageCategory.CUP);
        letter.setMessageType(MSG_LETTER);
        letter.setPriority(MessagePriority.NORMAL);
        letter.setActionData(m.getId());
        letter.setScheduledDate(when);
        String opponent = home != null ? home.getName() : "?";
        letter.setTitle(LanguageModLoader.format("cont_travel_letter_title", opponent));
        Trip one = trip(rules, home, mine, Departure.DAY_BEFORE);
        Trip two = trip(rules, home, mine, Departure.TWO_DAYS_BEFORE);
        letter.setPlainTextMessage(LanguageModLoader.format("cont_travel_letter_body", opponent,
                GameFormat.weekdayDate(day), hours(one.leg()), Money.format(Shortlists.pounds(one.costPence())),
                Money.format(Shortlists.pounds(two.costPence())), two.daysAway()));
        letter.setIsRead(false);
        letter.setIsDeleted(false);
        game.getScheduledMessages().add(letter);
        Log.info(Log.ENGINE_MESSAGES, "AirTravel", "Travel-choice letter for match " + m.getId() + " scheduled for "
                + when.toLocalDate());
        return letter;
    }

    /** @return the letter already made for a match (scheduled or delivered), or null */
    static Message letterOf(SaveGame game, Long matchId) {
        for (List<Message> list : java.util.Arrays.asList(game.getScheduledMessages(), game.getAllMessages())) {
            for (Message msg : list != null ? list : List.<Message>of()) {
                if (msg != null && MSG_LETTER.equals(msg.getMessageType()) && matchId.equals(msg.getActionData())) {
                    return msg;
                }
            }
        }
        return null;
    }

    /** @return the match a travel letter is about (an away leg of the player's club), or null */
    public static Match matchOf(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_LETTER.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        Club mine = game.getCurrentClub();
        if (mine == null || mine.getScheduledMatches() == null) {
            return null;
        }
        for (Match m : mine.getScheduledMatches()) {
            if (m != null && m.getId() != null && m.getId() == id) {
                return m;
            }
        }
        return null;
    }

    /** @return true while the choice may still be made (the party has not flown) */
    public static boolean canChoose(Match m) {
        return m != null && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getAwayTravelPence() == null;
    }

    /** Records the player's departure for the match; false when it can no longer be chosen. */
    public static boolean choose(Match m, Departure d) {
        if (!canChoose(m) || d == null) {
            return false;
        }
        m.setAwayTravel(d.code());
        return true;
    }

    /** @return hours as one decimal ("3.8") */
    public static String hours(AirLeg leg) {
        return String.format(java.util.Locale.ROOT, "%.1f", leg.hours());
    }

    private static com.rndmodgames.futtoboru.system.data.GameData gameData() {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
        return db != null ? db.getGameData() : null;
    }
}
