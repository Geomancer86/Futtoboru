package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * W65-10 (WORLD_1965 §5.2 "L1 AI club"): one man of an AI-only club's squad. A sourced star keeps his data id
 * ({@code personId}, people.json); a generated man has none and is {@code generated} (D65, labelled placeholder).
 * Plain saved state of {@link AiSquad}.
 */
public class AiSquadMan implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the data id of a sourced man, null for a generated one */
    private String personId;
    private String firstName;
    private String lastName;
    /** ISO date ({@code 1940-05-02}) or a bare year when only that is known */
    private String born;
    private Position position;
    /** rating percentile 0-1 (the RAT-E4 scale of {@code RatingProfile}) */
    private double r;
    private boolean generated;
    /**
     * LD-08/LD-09: the runtime id of his live person record while his club runs at Quick/Full, or while he stays live
     * on a downgrade (tied to the player); null at Squads. Optional.
     */
    private Long liveId;
    /** RG-6 (REGENS.md §4.6): the profile id a generated regen takes after, null for any other man. Optional. */
    private String regenOf;
    /** RG-6: a regen's hidden ceiling (0-1 R scale), carried to his live record; null for any other man. Optional. */
    private Double ceiling;

    public AiSquadMan() {
    }

    public AiSquadMan(String personId, String firstName, String lastName, String born, Position position, double r,
            boolean generated) {
        this.personId = personId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.born = born;
        this.position = position;
        this.r = r;
        this.generated = generated;
    }

    public String getPersonId() {
        return personId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getBorn() {
        return born;
    }

    public Position getPosition() {
        return position;
    }

    public double getR() {
        return r;
    }

    public void setR(double r) {
        this.r = r;
    }

    public boolean isGenerated() {
        return generated;
    }

    public Long getLiveId() {
        return liveId;
    }

    public void setLiveId(Long liveId) {
        this.liveId = liveId;
    }

    public String getRegenOf() {
        return regenOf;
    }

    public void setRegenOf(String regenOf) {
        this.regenOf = regenOf;
    }

    public Double getCeiling() {
        return ceiling;
    }

    public void setCeiling(Double ceiling) {
        this.ceiling = ceiling;
    }

    @Override
    public String toString() {
        return (personId == null ? "" : personId + " ") + firstName + " " + lastName + " " + born + " " + position
                + " " + r + (generated ? " generated" : "") + (liveId == null ? "" : " live " + liveId);
    }
}
