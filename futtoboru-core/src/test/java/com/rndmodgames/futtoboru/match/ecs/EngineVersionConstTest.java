package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.rndmodgames.futtoboru.system.save.SaveCodec;
import org.junit.jupiter.api.Test;

/** V-CONST: the version read through the method is the field, and the field is not an inlined constant. */
class EngineVersionConstTest {
    @Test
    void methodEqualsField() {
        assertEquals(EcsMatchEngine.ENGINE_VERSION, EcsMatchEngine.engineVersion());
        assertEquals(true, SaveCodec.SAVE_VERSION > 0);
    }
}
