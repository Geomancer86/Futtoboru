package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * MOR-02: an unhappy man's request, to be released or he will go home, with his main reason. Saved with the game
 * ({@code SaveGame.unrestRequests}, optional: an older save has none). Every field may be null in an old or partial save.
 */
public class UnrestRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** He asks for his release. */
    public static final String RELEASE = "RELEASE";
    /** He says he will go home. */
    public static final String HOME = "HOME";
    /** GP-02: he asks to be sold (answers: list him, or refuse). */
    public static final String TRANSFER = "TRANSFER";

    private Long id;
    private Long clubId;
    private Long playerId;
    /** {@link #RELEASE} or {@link #HOME}. */
    private String kind;
    /** His main reason: {@code wage}, {@code left-out}, {@code broken-promise}, {@code results} or {@code general}. */
    private String reason;
    private LocalDateTime raisedOn;
    /** The last day the letter waits; after it the default answer (refuse) is taken. */
    private LocalDateTime replyBy;
    /** The inbox letter of the player's club; null for an AI club's request. */
    private Long letterId;
    /** The answer ({@code UnrestRequests.Answer} name); null while open. */
    private String answer;
    private LocalDateTime answeredOn;

    public UnrestRequest() {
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

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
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

    public boolean isOpen() {
        return answer == null;
    }
}
