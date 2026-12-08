package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;

/**
 * POS-b (D31, playtest 261d58fe): the squad depth chart, "can the club field a side" and the slot a man without a
 * position takes read the club's own shape, not the 2-3-5: a 4-2-4 club's depth has four backs, two in midfield and
 * four up; a 2-3-5 club of 1888 reads as it always did.
 */
class SquadDepthShapeTests {

    private static long nextId = 1;

    private static Player at(Position pos) {
        Player p = new Player();
        p.setId(nextId++);
        p.setPosition(pos);
        return p;
    }

    private static Club clubOf(TeamShape shape, List<Player> men) {
        Club c = new Club();
        c.setId(nextId++);
        c.setPlayers(men);
        if (shape != null) {
            c.setTeamSheet(new TeamSheet(c.getId(), shape, ClubStyle.COMBINATION));
        }
        return c;
    }

    @Test
    void aFourTwoFourClubHasFourBacksTwoInMidfieldAndFourUp() {
        List<Player> men = new ArrayList<>();
        men.add(at(Position.GOALKEEPER));
        men.add(at(Position.GOALKEEPER));
        for (int i = 0; i < 3; i++) {
            men.add(at(Position.FULL_BACK));
        }
        men.add(at(Position.CENTRE_HALF));
        men.add(at(Position.CENTRE_HALF));
        for (int i = 0; i < 3; i++) {
            men.add(at(Position.WING_HALF));
        }
        men.add(at(Position.RIGHT_WING));
        men.add(at(Position.LEFT_WING));
        men.add(at(Position.STRIKER));
        men.add(at(Position.STRIKER));
        men.add(at(Position.CENTRE_FORWARD)); // an old word: a striker's place
        Club club = clubOf(TeamShape.FOUR_TWO_FOUR, men);

        assertEquals(TeamShape.FOUR_TWO_FOUR, ClubShape.of(club), "the sheet's shape is the club's");
        SquadDepth depth = SquadDepth.of(ClubShape.of(club), club.getPlayers(), AttributePlaceFit.INSTANCE);
        assertEquals(4, depth.lines().size(), "goal, defence, midfield, attack");
        assertEquals(1, depth.line(Position.Line.GOAL).need());
        assertEquals(4, depth.line(Position.Line.BACK).need(), "four defenders");
        assertEquals(2, depth.line(Position.Line.HALF).need(), "two in midfield");
        assertEquals(4, depth.line(Position.Line.FORWARD).need(), "four in attack");

        // the back line's places: two full backs and two centre-halves, each with its own men and cue
        Map<Position, SquadDepth.Place> backs = places(depth.line(Position.Line.BACK));
        assertEquals(2, backs.size());
        assertEquals(2, backs.get(Position.FULL_BACK).need());
        assertEquals(3, backs.get(Position.FULL_BACK).men().size());
        assertEquals(SquadDepth.Cue.NONE, backs.get(Position.FULL_BACK).cue(), "a third full back is cover");
        assertEquals(2, backs.get(Position.CENTRE_HALF).need());
        assertEquals(SquadDepth.Cue.BARE, backs.get(Position.CENTRE_HALF).cue(), "two centre-halves, none spare");
        // POS-c: a 1965 River Plate 4-2-4's depth names its places by the modern places of its country and day
        java.time.LocalDate river = java.time.LocalDate.of(1965, 4, 4);
        assertEquals(List.of("position_place_rb", "position_place_lb"), com.rndmodgames.futtoboru.engine.positions.PlacesFit
                .INSTANCE.labelKeys(Position.FULL_BACK, TeamShape.FOUR_TWO_FOUR, "argentina", river));
        assertEquals(List.of("position_place_cb"), com.rndmodgames.futtoboru.engine.positions.PlacesFit.INSTANCE
                .labelKeys(Position.CENTRE_HALF, TeamShape.FOUR_TWO_FOUR, "argentina", river));

        Map<Position, SquadDepth.Place> front = places(depth.line(Position.Line.FORWARD));
        assertEquals(3, front.get(Position.STRIKER).men().size(), "the centre-forward counts as a striker");
        assertEquals(SquadDepth.Cue.BARE, front.get(Position.RIGHT_WING).cue());
        assertTrue(depth.unplaced().isEmpty());

        // the squad fields its 4-2-4; a 2-3-5's five forwards it has, three half backs it has: the rules read its shape
        assertTrue(ClubShape.canField(TeamShape.FOUR_TWO_FOUR, men));
        men.removeIf(p -> p.getPosition() == Position.CENTRE_HALF);
        assertEquals(Position.Line.BACK, ClubShape.shortLine(TeamShape.FOUR_TWO_FOUR, men), "three backs for four places");
        assertTrue(ClubShape.canField(TeamShape.TWO_THREE_FIVE, men), "the same men field a 2-3-5");
    }

    @Test
    void aTwoThreeFiveClubIn1888IsUnchanged() {
        List<Player> men = new ArrayList<>();
        men.add(at(Position.GOALKEEPER));
        men.add(at(Position.FULL_BACK));
        men.add(at(Position.FULL_BACK));
        for (int i = 0; i < 4; i++) {
            men.add(at(Position.HALF_BACK));
        }
        for (Position f : new Position[] { Position.RIGHT_WING, Position.INSIDE_RIGHT, Position.CENTRE_FORWARD,
                Position.INSIDE_LEFT, Position.LEFT_WING, Position.CENTRE_FORWARD }) {
            men.add(at(f));
        }
        men.add(at(null));
        Club club = clubOf(null, men); // no sheet picked: the era's shape

        assertEquals(ClubShape.eraShape(null, club), ClubShape.of(club));
        TeamShape shape = ClubShape.eraShape(1888, null);
        assertEquals(TeamShape.TWO_THREE_FIVE, shape);
        SquadDepth depth = SquadDepth.of(shape, men, AttributePlaceFit.INSTANCE);
        int[] need = { 1, 2, 3, 5 };
        for (Position.Line line : Position.Line.values()) {
            SquadDepth.Line l = depth.line(line);
            assertEquals(need[line.ordinal()], l.need(), line + " places");
            long own = men.stream().filter(p -> p.getPosition() != null && p.getPosition().getLine() == line).count();
            assertEquals(own, l.men(), line + ": every man in the line of his own position");
        }
        assertEquals(SquadDepth.Cue.BARE, depth.line(Position.Line.BACK).cue());
        assertEquals(SquadDepth.Cue.NONE, depth.line(Position.Line.HALF).cue());
        assertEquals(1, depth.line(Position.Line.BACK).places().size(), "backs: one place, as before");
        assertEquals(1, depth.unplaced().size(), "the man with no position stays apart");
        assertEquals(PositionAssigner.canFieldTwoThreeFive(men), ClubShape.canField(TeamShape.TWO_THREE_FIVE, men));
    }

    @Test
    void anInsideForwardInAFourTwoFourCountsWhereHisAttributesSuit() {
        Player runner = at(Position.INSIDE_RIGHT);
        runner.setSpeed(18f);
        runner.setAcceleration(18f);
        runner.setDribbling(16f);
        runner.setKicking(6f);
        runner.setHeading(6f);
        Player shooter = at(Position.INSIDE_LEFT);
        shooter.setKicking(18f);
        shooter.setHeading(17f);
        shooter.setStrength(16f);
        shooter.setSpeed(6f);
        assertEquals(Position.RIGHT_WING, AttributePlaceFit.INSTANCE.placeFor(runner, TeamShape.FOUR_TWO_FOUR));
        assertEquals(Position.STRIKER, AttributePlaceFit.INSTANCE.placeFor(shooter, TeamShape.FOUR_TWO_FOUR));
        assertNull(AttributePlaceFit.INSTANCE.placeFor(at(null), TeamShape.FOUR_TWO_FOUR));
    }

    @Test
    void noShapePickedReadsTheErasShapeFromData() {
        assertEquals(TeamShape.TWO_THREE_FIVE, ClubShape.eraShape(1888, "england"));
        assertTrue(ClubShape.eraShape(1965, "england").modern(), "the 1965 gates offer the modern shapes");
    }

    @Test
    void menWithoutAPositionFillTheClubsShape() {
        List<Player> squad = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            squad.add(at(null));
        }
        assertEquals(11, PositionAssigner.fillMissing(squad, TeamShape.FOUR_TWO_FOUR));
        assertTrue(ClubShape.canField(TeamShape.FOUR_TWO_FOUR, squad));
        Map<Position, Integer> count = new TreeMap<>();
        for (Player p : squad) {
            count.merge(p.getPosition(), 1, Integer::sum);
        }
        assertEquals(2, count.get(Position.CENTRE_HALF));
        assertEquals(2, count.get(Position.FULL_BACK));
        assertEquals(2, count.get(Position.WING_HALF));
        assertEquals(2, count.get(Position.STRIKER));
        assertFalse(count.containsKey(Position.INSIDE_RIGHT), "no 2-3-5 slot in a 4-2-4");

        // "a forward" in the data: a 4-2-4's forward places, centre first; the 2-3-5's five as before
        assertEquals(List.of(Position.STRIKER, Position.RIGHT_WING, Position.LEFT_WING),
                GameData.forwardFillOrder(TeamShape.FOUR_TWO_FOUR));
        assertEquals(List.of(Position.CENTRE_FORWARD, Position.INSIDE_RIGHT, Position.INSIDE_LEFT, Position.RIGHT_WING,
                Position.LEFT_WING), GameData.forwardFillOrder(TeamShape.TWO_THREE_FIVE));
    }

    private static Map<Position, SquadDepth.Place> places(SquadDepth.Line line) {
        Map<Position, SquadDepth.Place> out = new TreeMap<>();
        for (SquadDepth.Place p : line.places()) {
            out.put(p.position(), p);
        }
        return out;
    }
}
