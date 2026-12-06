package com.rndmodgames.futtoboru.engine.season;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Question;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * AGM-01b: what the annual meeting screen shows, as plain data (no widgets): the accounts, the three questions, the
 * vote, the place against the target, the expectations for next season and what the player may still answer. Built
 * from the stored {@link AnnualMeetingRecord}, so a later visit shows what was true at the meeting.
 */
public final class AnnualMeetingPage {

    public final String clubName;
    public final int seasonYear;
    public final List<Line> income = new ArrayList<>();
    public final List<Line> spending = new ArrayList<>();
    public final List<Question> questions;
    public final BigDecimal balanceStart;
    public final BigDecimal balanceEnd;
    public final Integer place;
    public final Integer leagueSize;
    public final Integer targetPosition;
    public final String vote;
    public final Integer votesFor;
    /** LG-14: the League's size next season when this meeting grew it, and the new places; null otherwise. */
    public final Integer leagueGrowsTo;
    public final Integer extraPlaces;
    /** ALL-01c: the league whose meeting it was; null for a record from an older save. */
    public final String leagueName;
    /** LG-1892b: the Second Division's chairs filled at this meeting, and the club's second ballot; null otherwise. */
    public final Integer secondDivisionClubs;
    public final String secondBallot;
    public final Integer secondVotesFor;
    /** FAN-01: what the supporters said at the meeting, one line; null when the record has none (an older save). */
    public final String supporters;
    /** GATE-02: next season's season-ticket price in pence and why (a bundle key); null in an older save. */
    public final Integer ticketPence;
    public final String ticketWhy;
    /** GATE-02: how many would buy at that price, as things stand (the sale is made at the 1 May rollover). */
    public final int ticketHolders;
    /** DEPTH-TICKETS: the band chosen and the committee's, the perks, and the price a holder pays with them. */
    public final String ticketBand;
    public final String ticketCommitteeBand;
    public final boolean ticketStand;
    public final boolean ticketCharity;
    public final Integer ticketPrice;
    /** GRD-03c: the limited-company motion of this meeting (carried or lost) and the support; null when none. */
    public final String companyMotion;
    public final Integer companySupport;
    /** RULE-91: the minutes' whole line on the motion (with the League's majority rule once it holds), or null. */
    private final String companyText;
    /** The place the committee would ask of the club next season (read now, set when the season is drawn up), or null. */
    public final Integer nextTarget;
    /** The committee offers new terms. */
    public final boolean termsOffered;
    /** The player has already answered. */
    public final boolean settled;
    /** If settled: he accepted. */
    public final boolean accepted;
    /** The options picked, one per question (empty until settled). */
    public final List<Integer> answers;

    private AnnualMeetingPage(SaveGame game, Club club, AnnualMeetingRecord r) {
        this.clubName = club != null ? club.getName() : "";
        this.seasonYear = r.getSeasonYear() != null ? r.getSeasonYear() : 0;
        for (Line l : r.getAccounts()) {
            (l.isIncome() ? income : spending).add(l);
        }
        this.questions = List.copyOf(r.getQuestions());
        this.balanceStart = r.getBalanceStart();
        this.balanceEnd = r.getBalanceEnd();
        this.place = r.getPlace();
        this.leagueSize = r.getLeagueSize();
        this.targetPosition = r.getTargetPosition();
        this.vote = r.getVote();
        this.votesFor = r.getVotesFor();
        this.leagueGrowsTo = r.getLeagueGrowsTo();
        this.extraPlaces = r.getExtraPlaces();
        this.leagueName = r.getLeagueName();
        this.secondDivisionClubs = r.getSecondDivisionClubs();
        this.secondBallot = r.getSecondBallot();
        this.secondVotesFor = r.getSecondVotesFor();
        this.supporters = r.getSupportersMood() != null
                ? com.rndmodgames.futtoboru.engine.fans.Supporters.line(r.getSupportersMood(), r.getSupportersCauses())
                : null;
        this.ticketPence = r.getSeasonTicketPence();
        this.ticketWhy = r.getSeasonTicketWhy();
        this.ticketHolders = ticketPence != null && club != null && game.getGameDate() != null
                ? com.rndmodgames.futtoboru.engine.finances.SeasonTickets.target(game, club, r,
                        game.getGameDate().toLocalDate())
                : 0;
        this.ticketBand = r.getSeasonTicketBand();
        this.ticketCommitteeBand = r.getSeasonTicketCommitteeBand();
        this.ticketStand = r.isSeasonTicketStand();
        this.ticketCharity = r.isSeasonTicketCharity();
        this.ticketPrice = com.rndmodgames.futtoboru.engine.finances.SeasonTickets.pricePence(r);
        this.companyMotion = r.getCompanyMotion();
        this.companySupport = r.getCompanySupport();
        this.companyText = AnnualMeeting.companyMotionText(r, r.getHeld());
        this.nextTarget = club != null ? CommitteeManager.nextTargetPosition(game, club, r.getPlace()) : null;
        this.termsOffered = r.isReengaged();
        this.settled = r.isDecided();
        this.accepted = r.isAccepted();
        this.answers = List.copyOf(r.getAnswers());
    }

    // bundle keys the screen draws (kept here: the screen holds no literal keys it builds)
    public static String lineKey(Line l) {
        return "agm_line_" + l.getKey();
    }

    public static String questionKey(Question q) {
        return "agm_question_" + q.getLineKey();
    }

    /** ALL-01c: the vote line names the league when the record knows it ({@code agm_vote_in_<vote>}, {0} = league). */
    public String voteKey() {
        return (leagueName != null ? "agm_vote_in_" : "agm_vote_") + vote;
    }

    /** ALL-01c: the vote line, the league named when known. */
    public String voteLine() {
        return leagueName != null ? com.rndmodgames.localization.LanguageModLoader.format(voteKey(), leagueName)
                : com.rndmodgames.localization.LanguageModLoader.getValue(voteKey());
    }

    /** LG-1892b: the line on the Second Division's ballot for this club, or null when the meeting formed none. */
    public String secondBallotLine() {
        if (secondDivisionClubs == null) {
            return null;
        }
        String formed = com.rndmodgames.localization.LanguageModLoader.format("agm_screen_second_division",
                secondDivisionClubs);
        if (secondBallot == null) {
            return formed;
        }
        int votes = secondVotesFor != null ? secondVotesFor : 0;
        String own = AnnualMeetingRecord.VOTE_ELECTED.equals(secondBallot)
                ? com.rndmodgames.localization.LanguageModLoader.format("agm_screen_second_elected", votes)
                : AnnualMeetingRecord.VOTE_OUT.equals(secondBallot)
                        ? com.rndmodgames.localization.LanguageModLoader.format("agm_screen_second_out", votes)
                        : com.rndmodgames.localization.LanguageModLoader.getValue("agm_screen_second_first_only");
        return formed + " " + own;
    }

    public static String answerKey(int option) {
        return "agm_screen_answer_" + option;
    }

    public String termsKey() {
        return termsOffered ? "agm_reengaged" : "agm_not_reengaged";
    }

    public String settledKey() {
        return accepted ? "agm_screen_settled_accepted" : "agm_screen_settled_left";
    }

    /** GATE-02: the season-ticket line: the price, why, how many would buy and the money; null in an older save. */
    public String ticketLine() {
        if (ticketPence == null) {
            return null;
        }
        if (ticketBand != null) { // DEPTH-TICKETS: the band, the perks' price, the summer sale
            return com.rndmodgames.localization.LanguageModLoader.format("agm_tickets_sale_line",
                    com.rndmodgames.futtoboru.data.Season.label(seasonYear + 1),
                    com.rndmodgames.futtoboru.engine.finances.Money.format(
                            com.rndmodgames.futtoboru.data.ClubEconomy.pounds(ticketPrice)),
                    com.rndmodgames.futtoboru.engine.finances.SeasonTickets.bandWord(ticketBand),
                    com.rndmodgames.localization.LanguageModLoader.getValue(ticketWhy != null ? ticketWhy
                            : com.rndmodgames.futtoboru.engine.finances.SeasonTickets.WHY_USUAL),
                    ticketHolders, com.rndmodgames.futtoboru.engine.finances.Money.format(
                            com.rndmodgames.futtoboru.engine.finances.SeasonTickets.money(ticketHolders, ticketPrice)),
                    com.rndmodgames.localization.LanguageModLoader.getValue(ticketStand ? "ticket_perk_stand_on"
                            : "ticket_perk_stand_off"),
                    com.rndmodgames.localization.LanguageModLoader.getValue(ticketCharity ? "ticket_perk_charity_on"
                            : "ticket_perk_charity_off"));
        }
        return com.rndmodgames.localization.LanguageModLoader.format("agm_tickets_line",
                com.rndmodgames.futtoboru.data.Season.label(seasonYear + 1),
                com.rndmodgames.futtoboru.engine.finances.Money.format(
                        com.rndmodgames.futtoboru.data.ClubEconomy.pounds(ticketPence)),
                com.rndmodgames.localization.LanguageModLoader.getValue(ticketWhy != null ? ticketWhy
                        : com.rndmodgames.futtoboru.engine.finances.SeasonTickets.WHY_USUAL),
                ticketHolders, com.rndmodgames.futtoboru.engine.finances.Money.format(
                        com.rndmodgames.futtoboru.engine.finances.SeasonTickets.money(ticketHolders, ticketPence)));
    }

    /** DEPTH-TICKETS: the committee's view of the band, or null in an older save. */
    public String committeeLine() {
        if (ticketCommitteeBand == null) {
            return null;
        }
        return com.rndmodgames.localization.LanguageModLoader.format("agm_tickets_committee",
                com.rndmodgames.futtoboru.engine.finances.SeasonTickets.bandWord(ticketCommitteeBand));
    }

    /** GRD-03c: the minutes' line on the company motion, or null when there was none. */
    public String companyLine() {
        return companyText;
    }

    public String leaveKey() {
        return termsOffered ? "agm_screen_leave" : "agm_screen_leave_only";
    }

    /** @return the page of the club's latest meeting, or null when it has held none */
    public static AnnualMeetingPage of(SaveGame game, Club club) {
        AnnualMeetingRecord r = AnnualMeeting.latestOf(game, club);
        return r == null ? null : new AnnualMeetingPage(game, club, r);
    }
}
