package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * MONEY-EVENTS: one line of a club's money-event ledger: a dated real grant, loan or other sum (or a repayment of a
 * loan) booked in the club's book money ({@code engine.finances.MoneyEvents}). A loan's first line also carries what
 * is still owed and the yearly repayment. Optional in saves (a club without lines has none).
 */
public class ClubMoneyEntry implements Serializable {

    private static final long serialVersionUID = 1L;

    private String eventId;
    private LocalDateTime day;
    /** grant, loan, other or repayment */
    private String kind;
    /** signed, in the club's book money: what reached (or left) the balance */
    private BigDecimal amount;
    private String reason;
    /** a loan's first line: book money still owed, and what each anniversary repays; null on other lines */
    private BigDecimal owed;
    private BigDecimal perSeason;

    public ClubMoneyEntry() {
    }

    public ClubMoneyEntry(String eventId, LocalDateTime day, String kind, BigDecimal amount, String reason) {
        this.eventId = eventId;
        this.day = day;
        this.kind = kind;
        this.amount = amount;
        this.reason = reason;
    }

    public String getEventId() {
        return eventId;
    }

    public LocalDateTime getDay() {
        return day;
    }

    public String getKind() {
        return kind;
    }

    public BigDecimal getAmount() {
        return amount != null ? amount : BigDecimal.ZERO;
    }

    public String getReason() {
        return reason;
    }

    public BigDecimal getOwed() {
        return owed != null ? owed : BigDecimal.ZERO;
    }

    public void setOwed(BigDecimal owed) {
        this.owed = owed;
    }

    public BigDecimal getPerSeason() {
        return perSeason != null ? perSeason : BigDecimal.ZERO;
    }

    public void setPerSeason(BigDecimal perSeason) {
        this.perSeason = perSeason;
    }

    /** @return true for a loan line that still owes money */
    public boolean isOpenLoan() {
        return "loan".equals(kind) && getOwed().signum() > 0;
    }
}
