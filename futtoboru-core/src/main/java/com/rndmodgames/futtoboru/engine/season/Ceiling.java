package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RG-3a (D75, REGENS.md §4 and §11): a man's hidden ceiling, the best he can become, on the 0-1 R scale of the ratings
 * (key attributes of his line centred on {@code 9 + 10 R}, RATINGS_FROM_EVIDENCE.md 3.3). Never shown to the player.
 * Nothing reads it yet: RG-3b makes {@link Ageing} grow a man toward it.
 * <ul>
 * <li>A generated man: his present R plus the growth his age still holds ({@link #headroom}) plus a draw of the era's
 * spread ({@link #sigma}) from a named fork ({@code "ceiling"}) of his own stream, so no other draw moves.</li>
 * <li>A sourced man: his sourced R (or the middle of his hand tier) plus half his age's headroom, no dice.</li>
 * <li>An old save: derived on load from his present ability and age, no dice ({@link #derive}).</li>
 * </ul>
 * Always between his present R and 1, three decimals. Every number is a placeholder (D30).
 */
public final class Ceiling {

    /** RatingProfile 3.3: key centre = KEY_BASE + KEY_SPAN * R */
    static final double KEY_BASE = 9.0;
    static final double KEY_SPAN = 10.0;
    /** placeholder (D30): the last age the years still add to a man ({@link Ageing#yearlyChange} is 0 from 27) */
    static final int LAST_GROWTH_AGE = 29;
    /** placeholder (D30): the share of his age's headroom a sourced man keeps (his R already says what he is) */
    static final double SOURCED_HEADROOM_SHARE = 0.5;
    /** placeholder (D30): the era spread of a generated man's ceiling (REGENS.md §4: sigma about 0.12) */
    static final double SIGMA_VICTORIAN = 0.10;
    static final double SIGMA_INTERWAR = 0.11;
    static final double SIGMA_MODERN = 0.12;

    private Ceiling() {
    }

    // ----------------------------------------------------------------------------------------------- the scale

    /**
     * @return his present ability on the R scale: the mean of his line's key attributes (the ones the ratings set,
     *         RatingProfile), {@code (mean - 9) / 10}, clamped 0-1; a man with no position yet is read on the outfield
     *         and goalkeeping values {@link ContractTerms#ability} reads
     */
    public static double currentR(Player p) {
        if (p == null) {
            return 0;
        }
        List<String> keys = keyAttributes(p.getPosition());
        double sum = 0;
        int n = 0;
        for (String attr : keys) {
            Float v = attribute(p, attr);
            sum += v == null ? 10.5 : v;
            n++;
        }
        if (n == 0) {
            // no line yet: back from ContractTerms' 3-23 mean
            double mean = 3 + 20 * ContractTerms.ability(p);
            return clamp01((mean - KEY_BASE) / KEY_SPAN);
        }
        return clamp01((sum / n - KEY_BASE) / KEY_SPAN);
    }

    /**
     * @return the R a man of this age still gains from the years alone: the sum of {@link Ageing#yearlyChange} from his
     *         age to 29, where positive, over the 10 points of the R scale (17: 0.64, 21: 0.24, 27 and over: 0)
     */
    public static double headroom(int age) {
        double points = 0;
        for (int a = Math.max(0, age); a <= LAST_GROWTH_AGE; a++) {
            points += Math.max(0, Ageing.yearlyChange(a));
        }
        return points / KEY_SPAN;
    }

    /** @return the era spread of a generated man's ceiling in the year he is made (placeholder, D30) */
    public static double sigma(int year) {
        if (year < 1900) {
            return SIGMA_VICTORIAN;
        }
        if (year < 1946) {
            return SIGMA_INTERWAR;
        }
        return SIGMA_MODERN;
    }

    // ----------------------------------------------------------------------------------------------- the three ways

    /** @return the ceiling of a generated man: present R + headroom + the era's spread, from the fork given */
    public static double generated(Player p, int age, int year, RandomSource fork) {
        double now = currentR(p);
        // normal by Irwin-Hall (12 uniforms less 6): no nextGaussian, the same on every platform
        double g = -6;
        for (int i = 0; i < 12; i++) {
            g += fork.nextDouble();
        }
        return bound(now + headroom(age) + g * sigma(year), now);
    }

    /** @return the ceiling of a sourced man from his R (0-1) and age, no dice; never under his present R */
    public static double sourced(Player p, double r, int age) {
        double floor = Math.max(clamp01(r), currentR(p));
        return bound(clamp01(r) + SOURCED_HEADROOM_SHARE * headroom(age), floor);
    }

    /** @return the R of a hand tier 1-5: the middle of its fifth of the scale (tier 3: 0.5) */
    public static double tierR(int tier) {
        return (Math.max(1, Math.min(5, tier)) - 0.5) / 5.0;
    }

    /** @return the ceiling an old save's man gets on load: present R + his age's headroom, no dice */
    public static double derive(Player p, int age) {
        double now = currentR(p);
        return bound(now + headroom(age), now);
    }

    // ----------------------------------------------------------------------------------------------- setters

    /** Sets a generated man's ceiling (his own stream's {@code "ceiling"} fork; the stream itself is not drawn). */
    public static void assignGenerated(Player p, int age, int year, RandomSource own) {
        p.setCeiling(generated(p, age, year, own.fork("ceiling")));
    }

    /** Sets a sourced man's ceiling from his R and his age on the day (no dice). */
    public static void assignSourced(Player p, double r, LocalDate day) {
        p.setCeiling(sourced(p, r, ContractTerms.age(p, day)));
    }

    /** Sets a man's ceiling from his present ability and his age on the day (no dice). */
    public static void assignDerived(Player p, LocalDate day) {
        p.setCeiling(derive(p, ContractTerms.age(p, day)));
    }

    /**
     * Load step: every man an older save gives no ceiling (squads, free agents, candidates) gets one from his present
     * ability and his age on the game's date, no dice. A current save has them all, so loading it changes nothing.
     *
     * @return the number of men given one
     */
    public static int backfill(SaveGame g) {
        LocalDate day = g.getGameDate() != null ? g.getGameDate().toLocalDate() : null;
        int n = 0;
        for (Player p : g.getAllPlayers()) {
            n += fill(p, day);
        }
        if (g.getAllClubs() != null) {
            for (Club c : g.getAllClubs()) {
                if (c != null && c.getPlayers() != null) {
                    for (Player p : c.getPlayers()) {
                        n += fill(p, day);
                    }
                }
            }
        }
        for (Player p : g.getFreeAgents()) {
            n += fill(p, day);
        }
        if (g.getCandidates() != null) {
            for (Candidate c : g.getCandidates()) {
                n += fill(c == null ? null : c.getPlayer(), day);
            }
        }
        return n;
    }

    private static int fill(Player p, LocalDate day) {
        if (p == null || p.getCeiling() != null) {
            return 0;
        }
        assignDerived(p, day);
        return 1;
    }

    // ----------------------------------------------------------------------------------------------- helpers

    private static double bound(double ceiling, double floor) {
        double v = Math.max(floor, Math.min(1, ceiling));
        return Math.round(v * 1000) / 1000.0;
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** the key attributes of a line, as RatingProfile sets them */
    private static List<String> keyAttributes(Position position) {
        if (position == null) {
            return List.of();
        }
        switch (position.getLine()) {
        case GOAL:
            return List.of("shotStopping", "areaControl", "handToHand", "rushingOut", "punching", "areaPositioning");
        case BACK:
            return List.of("tackling", "marking", "heading", "strength", "positioning", "kicking");
        case HALF:
            return List.of("passing", "tackling", "teamwork", "endurance", "stamina", "positioning");
        default:
            return List.of("kicking", "speed", "acceleration", "trickShots", "oneTwos", "dexterity");
        }
    }

    private static Float attribute(Player p, String attr) {
        switch (attr) {
        case "shotStopping":
            return p.getShotStopping();
        case "areaControl":
            return p.getAreaControl();
        case "handToHand":
            return p.getHandToHand();
        case "rushingOut":
            return p.getRushingOut();
        case "punching":
            return p.getPunching();
        case "areaPositioning":
            return p.getAreaPositioning();
        case "tackling":
            return p.getTackling();
        case "marking":
            return p.getMarking();
        case "heading":
            return p.getHeading();
        case "strength":
            return p.getStrength();
        case "positioning":
            return p.getPositioning();
        case "kicking":
            return p.getKicking();
        case "passing":
            return p.getPassing();
        case "teamwork":
            return p.getTeamwork();
        case "endurance":
            return p.getEndurance();
        case "stamina":
            return p.getStamina();
        case "speed":
            return p.getSpeed();
        case "acceleration":
            return p.getAcceleration();
        case "trickShots":
            return p.getTrickShots();
        case "oneTwos":
            return p.getOneTwos();
        default:
            return p.getDexterity();
        }
    }
}
