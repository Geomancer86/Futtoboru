package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * FAN-01: the supporters' mood for a club, kept on its {@link Club} (optional in saves: null reads as an even mood).
 * A number 0..100 the player never sees (he reads it in words, {@code engine.fans.Supporters#band}) and the last few
 * causes that moved it, newest first, as {@link CommitteeMover}s whose cause is a {@code supporters_cause_*} key suffix.
 * It reaches nothing yet (FAN-02).
 */
public class SupportersMood implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int EVEN = 50;
    /** The causes kept. */
    public static final int MAX_CAUSES = 6;

    private Integer mood;
    private List<CommitteeMover> causes = new ArrayList<>();

    /** DEL-01a: the day the supporters' last petition reached the committee (null: never). */
    private java.time.LocalDateTime petitionOn;
    /** DEL-01a: the last day the petition waits for an answer. */
    private java.time.LocalDateTime petitionReplyBy;
    /** DEL-01a: the answer ({@code HEAR}, {@code PROMISE}, {@code STAND}, {@code LAPSED}); null while open. */
    private String petitionAnswer;
    /** DEL-01a: the inbox letter of the player's club; null for an AI club's petition. */
    private Long petitionLetter;

    public SupportersMood() {
    }

    public java.time.LocalDateTime getPetitionOn() {
        return petitionOn;
    }

    public void setPetitionOn(java.time.LocalDateTime petitionOn) {
        this.petitionOn = petitionOn;
    }

    public java.time.LocalDateTime getPetitionReplyBy() {
        return petitionReplyBy;
    }

    public void setPetitionReplyBy(java.time.LocalDateTime petitionReplyBy) {
        this.petitionReplyBy = petitionReplyBy;
    }

    public String getPetitionAnswer() {
        return petitionAnswer;
    }

    public void setPetitionAnswer(String petitionAnswer) {
        this.petitionAnswer = petitionAnswer;
    }

    public Long getPetitionLetter() {
        return petitionLetter;
    }

    public void setPetitionLetter(Long petitionLetter) {
        this.petitionLetter = petitionLetter;
    }

    /** DEL-01a: true while a petition waits for the committee's answer. */
    public boolean isPetitionOpen() {
        return petitionOn != null && petitionAnswer == null;
    }

    public int getMood() {
        return mood != null ? mood : EVEN;
    }

    public void setMood(Integer mood) {
        this.mood = mood;
    }

    public List<CommitteeMover> getCauses() {
        if (causes == null) {
            causes = new ArrayList<>();
        }
        return causes;
    }

    public void setCauses(List<CommitteeMover> causes) {
        this.causes = causes;
    }

    /** Keeps one week's causes (already heaviest first) in front, dropping the oldest. */
    public void addCauses(List<CommitteeMover> week) {
        if (week == null || week.isEmpty()) {
            return;
        }
        getCauses().addAll(0, week);
        while (causes.size() > MAX_CAUSES) {
            causes.remove(causes.size() - 1);
        }
    }
}
