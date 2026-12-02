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
}
