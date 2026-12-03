package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * MED-01: how a man hurt in a match is treated: the trainer's sponge and rest, a bone-setter or doctor, or playing him
 * through it ({@code engine.injuries.Treatments}). One record per man per injury, every club alike (D31). Saved with the
 * game ({@code SaveGame.treatments}, optional: an older save has none). Every field may be null in an old or partial save.
 */
public class Treatment implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long clubId;
    private Long playerId;
    /** The match he was hurt in (may be null). */
    private Long matchId;
    /** {@link InjuryKind#dataId()} of his injury. */
    private String kind;
    /** The day of the match (his days out count from it). */
    private LocalDateTime hurtOn;
    /** His days out with the sponge and rest (after the trainer's cut). */
    private Integer baseDays;
    /** The draw that decides whether a treatment goes wrong (0..1, drawn when he is hurt: same seed, same game). */
    private Double luck;
    /** The last day the letter waits; after it the committee's choice is taken. */
    private LocalDateTime decideBy;
    /** The injury letter of the player's club; null for an AI club. */
    private Long letterId;
    /** The choice ({@code Treatments.Option} name); null while open. */
    private String choice;
    private LocalDateTime chosenOn;
    /** True when the committee chose because the secretary did not answer in time. */
    private Boolean byCommittee;
    /** True when the treatment went wrong (the setting failed, or the injury gave way while he played). */
    private Boolean wentWrong;
    /** The days out the treatment gave (counted from {@link #hurtOn}; for a man played through it, from the breakdown). */
    private Integer finalDays;
    /** What the treatment cost the club (pounds); null or zero when nothing. */
    private BigDecimal cost;
    /** Played through it and it will give way on this day; null when not (or once it has). */
    private LocalDateTime breaksDownOn;

    public Treatment() {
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

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public InjuryKind getKindEnum() {
        return InjuryKind.fromDataId(kind);
    }

    public LocalDateTime getHurtOn() {
        return hurtOn;
    }

    public void setHurtOn(LocalDateTime hurtOn) {
        this.hurtOn = hurtOn;
    }

    public Integer getBaseDays() {
        return baseDays;
    }

    public void setBaseDays(Integer baseDays) {
        this.baseDays = baseDays;
    }

    public Double getLuck() {
        return luck;
    }

    public void setLuck(Double luck) {
        this.luck = luck;
    }

    public LocalDateTime getDecideBy() {
        return decideBy;
    }

    public void setDecideBy(LocalDateTime decideBy) {
        this.decideBy = decideBy;
    }

    public Long getLetterId() {
        return letterId;
    }

    public void setLetterId(Long letterId) {
        this.letterId = letterId;
    }

    public String getChoice() {
        return choice;
    }

    public void setChoice(String choice) {
        this.choice = choice;
    }

    public LocalDateTime getChosenOn() {
        return chosenOn;
    }

    public void setChosenOn(LocalDateTime chosenOn) {
        this.chosenOn = chosenOn;
    }

    public boolean isByCommittee() {
        return Boolean.TRUE.equals(byCommittee);
    }

    public void setByCommittee(boolean byCommittee) {
        this.byCommittee = byCommittee ? Boolean.TRUE : null;
    }

    public boolean isWentWrong() {
        return Boolean.TRUE.equals(wentWrong);
    }

    public void setWentWrong(boolean wentWrong) {
        this.wentWrong = wentWrong ? Boolean.TRUE : null;
    }

    public Integer getFinalDays() {
        return finalDays;
    }

    public void setFinalDays(Integer finalDays) {
        this.finalDays = finalDays;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public LocalDateTime getBreaksDownOn() {
        return breaksDownOn;
    }

    public void setBreaksDownOn(LocalDateTime breaksDownOn) {
        this.breaksDownOn = breaksDownOn;
    }

    public boolean isOpen() {
        return choice == null;
    }
}
