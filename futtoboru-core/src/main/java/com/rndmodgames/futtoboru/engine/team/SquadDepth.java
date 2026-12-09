package com.rndmodgames.futtoboru.engine.team;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * POS-b (D31, playtest 261d58fe): the squad read down the lines of the club's own shape ({@link ClubShape}): one line
 * per line of the shape (a 4-2-4: one keeper, four backs, two in midfield, four up), each line's places with what the
 * shape asks of each (a 4-2-4's backs: two full backs and two centre-halves), each place's men best to worst by a
 * {@link PlaceFit}, and a cue where a place or a line is empty, short, or bare of cover. Men with no position are kept
 * apart. No dice, no new number: the ratings are the team sheet's (placeholder, D30).
 */
public final class SquadDepth {

    /** What a place or line looks like against what the shape asks of it. */
    public enum Cue {
        /** nobody */
        EMPTY,
        /** fewer than the shape needs */
        SHORT,
        /** exactly the shape's need, none in reserve */
        BARE,
        /** cover to spare */
        NONE
    }

    /** One place of the shape: the position, how many of it the shape fields, its men best to worst, the cue. */
    public record Place(Position position, int need, List<Player> men, Cue cue) {
    }

    /** One line of the shape: its places, how many it fields, every man in it, the cue for the line. */
    public record Line(Position.Line line, int need, List<Place> places, int men, Cue cue) {
    }

    private final TeamShape shape;
    private final List<Line> lines;
    private final List<Player> unplaced;

    private SquadDepth(TeamShape shape, List<Line> lines, List<Player> unplaced) {
        this.shape = shape;
        this.lines = lines;
        this.unplaced = unplaced;
    }

    /**
     * @param shape the club's shape (null: the 2-3-5)
     * @param squad its men
     * @param fit   where a man counts and how well he plays there
     */
    public static SquadDepth of(TeamShape shape, List<Player> squad, PlaceFit fit) {
        TeamShape s = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        PlaceFit f = fit != null ? fit : AttributePlaceFit.INSTANCE;
        // the shape's places, line by line, each kind once, in slot order
        Map<Position, List<Player>> byPlace = new LinkedHashMap<>();
        for (Position slot : s.slots()) {
            byPlace.putIfAbsent(slot, new ArrayList<>());
        }
        List<Player> unplaced = new ArrayList<>();
        if (squad != null) {
            for (Player p : squad) {
                if (p == null) {
                    continue;
                }
                Position place = f.placeFor(p, s);
                if (place == null || !byPlace.containsKey(place)) {
                    unplaced.add(p);
                } else {
                    byPlace.get(place).add(p);
                }
            }
        }
        List<Line> lines = new ArrayList<>();
        for (Position.Line line : Position.Line.values()) {
            int need = s.count(line);
            if (need == 0) {
                continue;
            }
            List<Place> places = new ArrayList<>();
            int men = 0;
            for (Map.Entry<Position, List<Player>> e : byPlace.entrySet()) {
                if (e.getKey().getLine() != line) {
                    continue;
                }
                Position place = e.getKey();
                List<Player> sorted = new ArrayList<>(e.getValue());
                sorted.sort(Comparator.comparingDouble((Player p) -> -f.fit(p, place))); // stable: squad order on ties
                int placeNeed = count(s, place);
                places.add(new Place(place, placeNeed, Collections.unmodifiableList(sorted), cue(sorted.size(), placeNeed)));
                men += sorted.size();
            }
            lines.add(new Line(line, need, Collections.unmodifiableList(places), men, cue(men, need)));
        }
        return new SquadDepth(s, Collections.unmodifiableList(lines), Collections.unmodifiableList(unplaced));
    }

    /** @return the cue for {@code men} against a need of {@code need} */
    public static Cue cue(int men, int need) {
        if (men == 0) {
            return Cue.EMPTY;
        }
        if (men < need) {
            return Cue.SHORT;
        }
        return men == need ? Cue.BARE : Cue.NONE;
    }

    private static int count(TeamShape shape, Position place) {
        int n = 0;
        for (Position p : shape.slots()) {
            n += p == place ? 1 : 0;
        }
        return n;
    }

    public TeamShape shape() {
        return shape;
    }

    /** The shape's lines, goal to the front (only the lines it fields). */
    public List<Line> lines() {
        return lines;
    }

    /** @return the line {@code line}, or null when the shape fields none */
    public Line line(Position.Line line) {
        for (Line l : lines) {
            if (l.line() == line) {
                return l;
            }
        }
        return null;
    }

    /** Men nothing places (no position in the data). */
    public List<Player> unplaced() {
        return unplaced;
    }
}
