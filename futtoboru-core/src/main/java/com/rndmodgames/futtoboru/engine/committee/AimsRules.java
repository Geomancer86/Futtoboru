package com.rndmodgames.futtoboru.engine.committee;

import com.rndmodgames.futtoboru.engine.career.DatedRules;

/**
 * ENGREV-21b (D80, D30): the board's aims from {@code gamedata/core/committee/aims.json}, dated and per country (a row
 * with a country wins over the general one; the latest {@code from} wins). Player and AI boards read the same rows.
 */
public final class AimsRules {

    private static final DatedRules TABLE = DatedRules.load("gamedata/core/committee/aims.json");

    private AimsRules() {
    }

    /** @return the cup ties a club of this standing ("leading", "middling", "small") is asked to win (0: none) */
    public static int cupTies(String standing, String country, int year) {
        return (int) TABLE.value("cup-ties", standing != null ? standing : "small", country, year, 0);
    }
}
