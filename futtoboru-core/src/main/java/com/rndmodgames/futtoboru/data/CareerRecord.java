package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AN-02: the secretary's career record, kept on the {@link com.rndmodgames.futtoboru.system.SaveGame} (optional in
 * saves: null reads as an empty career). The player's only: an AI secretary has none to show.
 */
public class CareerRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer seasons;
    private Integer cups;
    private Integer menSigned;
    /** The clubs that dismissed him (each named once, in the order it happened). */
    private List<Long> dismissedBy = new ArrayList<>();

    public CareerRecord() {
    }

    public int getSeasons() {
        return seasons != null ? seasons : 0;
    }

    public void setSeasons(Integer seasons) {
        this.seasons = seasons;
    }

    public int getCups() {
        return cups != null ? cups : 0;
    }

    public void setCups(Integer cups) {
        this.cups = cups;
    }

    public int getMenSigned() {
        return menSigned != null ? menSigned : 0;
    }

    public void setMenSigned(Integer menSigned) {
        this.menSigned = menSigned;
    }

    public List<Long> getDismissedBy() {
        if (dismissedBy == null) {
            dismissedBy = new ArrayList<>();
        }
        return dismissedBy;
    }

    public void setDismissedBy(List<Long> dismissedBy) {
        this.dismissedBy = dismissedBy;
    }
}
