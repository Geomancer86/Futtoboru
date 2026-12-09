package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

/** VIEW-SHOTS-ERA: the dated screenshot scenes carry a real, non-empty England AtmosphereContext (no GL needed). */
class ViewerShotScenesTest {

    @Test
    void everyEraContextSceneIsARegisteredSceneWithARealContext() {
        assertEquals(Set.of("era-1889-dec-dusk", "era-1895-gala", "era-1965-noon-ctx"),
                ViewerShotRegressionTest.CONTEXTS.keySet());
        for (var e : ViewerShotRegressionTest.CONTEXTS.entrySet()) {
            AtmosphereContext c = e.getValue();
            assertTrue(ViewerShotRegressionTest.SCENES.containsKey(e.getKey()), e.getKey() + " is not a scene");
            assertNotNull(c.day(), e.getKey() + " has no day");
            assertNotNull(c.kickOff(), e.getKey() + " has no kick-off");
            assertEquals("england", c.region());
            assertFalse(c.eventKinds().isEmpty(), e.getKey() + " has no event kinds");
            assertEquals(c.day(), ViewerShotRegressionTest.KICK_OFFS.get(e.getKey()).toLocalDate(),
                    e.getKey() + ": the daylight date must match the context");
        }
        assertTrue(ViewerShotRegressionTest.CONTEXTS.get("era-1895-gala").eventKinds().contains("gala"));
        assertNotNull(ViewerShotRegressionTest.CONTEXTS.get("era-1895-gala").exhibition());
    }
}
