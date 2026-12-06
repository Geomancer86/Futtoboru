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

    @Override
    public String toString() {
        return (personId == null ? "" : personId + " ") + firstName + " " + lastName + " " + born + " " + position
                + " " + r + (generated ? " generated" : "");
    }
}
