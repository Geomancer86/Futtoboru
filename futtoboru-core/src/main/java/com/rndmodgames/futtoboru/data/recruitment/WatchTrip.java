package com.rndmodgames.futtoboru.data.recruitment;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SCT-01: a man a club sent to watch a candidate play. The fare is booked when he is sent; on the Monday he is due
 * back his ninety minutes are added to the club's knowledge of the man and, for the player's club, his report
 * arrives by letter. Saved in {@code SaveGame.watchTrips} (optional, saveVersion 3).
 */
public class WatchTrip implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long club;
    private Long player;
    /** the watcher's exposure key ({@code engine.recruitment.Observers}) */
    private String observer;
    /** his role and name as written on the letter */
    private String role;
    private String name;
    private LocalDateTime sent;
    private LocalDateTime due;
    private Integer farePence;
    private Boolean done;

    public WatchTrip() {
    }

    public WatchTrip(Long club, Long player, String observer, String role, String name, LocalDateTime sent,
            LocalDateTime due, int farePence) {
        this.club = club;
        this.player = player;
        this.observer = observer;
        this.role = role;
        this.name = name;
        this.sent = sent;
        this.due = due;
        this.farePence = farePence;
    }

    public Long getClub() {
        return club;
    }

    public Long getPlayer() {
        return player;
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

    public LocalDateTime getDue() {
        return due;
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
}
