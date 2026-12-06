package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** ECO-15: one month's socio dues booked in the club's book money (the day, the amount, the socios who paid). */
public class DuesEntry implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDateTime day;
    /** in the club's book money (ECO-06) */
    private BigDecimal amount;
    private int socios;

    public DuesEntry() {
    }

    public DuesEntry(LocalDateTime day, BigDecimal amount, int socios) {
        this.day = day;
        this.amount = amount;
        this.socios = socios;
    }

    public LocalDateTime getDay() {
        return day;
    }

    public BigDecimal getAmount() {
        return amount != null ? amount : BigDecimal.ZERO;
    }

    public int getSocios() {
        return socios;
    }
}
