package com.rndmodgames.futtoboru.system.generators;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * RAT-01 (D39): a man's attributes from his sourced rating tier and role notes (squads.json {@code ratings}, method in
 * docs/data/history/RATINGS_1888-89.md). The tier gives a range for the <b>key</b> attributes of his line (the ones
 * {@code TeamRatings.line} reads) and a lower range for the rest; each role adds a draw of +2..+4 to a few attributes.
 * Every number is drawn from the man's own fork (D17: careers are not scripted, two runs of the same man differ by seed).
 * A man without a rating keeps the generated attributes ({@link PlayerAttributeGenerator}). RAT-E4 (D62): an entry
 * scored from evidence carries a continuous {@code R} instead ({@link #applyContinuous}); a hand tier wins over it.
 */
public final class RatingProfile {

    /** Tier 1-5: {key low, key high, other low, other high}, whole numbers on the 3-23 attribute scale. */
    static final int[][] TIERS = {
            { 8, 12, 8, 12 },   // 1 reserve
            { 10, 14, 9, 13 },  // 2 squad player
            { 12, 16, 10, 14 }, // 3 solid first-teamer
            { 14, 18, 11, 15 }, // 4 regular international or club star
            { 16, 20, 12, 16 }, // 5 international star
    };

    /** The role bonus drawn per attribute, inclusive. */
    static final int ROLE_MIN = 2, ROLE_MAX = 4;

    /** Role id -> the attributes it lifts (same ids as tools/data/validate.py RATING_ROLES). */
    public static final Map<String, List<String>> ROLES = new LinkedHashMap<>();
    static {
        ROLES.put("fast-winger", Arrays.asList("speed", "acceleration", "dexterity"));
        ROLES.put("skilful-dribbler", Arrays.asList("dexterity", "trickShots", "oneTwos", "acceleration"));
        ROLES.put("prolific-scorer", Arrays.asList("kicking", "longShots", "heading", "trickShots", "positioning"));
        ROLES.put("clever-passer", Arrays.asList("passing", "oneTwos", "perception", "teamwork"));
        ROLES.put("tough-tackler", Arrays.asList("tackling", "marking", "strength", "courage"));
        ROLES.put("tireless-runner", Arrays.asList("endurance", "stamina", "determination"));
        ROLES.put("commanding-centre-half", Arrays.asList("heading", "positioning", "leadership", "jumping"));
        ROLES.put("long-kicker", Arrays.asList("kicking", "strength", "jumping"));
        ROLES.put("safe-goalkeeper", Arrays.asList("shotStopping", "handToHand", "areaControl", "areaPositioning"));
        ROLES.put("tall-goalkeeper", Arrays.asList("jumping", "areaControl", "punching", "rushingOut"));
        ROLES.put("captain-leader", Arrays.asList("leadership", "concentration", "determination", "teamwork"));
    }

    private static final List<String> GOAL = Arrays.asList("shotStopping", "areaControl", "handToHand", "rushingOut",
            "punching", "areaPositioning");
    private static final List<String> BACK = Arrays.asList("tackling", "marking", "heading", "strength", "positioning",
            "kicking");
    private static final List<String> HALF = Arrays.asList("passing", "tackling", "teamwork", "endurance", "stamina",
            "positioning");
    /** Dribbling is derived from dexterity, acceleration, trick shots and speed after this runs. */
    private static final List<String> FORWARD = Arrays.asList("kicking", "speed", "acceleration", "trickShots",
            "oneTwos", "dexterity");

    /** Every attribute set here, in the order the dice are drawn. */
    private static final List<String> ALL = Arrays.asList("acceleration", "speed", "stamina", "strength", "endurance",
            "jumping", "dexterity", "concentration", "courage", "determination", "leadership", "perception", "positioning",
            "teamwork", "passing", "kicking", "longShots", "trickShots", "heading", "oneTwos", "freeKicks", "cornerKicks",
            "penaltyKicks", "throwIns", "marking", "tackling", "shotStopping", "areaControl", "punching", "handToHand",
            "rushingOut", "areaPositioning");

    private RatingProfile() {
    }

    /**
     * RAT-02: the tier of an unrated man (a "placeholder") in a League squad is 2 or 3, drawn from his own fork, so a gap
     * in the sources does not drag his club's line down to the generated mean of about 10.5 (RATINGS_1888-89.md).
     * No role notes: nothing is known about him.
     */
    public static void applyPlaceholder(Player player, Position position, RandomSource rng) {
        apply(player, position, 2 + rng.nextInt(2), java.util.Collections.emptyList(), rng);
    }

    /** @return the key attributes of a line (the ones the strength formula reads); empty for an unknown place */
    static List<String> keyAttributes(Position position) {
        if (position == null) {
            return java.util.Collections.emptyList();
        }
        switch (position.getLine()) {
        case GOAL:
            return GOAL;
        case BACK:
            return BACK;
        case HALF:
            return HALF;
        default:
            return FORWARD;
        }
    }

    /**
     * Sets the man's attributes from his rating, then re-derives dribbling and football sense (a sourced squad value replaces it later).
     *
     * @param tier 1-5
     * @param rng  the man's own fork for this purpose
     */
    public static void apply(Player player, Position position, int tier, List<String> roles, RandomSource rng) {
        int[] t = TIERS[Math.max(1, Math.min(5, tier)) - 1];
        List<String> key = keyAttributes(position);
        for (String attr : ALL) {
            boolean isKey = key.contains(attr);
            int lo = isKey ? t[0] : t[2];
            int hi = isKey ? t[1] : t[3];
            set(player, attr, lo + rng.nextInt(hi - lo + 1));
        }
        finish(player, roles, rng);
    }

    // ------------------------------------------------------------------------ RAT-E4 (D62): continuous R

    /** Key attribute centre = {@code KEY_BASE + KEY_SPAN * R} (RATINGS_FROM_EVIDENCE.md 3.3: R 0 gives 9, R 1 gives 19). */
    static final double KEY_BASE = 9.0, KEY_SPAN = 10.0;
    /** the other attributes sit this far under the key centre */
    static final double OTHER_OFFSET = 3.5;
    /** the seeded draw around each centre, either side */
    static final double DRAW = 2.0;
    /** 3.5: the attributes the age step moves (only when they are key attributes of his line) */
    static final List<String> PHYSICAL = Arrays.asList("speed", "acceleration", "stamina", "endurance", "jumping");
    static final List<String> MENTAL = Arrays.asList("positioning", "perception", "teamwork", "concentration",
            "leadership");
    /** 3.5: {age under, physical step, mental step}; the last row is 35 and over */
    static final double[][] AGE_STEPS = { { 19, -1.5, -1.5 }, { 22, -0.5, -1.0 }, { 29, 0, 0 }, { 32, -1.0, 0.5 },
            { 35, -2.0, 1.0 }, { Integer.MAX_VALUE, -3.0, 1.0 } };
    /** the R at which tier 2..5 starts: {@code tier = 1 + floor(4.999 R)} (3.3), as four rising cuts for the stars */
    public static final double[] R_CUTS = { 1 / 4.999, 2 / 4.999, 3 / 4.999, 4 / 4.999 };

    /** @return the five-tier value (1-5) shown for a continuous R (3.3, D62: five tiers shown, R underneath) */
    public static int tierOf(double r) {
        return 1 + (int) Math.floor(4.999 * Math.max(0, Math.min(1, r)));
    }

    /**
     * D46/D62: the stars of a rating: exact whole stars of its tier when nothing says how sure the source is, else as
     * wide as its confidence (spread 0.5 + 1.5 (1 - c) stars either side, as tools/data/ratings_from_evidence.py).
     */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating stars(double r, Double confidence) {
        if (confidence == null) {
            return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(tierOf(r));
        }
        double spreadStars = 0.5 + 1.5 * (1 - Math.max(0, Math.min(1, confidence)));
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.around(r, R_CUTS, spreadStars * 4);
    }

    /** @return the bundle key of the tier's word ({@code perceive_band_1..5}, the same words as the attributes) */
    public static String tierWordKey(int tier) {
        return "perceive_band_" + Math.max(1, Math.min(5, tier));
    }

    /**
     * 3.5: the man's age on 1 September of the season's first year, as the script reads it; {@code null} (no age step)
     * when the birth is not a full date (a placeholder year such as "1865").
     */
    public static Integer ageOn(String born, int seasonStartYear) {
        if (born == null || born.length() < 10) {
            return null;
        }
        try {
            int y = Integer.parseInt(born.substring(0, 4));
            int m = Integer.parseInt(born.substring(5, 7));
            return seasonStartYear - y - (m > 9 ? 1 : 0);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** @return {physical, mental} step of the key centre for an age; none when the age is unknown */
    static double[] ageStep(Integer age) {
        if (age == null) {
            return new double[] { 0, 0 };
        }
        for (double[] row : AGE_STEPS) {
            if (age < row[0]) {
                return new double[] { row[1], row[2] };
            }
        }
        return new double[] { 0, 0 };
    }

    /**
     * RAT-E4 (RATINGS_FROM_EVIDENCE.md 3.3, 3.5): the man's attributes from a continuous rating percentile R (0-1):
     * key attributes of his line centred on 9 + 10R (physical/mental ones moved by the age step), the rest 3.5 lower,
     * each drawn +-2 around its centre from his own fork and clamped 3-23; roles as {@link #apply}.
     *
     * @param age his age for the step, {@code null} = unknown (no step)
     */
    public static void applyContinuous(Player player, Position position, double r, Integer age, List<String> roles,
            RandomSource rng) {
        double key = KEY_BASE + KEY_SPAN * Math.max(0, Math.min(1, r));
        double[] step = ageStep(age);
        List<String> keys = keyAttributes(position);
        for (String attr : ALL) {
            double centre;
            if (keys.contains(attr)) {
                centre = key + (PHYSICAL.contains(attr) ? step[0] : MENTAL.contains(attr) ? step[1] : 0);
            } else {
                centre = key - OTHER_OFFSET;
            }
            set(player, attr, (int) Math.round(centre + (rng.nextDouble() * 2 - 1) * DRAW));
        }
        finish(player, roles, rng);
    }

    // ------------------------------------------------------------------------ RAT-E5 (D62): the c = 0 prior

    /** 3.2: the reserve level sits this far under the club-and-position mean, floor {@link #PRIOR_FLOOR} */
    public static final double PRIOR_STEP = 0.15, PRIOR_FLOOR = 0.15;
    /** 3.4: fewer men than this with c >= 0.5 in a position: the flat prior of the club's status (placeholder, D30) */
    public static final int PRIOR_MIN_MEN = 3;
    /** 3.4 and D62 Q5: the flat prior by sourced club status, professional and amateur (placeholders, D30) */
    public static final double PRIOR_PRO = 0.35, PRIOR_AMATEUR = 0.25;

    /**
     * RAT-E5 (3.2, 3.4, D62): the R of a man with no evidence row (confidence 0): his club's mean R at his position
     * (men with confidence of 0.5 or more) less 0.15, floored at 0.15; with fewer than three such men a flat prior by
     * club status.
     *
     * @param sameLine the R of the club's evidenced men (confidence >= 0.5) at his position
     * @param amateur  true for a club whose sourced status is amateur
     */
    public static double priorR(List<Double> sameLine, boolean amateur) {
        if (sameLine == null || sameLine.size() < PRIOR_MIN_MEN) {
            return amateur ? PRIOR_AMATEUR : PRIOR_PRO;
        }
        double sum = 0;
        for (double r : sameLine) {
            sum += r;
        }
        return Math.max(PRIOR_FLOOR, sum / sameLine.size() - PRIOR_STEP);
    }

    /** the role lifts, then dribbling and football sense re-derived */
    private static void finish(Player player, List<String> roles, RandomSource rng) {
        for (String role : roles) {
            List<String> attrs = ROLES.get(role);
            if (attrs == null) {
                continue;
            }
            for (String attr : attrs) {
                set(player, attr, get(player, attr) + ROLE_MIN + rng.nextInt(ROLE_MAX - ROLE_MIN + 1));
            }
        }
        player.setDribbling(PlayerAttributeGenerator.deriveDribbling(player.getDexterity(), player.getAcceleration(),
                player.getTrickShots(), player.getSpeed()));
        // FUT-03: the roles lift football sense through perception, teamwork and concentration
        player.setFootballIq(PlayerAttributeGenerator.deriveFootballIq(player.getPerception(),
                player.getPositioning(), player.getTeamwork(), player.getConcentration()));
    }

    private static int get(Player p, String attr) {
        try {
            Method m = Player.class.getMethod("get" + Character.toUpperCase(attr.charAt(0)) + attr.substring(1));
            return Math.round((Float) m.invoke(p));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("unknown attribute " + attr, e);
        }
    }

    private static void set(Player p, String attr, int value) {
        int v = Math.min(23, Math.max(3, value));
        try {
            Method m = Player.class.getMethod("set" + Character.toUpperCase(attr.charAt(0)) + attr.substring(1),
                    Float.class);
            m.invoke(p, (float) v);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("unknown attribute " + attr, e);
        }
    }
}
