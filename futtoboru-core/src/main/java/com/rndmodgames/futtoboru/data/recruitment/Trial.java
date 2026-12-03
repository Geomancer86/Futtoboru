package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SCT-02: a man asked to play a trial in a club's practice (friendly) match. He plays as an amateur trialist (no
 * registration is needed for a friendly); when the match is recorded the judges present have seen ninety minutes and
 * he has a mark. Saved in {@code SaveGame.trials} (optional, saveVersion 3).
 */
public class Trial implements Serializable {

    public static final String OFFERED = "OFFERED";
    public static final String PLAYED = "PLAYED";
    public static final String LAPSED = "LAPSED";

    private static final long serialVersionUID = 1L;

    private Long club;
    private Long player;
    private Long matchId;
    private LocalDateTime matchDate;
    private LocalDateTime offered;
    private String status;
    /** his mark in tenths (1.0 to 10.0 as 10..100) once he has played */
    private Integer markTenths;
    /** RES-01b: the side he met when he played for the reserves instead of the friendly (null: the friendly) */
    private String reserveSide;
    /** RES-01b: the attribute the trainer liked (a {@code Perception.Attr} id), or null */
    private String reserveAttr;

    public Trial() {
    }

    public Trial(Long club, Long player, Long matchId, LocalDateTime matchDate, LocalDateTime offered) {
        this.club = club;
        this.player = player;
        this.matchId = matchId;
        this.matchDate = matchDate;
        this.offered = offered;
        this.status = OFFERED;
    }

    public Long getClub() {
        return club;
    }

    public Long getPlayer() {
        return player;
    }

    public Long getMatchId() {
        return matchId;
    }

    public LocalDateTime getMatchDate() {
        return matchDate;
    }

    public LocalDateTime getOffered() {
        return offered;
    }

    public String getStatus() {
        return status != null ? status : OFFERED;
    }

    public boolean isOpen() {
        return OFFERED.equals(getStatus());
    }

    public boolean isPlayed() {
        return PLAYED.equals(getStatus());
    }

    /** @return the mark in tenths, 0 when he has not played */
    public int getMarkTenths() {
        return markTenths != null ? markTenths : 0;
    }

    public void play(int markTenths) {
        this.status = PLAYED;
        this.markTenths = markTenths;
    }

    public void lapse() {
        this.status = LAPSED;
    }

    /** RES-01b: he played for the second eleven v {@code side}; the trial is done */
    public void playInReserves(int markTenths, String side, String attr) {
        play(markTenths);
        this.reserveSide = side;
        this.reserveAttr = attr;
    }

    /** @return the side he met in the second eleven, or null when he played (or will play) in the friendly */
    public String getReserveSide() {
        return reserveSide;
    }

    public String getReserveAttr() {
        return reserveAttr;
    }
}
