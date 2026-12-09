package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;

/** TAC66-20: the eras.json timeline rows decide per country and date which shapes and roles are offered. */
class TacticTimelineTest {

    private static final TacticTimeline TIMELINE = TacticTimeline.loadDefault();

    private static boolean shape(int season, String country, TeamShape s) {
        return Arrays.asList(TacticEra.shapesOffered(season, country, false, TeamShape.TWO_THREE_FIVE)).contains(s);
    }

    private static boolean role(String id, int season, String country) {
        return RoleCatalogue.loadDefault().role(id).allowedIn(season, country);
    }

    @Test
    void theShippedFileHasRowsForShapesAndRoles() {
        assertEquals(Integer.valueOf(1962), TIMELINE.fromSeason("shape", "fourThreeThree", "brazil"));
        assertEquals(Integer.valueOf(1968), TIMELINE.fromSeason("role", "sweeper", "west-germany"));
        assertNull(TIMELINE.fromSeason("role", "sweeper", "england"));
    }

    @Test
    void aShapeIsUnavailableBeforeItsRowAndAvailableAfterPerCountry() {
        // Brazil's 4-3-3 row is 1962; England keeps the general gate (1958)
        assertFalse(shape(1961, "brazil", TeamShape.FOUR_THREE_THREE));
        assertTrue(shape(1962, "brazil", TeamShape.FOUR_THREE_THREE));
        assertTrue(shape(1958, "england", TeamShape.FOUR_THREE_THREE));
        // Argentina's wingless 4-4-2 row is later than the general 1966
        assertTrue(shape(1966, "england", TeamShape.FOUR_FOUR_TWO));
        assertFalse(shape(1966, "argentina", TeamShape.FOUR_FOUR_TWO));
        assertTrue(shape(1967, "argentina", TeamShape.FOUR_FOUR_TWO));
    }

    @Test
    void aRoleIsUnavailableBeforeItsRowAndAvailableAfterPerCountry() {
        assertFalse(role("sweeper", 1967, "west-germany"));
        assertTrue(role("sweeper", 1968, "west-germany"));
        // a row may also open a role earlier than the general gate
        assertFalse(role("sweeper", 1945, "italy"));
        assertTrue(role("sweeper", 1946, "italy"));
        assertFalse(role("sweeper", 1957, "england"));
        assertTrue(role("sweeper", 1958, "england"));
        // the role is offered to a slot only when its row allows it
        assertTrue(RoleCatalogue.loadDefault().offered(Position.CENTRE_HALF, 1967, "west-germany").stream()
                .noneMatch(r -> r.id().equals("sweeper")));
        assertTrue(RoleCatalogue.loadDefault().offered(Position.CENTRE_HALF, 1968, "west-germany").stream()
                .anyMatch(r -> r.id().equals("sweeper")));
    }

    @Test
    void aTimelineOverlaysACatalogueOnlyWhereIdsMatchAndRejectsDuplicates() {
        TacticTimeline t = TacticTimeline.parse("{\"version\":1,\"rows\":[{\"kind\":\"role\",\"ref\":\"x\","
                + "\"country\":\"c\",\"fromSeason\":1970}]}");
        assertEquals(Integer.valueOf(1970), t.fromSeason("role", "x", "c"));
        assertNull(t.fromSeason("shape", "x", "c"));
        assertThrows(IllegalArgumentException.class, () -> TacticTimeline.parse("{\"version\":1,\"rows\":["
                + "{\"kind\":\"role\",\"ref\":\"x\",\"country\":\"c\",\"fromSeason\":1970},"
                + "{\"kind\":\"role\",\"ref\":\"x\",\"country\":\"c\",\"fromSeason\":1971}]}"));
    }
}
