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

    /** The ticker shows these levels: key events and the extended ones (shots, saves, fouls given, knocks). */
    public static final MatchEventLevel LEVEL = MatchEventLevel.EXTENDED;

    private final Commentary commentary;

    /**
     * @param surname the surname of the man a player ref names, null when unknown
     */
    public MatchTickerText(String homeName, String awayName, IntFunction<String> surname) {
        this.commentary = new Commentary(homeName, awayName, surname);
    }

    /** True when the ticker prints this event. */
    public boolean shows(MatchEvent e) {
        return e.shownAt(LEVEL) && line(e) != null;
    }

    /** The line for an event, or null when the ticker has nothing to say of it (F-13: the reporter, {@link Commentary}). */
    public String line(MatchEvent e) {
        return commentary.line(e);
    }

    /** The ground of the match (surface ordinal, wetness 0..1), for the weather flavour of the lines. */
    public void ground(int surface, double wetness) {
        commentary.ground(surface, wetness);
    }

    /** True for the lines the ticker sets in heavier type (goals, the whistles). */
    public static boolean emphasised(MatchEvent e) {
        switch (e.type()) {
            case GOAL:
            case HALF_TIME:
            case FULL_TIME:
            case SENDING_OFF:
                return true;
            default:
                return false;
        }
    }
}
