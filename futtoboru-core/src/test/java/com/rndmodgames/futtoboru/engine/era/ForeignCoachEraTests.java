package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.AbroadMoves;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * MGR-11 (D73): the foreign-coach era hook in a game. With an era event that bars foreign men from England's top
 * posts, an Argentine (the player or an AI man alike, D31) may not be appointed at an English club and the advert says
 * why; an Englishman may; without the rule (the shipped data) everyone may.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class ForeignCoachEraTests extends BaseTest {

    @AfterEach
    void restore() {
        EraRules.testLoaded = null;
    }

    private static String read(String path) throws IOException {
        try (InputStream in = ForeignCoachEraTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static EraProfile barred() throws IOException {
        String base = read("gamedata/core/era/baseline.json").replaceFirst("\"league\"\\s*:\\s*\\{",
                "\"league\": {\"foreignCoaches\": true,");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"test-no-foreign-coaches\",\"kind\":\"rule\",\"authority\":\"test\","
                + "\"announced\":\"1889-01-01\",\"effective\":\"1889-06-01\",\"scope\":{\"countries\":[\"england\"]},"
                + "\"effects\":[{\"param\":\"league.foreignCoaches\",\"op\":\"set\",\"value\":false}],"
                + "\"message\":{\"key\":\"era.test-no-foreign-coaches\"}}]";
        return EraProfile.parse(base, List.of(events, extra));
    }

    @Test
    void anEraRuleBarsAForeignManFromTheTopPostAndTheAdvertSaysWhy() throws IOException {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club wolves = DatabaseLoader.getInstance().getClubByDataId("wolverhampton-wanderers");
        Person me = game.getOwner();
        me.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        Person ai = new Person();
        ai.setCountry(me.getCountry());
        Person english = new Person();
        english.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));

        assertTrue(AbroadMoves.mayAppoint(game, me, wolves), "no rule in the shipped data: allowed");

        EraRules.testLoaded = barred(); // from June 1889, England only
        game.setGameDate(java.time.LocalDateTime.of(1890, 1, 6, 9, 0));
        assertFalse(AbroadMoves.mayAppoint(game, me, wolves), "the player is barred");
        assertFalse(AbroadMoves.mayAppoint(game, ai, wolves), "an AI man by the same rule");
        assertTrue(AbroadMoves.mayAppoint(game, english, wolves), "a national is not foreign");
        String line = AbroadMoves.line(game, me, wolves);
        assertNotNull(line);
        assertTrue(line.startsWith("Closed to you"), line);
        assertTrue(line.contains("England"), line);
    }
}
