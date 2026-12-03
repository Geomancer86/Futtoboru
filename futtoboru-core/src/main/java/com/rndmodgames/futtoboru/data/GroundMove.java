package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GRD-03b: a move of ground that has been decided: by a new lease on the ground found, or by building a new one. The
 * works run for weeks (the old lease holds until the day), then the club plays at the new ground; its first weeks draw
 * a novelty crowd and the old supporters travel. Kept with the {@link GroundLease} (optional in saves). Placeholders (D30).
 */
public class GroundMove implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String LEASE = "lease";
    public static final String BUILD = "build";

    private String path;
    private LocalDateTime startedOn;
    private LocalDateTime readyOn;
    /** set on the day the club moved, null while the works run */
    private LocalDateTime movedOn;
    private int costPence;
    /** the rent at the new ground (a lease; zero when built) and its capacity */
    private BigDecimal newRent;
    private int newCapacity;
    /** the miles to the new ground, which loyal supporters must walk */
    private int miles;
    private String landlordName;

    public GroundMove() {
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public LocalDateTime getStartedOn() {
        return startedOn;
    }

    public void setStartedOn(LocalDateTime startedOn) {
        this.startedOn = startedOn;
    }

    public LocalDateTime getReadyOn() {
        return readyOn;
    }

    public void setReadyOn(LocalDateTime readyOn) {
        this.readyOn = readyOn;
    }

    public LocalDateTime getMovedOn() {
        return movedOn;
    }

    public void setMovedOn(LocalDateTime movedOn) {
        this.movedOn = movedOn;
    }

    public int getCostPence() {
        return costPence;
    }

    public void setCostPence(int costPence) {
        this.costPence = costPence;
    }

    public BigDecimal getNewRent() {
        return newRent != null ? newRent : BigDecimal.ZERO;
    }

    public void setNewRent(BigDecimal newRent) {
        this.newRent = newRent;
    }

    public int getNewCapacity() {
        return newCapacity;
    }

    public void setNewCapacity(int newCapacity) {
        this.newCapacity = newCapacity;
    }

    public int getMiles() {
        return miles;
    }

    public void setMiles(int miles) {
        this.miles = miles;
    }

    public String getLandlordName() {
        return landlordName;
    }

    public void setLandlordName(String landlordName) {
        this.landlordName = landlordName;
    }

    /** @return true while the works run (decided, not yet moved) */
    public boolean underWay() {
        return startedOn != null && movedOn == null;
    }
}
