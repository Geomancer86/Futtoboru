package com.rndmodgames.futtoboru.engine.positions;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * POS-a (D31, D80): the one resolver for the place a man is shown and played in. His stored {@link Position} (a fact
 * of his season, never changed here) is read through the set of places that holds on the day for his club's country
 * ({@code era/positions.json}, {@link CountryContext}); no country is assumed: a man of no country reads the rows
 * with none. In a modern set a full back is a right or left back, a half back a holding or central midfielder, an
 * inside forward an attacking midfielder; where two places read one position his own skills choose (no dice), and the
 * full backs of a squad share the two sides. Before any modern row the old places hold exactly as before.
 *
 * <p>Other lanes call {@link #of(Player, Club, LocalDate)} (one man) or {@link #ofSquad(List, String, LocalDate)} (a
 * squad); {@link #placesAt} lists the day's places (squad depth, AI).
 */
public final class Places {

    /** Core-only table for a call with no loaded game data (a unit test, a tool). */
    private static PositionEra classpath;

    private Places() {
    }

    /**
     * @param player the man (null: null)
     * @param club   his club (null: no country); when it holds him, his squad's sides are shared out
     * @param date   the game day (null: the old places)
     * @return his place on {@code date}, or null when he has no position
     */
    public static Place of(Player player, Club club, LocalDate date) {
        if (player == null || player.getPosition() == null) {
            return null;
        }
        String country = CountryContext.of(club);
        if (club != null && club.getPlayers() != null && club.getPlayers().contains(player)) {
            Place p = ofSquad(club.getPlayers(), country, date).get(player);
            if (p != null) {
                return p;
            }
        }
        return of(player, country, date);
    }

    /** @return his place on {@code date} in {@code country} (data id, null = no country), read alone (no squad) */
    public static Place of(Player player, String country, LocalDate date) {
        if (player == null || player.getPosition() == null) {
            return null;
        }
        List<Place> choices = choices(placesAt(date, country), player.getPosition());
        if (choices.isEmpty()) {
            return Place.own(player.getPosition());
        }
        return pick(choices, player, sideOf(player));
    }

    /**
     * @return the place of every man of the squad with a position (by identity). Where a position reads both sided
     *         places and others (a full back: right back, left back or centre back), the two men of it who lean most
     *         to the sided places always take one (FIX-CB65: a squad keeps two full backs); the men of a sided place
     *         go to their own side (see {@link #sideOf}) unless that side already has more of them. Squad order breaks
     *         ties.
     */
    public static Map<Player, Place> ofSquad(List<Player> squad, String country, LocalDate date) {
        Map<Player, Place> out = new IdentityHashMap<>();
        if (squad == null) {
            return out;
        }
        List<Place> set = placesAt(date, country);
        Map<Position, List<Player>> byPosition = new EnumMap<>(Position.class);
        for (Player p : squad) {
            if (p != null && p.getPosition() != null) {
                byPosition.computeIfAbsent(p.getPosition(), k -> new ArrayList<>()).add(p);
            }
        }
        for (Map.Entry<Position, List<Player>> e : byPosition.entrySet()) {
            List<Place> choices = choices(set, e.getKey());
            List<Place> sided = new ArrayList<>();
            for (Place c : choices) {
                if (c.side() != null) {
                    sided.add(c);
                }
            }
            Set<Player> wide = Collections.newSetFromMap(new IdentityHashMap<>());
            if (!sided.isEmpty() && sided.size() < choices.size()) {
                List<Player> lean = new ArrayList<>(e.getValue());
                lean.sort((a, b) -> Integer.compare(lean(choices, b), lean(choices, a))); // stable: squad order
                wide.addAll(lean.subList(0, Math.min(2, lean.size())));
            }
            int right = 0;
            int left = 0;
            for (Player p : e.getValue()) {
                if (choices.isEmpty()) {
                    out.put(p, Place.own(p.getPosition()));
                    continue;
                }
                String side = sideOf(p);
                if ("right".equals(side) && right > left) {
                    side = "left";
                } else if ("left".equals(side) && left > right) {
                    side = "right";
                }
                Place place = pick(wide.contains(p) ? sided : choices, p, side);
                if ("right".equals(place.side())) {
                    right++;
                } else if ("left".equals(place.side())) {
                    left++;
                }
                out.put(p, place);
            }
        }
        return out;
    }

    /** How much more a man suits the position's sided places than its others (best skill sums). */
    private static int lean(List<Place> choices, Player p) {
        int sided = Integer.MIN_VALUE;
        int other = Integer.MIN_VALUE;
        for (Place c : choices) {
            int score = score(c, p);
            if (c.side() != null) {
                sided = Math.max(sided, score);
            } else {
                other = Math.max(other, score);
            }
        }
        return sided - other;
    }

    /** @return the places of the set that holds on {@code date} for {@code country} (null date: the old places) */
    public static List<Place> placesAt(LocalDate date, String country) {
        return table().placesAt(date, country);
    }

    /** TAC66-09: the places of every set of the table (roles name a place kind by id; the slot's stored position decides). */
    public static List<Place> allPlaces() {
        return table().allPlaces();
    }

    /** @return true when the day's set for {@code country} is a modern one (its places are not the old words) */
    public static boolean modernAt(LocalDate date, String country) {
        for (Place p : placesAt(date, country)) {
            if (p.modern()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The man's natural side, as {@code PositionAssigner.forGenerated} gives a forward his: right when his dexterity
     * (rounded, 10 when unknown) is even, else left. Whole numbers, no dice.
     */
    public static String sideOf(Player p) {
        return w(p.getDexterity()) % 2 == 0 ? "right" : "left";
    }

    private static List<Place> choices(List<Place> set, Position position) {
        List<Place> out = new ArrayList<>();
        for (Place p : set) {
            if (p.from().contains(position)) {
                out.add(p);
            }
        }
        return out;
    }

    private static Place pick(List<Place> choices, Player player, String side) {
        if (choices.size() == 1) {
            return choices.get(0);
        }
        Place best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Place p : choices) {
            if (p.side() != null && !p.side().equals(side)) {
                continue;
            }
            int score = score(p, player);
            if (best == null || score > bestScore) {
                best = p;
                bestScore = score;
            }
        }
        return best != null ? best : choices.get(0);
    }

    private static int score(Place place, Player player) {
        int score = 0;
        for (String skill : place.skills()) {
            score += w(skill(player, skill));
        }
        return score;
    }

    private static Float skill(Player p, String name) {
        return switch (name) {
        case "positioning" -> p.getPositioning();
        case "teamwork" -> p.getTeamwork();
        case "concentration" -> p.getConcentration();
        case "perception" -> p.getPerception();
        case "leadership" -> p.getLeadership();
        case "areaControl" -> p.getAreaControl();
        default -> TrainingDrift.get(p, name);
        };
    }

    private static int w(Float v) {
        return v == null ? 10 : Math.round(v);
    }

    /** The loaded game's table (core and mods), else the core file from the classpath. */
    static PositionEra table() {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null && data.positionEra() != null) {
            return data.positionEra();
        }
        synchronized (Places.class) {
            if (classpath == null) {
                classpath = readClasspath();
            }
            return classpath;
        }
    }

    private static PositionEra readClasspath() {
        try (InputStream in = Places.class.getClassLoader().getResourceAsStream(GameData.POSITIONS_FILE)) {
            if (in == null) {
                return PositionEra.EMPTY;
            }
            return PositionEra.parse(List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (IOException | RuntimeException e) {
            return PositionEra.EMPTY;
        }
    }
}
