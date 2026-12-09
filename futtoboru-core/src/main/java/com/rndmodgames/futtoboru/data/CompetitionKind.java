package com.rndmodgames.futtoboru.data;

/**
 * CONT-07 (CONTINENTAL_CUPS, D76 Q5): whether a competition (and each of its ties) is a country's own, or a
 * cross-border club competition such as the European Cup or the Copa Libertadores. Saved as its name in an optional
 * field ({@link Competition#getKind()}, {@link Match#getCompetitionKind()}): an older save has none and reads
 * {@link #DOMESTIC}, so the save version stays.
 */
public enum CompetitionKind {
    DOMESTIC,
    CONTINENTAL;

    /** The kind named {@code name}; null, blank or an unknown name read {@link #DOMESTIC} (older saves). */
    public static CompetitionKind of(String name) {
        if (name != null) {
            for (CompetitionKind k : values()) {
                if (k.name().equalsIgnoreCase(name.trim())) {
                    return k;
                }
            }
        }
        return DOMESTIC;
    }

    /** The saved form: null for {@link #DOMESTIC} (the default, so a domestic record writes nothing new). */
    public String saved() {
        return this == DOMESTIC ? null : name();
    }
}
