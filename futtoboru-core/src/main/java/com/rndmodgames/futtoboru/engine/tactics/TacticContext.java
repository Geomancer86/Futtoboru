package com.rndmodgames.futtoboru.engine.tactics;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Tactic;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * TAC-02: what the {@link TacticCompiler} needs besides the tactic: the season (era gates) and the three hooks the later
 * cards fill. Each hook answers 0..1 for the side's tactic (1 = fully there) and is neutral (1) until its card lands:
 * <ul>
 *   <li>{@link Familiarity} (TAC-06): how well the club knows this shape, passing game, defensive system and detail;</li>
 *   <li>{@link Cohesion} (TAC-07): how well the eleven know each other (shared minutes by pair and line);</li>
 *   <li>{@link Adherence} (TAC-05): how faithfully the armband captain carries the orders out (leadership, IQ).</li>
 * </ul>
 * Familiarity and cohesion are recorded on the effect and, TAC-08, move the instant multipliers and variance
 * ({@link TacticCatalogue.Understanding}, capped about 6%, C5/C6); a hook left at its FULL default (a neutral context)
 * has no TAC-08 effect at all, so a context without readings compiles as before. Adherence scales how far each step
 * moves the instant multipliers from neutral. A hook must be deterministic (no
 * dice): the compiler is a pure function of tactic and context.
 *
 * @param season      the season's start year (1888 for 1888-89)
 * @param familiarity TAC-06 hook
 * @param cohesion    TAC-07 hook
 * @param adherence   TAC-05 hook
 * @param anachronism TAC-13: the world's anachronism option, which lifts the era gates of the tactic steps (never the
 *                    engine gate of a later-era placeholder)
 * @param country     TAC65-04: the side's country data id for the country-scoped gates ({@code countryFrom}, e.g.
 *                    catenaccio in Italy from 1960); null: the general gates
 */
public record TacticContext(int season, Familiarity familiarity, Cohesion cohesion, Adherence adherence,
        boolean anachronism, String country) {

    /** No country: the general gates. */
    public TacticContext(int season, Familiarity familiarity, Cohesion cohesion, Adherence adherence,
            boolean anachronism) {
        this(season, familiarity, cohesion, adherence, anachronism, null);
    }

    /** Era gates in force (the anachronism option off). */
    public TacticContext(int season, Familiarity familiarity, Cohesion cohesion, Adherence adherence) {
        this(season, familiarity, cohesion, adherence, false);
    }

    /** TAC-06: the club's familiarity with the tactic, 0..1. */
    @FunctionalInterface
    public interface Familiarity {
        double of(Tactic tactic);
    }

    /** TAC-08: the lines a cohesion hook reads for the effects (combined marking, combination passing). */
    public enum Line {
        BACKS, HALF_BACKS, FORWARDS
    }

    /** TAC-07: the eleven's cohesion, 0..1. */
    @FunctionalInterface
    public interface Cohesion {
        double of(Tactic tactic);

        /** TAC-08: one line's cohesion, 0..1 (default: the side's). */
        default double line(Line line, Tactic tactic) {
            return of(tactic);
        }
    }

    /** TAC-05: the captain's adherence to the orders, 0..1. */
    @FunctionalInterface
    public interface Adherence {
        double of(Tactic tactic);
    }

    public static final Familiarity FULL_FAMILIARITY = t -> 1.0;
    public static final Cohesion FULL_COHESION = t -> 1.0;
    public static final Adherence FULL_ADHERENCE = t -> 1.0;

    public TacticContext {
        familiarity = familiarity != null ? familiarity : FULL_FAMILIARITY;
        cohesion = cohesion != null ? cohesion : FULL_COHESION;
        adherence = adherence != null ? adherence : FULL_ADHERENCE;
    }

    /** Every hook neutral (today: TAC-05/06/07 not built yet). */
    public static TacticContext neutral(int season) {
        return new TacticContext(season, null, null, null);
    }

    /** The context of a match kicking off at {@code kickOff} (null: the 1888-89 season), hooks neutral. */
    public static TacticContext of(LocalDateTime kickOff) {
        return neutral(seasonOf(kickOff));
    }

    /** The start year of the season a date falls in (July onwards: that year). */
    public static int seasonOf(LocalDateTime date) {
        if (date == null) {
            return 1888;
        }
        return SeasonWindow.yearOf(date, java.time.Month.JULY); // ARG-PLAY-2
    }

    /** The same context with the TAC-06 hook. */
    public TacticContext withFamiliarity(Familiarity f) {
        return new TacticContext(season, f, cohesion, adherence, anachronism, country);
    }

    /** The same context with the TAC-07 hook. */
    public TacticContext withCohesion(Cohesion c) {
        return new TacticContext(season, familiarity, c, adherence, anachronism, country);
    }

    /** The same context with the TAC-05 hook. */
    public TacticContext withAdherence(Adherence a) {
        return new TacticContext(season, familiarity, cohesion, a, anachronism, country);
    }

    /** TAC-13: the same context with the anachronism option (true: era gates lifted). */
    public TacticContext withAnachronism(boolean on) {
        return new TacticContext(season, familiarity, cohesion, adherence, on, country);
    }

    /** TAC65-04: the same context in {@code countryId} (a country data id; null: the general gates). */
    public TacticContext withCountry(String countryId) {
        return new TacticContext(season, familiarity, cohesion, adherence, anachronism, countryId);
    }

    /** TAC65-04: the same context in {@code club}'s country (null club or country: unchanged). */
    public TacticContext withCountryOf(com.rndmodgames.futtoboru.data.Club club) {
        return club == null || club.getCountry() == null ? this : withCountry(club.getCountry().getDataId());
    }
}
