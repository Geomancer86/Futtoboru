package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * PAR-LINE (D31, AI parity made visible): one thing a rival AI club did that the world says aloud (a wage trim, a
 * board ask answered). Stored in {@code SaveGame.aiClubEvents} (optional: an older save has none). The exact figure is
 * kept here for the books; screens show it only through {@code PerceivedMoney}.
 */
public class AiClubEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TRIM = "trim";
    public static final String ASK = "ask";

    private Long clubId;
    private LocalDate day;
    private String kind;
    /** TRIM: how many men took less */
    private int men;
    /** TRIM: the weekly bill taken off (exact; shown as an estimate) */
    private BigDecimal amount;
    /** ASK: the chairman's ask and the manager's answer (BoardAsks ids) */
    private String ask;
    private String answer;

    public AiClubEvent() {
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public int getMen() {
        return men;
    }

    public void setMen(int men) {
        this.men = men;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getAsk() {
        return ask;
    }

    public void setAsk(String ask) {
        this.ask = ask;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}
