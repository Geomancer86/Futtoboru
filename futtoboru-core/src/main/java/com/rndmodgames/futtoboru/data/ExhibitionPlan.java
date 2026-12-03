package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * E-05 (MATCH_ERA_ATMOSPHERE.md 3.6): the lamp plan of an exhibition night, fixed by the game layer when the offer is
 * accepted and kept on {@link Match#getExhibition()}. The viewer reads and stages it, never decides it (D17). Only a
 * {@link Failure#TOTAL} failure reaches the match, as {@link #abandonAtMinute()}.
 */
public class ExhibitionPlan implements Serializable {

    private static final long serialVersionUID = 1L;

    /** What goes wrong with the lamps. */
    public enum Failure {
        NONE, FLICKER, PARTIAL, TOTAL
    }

    private String kindId;
    private int lampCount;
    private int hireShillings;
    private int depositPaidShillings;
    private Failure failure = Failure.NONE;
    private int failureMinute;
    private int failureLamps;

    public ExhibitionPlan() {
    }

    public ExhibitionPlan(String kindId, int lampCount, int hireShillings) {
        this.kindId = kindId;
        this.lampCount = lampCount;
        this.hireShillings = hireShillings;
    }

    public String getKindId() {
        return kindId;
    }

    public int getLampCount() {
        return lampCount;
    }

    public int getHireShillings() {
        return hireShillings;
    }

    public int getDepositPaidShillings() {
        return depositPaidShillings;
    }

    public void setDepositPaidShillings(int depositPaidShillings) {
        this.depositPaidShillings = depositPaidShillings;
    }

    public Failure getFailure() {
        return failure == null ? Failure.NONE : failure;
    }

    /** Minute (8..82) the failure starts; 0 for {@link Failure#NONE}. */
    public int getFailureMinute() {
        return failureMinute;
    }

    /** Bitmask of the lamps that go dark for {@link Failure#PARTIAL}. */
    public int getFailureLamps() {
        return failureLamps;
    }

    public void setFailure(Failure failure, int failureMinute, int failureLamps) {
        this.failure = failure == null ? Failure.NONE : failure;
        this.failureMinute = failureMinute;
        this.failureLamps = failureLamps;
    }

    /** The one match input (3.6): the minute the referee abandons, 0 = none (only a TOTAL failure sets it). */
    public int abandonAtMinute() {
        return getFailure() == Failure.TOTAL ? failureMinute : 0;
    }
}
