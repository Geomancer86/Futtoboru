package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * G-09: a special training week away before a cup tie (a {@code training/weeks.json} kind, e.g. a country inn or the
 * seaside). Its cost is booked once, on {@link #getBookedOn()}; the men train away from {@link #getStart()} to
 * {@link #getEnd()} (by date, both included).
 */
public class SpecialTrainingWeek implements Serializable {

    private static final long serialVersionUID = 1L;

    /** {@code training/weeks.json} data id. */
    private String week;
    /** The cup tie it prepares for. */
    private Long matchId;
    private LocalDateTime bookedOn;
    private LocalDateTime start;
    private LocalDateTime end;
    private Integer costPence;

    public SpecialTrainingWeek() {
    }

    public SpecialTrainingWeek(String week, Long matchId, LocalDateTime bookedOn, LocalDateTime start,
            LocalDateTime end, int costPence) {
        this.week = week;
        this.matchId = matchId;
        this.bookedOn = bookedOn;
        this.start = start;
        this.end = end;
        this.costPence = costPence;
    }

    public String getWeek() {
        return week;
    }

    public Long getMatchId() {
        return matchId;
    }

    public LocalDateTime getBookedOn() {
        return bookedOn;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public int getCostPence() {
        return costPence != null ? costPence : 0;
    }

    /** @return true on the days of the week away (by date) */
    public boolean covers(java.time.LocalDate day) {
        return start != null && end != null && !day.isBefore(start.toLocalDate()) && !day.isAfter(end.toLocalDate());
    }
}
