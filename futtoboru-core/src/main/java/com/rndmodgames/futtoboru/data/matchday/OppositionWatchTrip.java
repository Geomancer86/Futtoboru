package com.rndmodgames.futtoboru.data.matchday;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * OPP-WATCH (MATCH_DAY.md 1.4): a man a club sent to watch its next opponent play a match before theirs. The fare is
 * booked when he is sent; once that match is played his ninety minutes on their eleven count as seen
 * ({@code engine.matchday.OppositionWatch}), and what he made of them is kept here for the opposition card. Saved in
 * {@code SaveGame.oppositionWatches} (optional; an older save reads none).
 */
public class OppositionWatchTrip implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the club that sent him */
    private Long club;
    /** the club he watches (our next opponent) */
    private Long opponent;
    /** our match against them */
    private Long forMatch;
    /** their match he goes to see */
    private Long watchedMatch;
    /** the watcher's exposure key ({@code engine.recruitment.Observers}), role and name as written on the card */
    private String observer;
    private String role;
    private String name;
    private LocalDateTime sent;
    private Integer farePence;
    private Boolean done;
    /** true when he saw the match (false when done: it was not played in time) */
    private Boolean seen;
    /** what he made of them: the best and the weakest of their men by his eye, and how sure he is (a bundle key) */
    private Long bestId;
    private Long weakId;
    private String confidenceKey;

    public OppositionWatchTrip() {
    }

    public OppositionWatchTrip(Long club, Long opponent, Long forMatch, Long watchedMatch, String observer,
            String role, String name, LocalDateTime sent, int farePence) {
        this.club = club;
        this.opponent = opponent;
        this.forMatch = forMatch;
        this.watchedMatch = watchedMatch;
        this.observer = observer;
        this.role = role;
        this.name = name;
        this.sent = sent;
        this.farePence = farePence;
    }

    public Long getClub() {
        return club;
    }

    public Long getOpponent() {
        return opponent;
    }

    public Long getForMatch() {
        return forMatch;
    }

    public Long getWatchedMatch() {
        return watchedMatch;
    }

    public String getObserver() {
        return observer;
    }

    public String getRole() {
        return role;
    }

    public String getName() {
        return name;
    }

    public LocalDateTime getSent() {
        return sent;
    }

    public int getFarePence() {
        return farePence != null ? farePence : 0;
    }

    public boolean isDone() {
        return Boolean.TRUE.equals(done);
    }

    public void setDone(boolean done) {
        this.done = done;
    }

    public boolean isSeen() {
        return Boolean.TRUE.equals(seen);
    }

    public void setSeen(boolean seen) {
        this.seen = seen;
    }

    public Long getBestId() {
        return bestId;
    }

    public void setBestId(Long bestId) {
        this.bestId = bestId;
    }

    public Long getWeakId() {
        return weakId;
    }

    public void setWeakId(Long weakId) {
        this.weakId = weakId;
    }

    public String getConfidenceKey() {
        return confidenceKey;
    }

    public void setConfidenceKey(String confidenceKey) {
        this.confidenceKey = confidenceKey;
    }
}
