package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * POL-07: a sum in another club's money beside the same sum in ours, so the secretary reads both without a hover. One
 * pair of texts, "ours" (shown in normal type) and "theirs" (small type), built at the dated rate of the game's day
 * ({@link FxRates}, which also carries a redenomination's seam). Same money on both sides: no pair, the sum is shown as
 * it always was.
 *
 * @param ours   the sum in our money, as text
 * @param theirs the sum in their money, as text
 */
public record ForeignMoney(String ours, String theirs) {

    /** @return the pair for two sums that are the same worth (e.g. a fee as both books keep it); null in one money */
    public static ForeignMoney of(Amount ours, Amount theirs, LocalDate day) {
        if (ours == null || theirs == null || ours.currency().equals(theirs.currency())) {
            return null;
        }
        return new ForeignMoney(Money.format(ours, day), Money.format(theirs, day));
    }

    /**
     * @return {@code theirs} with its worth in {@code ourMoney} on {@code day} at the dated rate; null in one money or
     *         when the exchange table has no rate for the two on that day
     */
    public static ForeignMoney convert(Amount theirs, String ourMoney, LocalDate day) {
        return convert(theirs, ourMoney, day, FxRates.table());
    }

    /** {@link #convert(Amount, String, LocalDate)} with the exchange table given */
    public static ForeignMoney convert(Amount theirs, String ourMoney, LocalDate day, FxRates.Table table) {
        if (theirs == null || ourMoney == null || ourMoney.equals(theirs.currency()) || table == null) {
            return null;
        }
        BigDecimal ours = table.convert(theirs.value(), theirs.currency(), ourMoney, day);
        if (ours == null) {
            return null;
        }
        return of(Amount.of(ours.setScale(2, RoundingMode.HALF_UP), ourMoney), theirs, day);
    }
}
