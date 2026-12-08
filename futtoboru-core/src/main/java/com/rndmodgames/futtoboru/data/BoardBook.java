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
