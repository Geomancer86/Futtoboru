package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

import com.rndmodgames.futtoboru.data.recruitment.Offer;

/**
 * SIGN-FOLLOW: where the player's Signing view stands on one man, kept in the save ({@code game.signingSteps}, save
 * v22): whether talks with his club began, a free man's drafted terms, and the last answer of the terms form. An older
 * save has none and its views open at the Target step. The bid itself and the agreed fee live in {@link BidTalk}.
 */
public class SigningStepState implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long buyer;
    private Long man;
    /** Begin was pressed on a man at another club: the view is at the club step */
    private boolean begun;
    /** a free man's drafted terms, or null */
    private Offer draft;
    /** the terms form's last result (Signings.SENT and the like), or null */
    private String result;

    public SigningStepState() {
    }

    public SigningStepState(Long buyer, Long man) {
        this.buyer = buyer;
        this.man = man;
    }

    /** @return true when nothing is kept (the entry can go) */
    public boolean isEmpty() {
        return !begun && draft == null && result == null;
    }

    public Long getBuyer() {
        return buyer;
    }

    public Long getMan() {
        return man;
    }

    public boolean isBegun() {
        return begun;
    }

    public void setBegun(boolean begun) {
        this.begun = begun;
    }

    public Offer getDraft() {
        return draft;
    }

    public void setDraft(Offer draft) {
        this.draft = draft;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }
}
