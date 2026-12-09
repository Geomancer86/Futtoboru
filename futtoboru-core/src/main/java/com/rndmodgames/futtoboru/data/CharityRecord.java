package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CHARITY-01: one charity cup of one season: who was invited, who accepted, what stage it is at, and the gate
 * the cup has raised for its charity. The Competition and its edition live in the game's cups; this keeps what the
 * entry letters and the ledger need (ids only, so a save stays flat).
 */
public class CharityRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Invitations are out; the clubs answer. */
    public static final String INVITED = "invited";
    /** The bracket is drawn and the ties are fixed. */
    public static final String DRAWN = "drawn";
    /** Played to the final. */
    public static final String DONE = "done";
    /** Too few clubs accepted: the cup was not held this year. */
    public static final String NOT_HELD = "not_held";

    private Long id;
    private String cupDataId;
    /** The day of the first round and the last day the clubs may answer. */
    private LocalDateTime firstRound;
    private LocalDateTime replyBy;
    private Long competitionId;
    private Long editionId;
    private int season;
    private String stage = INVITED;
    private String charity;
    private List<Long> invited = new ArrayList<>();
    private List<Long> accepted = new ArrayList<>();
    private List<Long> declined = new ArrayList<>();
    /** The letter that invited the manager's club (null: his club was not invited). */
    private Long letter;
    private BigDecimal raised = BigDecimal.ZERO;
    private BigDecimal expenses = BigDecimal.ZERO;
    /** Matches whose gate and costs are booked. */
    private List<Long> booked = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    /** The days are kept as dates-and-times (the save has no plain date): at midnight. */
    public LocalDate getFirstRound() {
        return firstRound != null ? firstRound.toLocalDate() : null;
    }

    public void setFirstRound(LocalDate firstRound) {
        this.firstRound = firstRound != null ? firstRound.atStartOfDay() : null;
    }

    public LocalDate getReplyBy() {
        return replyBy != null ? replyBy.toLocalDate() : null;
    }

    public void setReplyBy(LocalDate replyBy) {
        this.replyBy = replyBy != null ? replyBy.atStartOfDay() : null;
    }

    public String getCupDataId() {
        return cupDataId;
    }

    public void setCupDataId(String cupDataId) {
        this.cupDataId = cupDataId;
    }

    public Long getCompetitionId() {
        return competitionId;
    }

    public void setCompetitionId(Long competitionId) {
        this.competitionId = competitionId;
    }

    public Long getEditionId() {
        return editionId;
    }

    public void setEditionId(Long editionId) {
        this.editionId = editionId;
    }

    public int getSeason() {
        return season;
    }

    public void setSeason(int season) {
        this.season = season;
    }

    public String getStage() {
        return stage;
    }

    public void setStage(String stage) {
        this.stage = stage;
    }

    public String getCharity() {
        return charity;
    }

    public void setCharity(String charity) {
        this.charity = charity;
    }

    public List<Long> getInvited() {
        return invited;
    }

    public List<Long> getAccepted() {
        return accepted;
    }

    public List<Long> getDeclined() {
        return declined;
    }

    public Long getLetter() {
        return letter;
    }

    public void setLetter(Long letter) {
        this.letter = letter;
    }

    public BigDecimal getRaised() {
        return raised;
    }

    public void setRaised(BigDecimal raised) {
        this.raised = raised;
    }

    public BigDecimal getExpenses() {
        return expenses;
    }

    public void setExpenses(BigDecimal expenses) {
        this.expenses = expenses;
    }

    public List<Long> getBooked() {
        return booked;
    }

    /** True while the clubs may still answer. */
    public boolean isOpen() {
        return INVITED.equals(stage);
    }

    /** True when {@code clubId} was invited and has not answered. */
    public boolean awaits(Long clubId) {
        return isOpen() && invited.contains(clubId) && !accepted.contains(clubId) && !declined.contains(clubId);
    }
}
