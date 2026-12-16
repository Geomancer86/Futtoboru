package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.Json;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import com.rndmodgames.localization.BundleFragments;

/** TAC65-01: Positions v2 (START_1965.md §5): new places, aliases, era words, old saves. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PositionV2Tests {

    private static final LocalDate SEASON_1888 = LocalDate.of(1888, 9, 8);
    private static final LocalDate SEASON_1965 = LocalDate.of(1965, 8, 21);

    @Test
    void theNewPlacesHaveTheirIdsAndLines() {
        assertEquals("centre-half", Position.CENTRE_HALF.getDataId());
        assertEquals(Position.Line.BACK, Position.CENTRE_HALF.getLine());
        assertEquals("libero", Position.SWEEPER.getDataId());
        assertEquals(Position.Line.BACK, Position.SWEEPER.getLine());
        assertEquals("wing-half", Position.WING_HALF.getDataId());
        assertEquals(Position.Line.HALF, Position.WING_HALF.getLine());
        assertEquals("striker", Position.STRIKER.getDataId());
        assertEquals(Position.Line.FORWARD, Position.STRIKER.getLine());
        for (Position p : Position.values()) {
            assertEquals(p, Position.fromDataId(p.getDataId()), p.name());
        }
    }

    @Test
    void theOldPlacesKeepTheirOrdinalsAndNames() {
        // saves store the enum name; the ECS snapshot stores the ordinal: the eight 1888 places never move
        String[] old = { "GOALKEEPER", "FULL_BACK", "HALF_BACK", "RIGHT_WING", "INSIDE_RIGHT", "CENTRE_FORWARD",
                "INSIDE_LEFT", "LEFT_WING" };
        for (int i = 0; i < old.length; i++) {
            Position p = Position.valueOf(old[i]);
            assertEquals(i, p.ordinal(), old[i]);
            assertFalse(p.isV2(), old[i]);
        }
        assertEquals(12, Position.values().length);
    }

    @Test
    void theAliasTableReadsStagedWordsByEra() {
        // old-era reading (and no date)
        assertEquals(Position.FULL_BACK, Position.fromDataId("defender"));
        assertEquals(Position.HALF_BACK, Position.fromDataId("midfielder"));
        assertEquals(Position.INSIDE_RIGHT, Position.fromDataId("inside-forward"));
        assertEquals(Position.FULL_BACK, Position.fromDataId("fullback"));
        assertEquals(Position.HALF_BACK, Position.fromDataId("halfback"));
        assertEquals(Position.CENTRE_HALF, Position.fromDataId("centre-back"));
        assertNull(Position.fromDataId("forward"), "line only (POS-91): the squad gives the slot");
        assertNull(Position.fromDataId("wizard"));
        assertNull(Position.fromDataId(null));
        assertEquals(Position.HALF_BACK, Position.fromDataId("midfielder", SEASON_1888));
        assertNull(Position.fromDataId("forward", SEASON_1888));
        assertEquals(Position.HALF_BACK, Position.fromDataId("midfielder", null));
        // from 1965 the modern words name the v2 places
        assertEquals(Position.WING_HALF, Position.fromDataId("midfielder", SEASON_1965));
        assertEquals(Position.STRIKER, Position.fromDataId("forward", SEASON_1965));
        assertEquals(Position.FULL_BACK, Position.fromDataId("defender", SEASON_1965));
        assertEquals(Position.INSIDE_RIGHT, Position.fromDataId("inside-forward", SEASON_1965));
        assertEquals(Position.CENTRE_FORWARD, Position.fromDataId("centre-forward", SEASON_1965));
        assertTrue(Position.aliasWords().containsAll(List.of("defender", "midfielder", "forward", "inside-forward")));
    }

    @Test
    void aWingHalfIsMidfieldFrom1965() {
        assertEquals("position_wing_half", Position.WING_HALF.labelKey(SEASON_1888));
        assertEquals("position_wing_half", Position.WING_HALF.labelKey(Position.modernWordsFrom().minusDays(1)));
        assertEquals("position_wing_half_modern", Position.WING_HALF.labelKey(Position.modernWordsFrom()));
        assertEquals("position_wing_half_modern", Position.WING_HALF.labelKey(SEASON_1965));
        assertEquals("position_wing_half", Position.WING_HALF.labelKey(null));
        assertEquals("position_half_back", Position.HALF_BACK.labelKey(SEASON_1965));
        Properties en = BundleFragments.builtIn("en_uk");
        for (Position p : Position.values()) {
            assertNotNull(en.getProperty(p.labelKey()), p.labelKey());
            assertNotNull(en.getProperty("position_abbr_" + p.name().toLowerCase(java.util.Locale.ROOT)), p.name());
        }
        assertEquals("Midfield", en.getProperty("position_wing_half_modern"));
    }

    @Test
    void anOldSavedPlayerLoadsAsHeWas() {
        Json json = new Json();
        Player p = json.fromJson(Player.class, "{\"position\":\"HALF_BACK\"}");
        assertEquals(Position.HALF_BACK, p.getPosition());
        Player cf = new Player();
        cf.setPosition(Position.CENTRE_FORWARD);
        assertEquals(Position.CENTRE_FORWARD, json.fromJson(Player.class, json.toJson(cf)).getPosition());
        Player st = new Player();
        st.setPosition(Position.STRIKER);
        assertTrue(json.toJson(st).contains("STRIKER"));
        assertEquals(Position.STRIKER, json.fromJson(Player.class, json.toJson(st)).getPosition());
    }

    @Test
    void theTwoThreeFiveFillNeverHandsOutAV2Place() {
        List<Player> squad = new ArrayList<>();
        Player ch = new Player();
        ch.setPosition(Position.CENTRE_HALF);
        squad.add(ch);
        for (int i = 0; i < 14; i++) {
            squad.add(new Player());
        }
        PositionAssigner.fillMissing(squad);
        for (Player p : squad.subList(1, squad.size())) {
            assertFalse(p.getPosition().isV2(), String.valueOf(p.getPosition()));
        }
        assertTrue(PositionAssigner.canFieldTwoThreeFive(squad));
    }

    @Test
    void displayOrderRunsBackToFront() {
        assertTrue(Position.GOALKEEPER.displayOrder() < Position.FULL_BACK.displayOrder());
        assertTrue(Position.CENTRE_HALF.displayOrder() < Position.HALF_BACK.displayOrder());
        assertTrue(Position.WING_HALF.displayOrder() < Position.RIGHT_WING.displayOrder());
        assertTrue(Position.STRIKER.displayOrder() < Position.LEFT_WING.displayOrder());
        for (int i = 1; i < 8; i++) { // the 1888 places keep their old relative order
            assertTrue(Position.values()[i - 1].displayOrder() < Position.values()[i].displayOrder());
        }
    }
}
