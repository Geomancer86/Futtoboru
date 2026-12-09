package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * VH-6a: a rumour that a man drinks, heard from an observer (the trainer, a committee man, a local reporter, a
 * supporter). Saved with the game ({@code SaveGame.drinkRumours}, optional). Whether it is true is kept here so the
 * outcome of the secretary's answer is known, but it is never shown until a watch reveals it.
 */
public class DrinkRumour implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long clubId;
    private Long playerId;
    /** {@code trainer}, {@code committee}, {@code reporter} or {@code supporter}. */
    private String source;
    private String sourceName;
    /** How far the source is to be trusted, 1-5 stars (D46). */
    private Integer trust;
    /** True when the man's real habit is a heavy one. */
    private Boolean real;
    /** The weekday (1-7) the man was said to be seen drinking. */
    private Integer seenDay;
    private LocalDateTime heardOn;
    private LocalDateTime replyBy;
    private Long letterId;
    /** {@code WORD}, {@code WATCH} or {@code IGNORE}; null while open. */
    private String answer;
    private LocalDateTime answeredOn;
    /** When a watch ends and the trainer reports; null when not watched or already reported. */
    private LocalDateTime watchUntil;
    /** VH-6b: {@code health} for a rumour of a hidden knock or illness (engine/discipline/HealthRumours); null for drink. */
    private String kind;
    /** VH-6b: {@code cough} or {@code knee} (what the source says he has). */
    private String symptom;

    public boolean isHealth() {
        return "health".equals(kind);
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public String getSymptom() {
        return symptom;
    }

    public void setSymptom(String symptom) {
        this.symptom = symptom;
    }

    public boolean isOpen() {
        return answer == null;
    }

    public boolean isReal() {
        return Boolean.TRUE.equals(real);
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

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getSourceName() {
        return sourceName;
    }

    public void setSourceName(String sourceName) {
        this.sourceName = sourceName;
    }

    public int getTrust() {
        return trust == null ? 3 : trust;
    }

    public void setTrust(Integer trust) {
        this.trust = trust;
    }

    public void setReal(Boolean real) {
        this.real = real;
    }

    public int getSeenDay() {
        return seenDay == null ? 4 : seenDay;
    }

    public void setSeenDay(Integer seenDay) {
        this.seenDay = seenDay;
    }

    public LocalDateTime getHeardOn() {
        return heardOn;
    }

    public void setHeardOn(LocalDateTime heardOn) {
        this.heardOn = heardOn;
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

    public LocalDateTime getWatchUntil() {
        return watchUntil;
    }

    public void setWatchUntil(LocalDateTime watchUntil) {
        this.watchUntil = watchUntil;
    }
}
