package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * FC-01a: what the visitors of a friendly take, as agreed in the offer letter: a guarantee in shillings or a share of
 * the gate in percent, whichever is larger (the G-13 rule). Kept on {@link Match#getFriendlyTerms()}; a match without
 * terms (older saves, the player's own proposals) falls back to the visitors' economy figures.
 */
public class FriendlyTerms implements Serializable {

    private static final long serialVersionUID = 1L;

    private int guaranteeShillings;
    private int sharePercent;

    public FriendlyTerms() {
    }

    public FriendlyTerms(int guaranteeShillings, int sharePercent) {
        this.guaranteeShillings = guaranteeShillings;
        this.sharePercent = sharePercent;
    }

    public int getGuaranteeShillings() {
        return guaranteeShillings;
    }

    public int getSharePercent() {
        return sharePercent;
    }

    /** The guarantee in pounds (20 shillings to the pound). */
    public BigDecimal guaranteePounds() {
        return BigDecimal.valueOf(guaranteeShillings).divide(BigDecimal.valueOf(20), 2, RoundingMode.HALF_UP);
    }

    /** What the visitors take from a gate of {@code gate} pounds: the larger of guarantee and share. */
    public BigDecimal take(BigDecimal gate) {
        BigDecimal share = (gate != null ? gate : BigDecimal.ZERO).multiply(BigDecimal.valueOf(sharePercent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return guaranteePounds().max(share);
    }
}
