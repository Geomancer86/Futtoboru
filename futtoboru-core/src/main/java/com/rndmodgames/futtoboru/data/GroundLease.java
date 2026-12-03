package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GRD-03a: who owns a club's ground and on what terms it is let. Kept with the committee (optional in saves: null reads
 * as "made on the next game day from the club's key"). The rent itself stays {@code Stadium#getAnnualRent}; this holds
 * the landlord, the renewal day and what is being asked now. Every number and name is a placeholder (D30).
 */
public class GroundLease implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String BREWER = "brewer";
    public static final String PUBLICAN = "publican";
    public static final String LANDOWNER = "landowner";
    public static final String COMMITTEE_MAN = "committee_man";
    /** the club owns its ground (no landlord) */
    public static final String CLUB = "club";

    private String landlordKind;
    /** the landlord's name (a placeholder surname, or a committee man's), null for the club */
    private String landlordName;
    /** the day the lease comes up for renewal */
    private LocalDateTime renewalOn;
    /** days the secretary has to answer a notice of new rent */
    private int noticeDays = 28;

    /** the rent now asked (pounds a year), null when no notice is out */
    private BigDecimal pendingRent;
    private String pendingWhy;
    private LocalDateTime answerBy;

    /** what became of the last renewal: a bundle key, its day and the rent agreed */
    private String lastOutcome;
    private LocalDateTime lastOn;
    private BigDecimal lastRent;

    /** a search for another ground: the day it was opened, null when none */
    private LocalDateTime searchOn;
    /** the day of the last search's end and its result (true: a ground was found) */
    private LocalDateTime searchEnded;
    private boolean searchFound;
    /** a ground found (+1) or a search failed (-1) leans on the next renewal, once */
    private int leverage;

    /** the patron's loan for the freehold: owed (pounds), his name and his strings ("seat" or "say") */
    private BigDecimal patronOwed;
    private String patronName;
    private String patronTie;

    /** GRD-03b: a move of ground decided or done (optional in saves) */
    private GroundMove move;

    public GroundLease() {
    }

    public GroundMove getMove() {
        return move;
    }

    public void setMove(GroundMove move) {
        this.move = move;
    }

    public String getLandlordKind() {
        return landlordKind;
    }

    public void setLandlordKind(String landlordKind) {
        this.landlordKind = landlordKind;
    }

    public String getLandlordName() {
        return landlordName;
    }

    public void setLandlordName(String landlordName) {
        this.landlordName = landlordName;
    }

    public LocalDateTime getRenewalOn() {
        return renewalOn;
    }

    public void setRenewalOn(LocalDateTime renewalOn) {
        this.renewalOn = renewalOn;
    }

    public int getNoticeDays() {
        return noticeDays > 0 ? noticeDays : 28;
    }

    public BigDecimal getPendingRent() {
        return pendingRent;
    }

    public void setPendingRent(BigDecimal pendingRent) {
        this.pendingRent = pendingRent;
    }

    public String getPendingWhy() {
        return pendingWhy;
    }

    public void setPendingWhy(String pendingWhy) {
        this.pendingWhy = pendingWhy;
    }

    public LocalDateTime getAnswerBy() {
        return answerBy;
    }

    public void setAnswerBy(LocalDateTime answerBy) {
        this.answerBy = answerBy;
    }

    public String getLastOutcome() {
        return lastOutcome;
    }

    public LocalDateTime getLastOn() {
        return lastOn;
    }

    public BigDecimal getLastRent() {
        return lastRent;
    }

    public void setLast(String outcome, LocalDateTime on, BigDecimal rent) {
        this.lastOutcome = outcome;
        this.lastOn = on;
        this.lastRent = rent;
    }

    public LocalDateTime getSearchOn() {
        return searchOn;
    }

    public void setSearchOn(LocalDateTime searchOn) {
        this.searchOn = searchOn;
    }

    public LocalDateTime getSearchEnded() {
        return searchEnded;
    }

    public boolean isSearchFound() {
        return searchFound;
    }

    public void endSearch(LocalDateTime on, boolean found) {
        this.searchOn = null;
        this.searchEnded = on;
        this.searchFound = found;
    }

    public int getLeverage() {
        return leverage;
    }

    public void setLeverage(int leverage) {
        this.leverage = leverage;
    }

    public BigDecimal getPatronOwed() {
        return patronOwed != null ? patronOwed : BigDecimal.ZERO;
    }

    public void setPatronOwed(BigDecimal patronOwed) {
        this.patronOwed = patronOwed;
    }

    public String getPatronName() {
        return patronName;
    }

    public void setPatronName(String patronName) {
        this.patronName = patronName;
    }

    public String getPatronTie() {
        return patronTie;
    }

    public void setPatronTie(String patronTie) {
        this.patronTie = patronTie;
    }

    /** @return true while a patron is owed for the freehold */
    public boolean patronOwing() {
        return getPatronOwed().signum() > 0;
    }
}
