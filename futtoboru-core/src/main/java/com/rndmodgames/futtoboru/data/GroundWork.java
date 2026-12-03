package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** GRD-01a: a ground work the committee carried and the club paid for, still to be built (kept with the committee). */
public class GroundWork implements Serializable {

    private static final long serialVersionUID = 1L;

    private String kind;
    private LocalDateTime startedOn;
    private LocalDateTime readyOn;
    private int costPence;
    private int places;

    public GroundWork() {
    }

    public GroundWork(String kind, LocalDateTime startedOn, LocalDateTime readyOn, int costPence, int places) {
        this.kind = kind;
        this.startedOn = startedOn;
        this.readyOn = readyOn;
        this.costPence = costPence;
        this.places = places;
    }

    public String getKind() {
        return kind;
    }

    public LocalDateTime getStartedOn() {
        return startedOn;
    }

    public LocalDateTime getReadyOn() {
        return readyOn;
    }

    public int getCostPence() {
        return costPence;
    }

    /** @return the places (people) the work adds to the ground's capacity */
    public int getPlaces() {
        return places;
    }
}
