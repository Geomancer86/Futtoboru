package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * FC-01a: the record of a fixture offer one club wrote to another (the player's club or an AI club): the match, who
 * wrote to whom, the terms, the last day to answer and how it ended. The match itself waits in the sender's proposed
 * list until the offer is answered.
 */
public class FixtureOffer implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "OPEN";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String DECLINED = "DECLINED";
    public static final String LAPSED = "LAPSED";

    private Long matchId;
    private Long fromClubId;
    private Long toClubId;
    private FriendlyTerms terms;
    private LocalDateTime sent;
    private LocalDateTime answerBy;
    private String status = OPEN;

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getFromClubId() {
        return fromClubId;
    }

    public void setFromClubId(Long fromClubId) {
        this.fromClubId = fromClubId;
    }

    public Long getToClubId() {
        return toClubId;
    }

    public void setToClubId(Long toClubId) {
        this.toClubId = toClubId;
    }

    public FriendlyTerms getTerms() {
        return terms;
    }

    public void setTerms(FriendlyTerms terms) {
        this.terms = terms;
    }

    public LocalDateTime getSent() {
        return sent;
    }

    public void setSent(LocalDateTime sent) {
        this.sent = sent;
    }

    /** The end of the last day an answer counts. */
    public LocalDateTime getAnswerBy() {
        return answerBy;
    }

    public void setAnswerBy(LocalDateTime answerBy) {
        this.answerBy = answerBy;
    }

    public String getStatus() {
        return status != null ? status : OPEN;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isOpen() {
        return OPEN.equals(getStatus());
    }

    // FC-01b: the one counter the recipient may send; answered the next day by the sender
    public static final String COUNTER_PENDING = "PENDING";
    public static final String COUNTER_ACCEPTED = "ACCEPTED";
    public static final String COUNTER_REFUSED = "REFUSED";

    private FriendlyTerms counterTerms;
    private Boolean counterGround;
    private LocalDateTime counterSent;
    private String counterState;
    private String counterReason;

    /** The terms asked in the counter, or null. */
    public FriendlyTerms getCounterTerms() {
        return counterTerms;
    }

    public void setCounterTerms(FriendlyTerms counterTerms) {
        this.counterTerms = counterTerms;
    }

    /** True when the counter asks for the sender's ground. */
    public boolean isCounterGround() {
        return Boolean.TRUE.equals(counterGround);
    }

    public void setCounterGround(boolean counterGround) {
        this.counterGround = counterGround;
    }

    public LocalDateTime getCounterSent() {
        return counterSent;
    }

    public void setCounterSent(LocalDateTime counterSent) {
        this.counterSent = counterSent;
    }

    /** Null (no counter yet), {@link #COUNTER_PENDING}, {@link #COUNTER_ACCEPTED} or {@link #COUNTER_REFUSED}. */
    public String getCounterState() {
        return counterState;
    }

    public void setCounterState(String counterState) {
        this.counterState = counterState;
    }

    /** The bundle key of why the counter was refused, or null. */
    public String getCounterReason() {
        return counterReason;
    }

    public void setCounterReason(String counterReason) {
        this.counterReason = counterReason;
    }

    public boolean isCounterPending() {
        return COUNTER_PENDING.equals(counterState);
    }
}
