package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

/** REV-ARG67: the 1967 start opens on the first League day by default (D82), like 1965, and cites its own year's table. */
class Start1967OpeningTest {

    @Test
    void the1967SeasonStartsAtTheOpeningDay() throws Exception {
        try (var in = getClass().getResourceAsStream("/gamedata/season-1967/seasons/1967/season.json")) {
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(json.contains("\"startAt\": \"opening\""), "startAt opening");
            assertTrue(!json.contains("chile67"), "no Chilean source on the Argentine season");
        }
    }
}
