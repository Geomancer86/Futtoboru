package com.rndmodgames.futtoboru.data.jobs;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * JOB-02: an AI club's secretary who left his club for another club's vacant post, as it happened. The paper prints
 * the week's moves and the weekly chain limit counts them ({@code engine/jobs/SecretaryMoves}). Saved in
 * {@code SaveGame.secretaryMoves} (optional; older saves have none).
 */
public class SecretaryMove implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDateTime date;
    private Long person;
    private Long fromClub;
    private Long toClub;
    /** CAREER-03: the club approached him (he did not apply) */
    private boolean approached;
    /** SUCC-10: set when this is an AI club naming its new top-post man: the id of the man he follows (not a move) */
    private Long succeeded;

    /** SUCC-15: the bundle key of how he is related to the man he follows (son, daughter, nephew); null for no kin */
    private String heirOf;

    public String getHeirOf() {
        return heirOf;
    }

    public void setHeirOf(String heirOf) {
        this.heirOf = heirOf;
    }

    public Long getSucceeded() {
        return succeeded;
    }

    public void setSucceeded(Long succeeded) {
        this.succeeded = succeeded;
    }

    public boolean isApproached() {
        return approached;
    }

    public void setApproached(boolean approached) {
        this.approached = approached;
    }

    public SecretaryMove() {
    }

    public SecretaryMove(LocalDateTime date, Long person, Long fromClub, Long toClub) {
        this.date = date;
        this.person = person;
        this.fromClub = fromClub;
        this.toClub = toClub;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    public Long getPerson() {
        return person;
    }

    public void setPerson(Long person) {
        this.person = person;
    }

    public Long getFromClub() {
        return fromClub;
    }

    public void setFromClub(Long fromClub) {
        this.fromClub = fromClub;
    }

    public Long getToClub() {
        return toClub;
    }

    public void setToClub(Long toClub) {
        this.toClub = toClub;
    }

    @Override
    public String toString() {
        return "SecretaryMove[" + person + " " + fromClub + "->" + toClub + " " + date + "]";
    }
}
