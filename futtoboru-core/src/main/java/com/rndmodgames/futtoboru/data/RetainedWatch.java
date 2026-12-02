package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * RET-02g: a man the secretary let go against the retained-list advice, watched by his old committee until the next
 * list opens: if he does well at another club, the committee remembers it
 * ({@link CommitteeMover#RETAINED_LET_GO_DID_WELL}). Kept on {@link ClubCommittee} (optional in saves).
 */
public class RetainedWatch implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long playerId;
    private String name;
    /** Watched until this day (the next retained list's opening). */
    private LocalDateTime until;

    public RetainedWatch() {
    }

    public RetainedWatch(Long playerId, String name, LocalDateTime until) {
        this.playerId = playerId;
        this.name = name;
        this.until = until;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDateTime getUntil() {
        return until;
    }

    public void setUntil(LocalDateTime until) {
        this.until = until;
    }
}
