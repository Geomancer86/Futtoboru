package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * ECO-15 (D73, docs/design/ECONOMY_1965.md §5): who owns the club and what that brings in. A member-owned club
 * (Argentina's comision directiva clubs, then Spain, Portugal, West Germany) counts its socios, books their dues each
 * month and carries an election risk the manager career reads later; a board club (the limited-company rung, after
 * its country's board date) carries the directors' loans and the dividend it last declared. Engine:
 * {@code engine.finances.MemberClubs}. Optional in saves (null = not yet touched). Money in the club's book money.
 */
public class ClubMembership implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the dues entries kept (two seasons of months) */
    public static final int MAX_DUES = 24;

    private int socios;
    /** FIX-ARG67R-14: the socios the pack states for the club (0 = none); its draw is this, moved by stature only */
    private int sociosStated;
    /** FIX-ARG67R-14: the club's stature when the stated socios were first read (0 = not yet) */
    private double statedStature;
    /** the socios a month ago (the trend) */
    private int sociosBefore;
    /** the year*12+month of the last month booked, 0 when never */
    private int lastMonth;
    private List<DuesEntry> dues = new ArrayList<>();
    /** 0..100, read by the manager career later (nothing acts on it yet) */
    private double electionRisk;
    /** the bundle key of the risk's why line */
    private String electionWhy;

    /** board rung: what the directors have lent and not yet been repaid */
    private BigDecimal directorsLoans = BigDecimal.ZERO;
    /** board rung: the balance when the last dividend was declared (the year's profit is measured from it) */
    private BigDecimal dividendBase;
    /** board rung: the last dividend paid, and its day */
    private BigDecimal lastDividend = BigDecimal.ZERO;
    private LocalDateTime lastDividendOn;

    public ClubMembership() {
    }

    public int getSocios() {
        return socios;
    }

    public void setSocios(int socios) {
        this.socios = socios;
    }

    public int getSociosStated() {
        return sociosStated;
    }

    public void setSociosStated(int sociosStated) {
        this.sociosStated = sociosStated;
    }

    public double getStatedStature() {
        return statedStature;
    }

    public void setStatedStature(double statedStature) {
        this.statedStature = statedStature;
    }

    public int getSociosBefore() {
        return sociosBefore;
    }

    public void setSociosBefore(int sociosBefore) {
        this.sociosBefore = sociosBefore;
    }

    public int getLastMonth() {
        return lastMonth;
    }

    public void setLastMonth(int lastMonth) {
        this.lastMonth = lastMonth;
    }

    public List<DuesEntry> getDues() {
        if (dues == null) {
            dues = new ArrayList<>();
        }
        return dues;
    }

    /** adds a month's dues, newest last, keeping {@link #MAX_DUES} */
    public void addDues(DuesEntry entry) {
        getDues().add(entry);
        while (dues.size() > MAX_DUES) {
            dues.remove(0);
        }
    }

    public double getElectionRisk() {
        return electionRisk;
    }

    public String getElectionWhy() {
        return electionWhy;
    }

    public void setElection(double risk, String why) {
        this.electionRisk = risk;
        this.electionWhy = why;
    }

    public BigDecimal getDirectorsLoans() {
        return directorsLoans != null ? directorsLoans : BigDecimal.ZERO;
    }

    public void setDirectorsLoans(BigDecimal directorsLoans) {
        this.directorsLoans = directorsLoans;
    }

    /** ECO-ARG-B: the works the socios proposed to the player's club and no one has answered (null: none) */
    private BigDecimal worksOffer;
    private Long worksLetter;

    public BigDecimal getWorksOffer() {
        return worksOffer;
    }

    public Long getWorksLetter() {
        return worksLetter;
    }

    public void setWorksOffer(BigDecimal offer, Long letter) {
        this.worksOffer = offer;
        this.worksLetter = letter;
    }

    public BigDecimal getDividendBase() {
        return dividendBase;
    }

    public void setDividendBase(BigDecimal dividendBase) {
        this.dividendBase = dividendBase;
    }

    public BigDecimal getLastDividend() {
        return lastDividend != null ? lastDividend : BigDecimal.ZERO;
    }

    public LocalDateTime getLastDividendOn() {
        return lastDividendOn;
    }

    public void setLastDividend(BigDecimal amount, LocalDateTime on) {
        this.lastDividend = amount;
        this.lastDividendOn = on;
    }
}
