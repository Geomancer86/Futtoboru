package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * WHY-01a: one thing that moved a committee in a weekly judgement (a result, the place against the target, a big gate,
 * the debt), kept on its {@link ClubCommittee} (the last few, newest first; optional in saves). The cause is a
 * bundle-key suffix ({@code committee_mover_<cause>}).
 */
public class CommitteeMover implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String WIN = "win";
    public static final String DEFEAT = "defeat";
    public static final String HEAVY_DEFEAT = "heavy_defeat";
    public static final String PLACE_BELOW = "place_below";
    public static final String PLACE_ON = "place_on";
    public static final String BIG_GATE = "big_gate";
    public static final String DEBT = "debt";
    public static final String BROKEN_PROMISE = "broken_promise";

    /** The weekly judgement it counted in. */
    private LocalDateTime week;
    private String cause;
    /** True: it raised the confidence; false: it lowered it. */
    private Boolean up;
    /** Its weight in that judgement (before the committee's temper). */
    private Integer weight;
    /** The match, for a result (null otherwise). */
    private Long matchId;

    public CommitteeMover() {
    }

    public CommitteeMover(LocalDateTime week, String cause, boolean up, int weight, Long matchId) {
        this.week = week;
        this.cause = cause;
        this.up = up;
        this.weight = weight;
        this.matchId = matchId;
    }

    public LocalDateTime getWeek() {
        return week;
    }

    public void setWeek(LocalDateTime week) {
        this.week = week;
    }

    public String getCause() {
        return cause;
    }

    public void setCause(String cause) {
        this.cause = cause;
    }

    public boolean isUp() {
        return up != null && up;
    }

    public void setUp(Boolean up) {
        this.up = up;
    }

    public int getWeight() {
        return weight != null ? weight : 0;
    }

    public void setWeight(Integer weight) {
        this.weight = weight;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }
}
