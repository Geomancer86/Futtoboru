package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * C2-12: one section of a cup's groups stage (the Scottish League Cup's sections): its clubs as drawn and its table,
 * kept on the {@link CompetitionEdition} for the cup screen and the qualifiers ({@code engine/cup/CupGroups}).
 */
public class CupSection implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 1, 2, ... in the draw's order. */
    private Integer number;
    private List<Long> clubIds = new ArrayList<>();
    /** The table, first to last (rows of every club, zeros before a match). */
    private List<LeagueStandingRow> rows = new ArrayList<>();
    /** Matches each pair plays (1 or 2). */
    private Integer legs;

    public CupSection() {
        // for the save serializer
    }

    /** How many of the section go through (the stage's {@code qualify}). */
    private Integer qualify;

    public CupSection(int number, List<Long> clubIds, int legs, int qualify) {
        this.number = number;
        this.clubIds = new ArrayList<>(clubIds);
        this.legs = legs;
        this.qualify = qualify;
    }

    public int getQualify() {
        return qualify != null ? qualify : 1;
    }

    public int getNumber() {
        return number != null ? number : 0;
    }

    public List<Long> getClubIds() {
        if (clubIds == null) {
            clubIds = new ArrayList<>();
        }
        return clubIds;
    }

    public List<LeagueStandingRow> getRows() {
        if (rows == null) {
            rows = new ArrayList<>();
        }
        return rows;
    }

    public void setRows(List<LeagueStandingRow> rows) {
        this.rows = rows;
    }

    public int getLegs() {
        return legs != null ? legs : 2;
    }

    /** RS-01: a league division's regional section: its data id and printed name (null for a cup's group). */
    private String dataId;
    private String name;

    public String getDataId() {
        return dataId;
    }

    public void setDataId(String dataId) {
        this.dataId = dataId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
