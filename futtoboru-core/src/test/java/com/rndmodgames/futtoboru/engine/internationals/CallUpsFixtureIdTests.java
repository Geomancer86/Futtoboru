package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/** NAT-08 (D31): every international fixture of the data carries its data id (a null id broke the day step). */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class CallUpsFixtureIdTests {

    @Test
    void everyInternationalFixtureHasItsDataId() {
        List<CallUps.Fixture> all = CallUps.from(GameData.loadDefault());
        assertFalse(all.isEmpty());
        for (CallUps.Fixture f : all) {
            assertNotNull(f.id(), f.date() + " " + f.home() + " v " + f.away());
        }
    }
}
