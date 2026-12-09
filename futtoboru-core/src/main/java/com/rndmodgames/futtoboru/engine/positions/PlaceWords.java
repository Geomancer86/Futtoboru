package com.rndmodgames.futtoboru.engine.positions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POS-c (D31, D80): the words of {@link Places} for every screen, letter and report that shows a position, and the
 * places of a shape's slots. Before a country's modern row every answer is the stored position's own word, so the old
 * game reads exactly as before.
 *
 * <p>A shape's slot reads the day's places of its position: a sided place first (the first full back of a shape is
 * the right back, the second the left back), then the others in set order (the first half back slot holds, the rest
 * are central midfielders; a third full back is a centre back). No man is needed: it is the shape's own naming.
 */
public final class PlaceWords {

    private PlaceWords() {
    }

    /** @return the day of the game being played (null: none, the old places) */
    public static LocalDate today() {
        com.rndmodgames.futtoboru.system.SaveGame g = com.rndmodgames.futtoboru.engine.era.EraRules.currentGame();
        return g != null && g.getGameDate() != null ? g.getGameDate().toLocalDate() : null;
    }

    /** @return the player's club in the game being played (whose eyes a list, a report or a letter reads by) */
    public static Club desk() {
        com.rndmodgames.futtoboru.system.SaveGame g = com.rndmodgames.futtoboru.engine.era.EraRules.currentGame();
        return g != null ? g.getCurrentClub() : null;
    }

    /**
     * @return his place's name on the game day as the player's club reads it (its country; its own men by its squad):
     *         the lists, reports and letters of the desk
     */
    public static String name(Player p) {
        return name(p, desk(), today());
    }

    /** @return his place's short form on the game day as the player's club reads it */
    public static String abbreviation(Player p) {
        return abbreviation(p, desk(), today());
    }

    /** {@link #name(Player, Club, LocalDate)} on the game day. */
    public static String name(Player p, Club club) {
        return name(p, club, today());
    }

    /** {@link #abbreviation(Player, Club, LocalDate)} on the game day. */
    public static String abbreviation(Player p, Club club) {
        return abbreviation(p, club, today());
    }

    /** {@link #name(Player, String, LocalDate)} on the game day. */
    public static String name(Player p, String country) {
        return name(p, country, today());
    }

    /** {@link #abbreviation(Player, String, LocalDate)} on the game day. */
    public static String abbreviation(Player p, String country) {
        return abbreviation(p, country, today());
    }

    /** @return his place's name on {@code day} for his club's country ("Unknown" without a position) */
    public static String name(Player p, Club club, LocalDate day) {
        return text(Places.of(p, club, day), day);
    }

    /** @return his place's name on {@code day} in {@code country} (data id), read alone */
    public static String name(Player p, String country, LocalDate day) {
        return text(Places.of(p, country, day), day);
    }

    /** @return his place's short form ({@code CB}; empty without a position) for his club's country */
    public static String abbreviation(Player p, Club club, LocalDate day) {
        Place place = Places.of(p, club, day);
        return place == null ? "" : LanguageModLoader.getValue(place.abbreviationKey());
    }

    /** @return his place's short form in {@code country}, read alone (empty without a position) */
    public static String abbreviation(Player p, String country, LocalDate day) {
        Place place = Places.of(p, country, day);
        return place == null ? "" : LanguageModLoader.getValue(place.abbreviationKey());
    }

    /** @return the name of a bare position (a trial, a letter) on {@code day} in {@code country}: its first place */
    public static String name(Position position, String country, LocalDate day) {
        if (position == null) {
            return LanguageModLoader.getValue("position_unknown");
        }
        return LanguageModLoader.getValue(of(position, country, day).labelKey(day));
    }

    /** {@link #name(Position, String, LocalDate)} for a club's country. */
    public static String name(Position position, Club club, LocalDate day) {
        return name(position, CountryContext.of(club), day);
    }

    /** @return the first place a bare position reads on {@code day} in {@code country} (its first slot's place) */
    public static Place of(Position position, String country, LocalDate day) {
        return slots(List.of(position), country, day).get(0);
    }

    /**
     * @param slots   a shape's slot positions (slot 0 the keeper)
     * @param country the club's country (data id, null: none)
     * @param day     the game day (null: the old places)
     * @return the place of each slot, one per slot, in order
     */
    public static List<Place> slots(List<Position> slots, String country, LocalDate day) {
        List<Place> set = Places.placesAt(day, country);
        Map<Position, Integer> seen = new EnumMap<>(Position.class);
        List<Place> out = new ArrayList<>(slots.size());
        for (Position slot : slots) {
            if (slot == null) {
                out.add(null);
                continue;
            }
            int k = seen.merge(slot, 1, Integer::sum) - 1;
            out.add(slotPlace(set, slot, k));
        }
        return out;
    }

    /**
     * @return the names of a sheet's slots in order (an empty name for a null slot): {@link #slots} in words
     */
    public static List<String> slotNames(List<Position> slots, String country, LocalDate day) {
        List<String> out = new ArrayList<>(slots.size());
        for (Place p : slots(slots, country, day)) {
            out.add(p == null ? "" : LanguageModLoader.getValue(p.labelKey(day)));
        }
        return out;
    }

    /** @return the short form (DM, CM, ST) of each slot's place, the era's own; the full name when it has no short form */
    public static List<String> slotAbbreviations(List<Position> slots, String country, LocalDate day) {
        List<String> out = new ArrayList<>(slots.size());
        for (Place p : slots(slots, country, day)) {
            if (p == null) {
                out.add("");
                continue;
            }
            String abbr = LanguageModLoader.getValue(p.abbreviationKey());
            out.add(abbr == null || abbr.isBlank() || abbr.equals(p.abbreviationKey())
                    ? LanguageModLoader.getValue(p.labelKey(day)) : abbr);
        }
        return out;
    }

    /** The {@code k}-th slot of {@code position} in a shape: sided places right then left, then the others in order. */
    private static Place slotPlace(List<Place> set, Position position, int k) {
        List<Place> sided = new ArrayList<>();
        List<Place> other = new ArrayList<>();
        Place right = null;
        Place left = null;
        for (Place p : set) {
            if (!p.from().contains(position)) {
                continue;
            }
            if ("right".equals(p.side()) && right == null) {
                right = p;
            } else if ("left".equals(p.side()) && left == null) {
                left = p;
            } else if (p.side() == null) {
                other.add(p);
            }
        }
        if (right != null) {
            sided.add(right);
        }
        if (left != null) {
            sided.add(left);
        }
        if (sided.isEmpty() && other.isEmpty()) {
            return Place.own(position);
        }
        if (k < sided.size()) {
            return sided.get(k);
        }
        if (other.isEmpty()) {
            return sided.get(sided.size() - 1);
        }
        // a sided position's centre place is its third slot; a position of several plain places takes them in order
        int i = sided.isEmpty() ? k : k - sided.size();
        return other.get(Math.min(i, other.size() - 1));
    }

    private static String text(Place place, LocalDate day) {
        return LanguageModLoader.getValue(place == null ? "position_unknown" : place.labelKey(day));
    }
}
