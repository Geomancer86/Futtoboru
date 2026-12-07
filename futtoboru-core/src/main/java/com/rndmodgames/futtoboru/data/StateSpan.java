package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * W65-15 (WORLD_1965 Q2): one spell of a club's {@code stateHistory}: the state (a countries.json id) the club played
 * for between {@code from} and {@code until} (yyyy[-mm[-dd]], either open). Used only when the successor rule is
 * ambiguous, as for a German club in East Germany.
 */
public class StateSpan implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String from;
    private final String until;
    private final String country;

    public StateSpan(String from, String until, String country) {
        this.from = from;
        this.until = until;
        this.country = country;
    }

    public String getFrom() {
        return from;
    }

    public String getUntil() {
        return until;
    }

    public String getCountry() {
        return country;
    }

    /** @return true when the day (yyyy-mm-dd) falls in the spell (a partial {@code until} covers its year/month) */
    public boolean covers(String day) {
        return day == null || (from == null || from.compareTo(day) <= 0)
                && (until == null || day.compareTo(until) <= 0 || day.startsWith(until));
    }
}
