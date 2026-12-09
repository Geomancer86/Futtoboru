package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AGM-01a: the facts of one club's annual meeting at the end of a season, stored when the League's vote is held
 * (never recomputed, so a later screen shows what was true then). One record per club and season, in
 * {@code SaveGame.annualMeetings} (optional, saveVersion 3). Built by {@code engine/season/AnnualMeeting}.
 */
public class AnnualMeetingRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The club did not stand for election (it is a member the vote did not touch, or not in the League). */
    public static final String VOTE_NONE = "none";
    /** A member that retired and was re-elected. */
    public static final String VOTE_REELECTED = "reelected";
    /** An applicant that was elected. */
    public static final String VOTE_ELECTED = "elected";
    /** A member that was not re-elected, or an applicant that was not elected. */
    public static final String VOTE_OUT = "out";

    private Long clubId;
    /** The football year (1888 = 1888-89). */
    private Integer seasonYear;
    private LocalDateTime held;

    /** The season's accounts: income lines then expenditure lines. */
    private List<Line> accounts = new ArrayList<>();
    /** The three members' questions, about the three largest lines. */
    private List<Question> questions = new ArrayList<>();

    private Integer place;
    private Integer leagueSize;
    private Integer targetPosition;
    private Integer confidence;
    private Integer debtLevel;
    private BigDecimal balanceStart;
    private BigDecimal balanceEnd;

    private String vote = VOTE_NONE;
    private Integer votesFor;
    /** LG-14: the League's size next season when the meeting grew it, and the new places; null otherwise. */
    private Integer leagueGrowsTo;
    private Integer extraPlaces;
    /** ALL-01c: the league whose meeting this was (the Football League, the Alliance); null in older saves. */
    private String leagueName;

    /** FAN-01: the supporters' mood at the meeting (0..100) and its heaviest causes (names); null in older saves. */
    private Integer supportersMood;
    private List<String> supportersCauses = new ArrayList<>();
    /** GATE-02: next season's season-ticket price in pence set at the meeting, and why (a bundle key); null in older saves. */
    private Integer seasonTicketPence;
    private String seasonTicketWhy;
    /** DEPTH-TICKETS: the band chosen (cheap/fair/dear), the committee's band, and the perks offered. */
    private String seasonTicketBand;
    private String seasonTicketCommitteeBand;
    private Boolean seasonTicketStand;
    private Boolean seasonTicketCharity;
    /** GRD-03c: the limited-company motion voted at this meeting (CARRIED or LOST) and the members' support (0..100); null when none. */
    public static final String MOTION_CARRIED = "carried";
    public static final String MOTION_LOST = "lost";
    private String companyMotion;
    private Integer companySupport;

    private Long secretaryId;
    /**
     * An AI club: the secretary was re-engaged (true) or dismissed (false), by the same rule as the player's offer. The
     * player's club: whether the committee offers him new terms (false: he must look elsewhere); AGM-01b records his
     * answer.
     */
    private Boolean reengaged;
    /** True once the re-engagement is settled (always at an AI club; the player's club after AGM-01b). */
    private Boolean decided;
    /** AGM-01b: the player's answer to each of the three questions (the option picked, 0-2), in the questions' order. */
    private List<Integer> answers = new ArrayList<>();
    /** AGM-01b: the player accepted the terms (true) or looked elsewhere (false); null while he has not answered. */
    private Boolean accepted;
    /** AN-01: what the season was (table, best gate, top scorer, the eleven most picked), stored once, never recomputed. */
    private SeasonFacts seasonFacts;

    public AnnualMeetingRecord() {
    }

    /** One account line: {@code key} is a stable id ({@code AnnualMeeting.GATES}...), {@code income} tells the side. */
    public static class Line implements Serializable {
        private static final long serialVersionUID = 1L;
        private String key;
        private Boolean income;
        private BigDecimal amount;

        public Line() {
        }

        public Line(String key, boolean income, BigDecimal amount) {
            this.key = key;
            this.income = income;
            this.amount = amount;
        }

        public String getKey() {
            return key;
        }

        public boolean isIncome() {
            return Boolean.TRUE.equals(income);
        }

        public BigDecimal getAmount() {
            return amount != null ? amount : BigDecimal.ZERO;
        }
    }

    /** One member's question: the account line it is about and the member who asks (a name, a role). */
    public static class Question implements Serializable {
        private static final long serialVersionUID = 1L;
        private String lineKey;
        private String member;
        private String role;
        private BigDecimal amount;

        public Question() {
        }

        public Question(String lineKey, String member, String role, BigDecimal amount) {
            this.lineKey = lineKey;
            this.member = member;
            this.role = role;
            this.amount = amount;
        }

        public String getLineKey() {
            return lineKey;
        }

        public String getMember() {
            return member;
        }

        public String getRole() {
            return role;
        }

        public BigDecimal getAmount() {
            return amount != null ? amount : BigDecimal.ZERO;
        }
    }

    /** AN-01: one row of the season's final table (the club's name is kept, so a later page needs no lookup). */
    public static class TableRow implements Serializable {
        private static final long serialVersionUID = 1L;
        private Integer position;
        private Long clubId;
        private String club;
        private Integer played;
        private Integer won;
        private Integer drawn;
        private Integer lost;
        private Integer goalsFor;
        private Integer goalsAgainst;
        private Integer points;

        public TableRow() {
        }

        public TableRow(int position, Long clubId, String club, int played, int won, int drawn, int lost, int goalsFor,
                int goalsAgainst, int points) {
            this.position = position;
            this.clubId = clubId;
            this.club = club;
            this.played = played;
            this.won = won;
            this.drawn = drawn;
            this.lost = lost;
            this.goalsFor = goalsFor;
            this.goalsAgainst = goalsAgainst;
            this.points = points;
        }

        public int getPosition() {
            return position != null ? position : 0;
        }

        public Long getClubId() {
            return clubId;
        }

        public String getClub() {
            return club != null ? club : "";
        }

        public int getPlayed() {
            return played != null ? played : 0;
        }

        public int getWon() {
            return won != null ? won : 0;
        }

        public int getDrawn() {
            return drawn != null ? drawn : 0;
        }

        public int getLost() {
            return lost != null ? lost : 0;
        }

        public int getGoalsFor() {
            return goalsFor != null ? goalsFor : 0;
        }

        public int getGoalsAgainst() {
            return goalsAgainst != null ? goalsAgainst : 0;
        }

        public int getPoints() {
            return points != null ? points : 0;
        }
    }

    /** AN-01: one man of the eleven most picked, with the matches he was picked for. */
    public static class Pick implements Serializable {
        private static final long serialVersionUID = 1L;
        private String name;
        private Integer games;

        public Pick() {
        }

        public Pick(String name, int games) {
            this.name = name;
            this.games = games;
        }

        public String getName() {
            return name != null ? name : "";
        }

        public int getGames() {
            return games != null ? games : 0;
        }
    }

    /** AN-01: the facts of the season page, every part optional (an old save, or a club with no match, has none). */
    public static class SeasonFacts implements Serializable {
        private static final long serialVersionUID = 1L;
        private List<TableRow> table = new ArrayList<>();
        private Integer bestGate;
        private LocalDateTime bestGateDate;
        private String bestGateAgainst;
        private String topScorer;
        private Integer topScorerGoals;
        private List<Pick> eleven = new ArrayList<>();

        public SeasonFacts() {
        }

        public List<TableRow> getTable() {
            if (table == null) {
                table = new ArrayList<>();
            }
            return table;
        }

        /** @return the best home attendance of the season, or null when the club had no gate */
        public Integer getBestGate() {
            return bestGate;
        }

        public LocalDateTime getBestGateDate() {
            return bestGateDate;
        }

        public String getBestGateAgainst() {
            return bestGateAgainst;
        }

        public void setBestGate(Integer bestGate, LocalDateTime date, String against) {
            this.bestGate = bestGate;
            this.bestGateDate = date;
            this.bestGateAgainst = against;
        }

        public String getTopScorer() {
            return topScorer;
        }

        public int getTopScorerGoals() {
            return topScorerGoals != null ? topScorerGoals : 0;
        }

        public void setTopScorer(String name, int goals) {
            this.topScorer = name;
            this.topScorerGoals = goals;
        }

        public List<Pick> getEleven() {
            if (eleven == null) {
                eleven = new ArrayList<>();
            }
            return eleven;
        }
    }

    public SeasonFacts getSeasonFacts() {
        return seasonFacts;
    }

    public void setSeasonFacts(SeasonFacts seasonFacts) {
        this.seasonFacts = seasonFacts;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public Integer getSeasonYear() {
        return seasonYear;
    }

    public void setSeasonYear(Integer seasonYear) {
        this.seasonYear = seasonYear;
    }

    public LocalDateTime getHeld() {
        return held;
    }

    public void setHeld(LocalDateTime held) {
        this.held = held;
    }

    public List<Line> getAccounts() {
        if (accounts == null) {
            accounts = new ArrayList<>();
        }
        return accounts;
    }

    public List<Question> getQuestions() {
        if (questions == null) {
            questions = new ArrayList<>();
        }
        return questions;
    }

    public Integer getPlace() {
        return place;
    }

    public void setPlace(Integer place) {
        this.place = place;
    }

    public Integer getLeagueSize() {
        return leagueSize;
    }

    public void setLeagueSize(Integer leagueSize) {
        this.leagueSize = leagueSize;
    }

    public Integer getTargetPosition() {
        return targetPosition;
    }

    public void setTargetPosition(Integer targetPosition) {
        this.targetPosition = targetPosition;
    }

    public Integer getConfidence() {
        return confidence;
    }

    public void setConfidence(Integer confidence) {
        this.confidence = confidence;
    }

    public int getDebtLevel() {
        return debtLevel != null ? debtLevel : 0;
    }

    public void setDebtLevel(Integer debtLevel) {
        this.debtLevel = debtLevel;
    }

    public BigDecimal getBalanceStart() {
        return balanceStart;
    }

    public void setBalanceStart(BigDecimal balanceStart) {
        this.balanceStart = balanceStart;
    }

    public BigDecimal getBalanceEnd() {
        return balanceEnd;
    }

    public void setBalanceEnd(BigDecimal balanceEnd) {
        this.balanceEnd = balanceEnd;
    }

    public String getVote() {
        return vote != null ? vote : VOTE_NONE;
    }

    public void setVote(String vote) {
        this.vote = vote;
    }

    public String getCompanyMotion() {
        return companyMotion;
    }

    public Integer getCompanySupport() {
        return companySupport;
    }

    public void setCompanyMotion(String companyMotion, Integer companySupport) {
        this.companyMotion = companyMotion;
        this.companySupport = companySupport;
    }

    public Integer getSeasonTicketPence() {
        return seasonTicketPence;
    }

    public void setSeasonTicketPence(Integer seasonTicketPence) {
        this.seasonTicketPence = seasonTicketPence;
    }

    public String getSeasonTicketWhy() {
        return seasonTicketWhy;
    }

    public void setSeasonTicketWhy(String seasonTicketWhy) {
        this.seasonTicketWhy = seasonTicketWhy;
    }

    public Integer getSupportersMood() {
        return supportersMood;
    }

    public void setSupportersMood(Integer supportersMood) {
        this.supportersMood = supportersMood;
    }

    public List<String> getSupportersCauses() {
        if (supportersCauses == null) {
            supportersCauses = new ArrayList<>();
        }
        return supportersCauses;
    }

    public Integer getVotesFor() {
        return votesFor;
    }

    public void setVotesFor(Integer votesFor) {
        this.votesFor = votesFor;
    }

    public Long getSecretaryId() {
        return secretaryId;
    }

    public void setSecretaryId(Long secretaryId) {
        this.secretaryId = secretaryId;
    }

    public boolean isReengaged() {
        return Boolean.TRUE.equals(reengaged);
    }

    public void setReengaged(boolean reengaged) {
        this.reengaged = reengaged;
    }

    public boolean isDecided() {
        return Boolean.TRUE.equals(decided);
    }

    public void setDecided(boolean decided) {
        this.decided = decided;
    }

    public List<Integer> getAnswers() {
        if (answers == null) {
            answers = new ArrayList<>();
        }
        return answers;
    }

    /** @return true when the player accepted the terms; false when he looked elsewhere or has not answered */
    public boolean isAccepted() {
        return Boolean.TRUE.equals(accepted);
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public Integer getLeagueGrowsTo() {
        return leagueGrowsTo;
    }

    /** LG-1892b: the club struck out the Second Division clause and the First turned it down. */
    public static final String VOTE_FIRST_ONLY = "first_only";

    /** LG-1892b: the chairs of the Second Division the meeting filled by a second ballot; null when it formed none. */
    private Integer secondDivisionClubs;
    /** LG-1892b: what ballot two made of the club ({@link #VOTE_ELECTED}, {@link #VOTE_OUT}, {@link #VOTE_FIRST_ONLY}); null otherwise. */
    private String secondBallot;
    /** LG-1892b: the club's votes in ballot two; null when it was not a candidate there. */
    private Integer secondVotesFor;

    public Integer getSecondDivisionClubs() {
        return secondDivisionClubs;
    }

    public void setSecondDivisionClubs(Integer secondDivisionClubs) {
        this.secondDivisionClubs = secondDivisionClubs;
    }

    public String getSecondBallot() {
        return secondBallot;
    }

    public void setSecondBallot(String secondBallot) {
        this.secondBallot = secondBallot;
    }

    public Integer getSecondVotesFor() {
        return secondVotesFor;
    }

    public void setSecondVotesFor(Integer secondVotesFor) {
        this.secondVotesFor = secondVotesFor;
    }

    /** LG-1892b: the division the meeting put the club in for next season (1, 2), or null when it said nothing new. */
    public Integer nextDivision() {
        if (secondDivisionClubs == null) {
            return null;
        }
        if (VOTE_ELECTED.equals(secondBallot)) {
            return 2;
        }
        return VOTE_REELECTED.equals(getVote()) || VOTE_ELECTED.equals(getVote()) ? Integer.valueOf(1) : null;
    }

    public String getLeagueName() {
        return leagueName;
    }

    public void setLeagueName(String leagueName) {
        this.leagueName = leagueName;
    }

    public void setLeagueGrowsTo(Integer leagueGrowsTo) {
        this.leagueGrowsTo = leagueGrowsTo;
    }

    public Integer getExtraPlaces() {
        return extraPlaces;
    }

    public void setExtraPlaces(Integer extraPlaces) {
        this.extraPlaces = extraPlaces;
    }

    public String getSeasonTicketBand() {
        return seasonTicketBand;
    }

    public void setSeasonTicketBand(String seasonTicketBand) {
        this.seasonTicketBand = seasonTicketBand;
    }

    public String getSeasonTicketCommitteeBand() {
        return seasonTicketCommitteeBand;
    }

    public void setSeasonTicketCommitteeBand(String seasonTicketCommitteeBand) {
        this.seasonTicketCommitteeBand = seasonTicketCommitteeBand;
    }

    public boolean isSeasonTicketStand() {
        return Boolean.TRUE.equals(seasonTicketStand);
    }

    public void setSeasonTicketStand(Boolean seasonTicketStand) {
        this.seasonTicketStand = seasonTicketStand;
    }

    public boolean isSeasonTicketCharity() {
        return Boolean.TRUE.equals(seasonTicketCharity);
    }

    public void setSeasonTicketCharity(Boolean seasonTicketCharity) {
        this.seasonTicketCharity = seasonTicketCharity;
    }
}
