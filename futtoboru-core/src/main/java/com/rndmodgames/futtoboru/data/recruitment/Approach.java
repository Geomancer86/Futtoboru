package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * R-07 (D28 Q11, design §6.3): another club "visits in disguise" one of the player's men in the close season before
 * retain and transfer (1893). A news letter tells the secretary, who may counter-offer ({@link #counterPence}) or let
 * him go; the man decides on {@link #due}. If he goes, a second registration in the season waits for the FA Council's
 * consent. Saved in {@code SaveGame.approaches} (optional, saveVersion 3).
 */
public class Approach implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "open";
    public static final String STAYED = "stayed";
    /** he signed for the rival (or waits for the FA Council's consent) */
    public static final String LEFT = "left";

    private Long id;
    /** the rival club */
    private Long club;
    /** the club he is at */
    private Long ownClub;
    private Long player;
    private int offeredPence;
    /** the player's counter-offer a week, or null */
    private Integer counterPence;
    /** the secretary let him go */
    private boolean released;
    private LocalDateTime made;
    private LocalDateTime due;
    private String status = OPEN;
    private Long letter;
    /** RULE-FEE: from retain and transfer (1893) the fee the rival offers his club (pence), else null */
    private Integer feePence;
    /** RULE-FEE: the fee the secretary asks instead (pence), or null */
    private Integer askedFeePence;
    /**
     * TRF-09 (D73, TRANSFERS_ABROAD 2.3): a fee that crossed moneys keeps its conversion as it passed, so a later rate
     * never rewrites it: the countries, the buyer's money and the fee in it, the seller's money and the rate on the
     * day (seller's units per buyer's unit). All null for a fee in one money (optional, no save step).
     */
    private String fromCountry;
    private String toCountry;
    private String feeCurrency;
    private java.math.BigDecimal feeOriginal;
    private String feeReceivedCurrency;
    private java.math.BigDecimal feeRate;
    /**
     * ECO-10 (D73 Q4): the fee as recorded across moneys: its record money (US$ when both moneys reach it, else the
     * seller's), the sum in it, the seller's quote in its own money, the agreement day, and the payments (each
     * converted on its own pay day). Null / empty for a fee in one money (optional, no save step).
     */
    private String feeRecordCurrency;
    private java.math.BigDecimal feeRecordAmount;
    private java.math.BigDecimal feeQuoted;
    private LocalDateTime feeAgreed;
    private java.util.List<FeeInstalment> feeInstalments = new java.util.ArrayList<>();
    /** GP-01c: an AI club's open-market bid for the man (AiOffers), not a poaching approach (optional in saves) */
    private Boolean offer;
    /** GP-01c: the bid's why line, as the letter said it (optional in saves) */
    private String why;

    public Approach() {
    }

    public Approach(Long club, Long ownClub, Long player, int offeredPence, LocalDateTime made, LocalDateTime due) {
        this.club = club;
        this.ownClub = ownClub;
        this.player = player;
        this.offeredPence = offeredPence;
        this.made = made;
        this.due = due;
    }

    /** GP-01c: true for an AI club's open-market bid ({@code AiOffers}) */
    public boolean isOffer() {
        return Boolean.TRUE.equals(offer);
    }

    public void setOffer(boolean offer) {
        this.offer = offer ? Boolean.TRUE : null;
    }

    /** GP-01c: the bid's why line, or null */
    public String getWhy() {
        return why;
    }

    public void setWhy(String why) {
        this.why = why;
    }

    public boolean isOpen() {
        return OPEN.equals(getStatus());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClub() {
        return club;
    }

    public Long getOwnClub() {
        return ownClub;
    }

    public Long getPlayer() {
        return player;
    }

    public int getOfferedPence() {
        return offeredPence;
    }

    public Integer getCounterPence() {
        return counterPence;
    }

    public void setCounterPence(Integer counterPence) {
        this.counterPence = counterPence;
    }

    public boolean isReleased() {
        return released;
    }

    public void setReleased(boolean released) {
        this.released = released;
    }

    public LocalDateTime getMade() {
        return made;
    }

    public LocalDateTime getDue() {
        return due;
    }

    public String getStatus() {
        return status != null ? status : OPEN;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getLetter() {
        return letter;
    }

    public void setLetter(Long letter) {
        this.letter = letter;
    }

    public Integer getFeePence() {
        return feePence;
    }

    public void setFeePence(Integer feePence) {
        this.feePence = feePence;
    }

    public Integer getAskedFeePence() {
        return askedFeePence;
    }

    public void setAskedFeePence(Integer askedFeePence) {
        this.askedFeePence = askedFeePence;
    }

    public String getFromCountry() {
        return fromCountry;
    }

    public void setFromCountry(String fromCountry) {
        this.fromCountry = fromCountry;
    }

    public String getToCountry() {
        return toCountry;
    }

    public void setToCountry(String toCountry) {
        this.toCountry = toCountry;
    }

    public String getFeeCurrency() {
        return feeCurrency;
    }

    public void setFeeCurrency(String feeCurrency) {
        this.feeCurrency = feeCurrency;
    }

    public java.math.BigDecimal getFeeOriginal() {
        return feeOriginal;
    }

    public void setFeeOriginal(java.math.BigDecimal feeOriginal) {
        this.feeOriginal = feeOriginal;
    }

    public String getFeeReceivedCurrency() {
        return feeReceivedCurrency;
    }

    public void setFeeReceivedCurrency(String feeReceivedCurrency) {
        this.feeReceivedCurrency = feeReceivedCurrency;
    }

    public java.math.BigDecimal getFeeRate() {
        return feeRate;
    }

    public void setFeeRate(java.math.BigDecimal feeRate) {
        this.feeRate = feeRate;
    }

    public String getFeeRecordCurrency() {
        return feeRecordCurrency;
    }

    public void setFeeRecordCurrency(String feeRecordCurrency) {
        this.feeRecordCurrency = feeRecordCurrency;
    }

    public java.math.BigDecimal getFeeRecordAmount() {
        return feeRecordAmount;
    }

    public void setFeeRecordAmount(java.math.BigDecimal feeRecordAmount) {
        this.feeRecordAmount = feeRecordAmount;
    }

    public java.math.BigDecimal getFeeQuoted() {
        return feeQuoted;
    }

    public void setFeeQuoted(java.math.BigDecimal feeQuoted) {
        this.feeQuoted = feeQuoted;
    }

    public LocalDateTime getFeeAgreed() {
        return feeAgreed;
    }

    public void setFeeAgreed(LocalDateTime feeAgreed) {
        this.feeAgreed = feeAgreed;
    }

    /** @return the payments of a fee across moneys (never null) */
    public java.util.List<FeeInstalment> getFeeInstalments() {
        if (feeInstalments == null) {
            feeInstalments = new java.util.ArrayList<>();
        }
        return feeInstalments;
    }

    /** @return true while a payment of the fee is still to come */
    public boolean feeOwing() {
        for (FeeInstalment i : getFeeInstalments()) {
            if (!i.isPaid()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "Approach[" + club + " for man " + player + " of " + ownClub + ", " + offeredPence + "d, "
                + getStatus() + "]";
    }
}
