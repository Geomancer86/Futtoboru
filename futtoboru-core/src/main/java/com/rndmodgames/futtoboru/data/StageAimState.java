package com.rndmodgames.futtoboru.data;

import java.io.Serializable;

/**
 * FIX-NAC67-J (NAC67-26): the board's aim for a split-year stage (the Nacional) once its club is in it: the place to
 * finish in the stage's table, judged when the stage ends. Saved with the club's committee.
 */
public class StageAimState implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the stage's competition data id and the football year */
    public String stage;
    public int year;
    /** the worst place the board accepts, and the clubs in the stage */
    public int place;
    public int size;
    /** "met" or "missed" once the stage has ended, else null */
    public String result;
    public int finalPlace;
}
