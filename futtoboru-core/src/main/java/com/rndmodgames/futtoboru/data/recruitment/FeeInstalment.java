package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ECO-10 (D73, ECONOMY_1965 2.6): one payment of a fee that crossed moneys. The part is kept in the fee's record
 * money (US$ from Bretton Woods, Q4) and, for the agreement day, in the seller's and the buyer's money; it is converted
 * again on the day it is paid, so a devaluation between the agreement and the pay day changes what lands. Kept on its
 * {@link Approach} (optional in saves: an older save has none).
 */
public class FeeInstalment implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the day it falls due (an exchange-control delay already added) */
    private LocalDateTime due;
    /** the part in the record money */
    private BigDecimal record;
    /** the part in the seller's money at the agreement day's rate */
    private BigDecimal sellerQuoted;
    /** the part in the buyer's money at the agreement day's rate */
    private BigDecimal buyerQuoted;
    /** days of exchange-control delay in {@link #due} (0 for none) */
    private int controlDays;
    private boolean paid;
    private LocalDateTime paidOn;
    /** what left the buyer's books, in its money, on {@link #paidOn} */
    private BigDecimal buyerPaid;
    /** what reached the seller's books, in its money, on {@link #paidOn} */
    private BigDecimal sellerGot;

    public FeeInstalment() {
    }

    public FeeInstalment(LocalDateTime due, BigDecimal record, BigDecimal sellerQuoted, BigDecimal buyerQuoted,
            int controlDays) {
        this.due = due;
        this.record = record;
        this.sellerQuoted = sellerQuoted;
        this.buyerQuoted = buyerQuoted;
        this.controlDays = controlDays;
    }

    public LocalDateTime getDue() {
        return due;
    }

    public void setDue(LocalDateTime due) {
        this.due = due;
    }

    public BigDecimal getRecord() {
        return record;
    }

    public void setRecord(BigDecimal record) {
        this.record = record;
    }

    public BigDecimal getSellerQuoted() {
        return sellerQuoted;
    }

    public void setSellerQuoted(BigDecimal sellerQuoted) {
        this.sellerQuoted = sellerQuoted;
    }

    public BigDecimal getBuyerQuoted() {
        return buyerQuoted;
    }

    public void setBuyerQuoted(BigDecimal buyerQuoted) {
        this.buyerQuoted = buyerQuoted;
    }

    public int getControlDays() {
        return controlDays;
    }

    public void setControlDays(int controlDays) {
        this.controlDays = controlDays;
    }

    public boolean isPaid() {
        return paid;
    }

    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public LocalDateTime getPaidOn() {
        return paidOn;
    }

    public void setPaidOn(LocalDateTime paidOn) {
        this.paidOn = paidOn;
    }

    public BigDecimal getBuyerPaid() {
        return buyerPaid;
    }

    public void setBuyerPaid(BigDecimal buyerPaid) {
        this.buyerPaid = buyerPaid;
    }

    public BigDecimal getSellerGot() {
        return sellerGot;
    }

    public void setSellerGot(BigDecimal sellerGot) {
        this.sellerGot = sellerGot;
    }
}
