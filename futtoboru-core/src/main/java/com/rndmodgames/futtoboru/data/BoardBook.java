package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * GP-09a (Council FUT-05): a club's chairman and AI manager as traits, and the chairman's open ask of his manager.
 * Saved with the club (optional: null in older saves, filled by {@code BoardTraits.ensureAll}).
 */
public class BoardBook implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chairmanTrait;
    private String managerTrait;
    /** the ask the chairman has put (its id), or null */
    private String openAsk;
    private Long askLetter;
    private LocalDate askReplyBy;
    private LocalDate nextAskOn;
    private String lastAsk;
    private String lastAnswer;

    // GP-09b: the season's transfer purse, in pounds (currency-neutral): spent, given back by sales, granted on request
    private int purseSeason;
    private java.math.BigDecimal purseSpent = java.math.BigDecimal.ZERO;
    private java.math.BigDecimal purseBack = java.math.BigDecimal.ZERO;
    private java.math.BigDecimal purseExtra = java.math.BigDecimal.ZERO;
    /** the football year the manager last asked for more money / for the ground, 0 = never */
    private int moneyAskedSeason;
    private int groundAskedSeason;
    /** the chairman's last answer to an ask of the manager's: "money:yes", "ground:no" ... */
    private String lastRequest;

    public int getPurseSeason() { return purseSeason; }
    public void setPurseSeason(int v) { this.purseSeason = v; }
    public java.math.BigDecimal getPurseSpent() { return purseSpent != null ? purseSpent : java.math.BigDecimal.ZERO; }
    public void setPurseSpent(java.math.BigDecimal v) { this.purseSpent = v; }
    public java.math.BigDecimal getPurseBack() { return purseBack != null ? purseBack : java.math.BigDecimal.ZERO; }
    public void setPurseBack(java.math.BigDecimal v) { this.purseBack = v; }
    public java.math.BigDecimal getPurseExtra() { return purseExtra != null ? purseExtra : java.math.BigDecimal.ZERO; }
    public void setPurseExtra(java.math.BigDecimal v) { this.purseExtra = v; }
    public int getMoneyAskedSeason() { return moneyAskedSeason; }
    public void setMoneyAskedSeason(int v) { this.moneyAskedSeason = v; }
    public int getGroundAskedSeason() { return groundAskedSeason; }
    public void setGroundAskedSeason(int v) { this.groundAskedSeason = v; }
    public String getLastRequest() { return lastRequest; }
    public void setLastRequest(String v) { this.lastRequest = v; }

    public String getChairmanTrait() {
        return chairmanTrait;
    }

    public void setChairmanTrait(String chairmanTrait) {
        this.chairmanTrait = chairmanTrait;
    }

    public String getManagerTrait() {
        return managerTrait;
    }

    public void setManagerTrait(String managerTrait) {
        this.managerTrait = managerTrait;
    }

    public String getOpenAsk() {
        return openAsk;
    }

    public void setOpenAsk(String openAsk) {
        this.openAsk = openAsk;
    }

    public Long getAskLetter() {
        return askLetter;
    }

    public void setAskLetter(Long askLetter) {
        this.askLetter = askLetter;
    }

    public LocalDate getAskReplyBy() {
        return askReplyBy;
    }

    public void setAskReplyBy(LocalDate askReplyBy) {
        this.askReplyBy = askReplyBy;
    }

    public LocalDate getNextAskOn() {
        return nextAskOn;
    }

    public void setNextAskOn(LocalDate nextAskOn) {
        this.nextAskOn = nextAskOn;
    }

    public String getLastAsk() {
        return lastAsk;
    }

    public void setLastAsk(String lastAsk) {
        this.lastAsk = lastAsk;
    }

    public String getLastAnswer() {
        return lastAnswer;
    }

    public void setLastAnswer(String lastAnswer) {
        this.lastAnswer = lastAnswer;
    }
}
