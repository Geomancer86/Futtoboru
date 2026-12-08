package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * SUCC-08 (D83): the standing of the top-post man at one club: a {@link FanStanding} (points and tier, like G-10's
 * players) and the record it was built from (derby results, honours and years in post), kept for the why line.
 * Moved only by {@code engine.career.ManagerStanding}. Saved inside his {@link Person}; optional.
 */
public class ManagerFans implements Serializable {

    private static final long serialVersionUID = 1L;

    private FanStanding standing;
    private Integer derbyWins;
    private Integer derbyLosses;
    private Integer honours;
    private Integer years;
    /** the year he took the post at this club: his years in it are counted live from here */
    private Integer sinceYear;

    public FanStanding getStanding() {
        if (standing == null) {
            standing = new FanStanding();
        }
        return standing;
    }

    public int getDerbyWins() {
        return derbyWins != null ? derbyWins : 0;
    }

    public void setDerbyWins(int v) {
        derbyWins = v;
    }

    public int getDerbyLosses() {
        return derbyLosses != null ? derbyLosses : 0;
    }

    public void setDerbyLosses(int v) {
        derbyLosses = v;
    }

    public int getHonours() {
        return honours != null ? honours : 0;
    }

    public void setHonours(int v) {
        honours = v;
    }

    public Integer getSinceYear() {
        return sinceYear;
    }

    public void setSinceYear(Integer v) {
        sinceYear = v;
    }

    public int getYears() {
        return years != null ? years : 0;
    }

    public void setYears(int v) {
        years = v;
    }
}
