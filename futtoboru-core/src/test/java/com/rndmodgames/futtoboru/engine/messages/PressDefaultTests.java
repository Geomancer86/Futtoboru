package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** DC-03c: England's press is marked in the data, and a country with no paper of its own still reads it (Scotland has its own since FIX-SCO65-C). */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PressDefaultTests {

    @Test
    void englandsPapersAreDataAndScotlandReadsThem() {
        DatabaseLoader.resetDatabaseLoaderInstance();
        Press press = Press.from(DatabaseLoader.getInstance().getGameData());
        assertEquals("northern-football-gazette", press.forCountry("england").all().get(0).id());
        // FIX-SCO65-C gave Scotland its own press; a country with no paper of its own (Wales) still reads England's
        assertEquals(press.forCountry("england").all(), press.forCountry("wales").all());
        assertEquals("scotland", press.forCountry("scotland").all().get(0).country());
        assertEquals("argentina", press.forCountry("argentina").all().get(0).country());
    }
}
