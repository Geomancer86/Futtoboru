package com.rndmodgames.futtoboru.data;

import java.util.Locale;

/**
 * G-02 (D19-3): how a man is hurt in a match. No substitutes existed in 1888, so a hurt man either plays on (knock),
 * stays on worth less (passenger) or leaves and his side plays short (carried off; he may come back on).
 */
public enum InjuryKind {

    KNOCK("knock"),
    PASSENGER("passenger"),
    CARRIED_OFF("carried-off"),
    /** FLU-01: not a match injury; the influenza waves of 1889-92 lay a man abed for some days (engine.injuries.Influenza). */
    INFLUENZA("influenza");

    private final String dataId;

    InjuryKind(String dataId) {
        this.dataId = dataId;
    }

    /** The {@code kind} in {@code injuries.json}. */
    public String dataId() {
        return dataId;
    }

    /** FLU-01: true for an illness (no match roll, no in-match effect, no {@code injuries.json} record). */
    public boolean isIllness() {
        return this == INFLUENZA;
    }

    /** Bundle key of the kind's name ({@code injury_kind_knock} ...). */
    public String labelKey() {
        return "injury_kind_" + name().toLowerCase(Locale.ROOT);
    }

    /** @return the kind with that data id, or null */
    public static InjuryKind fromDataId(String id) {
        for (InjuryKind k : values()) {
            if (k.dataId.equals(id)) {
                return k;
            }
        }
        return null;
    }
}
