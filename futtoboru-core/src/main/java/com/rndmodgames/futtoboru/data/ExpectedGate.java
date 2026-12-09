package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * FC-01c: the gate book's forecast of a fixture, in pounds: the least and the most the home club can expect to take
 * at the gate. Fixed once, when the fixture is agreed (offer sent, invitation proposed, practice match fixed), and
 * never changed after; kept on {@link Match#getExpectedGate()}.
 */
public class ExpectedGate implements Serializable {

    private static final long serialVersionUID = 1L;

    private BigDecimal low = BigDecimal.ZERO;
    private BigDecimal high = BigDecimal.ZERO;

    public ExpectedGate() {
    }

    public ExpectedGate(BigDecimal low, BigDecimal high) {
        this.low = low;
        this.high = high;
    }

    public BigDecimal getLow() {
        return low != null ? low : BigDecimal.ZERO;
    }

    public BigDecimal getHigh() {
        return high != null ? high : BigDecimal.ZERO;
    }
}
