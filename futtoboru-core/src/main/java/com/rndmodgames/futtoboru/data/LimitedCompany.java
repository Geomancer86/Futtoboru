package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GRD-03b: a club that became a limited company (Small Heath was first, 1888): the shares sold, what they raised, the
 * big shareholder with his seat and the yearly election of the directors. Kept with the committee (optional in saves:
 * null is a members' club). Every number is a placeholder (D30).
 */
public class LimitedCompany implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDateTime incorporatedOn;
    private int sharesIssued;
    private int sharesSold;
    /** the nominal price of a share, in pence */
    private int pricePence;
    /** what the sale raised, in pence */
    private long raisedPence;
    /** the big shareholder (the patron or the landlord), with his block of shares; null when none */
    private String bigHolderName;
    private int bigHolderShares;
    /** the year the directors were last elected, and what the shareholders did (a bundle key) */
    private int lastElectionYear;
    private String lastElection;
    /** the day a vote to incorporate failed (or an AI club chose to stay a members' club), null when never */
    private LocalDateTime refusedOn;
    /** GRD-03c: the motion on the agenda (put on this day, to be voted at the meeting on motionMeeting); null when none */
    private LocalDateTime motionOn;
    private LocalDateTime motionMeeting;

    public LimitedCompany() {
    }

    public LocalDateTime getIncorporatedOn() {
        return incorporatedOn;
    }

    public void setIncorporatedOn(LocalDateTime incorporatedOn) {
        this.incorporatedOn = incorporatedOn;
    }

    public int getSharesIssued() {
        return sharesIssued;
    }

    public void setSharesIssued(int sharesIssued) {
        this.sharesIssued = sharesIssued;
    }

    public int getSharesSold() {
        return sharesSold;
    }

    public void setSharesSold(int sharesSold) {
        this.sharesSold = sharesSold;
    }

    public int getPricePence() {
        return pricePence;
    }

    public void setPricePence(int pricePence) {
        this.pricePence = pricePence;
    }

    public long getRaisedPence() {
        return raisedPence;
    }

    public void setRaisedPence(long raisedPence) {
        this.raisedPence = raisedPence;
    }

    public String getBigHolderName() {
        return bigHolderName;
    }

    public void setBigHolderName(String bigHolderName) {
        this.bigHolderName = bigHolderName;
    }

    public int getBigHolderShares() {
        return bigHolderShares;
    }

    public void setBigHolderShares(int bigHolderShares) {
        this.bigHolderShares = bigHolderShares;
    }

    public int getLastElectionYear() {
        return lastElectionYear;
    }

    public String getLastElection() {
        return lastElection;
    }

    public void setLastElection(int year, String outcome) {
        this.lastElectionYear = year;
        this.lastElection = outcome;
    }

    public LocalDateTime getRefusedOn() {
        return refusedOn;
    }

    public void setRefusedOn(LocalDateTime refusedOn) {
        this.refusedOn = refusedOn;
    }

    public LocalDateTime getMotionOn() {
        return motionOn;
    }

    public LocalDateTime getMotionMeeting() {
        return motionMeeting;
    }

    public void setMotion(LocalDateTime on, LocalDateTime meeting) {
        this.motionOn = on;
        this.motionMeeting = meeting;
    }
}
