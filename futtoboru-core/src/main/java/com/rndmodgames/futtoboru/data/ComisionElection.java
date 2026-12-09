package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * MGR-12 (D73, MANAGER_CAREER §7): the last election of a club's <i>comision directiva</i>: the day, what the socios did
 * (kept the sitting list or voted in the opposition's), the sitting list's share of the vote, the presidente after it
 * and, when a new comision dismissed the club's top post, his name and the why line. Kept on the {@link ClubCommittee}
 * (optional in saves).
 */
public class ComisionElection implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String KEPT = "kept";
    public static final String NEW = "new";

    private LocalDateTime day;
    private String outcome;
    /** the sitting list's share of the socios' vote, 0..100 */
    private int share;
    /** the presidente after the vote */
    private String president;
    /** the man the new comision dismissed, null when it kept him (or nobody held the post) */
    private String dismissed;
    /** the bundle key of the why line */
    private String why;

    public ComisionElection() {
    }

    public ComisionElection(LocalDateTime day, String outcome, int share, String president) {
        this.day = day;
        this.outcome = outcome;
        this.share = share;
        this.president = president;
    }

    public boolean isNew() {
        return NEW.equals(outcome);
    }

    public LocalDateTime getDay() {
        return day;
    }

    public void setDay(LocalDateTime day) {
        this.day = day;
    }

    public String getOutcome() {
        return outcome;
    }

    public void setOutcome(String outcome) {
        this.outcome = outcome;
    }

    public int getShare() {
        return share;
    }

    public void setShare(int share) {
        this.share = share;
    }

    public String getPresident() {
        return president;
    }

    public void setPresident(String president) {
        this.president = president;
    }

    public String getDismissed() {
        return dismissed;
    }

    public void setDismissed(String dismissed) {
        this.dismissed = dismissed;
    }

    public String getWhy() {
        return why;
    }

    public void setWhy(String why) {
        this.why = why;
    }
}
