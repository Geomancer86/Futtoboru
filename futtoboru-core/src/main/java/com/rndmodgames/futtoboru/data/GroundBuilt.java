package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * GRD-VIS: a ground work that was built, kept with the ground ({@link Stadium#getBuilt()}) so the viewer and the club
 * page can show it: the kind ({@code GroundWorks.STAND} and friends), the side it went up on (a name of the viewer's
 * side: FAR, NEAR, LEFT, RIGHT; null when no side applies), the year it opened and the places it added (optional in saves).
 */
public class GroundBuilt implements Serializable {

    private static final long serialVersionUID = 1L;

    private String kind;
    private String side;
    private int year;
    private int places;

    public GroundBuilt() {
    }

    public GroundBuilt(String kind, String side, int year, int places) {
        this.kind = kind;
        this.side = side;
        this.year = year;
        this.places = places;
    }

    public String getKind() {
        return kind;
    }

    public String getSide() {
        return side;
    }

    public int getYear() {
        return year;
    }

    public int getPlaces() {
        return places;
    }
}
