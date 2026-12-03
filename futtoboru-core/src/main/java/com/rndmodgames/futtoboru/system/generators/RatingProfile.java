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
 * A man without a rating keeps the generated attributes ({@link PlayerAttributeGenerator}).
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
