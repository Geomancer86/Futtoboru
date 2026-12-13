package com.rndmodgames.futtoboru.match.watch;

import java.util.function.IntFunction;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;

/**
 * The words of the match screen's newspaper ticker (E-21f, H2): one short line for each event shown at the KEY and
 * EXTENDED levels (D19-9), from the language bundles. Pure: players are named through a lookup of the surname of a
 * player ref, so the text is the same however the match is shown.
 */
public final class MatchTickerText {

    /** The level the ticker starts at: key events and the extended ones (shots, saves, fouls given, knocks). */
    public static final MatchEventLevel DEFAULT_LEVEL = MatchEventLevel.EXTENDED;

    private final Commentary commentary;
    /** MD-02c: the level the player chose (key / extended / full) */
    private MatchEventLevel level = DEFAULT_LEVEL;

    /**
     * @param surname the surname of the man a player ref names, null when unknown
     */
    public MatchTickerText(String homeName, String awayName, IntFunction<String> surname) {
        this.commentary = new Commentary(homeName, awayName, surname);
    }

    /** True when the ticker prints this event at its level. */
    public boolean shows(MatchEvent e) {
        return passes(level, e) && line(e) != null;
    }

    /** MD-02c: true when the reporter has a line for this event at some level (the ticker keeps it for a switch). */
    public boolean speaks(MatchEvent e) {
        return line(e) != null;
    }

    /** MD-02c: the level filter, pure: an event passes when its level shows under {@code filter} (null: default). */
    public static boolean passes(MatchEventLevel filter, MatchEvent e) {
        return e != null && e.shownAt(filter == null ? DEFAULT_LEVEL : filter);
    }

    public MatchEventLevel level() {
        return level;
    }

    /** MD-02c: the level the ticker prints from now on (null: the default) */
    public void setLevel(MatchEventLevel level) {
        this.level = level == null ? DEFAULT_LEVEL : level;
    }

    /** The line for an event, or null when the ticker has nothing to say of it (F-13: the reporter, {@link Commentary}). */
    public String line(MatchEvent e) {
        return commentary.line(e);
    }

    /** The ground of the match (surface ordinal, wetness 0..1), for the weather flavour of the lines. */
    public void ground(int surface, double wetness) {
        commentary.ground(surface, wetness);
    }

    /** ECS-REF-NAMES: the officials' surnames (referee, home umpire, away umpire), named in the law and appeal lines. */
    public void officials(String referee, String homeUmpire, String awayUmpire) {
        commentary.officials(referee, homeUmpire, awayUmpire);
    }

    /** ERA-1891-VIEW: a referee on the field and two linesmen (from 1891-92) instead of two deciding umpires. */
    public void linesmen(boolean linesmen) {
        commentary.linesmen(linesmen);
    }

    /** FIX-LEFTOVERS-1213: neutral linesmen (1965) instead of club linesmen. */
    public void neutral(boolean neutral) {
        commentary.neutral(neutral);
    }

    /** True for the lines the ticker sets in heavier type (goals, the whistles, the woodwork). */
    public static boolean emphasised(MatchEvent e) {
        switch (e.type()) {
            case GOAL:
            case WOODWORK:
            case HALF_TIME:
            case FULL_TIME:
            case SENDING_OFF:
            case PENALTY: // ECS-PEN-TAKER
                return true;
            default:
                return false;
        }
    }
}
