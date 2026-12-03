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
    /** FAN-01: what the supporters said at the meeting, one line; null when the record has none (an older save). */
    public final String supporters;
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
        this.supporters = r.getSupportersMood() != null
                ? com.rndmodgames.futtoboru.engine.fans.Supporters.line(r.getSupportersMood(), r.getSupportersCauses())
                : null;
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

    public static String answerKey(int option) {
        return "agm_screen_answer_" + option;
    }

    public String termsKey() {
        return termsOffered ? "agm_reengaged" : "agm_not_reengaged";
    }

    public String settledKey() {
        return accepted ? "agm_screen_settled_accepted" : "agm_screen_settled_left";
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
