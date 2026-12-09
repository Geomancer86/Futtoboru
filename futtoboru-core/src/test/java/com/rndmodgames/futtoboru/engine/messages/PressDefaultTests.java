package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** DC-03c: England's press is marked in the data, and a country with no paper of its own still reads it. */
class PressDefaultTests {

    @Test
    void englandsPapersAreDataAndScotlandReadsThem() {
        DatabaseLoader.resetDatabaseLoaderInstance();
        Press press = Press.from(DatabaseLoader.getInstance().getGameData());
        assertEquals("northern-football-gazette", press.forCountry("england").all().get(0).id());
        assertEquals(press.forCountry("england").all(), press.forCountry("scotland").all());
        assertEquals("argentina", press.forCountry("argentina").all().get(0).country());
    }
}
