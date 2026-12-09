package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GRD-01b: the money the committee lent a club for a ground work its purse could not meet. Repaid from a share of
 * each home gate until clear. Kept with the committee (optional in saves: null reads as no loan).
 */
public class GroundLoan implements Serializable {

    private static final long serialVersionUID = 1L;

    private String kind;
    private LocalDateTime takenOn;
    /** pounds lent */
    private BigDecimal lent;
    /** pounds still owed */
    private BigDecimal owed;

    public GroundLoan() {
    }

    public GroundLoan(String kind, LocalDateTime takenOn, BigDecimal lent) {
        this.kind = kind;
        this.takenOn = takenOn;
        this.lent = lent;
        this.owed = lent;
    }

    /** @return the work the money was lent for */
    public String getKind() {
        return kind;
    }

    public LocalDateTime getTakenOn() {
        return takenOn;
    }

    public BigDecimal getLent() {
        return lent;
    }

    public BigDecimal getOwed() {
        return owed != null ? owed : BigDecimal.ZERO;
    }

    public void setOwed(BigDecimal owed) {
        this.owed = owed;
    }

    public boolean isClear() {
        return getOwed().signum() <= 0;
    }
}
