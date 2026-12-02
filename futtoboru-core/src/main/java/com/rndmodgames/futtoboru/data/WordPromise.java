package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * MOR-04: one promise of a place in the eleven, a line of the minute book. Saved with the game
 * ({@code SaveGame.promises}, optional: an older save has none). Every field may be null in a partial save.
 */
public class WordPromise implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String OPEN = "OPEN";
    public static final String KEPT = "KEPT";
    public static final String BROKEN = "BROKEN";
    /** The man left the club before it was settled. */
    public static final String VOID = "VOID";

    private Long id;
    private Long clubId;
    private Long playerId;
    private LocalDateTime givenOn;
    /** The number of matches the place is promised for. */
    private Integer matches;
    private String state;
    private LocalDateTime closedOn;

    public WordPromise() {
    }

    public boolean isOpen() {
        return state == null || OPEN.equals(state);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public LocalDateTime getGivenOn() {
        return givenOn;
    }

    public void setGivenOn(LocalDateTime givenOn) {
        this.givenOn = givenOn;
    }

    public int getMatches() {
        return matches == null ? 0 : matches;
    }

    public void setMatches(Integer matches) {
        this.matches = matches;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public LocalDateTime getClosedOn() {
        return closedOn;
    }

    public void setClosedOn(LocalDateTime closedOn) {
        this.closedOn = closedOn;
    }
}
