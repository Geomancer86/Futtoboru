package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * GATE-01: the admission a club chose for each kind of match it plays at home, in pence (one of the steps of
 * {@code economy.json}). A kind never chosen is null: the club then charges its standing's data price. Saved on
 * {@link Club#getAdmissionChoice()}; null on the club for older saves and for AI clubs this season.
 */
public class AdmissionChoice implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer league;
    private Integer cup;
    private Integer friendly;

    public AdmissionChoice() {
    }

    /** The chosen pence for {@code matchType} ({@link Match#LEAGUE_MATCH}, ...), or null when none was chosen. */
    public Integer get(Integer matchType) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            return league;
        }
        if (matchType != null && matchType == Match.CUP_MATCH) {
            return cup;
        }
        return friendly;
    }

    public void set(Integer matchType, Integer pence) {
        if (matchType != null && matchType == Match.LEAGUE_MATCH) {
            league = pence;
        } else if (matchType != null && matchType == Match.CUP_MATCH) {
            cup = pence;
        } else {
            friendly = pence;
        }
    }
}
