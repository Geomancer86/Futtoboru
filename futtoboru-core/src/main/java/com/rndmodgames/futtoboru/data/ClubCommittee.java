package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * G-05: a club's committee, kept on its {@link Club} (saved with it, optional: older saves read it as null and get
 * one on the next game day). It sets the season's expectations, keeps a confidence in the secretary(-manager)
 * (0..100) that moves with results, gates and the balance, writes warnings and dismisses him after them.
 *
 * <p>Season years are the calendar's ({@code SeasonCalendar.startYearOf}: April turns it; 1888 = 1888-89).
 */
public class ClubCommittee implements Serializable {

    private static final long serialVersionUID = 1L;

    /** WHY-01a: the movers kept. */
    public static final int MAX_MOVERS = 6;
    /** RET-02g: the retained-list regrets kept. */
    public static final int MAX_REGRETS = 3;
    /** COM-01: the motions kept in the minute book. */
    public static final int MAX_MOTIONS = 12;

    private List<CommitteeMember> members = new ArrayList<>();

    /** The football year the expectations below are for; null until first set. */
    private Integer seasonYear;
    /** The football year whose expectations were judged at its end. */
    private Integer reviewedYear;

    /** League: finish at or above this place (null: no League this season). */
    private Integer targetPosition;
    /** Clubs in the League when the expectation was set. */
    private Integer leagueSize;
    /** True: keep the balance positive; false: the club starts in debt, reduce it (end at or above the start). */
    private Boolean keepBalancePositive;
    /** The balance when the expectations were set. */
    private BigDecimal startBalance;
    /** Cup ties to win (0: no cup expectation). */
    private Integer cupTiesExpected;
    /** "leading", "middling" or "small" (the R-02 wage-band standings) by the club's size. */
    private String standing;
    /** The weekly wage the secretary may agree without a vote, in pence (R-02 band maximum for the standing). */
    private Integer wageBandPence;
    /** DIS-03: the posted scale of fines ({@code soft}, {@code fair}, {@code strict}); null = by the committee's character. */
    private String ruleScale;
    /** DIS-03: the day the scale was last changed by a motion (the men settle to a rule after a month). */
    private LocalDateTime ruleChangedOn;

    /** 0..100. */
    private Integer confidence;
    /** Warnings written to the present secretary (0, 1, 2: the second is the final one). */
    private Integer warnings;
    private LocalDateTime lastWarning;
    private LocalDateTime lastPraise;
    /** The last weekly review (results, gates, balance since then are judged at the next). */
    private LocalDateTime lastReview;
    /** The secretary the confidence is in (a new one starts afresh). */
    private Long secretaryId;
    private LocalDateTime secretarySince;
    /** People this committee dismissed: it never appoints them again. */
    private List<Long> dismissedIds = new ArrayList<>();
    /** WHY-01a: what moved the committee in its last judgements, newest first, at most {@link #MAX_MOVERS}. */
    private List<CommitteeMover> movers = new ArrayList<>();

    /**
     * RET-02g: the retained-list decisions the committee disliked, newest first, at most {@link #MAX_REGRETS} (kept
     * apart from the weekly movers so the Committee screen can name one later; optional in saves).
     */
    private List<CommitteeMover> retainedRegrets = new ArrayList<>();
    /** RET-02g: men the secretary let go against the advice, watched until the next list at their new clubs. */
    private List<RetainedWatch> retainedWatch = new ArrayList<>();

    /** COM-01: the motions put to this committee, newest first (optional in saves). */
    private List<CommitteeMotion> motions = new ArrayList<>();

    /** GRD-01a: ground works paid for and not yet built (optional in saves). */
    private List<GroundWork> groundWorks = new ArrayList<>();

    /** GRD-01b: ground works built, oldest first (optional in saves). */
    private List<GroundWork> groundBuilt = new ArrayList<>();

    /** GRD-01b: the loan the committee made for a ground work, null when none (optional in saves). */
    private GroundLoan groundLoan;

    /** GRD-03a: who owns the ground and on what terms, null until made on a game day (optional in saves). */
    private GroundLease groundLease;

    /** ARG67-10: the season's route objective ("reach the ..."), null when none (optional in saves). */
    private RouteGoalState route;

    /** GRD-03b: the limited company, null for a members' club (optional in saves). */
    private LimitedCompany company;

    /** NAC67-26: the board's aim for the split-year stage the club plays (the Nacional), null when none (optional in saves). */
    private StageAimState stageAim;

    public StageAimState getStageAim() {
        return stageAim;
    }

    public void setStageAim(StageAimState stageAim) {
        this.stageAim = stageAim;
    }

    /** WK-04: the board's verdict on the last season it judged (aims, money, men, word), or null; optional in saves */
    private SeasonVerdict verdict;

    public SeasonVerdict getVerdict() {
        return verdict;
    }

    public void setVerdict(SeasonVerdict verdict) {
        this.verdict = verdict;
    }

    /** ARG67-10: the season's route objective, or null */
    public RouteGoalState getRoute() {
        return route;
    }

    public void setRoute(RouteGoalState route) {
        this.route = route;
    }

    /**
     * MGR-04 (MANAGER_CAREER §2.2): members-committee, board or comision-directiva; set when the committee is seated,
     * null in older saves (read as the country's default on the day, {@code CommitteeBodies.kindOf}).
     */
    private String kind;

    /** PRESS-01: the club's standing with each paper, null until the first statement (optional in saves). */
    private PressBook press;

    /** DEPTH-PRESS: the motion the committee tabled this month, awaiting the secretary's stance (optional in saves). */
    private CommitteeMotion tabledOpen;

    /** DEPTH-PRESS: the committee's own motion awaiting the secretary's stance, or null */
    public CommitteeMotion getTabledOpen() {
        return tabledOpen;
    }

    public void setTabledOpen(CommitteeMotion tabledOpen) {
        this.tabledOpen = tabledOpen;
    }

    /** PRESS-01: the admission as a percentage of the usual (a carried price motion), null = 100 (optional in saves). */
    private Integer admissionPercent;

    /** GRD-02: the gatemen's honesty 0..100, null until first drawn (optional in saves). */
    private Integer gatemenHonesty;
    /** GRD-02: the day the committee last changed its gatemen, or null. */
    private LocalDateTime gatemenChangedOn;
    /** GRD-02: a committee man watches the gate (paid monthly). */
    private boolean gateWatched;

    /** MEANS-01: the football year of the committee's grant for wages, null when none (optional in saves). */
    private Integer meansGrantYear;
    /** MEANS-01: the grant, a percentage added to that season's means for wages (optional in saves). */
    private Integer meansGrantPercent;

    public ClubCommittee() {
    }

    public List<CommitteeMember> getMembers() {
        if (members == null) {
            members = new ArrayList<>();
        }
        return members;
    }

    public void setMembers(List<CommitteeMember> members) {
        this.members = members;
    }

    public Integer getSeasonYear() {
        return seasonYear;
    }

    public void setSeasonYear(Integer seasonYear) {
        this.seasonYear = seasonYear;
    }

    public Integer getReviewedYear() {
        return reviewedYear;
    }

    public void setReviewedYear(Integer reviewedYear) {
        this.reviewedYear = reviewedYear;
    }

    public Integer getTargetPosition() {
        return targetPosition;
    }

    public void setTargetPosition(Integer targetPosition) {
        this.targetPosition = targetPosition;
    }

    public Integer getLeagueSize() {
        return leagueSize;
    }

    public void setLeagueSize(Integer leagueSize) {
        this.leagueSize = leagueSize;
    }

    public boolean isKeepBalancePositive() {
        return !Boolean.FALSE.equals(keepBalancePositive);
    }

    public void setKeepBalancePositive(Boolean keepBalancePositive) {
        this.keepBalancePositive = keepBalancePositive;
    }

    public BigDecimal getStartBalance() {
        return startBalance != null ? startBalance : BigDecimal.ZERO;
    }

    public void setStartBalance(BigDecimal startBalance) {
        this.startBalance = startBalance;
    }

    public int getCupTiesExpected() {
        return cupTiesExpected != null ? cupTiesExpected : 0;
    }

    public void setCupTiesExpected(Integer cupTiesExpected) {
        this.cupTiesExpected = cupTiesExpected;
    }

    public String getStanding() {
        return standing;
    }

    public void setStanding(String standing) {
        this.standing = standing;
    }

    public Integer getWageBandPence() {
        return wageBandPence;
    }

    public void setWageBandPence(Integer wageBandPence) {
        this.wageBandPence = wageBandPence;
    }

    public String getRuleScale() {
        return ruleScale;
    }

    public void setRuleScale(String ruleScale) {
        this.ruleScale = ruleScale;
    }

    public LocalDateTime getRuleChangedOn() {
        return ruleChangedOn;
    }

    public void setRuleChangedOn(LocalDateTime ruleChangedOn) {
        this.ruleChangedOn = ruleChangedOn;
    }

    public int getConfidence() {
        return confidence != null ? confidence : 50;
    }

    public void setConfidence(Integer confidence) {
        this.confidence = confidence;
    }

    public int getWarnings() {
        return warnings != null ? warnings : 0;
    }

    public void setWarnings(Integer warnings) {
        this.warnings = warnings;
    }

    public LocalDateTime getLastWarning() {
        return lastWarning;
    }

    public void setLastWarning(LocalDateTime lastWarning) {
        this.lastWarning = lastWarning;
    }

    public LocalDateTime getLastPraise() {
        return lastPraise;
    }

    public void setLastPraise(LocalDateTime lastPraise) {
        this.lastPraise = lastPraise;
    }

    public LocalDateTime getLastReview() {
        return lastReview;
    }

    public void setLastReview(LocalDateTime lastReview) {
        this.lastReview = lastReview;
    }

    public Long getSecretaryId() {
        return secretaryId;
    }

    public void setSecretaryId(Long secretaryId) {
        this.secretaryId = secretaryId;
    }

    public LocalDateTime getSecretarySince() {
        return secretarySince;
    }

    public void setSecretarySince(LocalDateTime secretarySince) {
        this.secretarySince = secretarySince;
    }

    public List<Long> getDismissedIds() {
        if (dismissedIds == null) {
            dismissedIds = new ArrayList<>();
        }
        return dismissedIds;
    }

    public void setDismissedIds(List<Long> dismissedIds) {
        this.dismissedIds = dismissedIds;
    }

    /** WHY-01a: what moved the committee lately, newest first (never null). */
    public List<CommitteeMover> getMovers() {
        if (movers == null) {
            movers = new ArrayList<>();
        }
        return movers;
    }

    public void setMovers(List<CommitteeMover> movers) {
        this.movers = movers;
    }

    /** WHY-01a: keeps one judgement's movers (already in order of weight) in front, dropping the oldest. */
    public void addMovers(List<CommitteeMover> week) {
        if (week == null || week.isEmpty()) {
            return;
        }
        getMovers().addAll(0, week);
        while (movers.size() > MAX_MOVERS) {
            movers.remove(movers.size() - 1);
        }
    }

    /** RET-02g: the retained-list decisions the committee disliked, newest first (never null). */
    public List<CommitteeMover> getRetainedRegrets() {
        if (retainedRegrets == null) {
            retainedRegrets = new ArrayList<>();
        }
        return retainedRegrets;
    }

    public void setRetainedRegrets(List<CommitteeMover> retainedRegrets) {
        this.retainedRegrets = retainedRegrets;
    }

    /** RET-02g: keeps a regret in front, dropping the oldest beyond {@link #MAX_REGRETS}. */
    public void addRetainedRegret(CommitteeMover regret) {
        getRetainedRegrets().add(0, regret);
        while (retainedRegrets.size() > MAX_REGRETS) {
            retainedRegrets.remove(retainedRegrets.size() - 1);
        }
    }

    /** RET-02g: the men let go against the advice, still watched (never null). */
    public List<RetainedWatch> getRetainedWatch() {
        if (retainedWatch == null) {
            retainedWatch = new ArrayList<>();
        }
        return retainedWatch;
    }

    public void setRetainedWatch(List<RetainedWatch> retainedWatch) {
        this.retainedWatch = retainedWatch;
    }

    /** @return the member with that role (the first), or null */
    public CommitteeMember member(String role) {
        for (CommitteeMember m : getMembers()) {
            if (m != null && role.equals(m.getRole())) {
                return m;
            }
        }
        return null;
    }

    /** COM-01: the minute book of motions, newest first (never null). */
    public List<CommitteeMotion> getMotions() {
        if (motions == null) {
            motions = new ArrayList<>();
        }
        return motions;
    }

    /** COM-01: puts a motion at the head of the minute book, dropping the oldest. */
    public void addMotion(CommitteeMotion motion) {
        if (motion == null) {
            return;
        }
        getMotions().add(0, motion);
        while (motions.size() > MAX_MOTIONS) {
            motions.remove(motions.size() - 1);
        }
    }

    /** GRD-01a: the works under way, oldest first (never null). */
    public List<GroundWork> getGroundWorks() {
        if (groundWorks == null) {
            groundWorks = new ArrayList<>();
        }
        return groundWorks;
    }

    /** GRD-01b: the works built so far, oldest first */
    public List<GroundWork> getGroundBuilt() {
        if (groundBuilt == null) {
            groundBuilt = new ArrayList<>();
        }
        return groundBuilt;
    }

    /** GRD-01b: the committee's loan for a ground work, or null */
    public GroundLease getGroundLease() {
        return groundLease;
    }

    public void setGroundLease(GroundLease groundLease) {
        this.groundLease = groundLease;
    }

    public LimitedCompany getCompany() {
        return company;
    }

    /** MGR-04: the body's kind ({@code CommitteeBodies}), null = the country's default on the day (optional in saves). */
    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    /** MGR-12: the last election of a comision directiva (optional in saves). */
    private ComisionElection election;
    /** MGR-12: the day the coming election was announced to the player, null when not yet (optional in saves). */
    private LocalDateTime electionNotice;

    public ComisionElection getElection() {
        return election;
    }

    public void setElection(ComisionElection election) {
        this.election = election;
    }

    public LocalDateTime getElectionNotice() {
        return electionNotice;
    }

    public void setElectionNotice(LocalDateTime electionNotice) {
        this.electionNotice = electionNotice;
    }

    public void setCompany(LimitedCompany company) {
        this.company = company;
    }

    public GroundLoan getGroundLoan() {
        return groundLoan;
    }

    public void setGroundLoan(GroundLoan groundLoan) {
        this.groundLoan = groundLoan;
    }

    /** @return the club's press book, or null when it has never dealt with a paper */
    public PressBook getPress() {
        return press;
    }

    public void setPress(PressBook press) {
        this.press = press;
    }

    /** @return the press book, made when there is none */
    public PressBook press() {
        if (press == null) {
            press = new PressBook();
        }
        return press;
    }

    /** @return the admission as a percentage of the usual (100 when no price motion was carried) */
    public int getAdmissionPercent() {
        return admissionPercent != null ? admissionPercent : 100;
    }

    public void setAdmissionPercent(Integer admissionPercent) {
        this.admissionPercent = admissionPercent;
    }

    /** GRD-02: the gatemen's honesty, or null until drawn */
    public Integer getGatemenHonesty() {
        return gatemenHonesty;
    }

    public void setGatemenHonesty(Integer gatemenHonesty) {
        this.gatemenHonesty = gatemenHonesty;
    }

    public LocalDateTime getGatemenChangedOn() {
        return gatemenChangedOn;
    }

    public void setGatemenChangedOn(LocalDateTime gatemenChangedOn) {
        this.gatemenChangedOn = gatemenChangedOn;
    }

    public boolean isGateWatched() {
        return gateWatched;
    }

    public void setGateWatched(boolean gateWatched) {
        this.gateWatched = gateWatched;
    }

    public Integer getMeansGrantYear() {
        return meansGrantYear;
    }

    public void setMeansGrantYear(Integer meansGrantYear) {
        this.meansGrantYear = meansGrantYear;
    }

    public Integer getMeansGrantPercent() {
        return meansGrantPercent;
    }

    public void setMeansGrantPercent(Integer meansGrantPercent) {
        this.meansGrantPercent = meansGrantPercent;
    }
}
