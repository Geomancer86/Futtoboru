package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * LD-11 (D73, LEAGUE_DETAIL section 3.4): one change of a league's detail in a running game, a row of the save's
 * {@code detailLedger}. Asked for on {@link #getRequested()}, it waits until the league's next season
 * ({@link #getSeason()}, its start year) and is applied on that league's rollover ({@link #getApplied()}; null while
 * pending). Optional on the save (no version bump).
 */
public class DetailChange implements Serializable {

    private static final long serialVersionUID = 1L;

    /** who asked for it: the player on the World tab, or the game itself (a job or a signing, Q8) */
    public static final String BY_PLAYER = "player";
    public static final String BY_AUTO = "auto";

    /** the league's data id and its shown name when asked */
    private String league;
    private String name;
    /** the Detail ids ({@code scores}, {@code squads} ...) before and after */
    private String from;
    private String to;
    /** the start year of the season it applies from, and that season's label ("1894", "1890-91") */
    private int season;
    private String seasonLabel;
    private LocalDate requested;
    /** the day it was applied; null while pending */
    private LocalDate applied;
    private String by;

    public DetailChange() {
    }

    public DetailChange(String league, String name, String from, String to, int season, String seasonLabel,
            LocalDate requested, String by) {
        this.league = league;
        this.name = name;
        this.from = from;
        this.to = to;
        this.season = season;
        this.seasonLabel = seasonLabel;
        this.requested = requested;
        this.by = by;
    }

    public String getLeague() {
        return league;
    }

    public String getName() {
        return name;
    }

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public int getSeason() {
        return season;
    }

    public String getSeasonLabel() {
        return seasonLabel;
    }

    public LocalDate getRequested() {
        return requested;
    }

    public LocalDate getApplied() {
        return applied;
    }

    public void setApplied(LocalDate applied) {
        this.applied = applied;
    }

    public String getBy() {
        return by;
    }

    /** @return true while the change waits for its league's rollover */
    public boolean isPending() {
        return applied == null;
    }

    @Override
    public String toString() {
        return league + " " + from + "->" + to + " from " + season + " asked " + requested + " applied " + applied
                + " by " + by;
    }
}
