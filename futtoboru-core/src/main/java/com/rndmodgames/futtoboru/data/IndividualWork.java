package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * TR-IND: one man's individual work for a while (extra sprints, extra ball practice, a walking cure, off the roads,
 * rest, goalkeeping practice): the kind id ({@code engine/training/IndividualTraining}), the day it began and the day
 * it ends (null: until the secretary stops it). Kept on {@link ClubTraining} (optional: an older save has none).
 */
public class IndividualWork implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long player;
    private String kind;
    private LocalDateTime start;
    private LocalDateTime until;
    /** DEPTH-INDIV: the sum of the kind's attributes when the work began, at the last weekly look, weeks without a
     * step since (all optional: older saves have none) */
    private Float base;
    private Float last;
    private Integer still;

    public IndividualWork() {
    }

    public IndividualWork(Long player, String kind, LocalDateTime start, LocalDateTime until) {
        this.player = player;
        this.kind = kind;
        this.start = start;
        this.until = until;
    }

    public Long getPlayer() {
        return player;
    }

    public String getKind() {
        return kind;
    }

    public LocalDateTime getStart() {
        return start;
    }

    /** @return the first day without the work, or null (until stopped) */
    public LocalDateTime getUntil() {
        return until;
    }

    /** @return true when the work runs on {@code day} (from its first day, before its end) */
    public boolean runsOn(java.time.LocalDate day) {
        return day != null && (start == null || !day.isBefore(start.toLocalDate()))
                && (until == null || day.isBefore(until.toLocalDate()));
    }

    public Float getBase() {
        return base;
    }

    public void setBase(Float base) {
        this.base = base;
    }

    public Float getLast() {
        return last;
    }

    public void setLast(Float last) {
        this.last = last;
    }

    public int getStill() {
        return still != null ? still : 0;
    }

    public void setStill(int still) {
        this.still = still;
    }
}
