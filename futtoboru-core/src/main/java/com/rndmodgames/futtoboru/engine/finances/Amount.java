package com.rndmodgames.futtoboru.engine.finances;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * ECO-04 (D73 Q1 A, docs/design/ECONOMY_1965.md §2.1): a sum of money, a value plus the id of its money in
 * {@code gamedata/core/currencies.json} ("gbp", "ars-mn", "itl", "dem"...). Adding or subtracting two moneys without a
 * conversion is a programming error and fails at once. Display goes through {@link Money#format(Amount)}.
 * A club's books are in its own money ({@link BookMoney}, ECO-06); engine data and quotes stay in pounds.
 *
 * @param value    the sum (null reads as zero)
 * @param currency the money's id
 */
public record Amount(BigDecimal value, String currency) implements Serializable {

    /** Pounds sterling, the engine's unit */
    public static final String GBP = "gbp";

    public Amount {
        Objects.requireNonNull(currency, "currency");
        value = value != null ? value : BigDecimal.ZERO;
    }

    /** @return {@code value} in {@code currency} */
    public static Amount of(BigDecimal value, String currency) {
        return new Amount(value, currency);
    }

    /** @return {@code value} in pounds sterling */
    public static Amount gbp(BigDecimal value) {
        return new Amount(value, GBP);
    }

    /** @return this plus {@code other}; both must be the same money */
    public Amount plus(Amount other) {
        return new Amount(value.add(same(other).value), currency);
    }

    /** @return this minus {@code other}; both must be the same money */
    public Amount minus(Amount other) {
        return new Amount(value.subtract(same(other).value), currency);
    }

    /** @return the same sum with the sign turned */
    public Amount negate() {
        return new Amount(value.negate(), currency);
    }

    /** @return -1, 0 or 1 */
    public int signum() {
        return value.signum();
    }

    private Amount same(Amount other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("money mismatch: " + currency + " and " + other.currency
                    + " need a conversion first");
        }
        return other;
    }
}
