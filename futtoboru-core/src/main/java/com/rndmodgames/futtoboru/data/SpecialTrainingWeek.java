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
    /** TRN-03a: the working men's lost wages made good (pence), paid with the cost; null in an older save. */
    private Integer wagesPence;
    /** TRN-03a: men who went on the spree during the week (null = none counted). */
    private Integer spree;
    /** TR-4b: the resort the booking names (null in an older save). */
    private String resort;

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

    public String getResort() {
        return resort;
    }

    public void setResort(String resort) {
        this.resort = resort;
    }

    public int getWagesPence() {
        return wagesPence != null ? wagesPence : 0;
    }

    public void setWagesPence(int wagesPence) {
        this.wagesPence = wagesPence;
    }

    /** @return what the week came to in all: the stay and the wages made good */
    public int getTotalPence() {
        return getCostPence() + getWagesPence();
    }

    public int getSpree() {
        return spree != null ? spree : 0;
    }

    public void addSpree() {
        spree = getSpree() + 1;
    }
}
