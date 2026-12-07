package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * VIEW-65: what the match looks like on a given day, read once from the dated era rules and handed to the passes. A
 * white ball and numbers on the backs come from the era rules ({@code ball.white}, {@code kit.numbers}, resolved
 * for the match's competition); the cut of the kit and the style of the stands follow the year. Pure: no state, no
 * random source, no libGDX; view only (never read by the match, D17). {@link #VICTORIAN} is the 1888 look and what a
 * match with no date shows, so nothing appears before its date.
 * <p>
 * The kit and stand years are {@code placeholder} (D30), listed in {@code docs/design/MATCH_VIEWER_PLAN.md}
 * (VIEW-65): laced collars to {@link #BUTTON_COLLAR_FROM}, button collars to {@link #VNECK_FROM}, V-necks after;
 * timber stands to {@link #CONCRETE_FROM}, concrete terraces with crush barriers to {@link #MODERN_FROM}, then
 * cantilever roofs with white fascias.
 */
public record EraLook(boolean whiteBall, boolean shirtNumbers, Kit kit, Stands stands) {

    /** The cut of the shirt collar. */
    public enum Kit {
        /** Lace-up neck (1880s). */
        LACED,
        /** A turned-down collar (1900s to 1950s). */
        BUTTON_COLLAR,
        /** A V-neck trimmed in a contrast colour (late 1950s on). */
        VNECK
    }

    /** The build of the terraces and stands. */
    public enum Stands {
        /** Earth banks, timber and boards, slate roofs. */
        TIMBER,
        /** Concrete terracing with crush barriers, steel and brick stands. */
        CONCRETE,
        /** Cantilever roofs without posts, white fascias, concrete steps. */
        MODERN
    }

    /** placeholder (D30): the first year of each style. */
    public static final int BUTTON_COLLAR_FROM = 1900;
    public static final int VNECK_FROM = 1955;
    public static final int CONCRETE_FROM = 1920;
    public static final int MODERN_FROM = 1955;

    /** The 1888 look: leather ball, no numbers, laced shirts, timber stands. Also the look of an undated match. */
    public static final EraLook VICTORIAN = new EraLook(false, false, Kit.LACED, Stands.TIMBER);

    /** The look on {@code day} when the rules say {@code whiteBall} and {@code numbers}. */
    public static EraLook at(LocalDate day, boolean whiteBall, boolean numbers) {
        if (day == null) {
            return VICTORIAN;
        }
        int y = day.getYear();
        Kit kit = y >= VNECK_FROM ? Kit.VNECK : y >= BUTTON_COLLAR_FROM ? Kit.BUTTON_COLLAR : Kit.LACED;
        Stands stands = y >= MODERN_FROM ? Stands.MODERN : y >= CONCRETE_FROM ? Stands.CONCRETE : Stands.TIMBER;
        return new EraLook(whiteBall, numbers, kit, stands);
    }

    /** The look read from a resolved era profile (a null profile or a missing parameter reads as not allowed). */
    public static EraLook of(LocalDate day, EraProfile.Resolved rules) {
        boolean numbers = rules != null && rules.has("kit.numbers") && rules.getBoolean("kit.numbers");
        return at(day, rules != null && PostwarRules.whiteBall(rules), numbers);
    }

    /** The look of a match on {@code day}: league and cup matches under the league's rules, friendlies under the friendly's. */
    public static EraLook of(LocalDate day, EraProfile era, boolean friendly) {
        if (day == null || era == null) {
            return VICTORIAN;
        }
        return of(day, friendly ? era.friendly(day, "england") : era.at(day, "england", "football-league"));
    }
}
