package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * NAT-09 (D88): one man's record for one country: caps, goals, and the first and last cap (date {@code yyyy-mm-dd}
 * and the opponent's country id). Optional in saves (old saves load with none).
 */
public class CapRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private String country;
    private int caps;
    private int goals;
    private String firstDate;
    private String firstOpponent;
    private String lastDate;
    private String lastOpponent;

    /** For the save codec. */
    public CapRecord() {
    }

    public CapRecord(String country) {
        this.country = country;
    }

    public String getCountry() {
        return country;
    }

    public int getCaps() {
        return caps;
    }

    public int getGoals() {
        return goals;
    }

    public String getFirstDate() {
        return firstDate;
    }

    public String getFirstOpponent() {
        return firstOpponent;
    }

    public String getLastDate() {
        return lastDate;
    }

    public String getLastOpponent() {
        return lastOpponent;
    }

    /** One more cap on {@code date} against {@code opponent}. */
    public void cap(String date, String opponent) {
        caps++;
        if (firstDate == null) {
            firstDate = date;
            firstOpponent = opponent;
        }
        lastDate = date;
        lastOpponent = opponent;
    }

    public void goal() {
        goals++;
    }
}
