package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.ToDoubleFunction;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SelectionMode;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * XI-ROTATE: the selection modes fill a <b>legal</b> eleven (exactly eleven, one keeper, every line of the shape
 * filled) and are deterministic for a fixed squad (same eleven whatever the order of the men, and twice over). The
 * fatigue modes rest tired men; By-the-line keeps every man in his own line. Made-up squads, no game data: the
 * condition comes from a function the test controls, so no dice and no database are in play.
 */
class SelectionModesTests {

    /** condition read straight off the player (100 when unset): the test sets the fatigue it wants. */
    private static final ToDoubleFunction<Player> CONDITION = p -> p.getCondition() != null ? p.getCondition() : 100.0;

    private static Player player(long id, Position pos, float rating, double condition) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Test");
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(pos);
        p.setCondition(condition);
        Float r = rating;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setTackling(r); p.setMarking(r); p.setHeading(r); p.setStrength(r);
        p.setPositioning(r); p.setKicking(r); p.setPassing(r); p.setTeamwork(r); p.setEndurance(r); p.setStamina(r);
        p.setDribbling(r); p.setSpeed(r); p.setAcceleration(r); p.setTrickShots(r); p.setOneTwos(r);
        p.setLongShots(r); p.setDexterity(r); p.setLeadership(r); p.setDetermination(r);
        return p;
    }

    /** A 15-man squad with a surplus in every line, all fresh (condition 100) unless the test changes a man. */
    private static List<Player> squad() {
        List<Player> men = new ArrayList<>();
        long id = 1;
        men.add(player(id++, Position.GOALKEEPER, 14, 100));
        men.add(player(id++, Position.GOALKEEPER, 10, 100));
        men.add(player(id++, Position.FULL_BACK, 14, 100));
        men.add(player(id++, Position.FULL_BACK, 13, 100));
        men.add(player(id++, Position.FULL_BACK, 11, 100));
        men.add(player(id++, Position.HALF_BACK, 15, 100));
        men.add(player(id++, Position.HALF_BACK, 14, 100));
        men.add(player(id++, Position.HALF_BACK, 13, 100));
        men.add(player(id++, Position.HALF_BACK, 11, 100));
        men.add(player(id++, Position.RIGHT_WING, 15, 100));
        men.add(player(id++, Position.INSIDE_RIGHT, 14, 100));
        men.add(player(id++, Position.CENTRE_FORWARD, 14, 100));
        men.add(player(id++, Position.INSIDE_LEFT, 13, 100));
        men.add(player(id++, Position.LEFT_WING, 12, 100));
        men.add(player(id++, Position.CENTRE_FORWARD, 10, 100));
        return men;
    }

    private static TeamSheet fill(List<Player> men, SelectionMode mode) {
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, null);
        SelectionModes.fill(sheet, men, mode, CONDITION, null);
        return sheet;
    }

    /** exactly eleven men, one keeper, and every line of the shape filled to its places. */
    private static void assertLegal(TeamSheet sheet) {
        assertEquals(TeamShape.SLOTS, sheet.selectedCount(), "exactly eleven");
        assertNotNull(sheet.getPlayerId(0), "a keeper in goal");
        TeamShape shape = sheet.getShape();
        for (Position.Line line : Position.Line.values()) {
            int want = shape.count(line);
            int have = 0;
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                if (shape.slot(s).getLine() == line && sheet.getPlayerId(s) != null) {
                    have++;
                }
            }
            assertEquals(want, have, "line " + line + " filled");
        }
    }

    @Test
    void everyModeFillsALegalElevenAndStampsItself() {
        for (SelectionMode mode : SelectionMode.values()) {
            TeamSheet sheet = fill(squad(), mode);
            assertLegal(sheet);
            assertEquals(mode, sheet.getSelectionMode(), "the mode is stamped on the sheet: " + mode);
        }
    }

    @Test
    void everyModeIsDeterministicWhateverTheOrderOfTheMen() {
        for (SelectionMode mode : SelectionMode.values()) {
            List<Player> a = squad();
            TeamSheet first = fill(a, mode);
            TeamSheet again = fill(a, mode);
            assertEquals(first.getPlayerIds(), again.getPlayerIds(), "same squad, same eleven twice: " + mode);
            List<Player> shuffled = squad();
            Collections.reverse(shuffled);
            TeamSheet other = fill(shuffled, mode);
            assertEquals(first.getPlayerIds(), other.getPlayerIds(), "order of the men does not matter: " + mode);
        }
    }

    @Test
    void restTheTiredBenchesATiredStarterForAFreshReserve() {
        List<Player> men = squad();
        // the first-choice keeper (id 1, rating 14) is jaded; the reserve keeper (id 2, rating 10) is fresh
        men.get(0).setCondition(35.0);
        // Best XI still plays the stronger, tired keeper
        assertEquals(Long.valueOf(1L), fill(men, SelectionMode.BEST_XI).getPlayerId(0), "best eleven keeps the star");
        // Rest the tired drops him for the fresh reserve
        assertEquals(Long.valueOf(2L), fill(men, SelectionMode.REST_TIRED).getPlayerId(0),
                "rest-the-tired rests the jaded keeper");
        // and still fields a legal eleven
        assertLegal(fill(men, SelectionMode.REST_TIRED));
    }

    @Test
    void rotationPrefersTheFresherManWhenTheyAreClose() {
        List<Player> men = squad();
        // the two full-back places: id 3 (rating 14) spent, id 4 (rating 13) and id 5 (rating 11) fresh
        men.get(2).setCondition(20.0);
        List<Long> best = backIds(fill(men, SelectionMode.BEST_XI));
        List<Long> rota = backIds(fill(men, SelectionMode.ROTATION));
        assertTrue(best.contains(3L), "best eleven plays the strongest back though he is spent");
        assertTrue(!rota.contains(3L), "rotation rests the spent back for the fresher pair: " + rota);
        assertLegal(fill(men, SelectionMode.ROTATION));
    }

    @Test
    void byTheLineKeepsEveryManInHisOwnLine() {
        TeamSheet sheet = fill(squad(), SelectionMode.BY_LINE);
        assertLegal(sheet);
        List<Player> men = squad();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Position natural = men.stream().filter(p -> p.getId().equals(id)).findFirst().get().getPosition();
            assertEquals(sheet.position(s).getLine(), natural.getLine(),
                    "slot " + s + " filled from its own line");
        }
    }

    private static List<Long> backIds(TeamSheet sheet) {
        List<Long> out = new ArrayList<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (sheet.position(s).getLine() == Position.Line.BACK && sheet.getPlayerId(s) != null) {
                out.add(sheet.getPlayerId(s));
            }
        }
        return out;
    }
}
