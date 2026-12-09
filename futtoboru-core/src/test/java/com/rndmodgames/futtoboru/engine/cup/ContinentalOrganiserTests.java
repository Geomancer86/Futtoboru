package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/**
 * CONT-SRC (GAFFER-26): the Fairs Cup and the Mitropa Cup are organised by their own committees (era bodies of kind
 * {@code committee}), not UEFA or FIFA, and the entry letter names them in words.
 */
class ContinentalOrganiserTests {

    private static ContinentalCompetitions shipped;
    private static LivingHistoryData bodies;

    @BeforeAll
    static void load() {
        GameData.Source core = new GameData.ClasspathSource("gamedata");
        shipped = ContinentalCompetitions.parse(List.of(core.read("core/continental/fairs-cup.json"),
                core.read("core/continental/mitropa-cup.json"), core.read("core/continental/european-cup.json")));
        bodies = LivingHistoryData.loadDefault();
    }

    @Test
    void fairsAndMitropaHaveTheirOwnCommittees() {
        assertEquals("fairs-cup-committee", shipped.get("fairs-cup").organiser());
        assertEquals("mitropa-cup-committee", shipped.get("mitropa-cup").organiser());
        LivingHistoryData.Body fairs = shipped.organiser("fairs-cup", bodies);
        assertNotNull(fairs);
        assertEquals("committee", fairs.kind());
        assertEquals("committee", shipped.organiser("mitropa-cup", bodies).kind());
        assertEquals("uefa", shipped.organiser("european-cup", bodies).id());
    }

    @Test
    void theLetterNamesTheCommitteeNotAStandIn() {
        assertEquals("The Fairs Cup Committee", ContinentalPress.organiser(shipped.get("fairs-cup")));
        assertEquals("The Mitropa Cup committee", ContinentalPress.organiser(shipped.get("mitropa-cup")));
        assertEquals("UEFA", ContinentalPress.organiser(shipped.get("european-cup")));
    }
}
