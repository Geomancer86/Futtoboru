package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-91b: the 1891-92 pack's clubs sit where they played. The Scottish League edition lists 12 (Clyde and Leith
 * Athletic in; {@code LeagueRollCallTests} applies it to the AI league), the Scottish Cup edition carries Broxburn
 * Shamrock and Falkirk, the staged men of Kilmarnock, Montrose and Broxburn Shamrock are squads, and Old Etonians
 * (FA Cup qualifiers only) and Llanberis (Welsh Cup, no Welsh edition) stay out, said in the edition's notes.
 */
@Tag("slow") // a New Game world, ~5 s
class Pack91bClubsTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static DataRecord edition(GameData data, String id) {
        DataRecord season = data.get(GameData.SEASON, "1891-92");
        assertNotNull(season, "1891-92 is loaded");
        for (DataRecord e : season.children()) {
            if (id.equals(e.id())) {
                return e;
            }
        }
        throw new AssertionError("no edition " + id);
    }

    @Test
    void theClubsSitWhereTheyPlayed() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "stoke";
        PlayerBot.newGame(1888L, s);
        GameData data = DatabaseLoader.getInstance().getGameData();

        List<String> league = edition(data, "scottish-league-1891-92").refs("participants");
        assertEquals(12, league.size(), "the Scottish League of 1891-92 had 12 clubs");
        assertTrue(league.contains("clyde") && league.contains("leith-athletic"), "Clyde and Leith Athletic");

        List<String> cup = edition(data, "scottish-cup-1891-92").refs("participants");
        for (String c : List.of("broxburn-shamrock", "falkirk", "kilmarnock", "montrose", "mossend-swifts")) {
            assertTrue(cup.contains(c), c + " played the 1891-92 Scottish Cup");
            assertNotNull(data.get(GameData.CLUB, c), c + " has a club record");
        }
        assertEquals(cup.size(), cup.stream().distinct().count(), "no club entered twice");

        List<String> fa = edition(data, "fa-cup-1891-92").refs("participants");
        assertFalse(fa.contains("old-etonians"), "Old Etonians went out in qualifying round 3");
        assertFalse(cup.contains("llanberis") || league.contains("llanberis"), "Llanberis played the Welsh Cup");
        String notes = edition(data, "scottish-cup-1891-92").str("notes", "");
        assertTrue(notes.contains("Old Etonians") && notes.contains("Llanberis"), "the pack says why they stay out");
    }
}
