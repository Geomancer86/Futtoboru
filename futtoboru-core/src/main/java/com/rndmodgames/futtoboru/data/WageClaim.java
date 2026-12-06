package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * TRF-17: a man's claim for new terms in the weeks after the maximum wage was abolished (January 1961). Planned on the
 * abolition day with the day he writes ({@link #dueOn}) and the weekly wage he asks; raised on that day. Saved with
 * the game ({@code SaveGame.wageClaims}, optional: an older save has none). Every field may be null in an old save.
 */
public class WageClaim implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long clubId;
    private Long playerId;
    /** the day he writes */
    private LocalDateTime dueOn;
    /** the weekly wage he asks, in pence */
    private Integer askedPence;
    /** null until he wrote */
    private LocalDateTime raisedOn;
    /** the last day the letter waits; then the committee answers by the club's means */
    private LocalDateTime replyBy;
    /** the inbox letter of the player's club; null for an AI club's claim */
    private Long letterId;
    /** the answer ({@code WageRush.Answer} name); null while open */
    private String answer;
    private LocalDateTime answeredOn;
    /** the weekly wage settled on, in pence; null when refused */
    private Integer settledPence;
    /** the bundle key of the why line of the outcome */
    private String why;

    public WageClaim() {
    }

    /** @return true once he wrote and before the claim is answered */
    public boolean isOpen() {
        return raisedOn != null && answer == null;
    }

    /** @return true while he is still to write */
    public boolean isPending() {
        return raisedOn == null && answer == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public LocalDateTime getDueOn() {
        return dueOn;
    }

    public void setDueOn(LocalDateTime dueOn) {
        this.dueOn = dueOn;
    }

    public Integer getAskedPence() {
        return askedPence;
    }

    public void setAskedPence(Integer askedPence) {
        this.askedPence = askedPence;
    }

    public LocalDateTime getRaisedOn() {
        return raisedOn;
    }

    public void setRaisedOn(LocalDateTime raisedOn) {
        this.raisedOn = raisedOn;
    }

    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public LocalDateTime getAnsweredOn() {
        return answeredOn;
    }

    public void setAnsweredOn(LocalDateTime answeredOn) {
        this.answeredOn = answeredOn;
    }

    public Integer getSettledPence() {
        return settledPence;
    }

    public void setSettledPence(Integer settledPence) {
        this.settledPence = settledPence;
    }

    public String getWhy() {
        return why;
    }

    public void setWhy(String why) {
        this.why = why;
    }
}
