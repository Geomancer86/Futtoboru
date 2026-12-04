package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * RES-03b: one played match of a reserve competition edition, kept in the save ({@code SaveGame.getReserveFixtures()}).
 * The sides are the participant keys of the edition ({@code everton:reserves}, {@code brierfield}); the date is
 * ISO text. Plain state, optional in saves.
 */
public class ReserveFixtureResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private String editionId;
    private String date;
    private String home;
    private String away;
    private int homeGoals;
    private int awayGoals;

    public ReserveFixtureResult() {
    }

    public ReserveFixtureResult(String editionId, String date, String home, String away, int homeGoals,
            int awayGoals) {
        this.editionId = editionId;
        this.date = date;
        this.home = home;
        this.away = away;
        this.homeGoals = homeGoals;
        this.awayGoals = awayGoals;
    }

    public String getEditionId() {
        return editionId;
    }

    public String getDate() {
        return date;
    }

    public String getHome() {
        return home;
    }

    public String getAway() {
        return away;
    }

    public int getHomeGoals() {
        return homeGoals;
    }

    public int getAwayGoals() {
        return awayGoals;
    }
}
