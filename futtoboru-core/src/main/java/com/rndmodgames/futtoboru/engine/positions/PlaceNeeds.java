package com.rndmodgames.futtoboru.engine.positions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.country.CountryContext;

/**
 * POS-c (D31 AI parity, D80): what a club's shape asks for place by place in a modern era, and the place it is short
 * of. A 1965 4-2-4 asks for a right back, two centre backs, a left back, a holding and a central midfielder, two
 * wingers and two strikers; a club whose men read as two full backs and one centre back is short of a centre back, and
 * an AI club looks for one first, as the player would. Before a country's modern row nothing here applies (the old
 * game reads lines, as before): {@link #shortPlace} answers null.
 */
public final class PlaceNeeds {

    private PlaceNeeds() {
    }

    /** @return how many of each place (by id) the shape's slots ask for on {@code day} in {@code country}, slot order */
    public static Map<String, Integer> asked(TeamShape shape, String country, LocalDate day) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Place p : PlaceWords.slots(shape.slots(), country, day)) {
            out.merge(p.id(), 1, Integer::sum);
        }
        return out;
    }

    /** @return how many men of the squad read as each place (by id) on {@code day} in {@code country} */
    public static Map<String, Integer> held(List<Player> squad, String country, LocalDate day) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Place p : Places.ofSquad(squad, country, day).values()) {
            out.merge(p.id(), 1, Integer::sum);
        }
        return out;
    }

    /**
     * @param club  the club (its men, its country)
     * @param shape the shape it plays (ClubShape)
     * @param day   the game day
     * @return the first place of the shape (slot order) the club has fewer men for than the shape fields, or null
     *         (none short, or not a modern era for its country)
     */
    public static Place shortPlace(Club club, TeamShape shape, LocalDate day) {
        if (club == null || shape == null) {
            return null;
        }
        String country = CountryContext.of(club);
        if (!Places.modernAt(day, country)) {
            return null;
        }
        Map<String, Integer> held = held(club.getPlayers(), country, day);
        Map<String, Integer> asked = new LinkedHashMap<>();
        for (Place p : PlaceWords.slots(shape.slots(), country, day)) {
            int n = asked.merge(p.id(), 1, Integer::sum);
            if (held.getOrDefault(p.id(), 0) < n) {
                return p;
            }
        }
        return null;
    }

    /**
     * @return {@code ranked} with the men who would play {@code gap} for the club first (each group keeps its order);
     *         the list as given when {@code gap} is null
     */
    public static List<Player> gapFirst(List<Player> ranked, Club club, Place gap, LocalDate day) {
        if (gap == null || ranked == null) {
            return ranked;
        }
        String country = CountryContext.of(club);
        List<Player> first = new ArrayList<>();
        List<Player> rest = new ArrayList<>();
        for (Player p : ranked) {
            Place at = Places.of(p, country, day);
            (at != null && at.id().equals(gap.id()) ? first : rest).add(p);
        }
        first.addAll(rest);
        return first;
    }
}
