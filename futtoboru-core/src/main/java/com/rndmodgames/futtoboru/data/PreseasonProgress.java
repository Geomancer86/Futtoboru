package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * FS-01: what the guided pre-season (the first-day committee letter and the August items) has done for the player.
 * Optional in saves (an older save reads it as empty and sends nothing it has not recorded).
 */
public class PreseasonProgress implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The football year of the season the items are for; null until the first day. */
    private Integer year;
    /** The day the plan began (fixtures known). */
    private java.time.LocalDateTime began;
    /** The first-day letter was sent. */
    private boolean welcomed;
    /** FS-01b: the day-one welcome (who they are, ground, money) was sent. Absent in older saves. */
    private boolean introduced;
    /** Item ids already sent or skipped (an item never repeats). */
    private List<String> sent = new ArrayList<>();
    /** Item ids cleared (the action happened). */
    private List<String> cleared = new ArrayList<>();
    /** {@code GameScreenId} numbers the player opened since the game began. */
    private List<Integer> visited = new ArrayList<>();
    /** RET-02a: the team sheet itself was opened (optional in saves: false in an older one) */
    private boolean teamSheetOpened;

    public Integer getYear() {
        return year;
    }

    public void setYear(Integer year) {
        this.year = year;
    }

    public java.time.LocalDateTime getBegan() {
        return began;
    }

    public void setBegan(java.time.LocalDateTime began) {
        this.began = began;
    }

    public boolean isWelcomed() {
        return welcomed;
    }

    public void setWelcomed(boolean welcomed) {
        this.welcomed = welcomed;
    }

    public boolean isIntroduced() {
        return introduced;
    }

    public void setIntroduced(boolean introduced) {
        this.introduced = introduced;
    }

    public List<String> getSent() {
        if (sent == null) {
            sent = new ArrayList<>();
        }
        return sent;
    }

    public List<String> getCleared() {
        if (cleared == null) {
            cleared = new ArrayList<>();
        }
        return cleared;
    }

    public List<Integer> getVisited() {
        if (visited == null) {
            visited = new ArrayList<>();
        }
        return visited;
    }

    /** The player opened this screen. */
    public void visit(int screenId) {
        if (!getVisited().contains(screenId)) {
            getVisited().add(screenId);
        }
    }

    public boolean hasVisited(int screenId) {
        return getVisited().contains(screenId);
    }

    /** RET-02a: the player opened the club's own team sheet (the Squad's Team Sheet tab), not just the Squad */
    public boolean isTeamSheetOpened() {
        return teamSheetOpened;
    }

    public void setTeamSheetOpened(boolean teamSheetOpened) {
        this.teamSheetOpened = teamSheetOpened;
    }
}
