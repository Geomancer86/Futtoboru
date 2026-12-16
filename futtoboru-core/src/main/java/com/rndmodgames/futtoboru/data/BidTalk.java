package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SIGN-FIX-04: the player's talks with another club over one man, kept in the save ({@code game.bidTalks}, save v21):
 * the figure in the form, the seller's counter, its last answer, walking away, and, once a fee is agreed, the personal
 * terms still to put to the man (the round, what he asked, the day the agreement lapses). An older save has none.
 */
public class BidTalk implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long buyer;
    private Long man;
    /** the fee in the form (engine pence), or null before the form opens */
    private Integer offer;
    /** the figure the seller named once: the least it takes (engine pence) */
    private Integer counter;
    /** the seller's last answer in words */
    private String answer;
    private boolean walked;
    /** the agreed fee (engine pence) while the personal terms wait, or once settled; null before */
    private Integer fee;
    /** the terms are agreed and he has moved (or waits for registration) */
    private boolean done;
    /** the last day to put terms to him; the agreement lapses after it */
    private LocalDateTime termsDue;
    /** the terms round (0 before the first put to him) */
    private int round;
    /** the weekly wage he named when he asked for more (engine pence), or null */
    private Integer askedPence;
    /** the weekly wage in the terms form (engine pence), or null for the fair default */
    private Integer wagePence;
    /** his last answer to terms, in words */
    private String termsAnswer;
    /** FIX-COUNCIL-REFUND: the signing-on present paid when he agreed (engine pence), back if the Council refuses; or null */
    private Integer signingOnPaid;

    public BidTalk() {
    }

    public BidTalk(Long buyer, Long man) {
        this.buyer = buyer;
        this.man = man;
    }

    /** @return true while a fee is agreed and the terms with the man are not */
    public boolean awaitsTerms() {
        return fee != null && !done;
    }

    public Long getBuyer() {
        return buyer;
    }

    public Long getMan() {
        return man;
    }

    public Integer getOffer() {
        return offer;
    }

    public void setOffer(Integer offer) {
        this.offer = offer;
    }

    public Integer getCounter() {
        return counter;
    }

    public void setCounter(Integer counter) {
        this.counter = counter;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public boolean isWalked() {
        return walked;
    }

    public void setWalked(boolean walked) {
        this.walked = walked;
    }

    public Integer getFee() {
        return fee;
    }

    public void setFee(Integer fee) {
        this.fee = fee;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public LocalDateTime getTermsDue() {
        return termsDue;
    }

    public void setTermsDue(LocalDateTime termsDue) {
        this.termsDue = termsDue;
    }

    public int getRound() {
        return round;
    }

    public void setRound(int round) {
        this.round = round;
    }

    public Integer getAskedPence() {
        return askedPence;
    }

    public void setAskedPence(Integer askedPence) {
        this.askedPence = askedPence;
    }

    public Integer getWagePence() {
        return wagePence;
    }

    public void setWagePence(Integer wagePence) {
        this.wagePence = wagePence;
    }

    public Integer getSigningOnPaid() {
        return signingOnPaid;
    }

    public void setSigningOnPaid(Integer signingOnPaid) {
        this.signingOnPaid = signingOnPaid;
    }

    public String getTermsAnswer() {
        return termsAnswer;
    }

    public void setTermsAnswer(String termsAnswer) {
        this.termsAnswer = termsAnswer;
    }
}
