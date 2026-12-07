package com.rndmodgames.futtoboru.match.ecs.body;

import java.util.ArrayList;
import java.util.List;

/**
 * One side for the body simulation: the shape, its places ({@link Lineup}) and one {@link AthleteInputs} per slot, in
 * slot order (slot 0 = keeper when the side has one). Eleven a side plays the shape's own places; ENG-NVN small sides
 * ({@link #smallSided}) play {@link Lineup#small} and keep the shape only as their nominal one. Stand-in for the team
 * sheet of the V2 {@code MatchInput} (E-17).
 *
 * <p>SUB-05a (D73): {@link #bench} names the substitutes, in bench order. They are created at kick-off as inactive
 * entities off the field ({@link BenchComponent}: no body, never simulated, but in the state hash); empty for every
 * match before 1965, which then spawns exactly as before. SUB-05b brings one on.
 */
public record TeamSheet(Shape shape, List<AthleteInputs> players, Lineup lineup, List<AthleteInputs> bench) {

    public TeamSheet {
        if (shape == null || players == null || lineup == null || players.size() != lineup.size()) {
            throw new IllegalArgumentException("a shape, a lineup and one player per slot are required");
        }
        players = List.copyOf(players);
        bench = bench == null ? List.of() : List.copyOf(bench);
    }

    /** No substitutes named. */
    public TeamSheet(Shape shape, List<AthleteInputs> players, Lineup lineup) {
        this(shape, players, lineup, List.of());
    }

    /** SUB-05a: the same side with {@code substitutes} on its bench (null or empty: none). */
    public TeamSheet withBench(List<AthleteInputs> substitutes) {
        if ((substitutes == null || substitutes.isEmpty()) && bench.isEmpty()) {
            return this;
        }
        return new TeamSheet(shape, players, lineup, substitutes);
    }

    /** Eleven in {@code shape}'s places. */
    public TeamSheet(Shape shape, List<AthleteInputs> players) {
        this(shape, players, shape == null ? null : Lineup.of(shape));
        if (this.players.size() != 11) {
            throw new IllegalArgumentException("a shape and 11 players are required");
        }
    }

    /** ENG-NVN: a small side of {@code players.size()} men, a keeper in slot 0 when {@code keeper}. */
    public static TeamSheet smallSided(List<AthleteInputs> players, boolean keeper) {
        if (players == null) {
            throw new IllegalArgumentException("players are required");
        }
        return new TeamSheet(Shape.TWO_THREE_FIVE, players, Lineup.small(players.size(), keeper));
    }

    /** Number of men. */
    public int size() {
        return players.size();
    }

    /** Eleven average players ({@link AthleteInputs#stub}) in the positions of {@code shape}. */
    public static TeamSheet stub(Shape shape) {
        List<AthleteInputs> list = new ArrayList<>(11);
        for (Shape.Slot s : shape.slots()) {
            list.add(AthleteInputs.stub(s.position()));
        }
        return new TeamSheet(shape, list);
    }

    /** ENG-NVN: {@code n} average players in the places of {@link Lineup#small}. */
    public static TeamSheet stubSmall(int n, boolean keeper) {
        Lineup l = Lineup.small(n, keeper);
        List<AthleteInputs> list = new ArrayList<>(n);
        for (Shape.Slot s : l.slots()) {
            list.add(AthleteInputs.stub(s.position()));
        }
        return new TeamSheet(Shape.TWO_THREE_FIVE, list, l);
    }
}
