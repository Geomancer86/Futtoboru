package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * WHY-01a: one thing that moved a committee in a weekly judgement (a result, the place against the target, a big gate,
 * the debt), kept on its {@link ClubCommittee} (the last few, newest first; optional in saves). The cause is a
 * bundle-key suffix ({@code committee_mover_<cause>}).
 */
public class CommitteeMover implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String WIN = "win";
    public static final String DEFEAT = "defeat";
    /** RIV-01b: the extra weight of a result against a rival (the match's own mover is kept too) */
    public static final String DERBY_WIN = "derby_win";
    public static final String DERBY_DEFEAT = "derby_defeat";
    public static final String HEAVY_DEFEAT = "heavy_defeat";
    public static final String PLACE_BELOW = "place_below";
    public static final String PLACE_ON = "place_on";
    public static final String BIG_GATE = "big_gate";
    public static final String DEBT = "debt";
    public static final String BROKEN_PROMISE = "broken_promise";
    /** FIX-AIMONEY: the balance in credit and above the season's start */
    public static final String MONEY_IN_HAND = "money_in_hand";
    /** FAN-02: a warm or devoted crowd pleases the committee */
    public static final String SUPPORTERS_WARM = "supporters_warm";
    /** FAN-02: a discontented or angry crowd weighs on the committee */
    public static final String SUPPORTERS_CROSS = "supporters_cross";
    /** RET-02g: the secretary kept a man against the committee's advice and he left all the same */
    public static final String RETAINED_KEPT_DECLINED = "retained_kept_declined";
    /** RET-02g: the secretary let a man go against the advice and he has done well at another club */
    public static final String RETAINED_LET_GO_DID_WELL = "retained_let_go_did_well";

    /** The weekly judgement it counted in. */
    private LocalDateTime week;
    private String cause;
    /** True: it raised the confidence; false: it lowered it. */
    private Boolean up;
    /** Its weight in that judgement (before the committee's temper). */
    private Integer weight;
    /** The match, for a result (null otherwise). */
    private Long matchId;
    /** RET-02g: the man a retained-list mover is about (null otherwise; optional in saves). */
    private String subject;
    /** RET-02g: the club he went to, for "did well elsewhere" (null otherwise). */
    private String place;

    public CommitteeMover() {
    }

    public CommitteeMover(LocalDateTime week, String cause, boolean up, int weight, Long matchId) {
        this.week = week;
        this.cause = cause;
        this.up = up;
        this.weight = weight;
        this.matchId = matchId;
    }

    public LocalDateTime getWeek() {
        return week;
    }

    public void setWeek(LocalDateTime week) {
        this.week = week;
    }

    public String getCause() {
        return cause;
    }

    public void setCause(String cause) {
        this.cause = cause;
    }

    public boolean isUp() {
        return up != null && up;
    }

    public void setUp(Boolean up) {
        this.up = up;
    }

    public int getWeight() {
        return weight != null ? weight : 0;
    }

    public void setWeight(Integer weight) {
        this.weight = weight;
    }

    /** RET-02g: a retained-list mover (it lowers the confidence), about a man */
    public CommitteeMover(LocalDateTime week, String cause, int weight, String subject, String place) {
        this(week, cause, false, weight, null);
        this.subject = subject;
        this.place = place;
    }

    /** RET-02g: true for a mover about the retained list */
    public boolean isRetainedList() {
        return cause != null && cause.startsWith("retained_");
    }

    /**
     * RET-02g: the arguments of its sentence ({@code committee_mover_<cause>}): the man and his new club for a
     * retained-list mover, else the match in words ({@code matchText}, "" when none).
     */
    public Object[] args(String matchText) {
        return subject != null ? new Object[] { subject, place != null ? place : "" } : new Object[] { matchText };
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getPlace() {
        return place;
    }

    public void setPlace(String place) {
        this.place = place;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }
}
