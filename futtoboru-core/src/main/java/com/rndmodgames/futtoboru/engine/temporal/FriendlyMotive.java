package com.rndmodgames.futtoboru.engine.temporal;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.fans.Derbies;
import com.rndmodgames.futtoboru.engine.finances.GatePrice;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FRIENDLY-MOTIVE (playtest 2026-12-03): the aim the secretary sets for the friendlies his committee arranges for him.
 * Like PRICE-AI's pricing goal ({@code engine/finances/AdmissionDelegate}), it is a plain choice stored on the club
 * (here {@link Club#getFriendlyMotive()}); when the committee is handed the club's friendlies
 * ({@link FriendlyArranger#friendliesDelegated}) it scores the candidate opponents by the motive and takes the best,
 * instead of pairing by nearness. No new draw, no hidden number (D46): the pick is pure arithmetic over signals the
 * game already has.
 *
 * <ul>
 * <li><b>Earn money</b> ({@link Motive#EARN_MONEY}): favour a big-draw opponent, so the gate is bigger. The draw is the
 * fixture's pull ({@link GatePrice#pull}, the two clubs' form) with a rival's extra pull added (RIV-01 derby), reusing
 * the gate/attendance signal rather than inventing numbers. The club plays at home, to take its own gate.</li>
 * <li><b>Match fitness</b> ({@link Motive#MATCH_FITNESS}): favour an opponent of sensible strength (near the club's
 * own, so the eleven gets a proper workout, not a thrashing either way) on a useful date (room before the nearest other
 * match to build fitness).</li>
 * </ul>
 *
 * <p>The motive is null by default (no preference): the arranger then pairs the club exactly as before. Scores are
 * placeholders (D30): no step wins everywhere, and the weights are for review.
 */
public final class FriendlyMotive {

    /** The two aims the secretary may set (stored on {@link Club#getFriendlyMotive()}). */
    public enum Motive {
        /** Favour big-draw opponents for a bigger gate. */
        EARN_MONEY,
        /** Favour sensible-strength opponents on useful dates to get the eleven fit. */
        MATCH_FITNESS;
    }

    public static final String MOTIVE_MONEY = "earn_money";
    public static final String MOTIVE_FITNESS = "match_fitness";
    public static final String WHY_MONEY = "friendly_motive_why_money";
    public static final String WHY_FITNESS = "friendly_motive_why_fitness";

    /** RIV-01: a rival opponent adds this much pull (placeholder, D30). */
    static final double DERBY_BONUS = 0.6;
    /** The days ahead at which a free calendar is fully useful for fitness (placeholder, D30). */
    static final double USEFUL_DATE_DAYS = 7.0;
    /** How much a useful date counts beside the strength match (placeholder, D30). */
    static final double USEFUL_DATE_WEIGHT = 0.2;
    private static final double EPS = 1e-9;

    private FriendlyMotive() {
    }

    // ------------------------------------------------------------------------------------------- the choice

    /** @return the motive {@code club} has set for its auto-arranged friendlies, or null when none is set */
    public static Motive motiveOf(Club club) {
        String m = club != null ? club.getFriendlyMotive() : null;
        if (MOTIVE_MONEY.equals(m)) {
            return Motive.EARN_MONEY;
        }
        if (MOTIVE_FITNESS.equals(m)) {
            return Motive.MATCH_FITNESS;
        }
        return null;
    }

    /** @return the stored name of a motive ({@link #MOTIVE_MONEY}/{@link #MOTIVE_FITNESS}), or null for none. */
    public static String nameOf(Motive motive) {
        if (motive == Motive.EARN_MONEY) {
            return MOTIVE_MONEY;
        }
        if (motive == Motive.MATCH_FITNESS) {
            return MOTIVE_FITNESS;
        }
        return null;
    }

    /** Sets (or clears, with null) the motive {@code club} arranges friendlies for. */
    public static void set(Club club, Motive motive) {
        if (club != null) {
            club.setFriendlyMotive(nameOf(motive));
        }
    }

    /** @return the bundle key of the one-line reason naming {@code motive}. */
    public static String whyKey(Motive motive) {
        return motive == Motive.EARN_MONEY ? WHY_MONEY : WHY_FITNESS;
    }

    /** @return true when the motive is best served by playing at home (money: the club takes its own gate). */
    public static boolean prefersHome(Motive motive) {
        return motive == Motive.EARN_MONEY;
    }

    // ------------------------------------------------------------------------------------------- scoring

    /**
     * How well {@code opponent} serves {@code own}'s {@code motive} on {@code day}: higher is better. Deterministic
     * (pure arithmetic, no draw). {@link Double#NEGATIVE_INFINITY} when the inputs are unusable.
     */
    public static double score(SaveGame game, Club own, Club opponent, LocalDate day, Motive motive) {
        if (own == null || opponent == null || motive == null) {
            return Double.NEGATIVE_INFINITY;
        }
        if (motive == Motive.EARN_MONEY) {
            double pull = GatePrice.pull(game, own, opponent.getId(), Match.FRIENDLY_MATCH); // 0..2, both clubs' form
            double derby = Derbies.isDerby(own, opponent) ? DERBY_BONUS : 0.0;
            return pull + derby;
        }
        // MATCH_FITNESS: an opponent near the club's own strength, on a date with room to build fitness
        double diff = Math.abs(strength(own) - strength(opponent)); // 0 (a perfect match) .. 1
        return -diff + USEFUL_DATE_WEIGHT * dateUsefulness(own, day);
    }

    /**
     * The best of {@code candidates} for {@code own}'s {@code motive} on {@code day}: the highest score, ties broken by
     * the lower club id so the same seed picks the same opponent. {@code own} and null candidates are skipped.
     */
    public static Club bestOpponent(SaveGame game, Club own, List<Club> candidates, LocalDate day, Motive motive) {
        Club best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        if (candidates == null || motive == null) {
            return null;
        }
        for (Club c : candidates) {
            if (c == null || c == own || c.getId() == null
                    || (own != null && c.getId().equals(own.getId()))
                    || FriendlyReach.metRecently(own, c, day)) { // ARG68-16: not a club met a few days ago
                continue;
            }
            double s = score(game, own, c, day, motive);
            if (s > bestScore + EPS
                    || (best != null && Math.abs(s - bestScore) <= EPS && c.getId() < best.getId())) {
                best = c;
                bestScore = s;
            }
        }
        return best;
    }

    /** The club's playing strength 0..1: the mean ability of its men (the measure the delegate judges an opponent by). */
    static double strength(Club club) {
        if (club == null || club.getPlayers() == null || club.getPlayers().isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        int n = 0;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                sum += ContractTerms.ability(p);
                n++;
            }
        }
        return n == 0 ? 0.0 : sum / n;
    }

    /**
     * How useful {@code day} is for fitness, 0..1: the room before the club's nearest other unplayed match, capped at
     * {@link #USEFUL_DATE_DAYS} (a free week is fully useful; a date crowding another match is not). 1 when the club has
     * nothing else fixed.
     */
    static double dateUsefulness(Club club, LocalDate day) {
        if (club == null || day == null || club.getScheduledMatches() == null) {
            return 1.0;
        }
        long nearest = Long.MAX_VALUE;
        for (Match m : club.getScheduledMatches()) {
            if (m == null || Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null) {
                continue;
            }
            LocalDate other = m.getMatchDateTime().toLocalDate();
            if (other.equals(day)) {
                continue;
            }
            long gap = Math.abs(java.time.temporal.ChronoUnit.DAYS.between(day, other));
            nearest = Math.min(nearest, gap);
        }
        if (nearest == Long.MAX_VALUE) {
            return 1.0;
        }
        return Math.min(nearest, USEFUL_DATE_DAYS) / USEFUL_DATE_DAYS;
    }
}
