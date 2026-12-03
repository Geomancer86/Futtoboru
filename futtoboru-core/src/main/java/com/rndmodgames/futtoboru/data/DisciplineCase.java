package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DIS-01: one discipline case, a man's offence and what the secretary answered. Saved with the game
 * ({@code SaveGame.disciplineCases}, optional: an older save has none). Every field may be null in an old or partial save.
 */
public class DisciplineCase implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long clubId;
    private Long playerId;
    /** Offence kind: {@code absence}, {@code late-train} or {@code drink}. */
    private String kind;
    /** The day of the offence (the letter comes the day after). */
    private LocalDateTime offenceDate;
    /** Another case for the same man within a year before this one: "not the first time". */
    private Boolean repeat;
    /** The fine proposed, in pounds (booked only when the secretary answers FINE). */
    private BigDecimal fine;
    /** The inbox letter of the player's club; null for an AI club's case. */
    private Long letterId;
    /** The answer: {@code ACCEPT}, {@code FINE} or {@code LEAVE_OUT}; null while open. */
    private String answer;
    private LocalDateTime answeredOn;
    /** The last day the letter waits for an answer; after it the apology is taken as accepted. */
    private LocalDateTime replyBy;
    /** DIS-03: what the committee decided on a third offence in the season: {@code suspend}, {@code list} or {@code release}. */
    private String decision;
    /** DIS-03: the man's offences this football year, this one included. */
    private Integer nth;

    /** VH-5a: a drink case that asks for a choice (pledge / fine / retreat / release), not the three answers. */
    private Boolean drinkChoice;
    /** VH-5a: a pledged man broke his pledge. */
    private Boolean relapse;

    public boolean isDrinkChoice() {
        return Boolean.TRUE.equals(drinkChoice);
    }

    public void setDrinkChoice(Boolean drinkChoice) {
        this.drinkChoice = drinkChoice;
    }

    public boolean isRelapse() {
        return Boolean.TRUE.equals(relapse);
    }

    public void setRelapse(Boolean relapse) {
        this.relapse = relapse;
    }

    public DisciplineCase() {
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public int getNth() {
        return nth != null ? nth : 1;
    }

    public void setNth(Integer nth) {
        this.nth = nth;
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

    public LocalDateTime getOffenceDate() {
        return offenceDate;
    }

    public void setOffenceDate(LocalDateTime offenceDate) {
        this.offenceDate = offenceDate;
    }

    public boolean isRepeat() {
        return Boolean.TRUE.equals(repeat);
    }

    public void setRepeat(Boolean repeat) {
        this.repeat = repeat;
    }

    public BigDecimal getFine() {
        return fine;
    }

    public void setFine(BigDecimal fine) {
        this.fine = fine;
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

    public LocalDateTime getReplyBy() {
        return replyBy;
    }

    public void setReplyBy(LocalDateTime replyBy) {
        this.replyBy = replyBy;
    }

    public boolean isOpen() {
        return answer == null;
    }
}
