package com.rndmodgames.futtoboru.system.generators;

import java.util.List;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.ContractBand;

/**
 * RG-2 (REGENS.md P1): how well known a man is at the start date, derived from his sourced evidence and set as
 * {@code Person.reputation} when a career is built (start squads and arrivals). Deterministic: no random numbers, the
 * same evidence gives the same fame, AI clubs read the same value as the player's club.
 *
 * <p>fame = base of the club band + availability + output + caps + honours + captaincy + strength of the sourced
 * rating, clamped to {@link #MIN}..{@link #MAX}. A man with no evidence at all gets only the band base (never famous by
 * accident). Every weight is a {@code placeholder} (D30), tuned after the pilot. Fame never reads club finish (D17).
 */
public final class PlayerFame {

    /** the scale of {@code Person.reputation}: 35 and under little known, 65 and over well known (CandidateOpinions) */
    public static final int MIN = 10, MAX = 98;

    /** placeholder weights (D30) */
    static final double PER_LEAGUE_APP = 0.30, CAP_APPS = 10;
    static final double PER_CUP_APP = 0.30;
    static final double PER_GOAL = 0.50, CAP_GOALS = 8;
    static final double PER_INTERNATIONAL_CAP = 3.0, CAP_CAPS = 24;
    static final double HONOURS_MAX = 16;
    static final double CAPTAIN = 2;
    static final double RATING_MAX = 26;
    /** ARG65-02b (placeholder, D30): strength and bonus credited to a man known only by caps and honours (the squad `fame` table, no
     *  sourced R): a capped international is a player of standing, so he is not scored as a man of no rating */
    public static final double FAME_ONLY_STRENGTH = 1.0; // placeholder (D30)
    public static final int FAME_ONLY_BONUS = 4; // placeholder (D30)

    /** value of one honour toward the cap of 1.0 (placeholder) */
    static double honourValue(String kind) {
        if (kind == null) {
            return 0;
        }
        return switch (kind.toLowerCase(Locale.ROOT)) {
        case "champion", "league-title", "league-winner", "title" -> 0.5;
        case "cup-winner", "international-trophy", "world-cup" -> 0.5;
        case "cup-finalist" -> 0.25;
        case "trial", "international-trial" -> 0.2;
        default -> 0.1;
        };
    }

    /** The counted facts up to the start date; null/zero when not recorded. */
    public record Facts(int leagueApps, int leagueGoals, int cupApps, int caps, List<String> honours, boolean captain) {
        public static final Facts NONE = new Facts(0, 0, 0, 0, List.of(), false);
    }

    private PlayerFame() {
    }

    /** @return the base fame of a man with no evidence at a club of this band (low: never famous by accident) */
    public static int bandBase(String standing) {
        if (ContractBand.LEAGUE.equals(standing)) {
            return 40;
        } else if (ContractBand.ALLIANCE.equals(standing)) {
            return 36;
        } else if (ContractBand.AMATEUR.equals(standing)) {
            return 30;
        }
        return 33; // other
    }

    /**
     * @param standing the club's band standing ({@link ContractBand#LEAGUE} ...)
     * @param facts    the counted evidence ({@link Facts#NONE} when there is none)
     * @param strength the sourced rating strength 0-1 (a hand tier as (tier-1)/4, or R), null when he has no rating
     * @return the reputation, 10-98
     */
    public static int reputation(String standing, Facts facts, Double strength) {
        Facts f = facts == null ? Facts.NONE : facts;
        double fame = bandBase(standing);
        fame += Math.min(CAP_APPS, PER_LEAGUE_APP * Math.max(0, f.leagueApps()) + PER_CUP_APP * Math.max(0, f.cupApps()));
        fame += Math.min(CAP_GOALS, PER_GOAL * Math.max(0, f.leagueGoals()));
        fame += Math.min(CAP_CAPS, PER_INTERNATIONAL_CAP * Math.max(0, f.caps()));
        double h = 0;
        if (f.honours() != null) {
            for (String kind : f.honours()) {
                h += honourValue(kind);
            }
        }
        fame += HONOURS_MAX * Math.min(1.0, h);
        fame += f.captain() ? CAPTAIN : 0;
        if (strength != null) {
            fame += RATING_MAX * Math.max(0, Math.min(1, strength));
        }
        return (int) Math.max(MIN, Math.min(MAX, Math.round(fame)));
    }

    /** @return the strength of a hand tier 1-5 as 0-1 */
    public static double tierStrength(int tier) {
        return (Math.max(1, Math.min(5, tier)) - 1) / 4.0;
    }
}
