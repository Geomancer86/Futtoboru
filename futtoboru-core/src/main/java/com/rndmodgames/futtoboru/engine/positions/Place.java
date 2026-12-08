package com.rndmodgames.futtoboru.engine.positions;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.Position;

/**
 * POS-a: a place a man is shown in on a given day, from {@code era/positions.json}: its id ({@code cb}, or a stored
 * position's data id for the old places), its line, the stored positions it is read from, the skills that choose it
 * over another place read from the same position, and its side ({@code right} / {@code left}, or null).
 *
 * @param id     the place id within its set
 * @param line   goal, defence, midfield or attack
 * @param from   the stored positions this place reads
 * @param skills attribute names whose sum chooses between places of one position (empty: no choice by skill)
 * @param side   {@code right}, {@code left} or null
 */
public record Place(String id, Line line, List<Position> from, List<String> skills, String side) {

    /** The lines of every era's places (the 2-3-5's backs are the defence, its half backs the midfield). */
    public enum Line {
        GOAL, DEFENCE, MIDFIELD, ATTACK;

        /** @return the line of an old place */
        public static Line of(Position.Line line) {
            return switch (line) {
            case GOAL -> GOAL;
            case BACK -> DEFENCE;
            case HALF -> MIDFIELD;
            case FORWARD -> ATTACK;
            };
        }
    }

    public Place {
        from = from == null ? List.of() : List.copyOf(from);
        skills = skills == null ? List.of() : List.copyOf(skills);
    }

    /** @return the old place itself, as a place (its own word, its own line) */
    public static Place own(Position p) {
        return new Place(p.getDataId(), Line.of(p.getLine()), List.of(p), List.of(), null);
    }

    /** @return the stored position this place is the old word of (its id is that position's data id), or null */
    public Position position() {
        for (Position p : from) {
            if (p.getDataId().equals(id)) {
                return p;
            }
        }
        return null;
    }

    /** @return true for a place of a later set (not an old position's own word) */
    public boolean modern() {
        return position() == null;
    }

    /** @return the language key of the place's name on {@code date} (an old place keeps its position's word) */
    public String labelKey(LocalDate date) {
        Position own = position();
        return own != null ? own.labelKey(date) : "position_place_" + key();
    }

    /** @return the language key of the place's short form ({@code CB}; an old place keeps its position's) */
    public String abbreviationKey() {
        Position own = position();
        return own != null ? "position_abbr_" + own.name().toLowerCase(Locale.ROOT) : "position_abbr_place_" + key();
    }

    private String key() {
        return id.replace('-', '_').toLowerCase(Locale.ROOT);
    }
}
