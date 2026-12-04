package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * WEATHER-01: the player's call on the morning of a home match whose ground is frozen or waterlogged: play, ask the
 * referee to inspect, or call it off. Saved with the game ({@code SaveGame.groundCalls}, optional).
 */
public class GroundCall implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long matchId;
    private Long clubId;
    /** {@code frost} or {@code flood}. */
    private String cause;
    private boolean hardFrost;
    private Long letterId;
    private LocalDateTime replyBy;
    /** {@code PLAY}, {@code INSPECT} or {@code CALL_OFF}; null while open. */
    private String answer;
    /** {@code played}, {@code referee_off}, {@code referee_fit} or {@code club_off}; null while open. */
    private String result;
    private LocalDateTime answeredOn;

    public boolean isOpen() {
        return answer == null;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public String getCause() {
        return cause;
    }

    public void setCause(String cause) {
        this.cause = cause;
    }

    public boolean isHardFrost() {
        return hardFrost;
    }

    public void setHardFrost(boolean hardFrost) {
        this.hardFrost = hardFrost;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }

    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public LocalDateTime getAnsweredOn() {
        return answeredOn;
    }

    public void setAnsweredOn(LocalDateTime answeredOn) {
        this.answeredOn = answeredOn;
    }
}
