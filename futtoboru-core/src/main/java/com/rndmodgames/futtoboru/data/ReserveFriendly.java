package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * XI2-FR (D28 A): one second-eleven friendly a club arranged, kept on the club ({@link Club#getReserveFriendlies()}).
 * The other club holds the mirror entry (ground reversed); against a local side only this club holds one. Plain state,
 * optional in saves.
 */
public class ReserveFriendly implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String ARRANGED = "ARRANGED";
    public static final String PLAYED = "PLAYED";
    public static final String CALLED_OFF = "CALLED_OFF";

    private LocalDateTime date;
    /** the other club, or null against a local side (then {@link #opponentName} is set) */
    private Long opponentId;
    private String opponentName;
    /** true when this club is the host */
    private boolean home;
    private String state = ARRANGED;
    /** the bundle key of why it was called off, or null */
    private String reason;

    public ReserveFriendly() {
    }

    public ReserveFriendly(LocalDateTime date, Long opponentId, String opponentName, boolean home) {
        this.date = date;
        this.opponentId = opponentId;
        this.opponentName = opponentName;
        this.home = home;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public Long getOpponentId() {
        return opponentId;
    }

    public String getOpponentName() {
        return opponentName;
    }

    public boolean isHome() {
        return home;
    }

    public String getState() {
        return state != null ? state : ARRANGED;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public boolean isOpen() {
        return ARRANGED.equals(getState());
    }
}
