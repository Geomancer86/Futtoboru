package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.AdmissionChoice;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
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
    /** CHARITY-01: supporters' mood causes of the price against the club's stature. */
    public static final String CAUSE_DEAR = "tickets_dear";
    public static final String CAUSE_CHEAP = "tickets_cheap";
    public static final String MSG_REFUND = "SEASON_TICKET_REFUND";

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
        return bookAll(game, season, now, null, null);
    }

    /**
     * {@link #bookAll(SaveGame, int, LocalDateTime)} with the era's data (CHARITY-01): the matches besides the League's
     * the tickets admit their holders to, the refund owed to the holders of the season just ended for home League
     * matches postponed ({@link #refund}), and the supporters' view of the price against the club's stature
     * ({@link #moodDelta}). Without data the defaults of {@link CharityCupData#DEFAULTS} apply.
     */
    public static int bookAll(SaveGame game, int season, LocalDateTime now, GameData data, MessageManager messages) {
        int sold = 0;
        if (game == null || now == null) {
            return sold;
        }
        CharityCupData.Rules rules = CharityCupData.rules(data, season + 1);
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
            ClubEconomy economy = ClubEconomies.of(game, club, now.toLocalDate());
            int holders = holders(club, economy, pence);
            if (choice == null) {
                choice = new AdmissionChoice();
                club.setAdmissionChoice(choice);
            }
            refund(game, club, choice, season, rules, now, messages); // the season just ended, before its tickets go
            choice.setTickets(season + 1, holders, pence);
            choice.setTicketAdmits(rules.ticketsCup(), rules.ticketsFriendly());
            Shortlists.receive(club, money(holders, pence), now);
            int delta = moodDelta(rules, pence, usualPence(economy), ClubStature.points(club));
            if (holders > 0 && delta != 0) {
                Supporters.shift(club, now, delta, delta < 0 ? CAUSE_DEAR : CAUSE_CHEAP);
            }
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

    /**
     * The holders who pass the gate of {@code match} free: a League match at the club's own ground; since CHARITY-01
     * also a home cup match, or a home friendly, when the era's flags at the sale said the tickets admit to them
     * ({@link AdmissionChoice#isTicketsCup}). The gate of a charity cup match is the charity's, so its holders pay.
     */
    public static int holdersAt(Club club, Match match) {
        if (club == null || club.getId() == null || match == null || match.getMatchType() == null
                || !club.getId().equals(match.getHomeClubId()) || match.getVenue() != null
                || match.getMatchDateTime() == null) {
            return 0;
        }
        int type = match.getMatchType();
        AdmissionChoice choice = club.getAdmissionChoice();
        boolean admits = type == Match.LEAGUE_MATCH
                || (type == Match.CUP_MATCH && match.getCharity() == null && choice != null && choice.isTicketsCup())
                || (type == Match.FRIENDLY_MATCH && choice != null && choice.isTicketsFriendly());
        return admits ? holdersFor(club, match.getMatchDateTime().toLocalDate()) : 0;
    }

    /**
     * CHARITY-01: how the supporters take the price against what the club's stature would bear: the fair price is the
     * usual one scaled from 0.75 (a small club) to 1.25 (the greatest). Over {@code dearPct} of it they are sourer
     * ({@code -moodDear}), under {@code cheapPct} of it they are pleased ({@code +moodCheap}), else no change.
     */
    public static int moodDelta(CharityCupData.Rules rules, int pence, int usualPence, double statureBand) {
        double fair = usualPence * (0.75 + 0.5 * Math.max(0, Math.min(100, statureBand)) / 100.0);
        if (fair <= 0) {
            return 0;
        }
        double pct = 100.0 * pence / fair;
        return pct > rules.dearPct() ? -rules.moodDear() : pct < rules.cheapPct() ? rules.moodCheap() : 0;
    }

    /**
     * CHARITY-01: the holders of the season just ended are owed part of their price back when many home League matches
     * were postponed (frost, flood): {@code refundSharePct} per cent for each postponed match from the
     * {@code refundAfter}-th, to {@code refundCapPct}. The club pays it (an expense), the manager's club is told.
     *
     * @return the pounds refunded (zero when none)
     */
    public static BigDecimal refund(SaveGame game, Club club, AdmissionChoice choice, int season,
            CharityCupData.Rules rules, LocalDateTime now, MessageManager messages) {
        if (choice == null || choice.getTicketSeason() == null || choice.getTicketSeason() != season
                || choice.getTicketHolders() <= 0 || choice.getTicketPence() == null) {
            return BigDecimal.ZERO;
        }
        int postponed = postponedHome(club, season);
        if (postponed < rules.refundAfter()) {
            return BigDecimal.ZERO;
        }
        double pct = Math.min(rules.refundCapPct(), rules.refundSharePct() * (postponed - rules.refundAfter() + 1));
        BigDecimal paid = money(choice.getTicketHolders(), choice.getTicketPence())
                .multiply(BigDecimal.valueOf(pct / 100.0)).setScale(2, java.math.RoundingMode.HALF_UP);
        if (paid.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        club.setClubBalance(club.getClubBalance().subtract(paid));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(paid));
        club.setMonthExpenditure(club.getMonthExpenditure().add(paid));
        if (messages != null && game != null && club == game.getCurrentClub()) {
            com.rndmodgames.futtoboru.data.Message m = new com.rndmodgames.futtoboru.data.Message();
            m.setCategory(com.rndmodgames.futtoboru.data.MessageCategory.SYSTEM);
            m.setMessageType(MSG_REFUND);
            m.setPriority(com.rndmodgames.futtoboru.data.MessagePriority.NORMAL);
            m.setTitle(LanguageModLoader.getValue("tickets_refund_title"));
            m.setPlainTextMessage(LanguageModLoader.format("tickets_refund_body", postponed, choice.getTicketHolders(),
                    Money.format(paid)));
            m.setIsRead(false);
            m.setIsDeleted(false);
            messages.deliverMessage(m);
        }
        return paid;
    }

    /** Home League matches of {@code club} in the engagement season {@code season} that were postponed at least once. */
    static int postponedHome(Club club, int season) {
        int n = 0;
        for (java.util.List<Match> list : java.util.Arrays.asList(club.getPlayedMatches(), club.getScheduledMatches())) {
            for (Match m : list == null ? java.util.List.<Match>of() : list) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && club.getId() != null && club.getId().equals(m.getHomeClubId())
                        && m.getPostponements() != null && m.getPostponements() > 0 && m.getMatchDateTime() != null
                        && com.rndmodgames.futtoboru.engine.contracts.ContractCalendar
                                .seasonOf(m.getMatchDateTime().toLocalDate()) == season) {
                    n++;
                }
            }
        }
        return n;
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
