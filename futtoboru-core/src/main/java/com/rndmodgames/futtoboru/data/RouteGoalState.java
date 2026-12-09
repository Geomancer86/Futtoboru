package com.rndmodgames.futtoboru.data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * ARG67-10: a club's route objective for one season ("reach the Nacional"): read from the qualification graph when the
 * board sets its expectations, settled when the target's entry is made. Saved with the club's committee.
 */
public class RouteGoalState implements Serializable {

    private static final long serialVersionUID = 1L;

    /** the football year the objective is for */
    public int year;
    /** the target competition's data id */
    public String target;
    /** the edge's source (LEAGUE_PLACE, STAGE, PLAYOFF ...) */
    public String source;
    /** the competition the edge is read from, null for a named play-off */
    public String via;
    /** the worst place that counts, 0 for none */
    public int place;
    public boolean perSection;
    public String stage;
    /** "qualified" or "missed" once settled, else null */
    public String result;
    /** the edge's source that named the club when it qualified */
    public String resultSource;
    public LocalDate resultOn;
    /** the board's reaction (confidence, letter) has been made */
    public boolean announced;
}
