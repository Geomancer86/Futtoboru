package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * RET-02e: how the player's club's retained list was settled at the 1 May rollover, for the settled summary
 * (docs/design/RETAINED_LIST.md 3.3): who was re-engaged and on what, who left and why. One line per man, written by
 * {@code ContractManager.settledLine} (the same sentence as the close-season letter). Kept until the next rollover;
 * saved in {@code SaveGame.retainedSettlement} (optional, saveVersion 3).
 */
public class RetainedSettlement implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long club;
    /** the season the engagements begin (1889 = 1889-90) */
    private int season;
    private List<String> stayed = new ArrayList<>();
    private List<String> left = new ArrayList<>();
    /** before the rollover only (a vote still to come): the men whose fate the committee settles then */
    private List<String> pending = new ArrayList<>();

    public RetainedSettlement() {
    }

    public RetainedSettlement(Long club, int season) {
        this.club = club;
        this.season = season;
    }

    public Long getClub() {
        return club;
    }

    public void setClub(Long club) {
        this.club = club;
    }

    public int getSeason() {
        return season;
    }

    public void setSeason(int season) {
        this.season = season;
    }

    public List<String> getStayed() {
        if (stayed == null) {
            stayed = new ArrayList<>();
        }
        return stayed;
    }

    public List<String> getLeft() {
        if (left == null) {
            left = new ArrayList<>();
        }
        return left;
    }

    public List<String> getPending() {
        if (pending == null) {
            pending = new ArrayList<>();
        }
        return pending;
    }
}
