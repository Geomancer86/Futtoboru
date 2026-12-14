package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AN-02: a club's record book, kept on its {@link Club} (optional in saves: null reads as no records yet). Worked out
 * only from matches the game played (league and cup, never friendlies, never the reference history, D17), by
 * {@code engine.records.RecordBook}. Every field is optional: a record exists once its first moment has happened.
 */
public class ClubRecords implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Competitive matches counted so far. */
    private Integer matches;

    // the biggest win (by margin, then by goals scored)
    private Integer biggestWinFor;
    private Integer biggestWinAgainst;
    private Long biggestWinOpponentId;
    private LocalDateTime biggestWinDate;

    // the record gate at one of the club's own home matches
    private Integer recordGate;
    private Long recordGateOpponentId;
    private LocalDateTime recordGateDate;
    /** NAC67-31: the competition the record gate was drawn in (null in an older save: compares with any) */
    private Long recordGateCompetitionId;

    // the most goals in one season (league and cup), the season being counted now
    private Integer seasonYear;
    private Integer seasonGoals;
    private Integer bestSeasonGoals;
    private Integer bestSeasonYear;

    // the longest run of matches without defeat; the run now
    private Integer unbeatenNow;
    private Integer unbeatenBest;
    private LocalDateTime unbeatenBestEnd;

    /** The day the last "a record fell" letter went out (the player's club only), so they never flood. */
    private LocalDateTime lastLetter;

    public ClubRecords() {
    }

    public int getMatches() {
        return matches != null ? matches : 0;
    }

    public void setMatches(Integer matches) {
        this.matches = matches;
    }

    public Integer getBiggestWinFor() {
        return biggestWinFor;
    }

    public void setBiggestWinFor(Integer biggestWinFor) {
        this.biggestWinFor = biggestWinFor;
    }

    public Integer getBiggestWinAgainst() {
        return biggestWinAgainst;
    }

    public void setBiggestWinAgainst(Integer biggestWinAgainst) {
        this.biggestWinAgainst = biggestWinAgainst;
    }

    public Long getBiggestWinOpponentId() {
        return biggestWinOpponentId;
    }

    public void setBiggestWinOpponentId(Long biggestWinOpponentId) {
        this.biggestWinOpponentId = biggestWinOpponentId;
    }

    public LocalDateTime getBiggestWinDate() {
        return biggestWinDate;
    }

    public void setBiggestWinDate(LocalDateTime biggestWinDate) {
        this.biggestWinDate = biggestWinDate;
    }

    public Integer getRecordGate() {
        return recordGate;
    }

    public void setRecordGate(Integer recordGate) {
        this.recordGate = recordGate;
    }

    public Long getRecordGateOpponentId() {
        return recordGateOpponentId;
    }

    public void setRecordGateOpponentId(Long recordGateOpponentId) {
        this.recordGateOpponentId = recordGateOpponentId;
    }

    public LocalDateTime getRecordGateDate() {
        return recordGateDate;
    }

    public Long getRecordGateCompetitionId() {
        return recordGateCompetitionId;
    }

    public void setRecordGateCompetitionId(Long recordGateCompetitionId) {
        this.recordGateCompetitionId = recordGateCompetitionId;
    }

    public void setRecordGateDate(LocalDateTime recordGateDate) {
        this.recordGateDate = recordGateDate;
    }

    public Integer getSeasonYear() {
        return seasonYear;
    }

    public void setSeasonYear(Integer seasonYear) {
        this.seasonYear = seasonYear;
    }

    public int getSeasonGoals() {
        return seasonGoals != null ? seasonGoals : 0;
    }

    public void setSeasonGoals(Integer seasonGoals) {
        this.seasonGoals = seasonGoals;
    }

    public Integer getBestSeasonGoals() {
        return bestSeasonGoals;
    }

    public void setBestSeasonGoals(Integer bestSeasonGoals) {
        this.bestSeasonGoals = bestSeasonGoals;
    }

    public Integer getBestSeasonYear() {
        return bestSeasonYear;
    }

    public void setBestSeasonYear(Integer bestSeasonYear) {
        this.bestSeasonYear = bestSeasonYear;
    }

    public int getUnbeatenNow() {
        return unbeatenNow != null ? unbeatenNow : 0;
    }

    public void setUnbeatenNow(Integer unbeatenNow) {
        this.unbeatenNow = unbeatenNow;
    }

    public Integer getUnbeatenBest() {
        return unbeatenBest;
    }

    public void setUnbeatenBest(Integer unbeatenBest) {
        this.unbeatenBest = unbeatenBest;
    }

    public LocalDateTime getUnbeatenBestEnd() {
        return unbeatenBestEnd;
    }

    public void setUnbeatenBestEnd(LocalDateTime unbeatenBestEnd) {
        this.unbeatenBestEnd = unbeatenBestEnd;
    }

    public LocalDateTime getLastLetter() {
        return lastLetter;
    }

    public void setLastLetter(LocalDateTime lastLetter) {
        this.lastLetter = lastLetter;
    }
}
