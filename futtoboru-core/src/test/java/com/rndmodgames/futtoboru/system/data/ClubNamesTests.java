package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** FIX-DATED-NAMES: a club's shown name resolves by the year of the world it is built in, one rule for every path. */
@Tag("slow")
class ClubNamesTests extends BaseTest {

    private static final long SEED = 7L;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static String name(String start, String clubId) {
        DatabaseLoader.chooseStartSeason(null);
        if (start == null) {
            new Futtoboru(SEED).prepareNewGame();
        } else {
            new Futtoboru(SEED).prepareNewGame(SEED, start);
        }
        return DatabaseLoader.getInstance().getClubByDataId(clubId).getName();
    }

    @Test
    void englishClubsInAnArgentina1965WorldShowTheirNamesOfTheDay() {
        assertEquals("Manchester United", name("1965", "newton-heath"));
        assertEquals("Arsenal", name("1965", "royal-arsenal"));
        assertEquals("Birmingham City", name("1965", "small-heath"));
        assertEquals("Leicester City", name("1965", "leicester-fosse"));
    }

    @Test
    void england196566ShowsTheSameNames() {
        assertEquals("Manchester United", name("1965-66", "newton-heath"));
        assertEquals("Arsenal", name("1965-66", "royal-arsenal"));
    }

    @Test
    void the1888StartKeepsTheFoundingNames() {
        assertEquals("Newton Heath", name("1889-90", "newton-heath"));
        assertEquals("Royal Arsenal", name("1889-90", "royal-arsenal"));
        assertEquals("Leicester Fosse", name("1889-90", "leicester-fosse"));
    }

    @Test
    void theRuleReadsOnlyARealChain() {
        List<HistoryName> chain = List.of(new HistoryName("Newton Heath LYR", 1878, 1892, false, List.of()),
                new HistoryName("Manchester United", 1902, 0, false, List.of()));
        assertEquals("Newton Heath", ClubNames.nameIn("Newton Heath", chain, 1888), "a longer form is not a rename");
        assertEquals("Newton Heath", ClubNames.nameIn("Newton Heath", chain, 1895), "a gap keeps the record name");
        assertEquals("Manchester United", ClubNames.nameIn("Newton Heath", chain, 1965));
        assertEquals("Cambuslang", ClubNames.nameIn("Cambuslang",
                List.of(new HistoryName("Excelsior", 1874, 0, false, List.of())), 1888), "a lone entry is no chain");
    }
}
