package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/** TAC66-22: the libero line (1-3-3-3) is a catalogue shape: eleven places, ECS anchors, dated by country. */
class LiberoLineShapeTest {

    private static boolean offered(int season, String country) {
        return Arrays.asList(TacticEra.shapesOffered(season, country, false, TeamShape.TWO_THREE_FIVE))
                .contains(TeamShape.ONE_THREE_THREE_THREE);
    }

    @Test
    void theShapeHasElevenPlacesAnchorsAndTheSweeperBehindThree() {
        TeamShape s = TeamShape.ONE_THREE_THREE_THREE;
        assertEquals(11, s.slots().size());
        assertEquals("1-3-3-3", s.label());
        assertEquals(Position.SWEEPER, s.slot(1));
        Shape ecs = Shape.valueOf(s.name());
        assertTrue(ecs.anchors().hasSweeper());
        assertTrue(ecs.inMatchOrder());
        assertFalse(s.usualPick());
    }

    @Test
    void itIsDatedByCountry() {
        assertFalse(offered(1959, "italy"));
        assertTrue(offered(1960, "italy"));
        assertFalse(offered(1965, "england"));
        assertTrue(offered(1967, "england"));
    }
}
