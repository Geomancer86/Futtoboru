package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GATE-02: season tickets. The annual meeting sets next season's price ({@link #propose}, every club by the same rule;
 * the player may move it a step before he answers the meeting, {@link #step}); at the 1 May rollover the tickets are
 * sold and the money booked at once ({@link #bookAll}, a one-off income); in the season the holders pass the gate of
 * every home League match without paying, so the paying sale is that much smaller ({@link #payingToday}) and the
 * crowd that much bigger on the day.
 *
 * <p>Season tickets of the period are sourced as a small share of a League club's receipts (ERA_ECONOMY_MONEY 2.1,
 * Mason; Vamplew); the prices, how many sell and the rule are placeholders (D30). Deterministic: no draw.
 */
public final class SeasonTickets {

    /** The prices offered, in pence: 3s, 5s, 7s 6d, 10s and 15s (placeholder, D30). */
    public static final int[] STEPS = { 36, 60, 90, 120, 180 };
    /** The home League matches a holder sees (11 in 1888-89; placeholder for the price). */
    static final int LEAGUE_HOME = 11;
    /** A season ticket costs this share of paying at every League gate (placeholder). */
    static final double DISCOUNT = 0.75;
    /** At the usual price, this share of the ground buys a season ticket (placeholder). */
    static final double HOLDER_SHARE = 0.03;
    /** How fast the sale falls as the price rises over the usual one: (usual / price) to this (placeholder). */
    static final double PRICE_LOSS = 1.5;
    /** Never more holders than this share of the ground. */
    static final double MAX_SHARE = 0.25;
    /** From this debt level a committee asks a step more (as for the gate, {@link AiGatePrices#DEBT_LEVEL}). */
    static final int DEBT_LEVEL = AiGatePrices.DEBT_LEVEL;

    public static final String WHY_USUAL = "ticket_why_usual";
    public static final String WHY_DEBT = "ticket_why_debt";
    public static final String WHY_GOOD = "ticket_why_good_season";
    public static final String WHY_POOR = "ticket_why_poor_season";
    public static final String WHY_CHOSEN = "ticket_why_chosen";

    /** A proposed price and why (a {@code ticket_why_*} key). */
    public record Proposal(int pence, String why) {
    }

    private SeasonTickets() {
    }

    /** The step nearest the usual price: the League admission at every home League match, less the discount. */
    public static int usualPence(ClubEconomy economy) {
        return STEPS[nearest(economy.admissionPence(Match.LEAGUE_MATCH) * LEAGUE_HOME * DISCOUNT)];
    }

    private static int nearest(double pence) {
        int at = 0;
        for (int i = 1; i < STEPS.length; i++) {
            if (Math.abs(STEPS[i] - pence) < Math.abs(STEPS[at] - pence)) {
                at = i;
            }
        }
        return at;
    }

    /**
     * The committee's price for next season, the same rule for every club (D31): the usual step, a step dearer in debt,
     * else a step dearer after a season in the top quarter of the table, a step cheaper in the bottom third.
     */
    public static Proposal propose(Club club, ClubEconomy economy, Integer place, Integer size) {
        int at = nearest(usualPence(economy));
        String why = WHY_USUAL;
        if (club != null && BudgetManager.debtLevel(club) >= DEBT_LEVEL) {
            at++;
            why = WHY_DEBT;
        } else if (place != null && size != null && size > 0) {
            if (place * 4 <= size) {
                at++;
                why = WHY_GOOD;
            } else if (place * 3 > size * 2) {
                at--;
                why = WHY_POOR;
            }
        }
        at = Math.max(0, Math.min(STEPS.length - 1, at));
        return new Proposal(STEPS[at], why);
    }

    /** Sets the meeting's price on its record (called when the meeting is held). */
    public static void propose(SaveGame game, Club club, AnnualMeetingRecord r, LocalDate day) {
        if (club == null || r == null) {
            return;
        }
        Proposal p = propose(club, ClubEconomies.of(game, club, day), r.getPlace(), r.getLeagueSize());
        r.setSeasonTicketPence(p.pence());
        r.setSeasonTicketWhy(p.why());
    }

    /**
     * The player moves the meeting's price one step dearer ({@code direction > 0}) or cheaper; only before he has
     * answered the meeting. The why becomes his own choice.
     *
     * @return true when the price moved
     */
    public static boolean step(AnnualMeetingRecord r, int direction) {
        if (r == null || r.isDecided() || r.getSeasonTicketPence() == null || direction == 0) {
            return false;
        }
        int at = nearest(r.getSeasonTicketPence());
        int next = Math.max(0, Math.min(STEPS.length - 1, at + (direction > 0 ? 1 : -1)));
        if (next == at) {
            return false;
        }
        r.setSeasonTicketPence(STEPS[next]);
        r.setSeasonTicketWhy(WHY_CHOSEN);
        return true;
    }

    /**
     * How many buy a season ticket at {@code pence}: a share of the ground, more with warm supporters (FAN-02), fewer
     * the dearer the price against the usual one; never more than {@link #MAX_SHARE} of the ground.
     */
    public static int holders(Club club, ClubEconomy economy, int pence) {
        Integer capacity = club != null && club.getStadium() != null ? club.getStadium().getCapacity() : null;
        if (capacity == null || capacity <= 0 || pence <= 0) {
            return 0;
        }
        double usual = usualPence(economy);
        double n = capacity * HOLDER_SHARE * com.rndmodgames.futtoboru.engine.fans.Supporters.crowdFactor(club)
                * Math.pow(usual / pence, PRICE_LOSS);
        return (int) Math.max(0, Math.min(Math.round(n), Math.round(capacity * MAX_SHARE)));
    }

    /** The money {@code holders} tickets at {@code pence} bring, in pounds. */
    public static BigDecimal money(int holders, int pence) {
        return ClubEconomy.pounds((double) holders * pence).setScale(2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * At the rollover that ends {@code season}: every club whose meeting of that season set a price sells its tickets
     * for the next season and books the money now (a one-off income, so the books explain it). Once per club and season.
     *
     * @return the clubs that sold tickets
     */
    public static int bookAll(SaveGame game, int season, LocalDateTime now) {
        int sold = 0;
        if (game == null || now == null) {
            return sold;
        }
        for (Club club : game.getAllClubs()) {
            AnnualMeetingRecord r = club != null ? AnnualMeeting.find(game, club.getId(), season) : null;
            if (r == null || r.getSeasonTicketPence() == null) {
                continue;
            }
            AdmissionChoice choice = club.getAdmissionChoice();
            if (choice != null && choice.getTicketSeason() != null && choice.getTicketSeason() == season + 1) {
                continue; // booked once
            }
            int pence = r.getSeasonTicketPence();
            int holders = holders(club, ClubEconomies.of(game, club, now.toLocalDate()), pence);
            if (choice == null) {
                choice = new AdmissionChoice();
                club.setAdmissionChoice(choice);
            }
            choice.setTickets(season + 1, holders, pence);
            Shortlists.receive(club, money(holders, pence), now);
            sold++;
        }
        Log.info(Log.ENGINE_GAME, "SeasonTickets", sold + " clubs sold season tickets for " + (season + 1));
        return sold;
    }

    /** The holders of the club's season tickets for the season of {@code day}, or 0. */
    public static int holdersFor(Club club, LocalDate day) {
        AdmissionChoice choice = club != null ? club.getAdmissionChoice() : null;
        if (choice == null || choice.getTicketSeason() == null || day == null
                || choice.getTicketSeason() != SeasonCalendar.startYearOf(day)) {
            return 0;
        }
        return choice.getTicketHolders();
    }

    /** The holders who pass the gate of {@code match} free: a League match at the club's own ground; else 0. */
    public static int holdersAt(Club club, Match match) {
        if (club == null || club.getId() == null || match == null || match.getMatchType() == null
                || match.getMatchType() != Match.LEAGUE_MATCH || !club.getId().equals(match.getHomeClubId())
                || match.getVenue() != null || match.getMatchDateTime() == null) {
            return 0;
        }
        return holdersFor(club, match.getMatchDateTime().toLocalDate());
    }

    /** The holders who would have bought a ticket on a selling day: an even share a day, the rest on the day itself. */
    public static int holdersOnDay(int holders, long daysUntilMatch) {
        int share = holders / GateBook.SELLING_DAYS;
        return daysUntilMatch == 0 ? holders - share * (GateBook.SELLING_DAYS - 1) : share;
    }

    /** The tickets still sold for money on a selling day once the holders are counted out. */
    public static int payingToday(int sold, int holders, long daysUntilMatch) {
        return Math.max(0, sold - holdersOnDay(holders, daysUntilMatch));
    }

    /**
     * "120 season-ticket holders (5s each, £30 booked at the start of the season) pass the gate free at League
     * matches." for the gate book and the Finances screen, or the line that says the annual meeting sets them.
     */
    public static String line(Club club, LocalDate today) {
        AdmissionChoice choice = club != null ? club.getAdmissionChoice() : null;
        int holders = holdersFor(club, today);
        if (holders <= 0 || choice == null || choice.getTicketPence() == null) {
            return LanguageModLoader.getValue("tickets_none");
        }
        int pence = choice.getTicketPence();
        return LanguageModLoader.format("tickets_line", holders, Money.format(ClubEconomy.pounds(pence)),
                Money.format(money(holders, pence)));
    }
}
