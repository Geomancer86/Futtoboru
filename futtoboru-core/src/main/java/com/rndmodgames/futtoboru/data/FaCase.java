package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * DIS-02: one complaint to the Football Association after a League or Cup match, its commission hearing weeks later and
 * the suspension it hands down by letter. Saved with the game ({@code SaveGame.faCases}, optional: an older save has
 * none). Every field may be null in an old or partial save.
 */
public class FaCase implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long matchId;
    /** The club of the man complained of. */
    private Long clubId;
    private Long otherClubId;
    private Long playerId;
    /** Offence kind: {@code violent}, {@code abusive} or {@code rough}. */
    private String kind;
    /** The day of the match. */
    private LocalDateTime offenceDate;
    /** The day the commission sits. */
    private LocalDateTime hearingDate;
    /** The suspension in matches (about one a week) and the last day it runs. */
    private Integer matches;
    private LocalDateTime banUntil;
    /** True once the commission has given its finding and the ban runs. */
    private Boolean heard;

    public FaCase() {
    }

    public boolean isHeard() {
        return Boolean.TRUE.equals(heard);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public Long getOtherClubId() {
        return otherClubId;
    }

    public void setOtherClubId(Long otherClubId) {
        this.otherClubId = otherClubId;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public LocalDateTime getOffenceDate() {
        return offenceDate;
    }

    public void setOffenceDate(LocalDateTime offenceDate) {
        this.offenceDate = offenceDate;
    }

    public LocalDateTime getHearingDate() {
        return hearingDate;
    }

    public void setHearingDate(LocalDateTime hearingDate) {
        this.hearingDate = hearingDate;
    }

    public Integer getMatches() {
        return matches;
    }

    public void setMatches(Integer matches) {
        this.matches = matches;
    }

    public LocalDateTime getBanUntil() {
        return banUntil;
    }

    public void setBanUntil(LocalDateTime banUntil) {
        this.banUntil = banUntil;
    }

    public Boolean getHeard() {
        return heard;
    }

    public void setHeard(Boolean heard) {
        this.heard = heard;
    }
}
