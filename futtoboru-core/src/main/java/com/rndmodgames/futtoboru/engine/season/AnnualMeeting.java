package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Question;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.finances.FriendlyGuarantee;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * AGM-01a: the annual meeting at the end of the season, built from the year's real accounts, the committee's review
 * and the League's vote. {@link #build} is pure (club data in, one {@link AnnualMeetingRecord} out); {@link #hold}
 * is the hook the vote calls: every club of the League and every candidate gets its record (D31), and an AI club's
 * secretary is re-engaged or dismissed by {@link #reengages}, the rule the player's offer follows too (the player's
 * answer is AGM-01b).
 *
 * <p>The three questions point at the three largest account lines; the text lives in the bundles
 * ({@code agm_question_<line key>}, {@code agm_line_<line key>}).
 */
public final class AnnualMeeting {

    // account line keys (stable: saved in the records)
    public static final String GATES = "gates";
    public static final String GUARANTEES = "guarantees";
    public static final String PRIZES = "prizes";
    public static final String SUBSCRIPTIONS = "subscriptions";
    public static final String PLAYER_WAGES = "player_wages";
    public static final String STAFF_WAGES = "staff_wages";
    public static final String GROUND = "ground";
    public static final String RUNNING = "running";
    public static final String INTEREST = "interest";

    public static final int QUESTIONS = 3;

    /** Placeholder (D30): the confidence a committee needs to keep its secretary. */
    static final int REENGAGE_AT = 35;
    /** Placeholder: a League member that lost its place at the vote asks for more. */
    static final int VOTED_OUT_EXTRA = 10;

    /** AGM-01b: the options for each question (bundle {@code agm_screen_answer_<n>}). */
    public static final int ANSWERS = 3;
    /** Placeholder (D30): what each answer does to the committee's confidence once the terms are accepted. */
    static final int[] ANSWER_CONFIDENCE = { 3, 1, -3 };
    /** The letter that calls the player to the meeting. */
    public static final String MSG_MEETING = "AGM_MEETING";
    /** AGM-01c: the letter that says the committee took the player's silence as consent or as resignation. */
    public static final String MSG_SILENCE = "AGM_SILENCE";

    private AnnualMeeting() {
    }

    // ------------------------------------------------------------------------------------------------ the rule

    /**
     * Does the committee keep its secretary? Nobody to keep after a dismissal; otherwise his confidence must reach
     * {@value #REENGAGE_AT}, more for a League member that lost its place at the vote ({@link #lostPlace}). FIX-AGM:
     * an applicant that was not elected is where it was a year ago and asks for nothing more (every year most
     * applicants fail); nor does the debt, already in the confidence every week (BUG-08) and at the season's review.
     */
    public static boolean reengages(Long secretaryId, int confidence, boolean lostPlace) {
        if (secretaryId == null) {
            return false;
        }
        int need = REENGAGE_AT + (lostPlace ? VOTED_OUT_EXTRA : 0);
        return confidence >= need;
    }

    /** FIX-AGM: was the club a retiring League member that the vote did not re-elect? */
    public static boolean lostPlace(ReElection vote, Long clubId) {
        return vote != null && clubId != null && vote.getRetiringIds().contains(clubId)
                && !vote.getElectedIds().contains(clubId);
    }

    /** What the vote made of a club: not a candidate, re-elected (a member), elected (an applicant) or out. */
    public static String voteOutcome(ReElection vote, Long clubId) {
        if (vote == null || clubId == null || !vote.candidates().contains(clubId)) {
            return AnnualMeetingRecord.VOTE_NONE;
        }
        boolean elected = vote.getElectedIds().contains(clubId);
        if (!elected) {
            return AnnualMeetingRecord.VOTE_OUT;
        }
        return vote.getRetiringIds().contains(clubId) ? AnnualMeetingRecord.VOTE_REELECTED
                : AnnualMeetingRecord.VOTE_ELECTED;
    }

    /** LG-1892b: what ballot two made of a club the First turned down: elected, out, or out for striking the clause. */
    public static String secondOutcome(ReElection vote, Long clubId) {
        if (vote == null || clubId == null || !vote.hasSecondBallot()) {
            return null;
        }
        if (vote.getSecondCandidateIds().contains(clubId)) {
            return vote.getSecondElectedIds().contains(clubId) ? AnnualMeetingRecord.VOTE_ELECTED
                    : AnnualMeetingRecord.VOTE_OUT;
        }
        return vote.getFirstOnlyIds().contains(clubId) && vote.getApplicantIds().contains(clubId)
                && !vote.getElectedIds().contains(clubId) ? AnnualMeetingRecord.VOTE_FIRST_ONLY : null;
    }

    // ------------------------------------------------------------------------------------------------ accounts

    /**
     * The season's accounts from the club's books between {@code from} and {@code to}: gates (ticket money), the
     * friendly guarantees received, prize money (BUG-09) and subscriptions; then player wages, staff wages (with the
     * secretary's), the ground (upkeep, pitch, rent), running costs (materials, administration, travel, match days,
     * other) and interest. Always the same nine lines, in this order.
     */
    public static List<Line> accounts(Club club, LocalDateTime from, LocalDateTime to) {
        BigDecimal gates = BigDecimal.ZERO;
        BigDecimal subscriptions = BigDecimal.ZERO;
        BigDecimal playerWages = BigDecimal.ZERO;
        BigDecimal staffWages = BigDecimal.ZERO;
        BigDecimal ground = BigDecimal.ZERO;
        BigDecimal running = BigDecimal.ZERO;
        BigDecimal interest = BigDecimal.ZERO;
        BigDecimal guarantees = BigDecimal.ZERO;
        BigDecimal prizes = BigDecimal.ZERO;
        if (club != null) {
            for (MatchIncome income : club.getMatchIncomes()) {
                if (income != null && income.getMatchDate() != null && !income.getMatchDate().isBefore(from)
                        && !income.getMatchDate().isAfter(to)) {
                    gates = gates.add(income.getTicketRevenue());
                }
            }
            guarantees = FriendlyGuarantee.received(club, from);
            prizes = club.getSeasonPrizeIncome();
            for (ClubExpenses e : club.getExpensesHistory()) {
                if (e == null || e.getPeriodStart() == null || e.getPeriodStart().isBefore(from)
                        || e.getPeriodStart().isAfter(to)) {
                    continue;
                }
                subscriptions = subscriptions.add(e.getSubscriptions());
                playerWages = playerWages.add(e.getPlayerWages());
                staffWages = staffWages.add(e.getStaffWages()).add(e.getSecretaryWage());
                ground = ground.add(e.getStadiumMaintenance()).add(e.getPitchMaintenance()).add(e.getStadiumRent());
                running = running.add(e.getMaterialsEquipment()).add(e.getAdministrativeExpenses())
                        .add(e.getTravelExpenses()).add(e.getMatchdayExpenses()).add(e.getOtherExpenses());
                interest = interest.add(e.getInterestExpenses());
            }
        }
        List<Line> lines = new ArrayList<>();
        lines.add(new Line(GATES, true, gates));
        lines.add(new Line(GUARANTEES, true, guarantees));
        lines.add(new Line(PRIZES, true, prizes));
        lines.add(new Line(SUBSCRIPTIONS, true, subscriptions));
        lines.add(new Line(PLAYER_WAGES, false, playerWages));
        lines.add(new Line(STAFF_WAGES, false, staffWages));
        lines.add(new Line(GROUND, false, ground));
        lines.add(new Line(RUNNING, false, running));
        lines.add(new Line(INTEREST, false, interest));
        return lines;
    }

    /**
     * The members' questions: one for each of the {@value #QUESTIONS} largest account lines (ties keep the accounts'
     * order), each put by a committee member (the asker rotates by the season, so it differs year to year).
     */
    public static List<Question> questions(List<Line> accounts, List<CommitteeMember> members, int seasonYear) {
        List<Line> sorted = new ArrayList<>(accounts);
        sorted.sort((a, b) -> b.getAmount().compareTo(a.getAmount())); // stable: ties stay in the accounts' order
        List<Question> out = new ArrayList<>();
        for (int i = 0; i < Math.min(QUESTIONS, sorted.size()); i++) {
            Line line = sorted.get(i);
            CommitteeMember who = members.isEmpty() ? null
                    : members.get(Math.floorMod(i + seasonYear, members.size()));
            out.add(new Question(line.getKey(), who != null ? who.getFullName() : "", who != null ? who.getRole() : "",
                    line.getAmount()));
        }
        return out;
    }

    // -------------------------------------------------------------------------------------------------- build

    /**
     * One club's record, pure: the accounts from {@code from} to {@code now}, the three questions, the review's
     * result (place, confidence, balance, debt level), the vote and whether the committee keeps its secretary.
     *
     * @param place the club's place in the final table, or null (not a member)
     * @param leagueSize the clubs in that table, or null
     */
    public static AnnualMeetingRecord build(Club club, ClubCommittee committee, ReElection vote, Integer place,
            Integer leagueSize, int seasonYear, LocalDateTime from, LocalDateTime now) {
        return build(club, committee, vote, place, leagueSize, seasonYear, from, now, CommitteeManager.NEW_MAN_DAYS);
    }

    /** DIFF-02: the same with the days of grace of the committee's level (the player's club only; AI clubs Normal) */
    public static AnnualMeetingRecord build(Club club, ClubCommittee committee, ReElection vote, Integer place,
            Integer leagueSize, int seasonYear, LocalDateTime from, LocalDateTime now, int newManDays) {
        AnnualMeetingRecord r = new AnnualMeetingRecord();
        r.setClubId(club.getId());
        r.setSeasonYear(seasonYear);
        r.setHeld(now);
        r.getAccounts().addAll(accounts(club, from, now));
        r.getQuestions().addAll(questions(r.getAccounts(), committee.getMembers(), seasonYear));
        r.setPlace(place);
        r.setLeagueSize(leagueSize);
        r.setTargetPosition(committee.getTargetPosition());
        r.setConfidence(committee.getConfidence());
        r.setDebtLevel(BudgetManager.debtLevel(club));
        r.setBalanceStart(committee.getStartBalance());
        r.setBalanceEnd(club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO);
        r.setVote(voteOutcome(vote, club.getId()));
        if (vote != null) {
            int at = vote.candidates().indexOf(club.getId());
            if (at >= 0 && at < vote.getVotes().size()) {
                r.setVotesFor(vote.getVotes().get(at));
            }
            if (vote.hasSecondBallot()) { // LG-1892b: the meeting also filled a Second Division
                r.setSecondDivisionClubs(vote.getSecondPlaces());
                r.setSecondBallot(secondOutcome(vote, club.getId()));
                r.setSecondVotesFor(vote.secondVotesOf(club.getId()));
            }
            if (vote.getExtraPlaces() > 0) { // LG-14: the meeting grew the League
                r.setLeagueGrowsTo(vote.getGrowsTo());
                r.setExtraPlaces(vote.getExtraPlaces());
            }
        }
        if (club.getSupporters() != null) { // FAN-01: the supporters are heard
            r.setSupportersMood(club.getSupporters().getMood());
            for (com.rndmodgames.futtoboru.data.CommitteeMover c
                    : com.rndmodgames.futtoboru.engine.fans.Supporters.told(club.getSupporters(), 2)) {
                r.getSupportersCauses().add(c.getCause());
            }
        }
        r.setSecretaryId(committee.getSecretaryId());
        r.setReengaged(reengages(committee.getSecretaryId(), committee.getConfidence(), lostPlace(vote, club.getId()))
                || committee.getSecretaryId() != null
                        && com.rndmodgames.futtoboru.engine.committee.CommitteeManager.newMan(committee, now, newManDays));
        return r;
    }

    /** @return the club's record for a season, or null */
    public static AnnualMeetingRecord find(SaveGame game, Long clubId, int seasonYear) {
        if (game == null || clubId == null) {
            return null;
        }
        for (AnnualMeetingRecord r : game.getAnnualMeetings()) {
            if (r != null && clubId.equals(r.getClubId()) && r.getSeasonYear() != null && r.getSeasonYear() == seasonYear) {
                return r;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------------- hold

    /**
     * Called when the League's vote has just been held: a record for every club of the League and every candidate
     * (and the player's club), stored once per season. At an AI club the committee's decision about its secretary is
     * carried out now; the player's club is left for AGM-01b.
     *
     * @return the records made
     */
    public static List<AnnualMeetingRecord> hold(Futtoboru app, League league, CompetitionEdition season,
            LocalDateTime now) {
        List<AnnualMeetingRecord> made = new ArrayList<>();
        SaveGame game = app != null ? app.getCurrentGame() : null;
        if (game == null || league == null || season == null || season.getReElection() == null || now == null) {
            return made;
        }
        ReElection vote = season.getReElection();
        String country = Leagues.calendarCountry(league); // C2-15: the league's own calendar, never the career's
        int year = season.getStartDate() != null ? season.getStartDate().getYear()
                : SeasonCalendar.startYearOf(now.toLocalDate(), country);
        LocalDateTime from = seasonStart(game, year, country);
        List<LeagueStandingRow> table = season.getFinalStandings();

        Map<Long, Club> clubs = new LinkedHashMap<>();
        for (Club c : league.getLeagueClubs()) {
            if (c != null && c.getId() != null) {
                clubs.put(c.getId(), c);
            }
        }
        for (Long id : vote.candidates()) {
            Club c = game.getClubById(id);
            if (c != null && c.getId() != null) {
                clubs.putIfAbsent(c.getId(), c);
            }
        }
        for (LeagueStandingRow row : table) { // ALL-01c: a club of this season that has since gone to another league
            Club c = row != null && row.getClubId() != null ? game.getClubById(row.getClubId()) : null;
            if (c != null) {
                clubs.putIfAbsent(c.getId(), c);
            }
        }
        Club own = game.getCurrentClub();
        if (own != null && own.getId() != null) {
            clubs.putIfAbsent(own.getId(), own);
        }
        for (Club club : clubs.values()) {
            ClubCommittee committee = club.getCommittee();
            if (committee == null || find(game, club.getId(), year) != null || meetsLater(game, league, club, now)) {
                continue;
            }
            Integer place = null;
            for (int i = 0; i < table.size(); i++) {
                if (club.getId().equals(table.get(i).getClubId())) {
                    place = i + 1;
                }
            }
            boolean ours = club == own;
            int graceDays = ours ? CommitteeManager.newManDays(game) : CommitteeManager.NEW_MAN_DAYS; // DIFF-02
            AnnualMeetingRecord r = build(club, committee, vote, place, table.isEmpty() ? null : table.size(), year, from, now,
                    graceDays);
            motion(club, ours, r, now); // GRD-03c: the limited-company motion, debated with the meeting's other business
            r.setSeasonFacts(SeasonPage.facts(club, table, from, now, game)); // AN-01: kept as it was, never recomputed
            r.setLeagueName(league.getName()); // ALL-01c: whose meeting it was
            // GATE-02: next season's season-ticket price, the same rule for every club (the player may move it)
            com.rndmodgames.futtoboru.engine.finances.SeasonTickets.propose(game, club, r, now.toLocalDate());
            if (!ours) {
                r.setDecided(true);
                if (!r.isReengaged() && committee.getSecretaryId() != null) {
                    CommitteeManager.dismissAtMeeting(game, club, committee, now, app.getClubStaffManager());
                }
            }
            if (r.isReengaged() && committee.getSecretaryId() != null
                    && !CommitteeManager.newMan(committee, now, graceDays)) {
                // CAREER-02: the committee keeping its secretary is a mark in his favour (player and AI alike)
                com.rndmodgames.futtoboru.engine.jobs.SecretaryFame.reelected(
                        CommitteeManager.person(game, committee.getSecretaryId()), CommitteeManager.seasonOf(game, now));
            }
            game.getAnnualMeetings().add(r);
            made.add(r);
            if (ours) {
                com.rndmodgames.futtoboru.engine.records.Career.seasonServed(game, club); // AN-02
                if (place != null && place == 1) { // FIX-DIV3: the own club may be in no table of this league
                    com.rndmodgames.futtoboru.system.newgame.RpgPicks.milestone(game, "title"); // DIFF-04
                }
                callToMeeting(app, club, r, now);
            }
        }
        Log.info(Log.ENGINE_GAME, "AnnualMeeting", league.getName() + " " + year + ": " + made.size() + " clubs held their meeting");
        return made;
    }

    /**
     * GRD-03c: an AI committee puts its motion on the agenda (the player's was put by the secretary from the Committee
     * card), then the meeting votes whatever stands and the minutes record it.
     */
    static void motion(Club club, boolean ours, AnnualMeetingRecord r, LocalDateTime now) {
        if (!ours) {
            LimitedCompanies.aiMotion(club, now, now);
        }
        int[] support = { 0 };
        String outcome = LimitedCompanies.atMeeting(club, now, support);
        if (outcome == null) {
            return;
        }
        r.setCompanyMotion(outcome, support[0]);
        if (!ours && AnnualMeetingRecord.MOTION_CARRIED.equals(outcome)) {
            LimitedCompanies.aiAfterCarried(club, now);
        }
    }

    /**
     * ALL-01c: a club of another league that has not yet held its own meeting (the Alliance, still playing or waiting
     * for its vote) has its annual meeting there, with its own table, not at this league's.
     */
    static boolean meetsLater(SaveGame game, League league, Club club, LocalDateTime now) {
        League own = Leagues.of(game, club);
        if (own == null || own == league) {
            return false;
        }
        if (ReElectionManager.hasPendingMeeting(own)) {
            return true;
        }
        for (CompetitionEdition e : own.getEditions()) {
            if (e != null && e.getFinalStandings().isEmpty() && e.getStartDate() != null
                    && !e.getStartDate().isAfter(now)) {
                return true; // its season is still being played
            }
        }
        return false;
    }

    // --------------------------------------------------------------------------------------- the player's scene

    /** AGM-01b: the urgent letter that calls the player to his meeting (the run stops on it; it opens the screen). */
    private static void callToMeeting(Futtoboru app, Club club, AnnualMeetingRecord r, LocalDateTime now) {
        MessageManager messages = app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
        if (messages == null) {
            return;
        }
        Message m = new Message();
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG_MEETING);
        m.setPriority(MessagePriority.URGENT);
        m.setTitle(LanguageModLoader.format("agm_letter_title", Season.shown(r.getSeasonYear())));
        String text = LanguageModLoader.format("agm_letter_text", LetterTokens.club(club), GameFormat.mediumDate(now.toLocalDate()));
        String motion = companyMotionText(r, r.getHeld() != null ? r.getHeld() : now);
        if (motion != null) { // GRD-03c: the minutes record the motion
            text += " " + motion;
        }
        LetterTokens.set(m, text); // LINK-ALL-03
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.ANNUAL_MEETING);
        m.setIsRead(false);
        m.setIsDeleted(false);
        messages.deliverMessage(m);
    }

    /**
     * GRD-03c: the minutes' line on the limited-company motion, or null when none was voted. RULE-91: once the League
     * recognises only a club majority's vote at a duly-constituted meeting ({@link EraRules#clubMajorityRule}, February
     * 1892), the line says the League will hold the club to the members' vote.
     */
    public static String companyMotionText(AnnualMeetingRecord r, LocalDateTime now) {
        if (r == null || r.getCompanyMotion() == null) {
            return null;
        }
        String text = LanguageModLoader.format(AnnualMeetingRecord.MOTION_CARRIED.equals(r.getCompanyMotion())
                ? "agm_company_carried" : "agm_company_lost", r.getCompanySupport() != null ? r.getCompanySupport() : 0);
        if (now != null && EraRules.clubMajorityRule(now.toLocalDate())) {
            text += " " + LanguageModLoader.format("agm_company_majority_rule");
        }
        return text;
    }

    /** The player's latest meeting, settled or not (the scene shows it), or null before the first one. */
    public static AnnualMeetingRecord latestOf(SaveGame game, Club club) {
        AnnualMeetingRecord best = null;
        if (game != null && club != null) {
            for (AnnualMeetingRecord r : game.getAnnualMeetings()) {
                if (r != null && club.getId() != null && club.getId().equals(r.getClubId()) && r.getSeasonYear() != null
                        && (best == null || r.getSeasonYear() > best.getSeasonYear())) {
                    best = r;
                }
            }
        }
        return best;
    }

    /**
     * The player's answer to his meeting, in one call: the three answers (one option each) and the terms accepted or
     * refused. Accepting needs the committee's offer ({@link AnnualMeetingRecord#isReengaged}); the answers then move
     * the committee's confidence a little (placeholder). Leaving makes the secretary resign like a dismissed man, so
     * the player is out of work and looks elsewhere. A meeting settles once.
     *
     * @return false when nothing was done: already settled, answers missing or out of range, or terms not on offer
     */
    public static boolean settle(Futtoboru app, AnnualMeetingRecord r, List<Integer> answers, boolean accept) {
        SaveGame game = app != null ? app.getCurrentGame() : null;
        if (game == null || r == null || r.isDecided() || answers == null || answers.size() != QUESTIONS
                || (accept && !r.isReengaged())) {
            return false;
        }
        for (Integer a : answers) {
            if (a == null || a < 0 || a >= ANSWERS) {
                return false;
            }
        }
        Club club = game.getClubById(r.getClubId());
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        if (club == null || committee == null) {
            return false;
        }
        r.getAnswers().clear();
        r.getAnswers().addAll(answers);
        r.setAccepted(accept);
        r.setDecided(true);
        if (accept) {
            int delta = 0;
            for (Integer a : answers) {
                delta += ANSWER_CONFIDENCE[a];
            }
            committee.setConfidence(Math.max(0, Math.min(100, committee.getConfidence() + delta)));
        } else if (committee.getSecretaryId() != null) {
            if (!r.isReengaged()) {
                com.rndmodgames.futtoboru.engine.records.Career.dismissed(game, club); // AN-02: no terms were on offer
            }
            CommitteeManager.dismissAtMeeting(game, club, committee, game.getGameDate(), app.getClubStaffManager());
        }
        Log.info(Log.ENGINE_GAME, "AnnualMeeting", club.getName() + " " + r.getSeasonYear() + ": the secretary "
                + (accept ? "accepted the terms" : "looked elsewhere"));
        return true;
    }

    /**
     * AGM-01c: at the 1 May rollover a meeting the player never answered is settled by silence. With terms on offer
     * the committee takes it as consent (neutral answers, no confidence change); without, as resignation (the secretary
     * leaves as in {@link #settle}). A short letter says which.
     *
     * @return the meetings settled this way
     */
    public static int settleUndecided(Futtoboru app, LocalDateTime now) {
        SaveGame game = app != null ? app.getCurrentGame() : null;
        int settled = 0;
        if (game == null) {
            return settled;
        }
        for (AnnualMeetingRecord r : new ArrayList<>(game.getAnnualMeetings())) {
            if (r == null || r.isDecided()) {
                continue;
            }
            Club club = game.getClubById(r.getClubId());
            ClubCommittee committee = club != null ? club.getCommittee() : null;
            boolean accept = r.isReengaged();
            r.setAccepted(accept);
            r.setDecided(true);
            if (!accept && committee != null && committee.getSecretaryId() != null) {
                com.rndmodgames.futtoboru.engine.records.Career.dismissed(game, club); // AN-02
                CommitteeManager.dismissAtMeeting(game, club, committee, now != null ? now : game.getGameDate(),
                        app.getClubStaffManager());
            }
            settled++;
            Log.info(Log.ENGINE_GAME, "AnnualMeeting", (club != null ? club.getName() : r.getClubId()) + " "
                    + r.getSeasonYear() + ": silence taken as " + (accept ? "consent" : "resignation"));
            MessageManager messages = app.getGameEngine() != null ? app.getGameEngine().getMessageManager() : null;
            if (messages != null) {
                Message m = new Message();
                m.setCategory(MessageCategory.JOB);
                m.setMessageType(MSG_SILENCE);
                m.setPriority(MessagePriority.NORMAL);
                m.setTitle(LanguageModLoader.format("agm_silence_title", Season.shown(r.getSeasonYear())));
                LetterTokens.set(m, accept ? LanguageModLoader.format("agm_silence_consent", LetterTokens.club(club))
                        : LanguageModLoader.format("agm_silence_resigned", LetterTokens.club(club)));
                m.setActionData(r.getClubId());
                m.setIsRead(false);
                m.setIsDeleted(false);
                messages.deliverMessage(m);
            }
        }
        return settled;
    }

    /** The day the club's books for the season begin: the last 1 May rollover, or the game's start in its first season. */
    static LocalDateTime seasonStart(SaveGame game, int year, String country) {
        LocalDateTime gameStart = game.getGameStartDate();
        if (gameStart == null || year > SeasonCalendar.startYearOf(gameStart.toLocalDate(), country)) {
            return ContractCalendar.nextSeasonStart(country, year - 1);
        }
        return gameStart;
    }
}
