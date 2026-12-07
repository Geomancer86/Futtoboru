package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.FinanceRules;
import com.rndmodgames.futtoboru.engine.grounds.GroundHistory;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-CAP65 (D31): in a 1965-66 start about 60 League clubs (Leeds, Everton, Chelsea, Wolves...) held the flat
 * 10,000 of the builder / {@code default-ground-capacity}, because their grounds were 1888-1939 records with no 1965
 * figure. Each ground now carries the START65-05 estimate as a {@code capacityHistory} step from 1965 (placeholder,
 * D30): every League club's stadium reads its ground record's 1965 capacity, and none sits on the default unless its
 * record says so.
 */
@Tag("slow")
class StartSeason1965CapacityTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";
    private static final String[] LEAGUES = { "football-league-1965-66", "football-league-second-1965-66",
            "football-league-third-1965-66", "football-league-fourth-1965-66", "scottish-league-1965-66",
            "scottish-league-second-1965-66" };

    private static DatabaseLoader db;
    private static GameData data;

    @BeforeAll
    static void start() {
        new Futtoboru(SEED).prepareNewGame(SEED, SEASON);
        db = DatabaseLoader.getInstance();
        data = db.getGameData();
    }

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null); // the next class loads the default 1888-89 start again
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static int defaultCapacity() {
        DataRecord rule = data.get(GameData.FINANCE_RULE, FinanceRules.DEFAULT_GROUND_CAPACITY);
        return rule.decimal("value").intValue();
    }

    private static Integer recordCapacity(Club club) {
        DataRecord ground = data.get(GameData.GROUND, club.getStadium().getDataId());
        assertNotNull(ground, club.getDataId() + " plays at a ground record of the data");
        return GroundHistory.capacityFor(ground, 1965);
    }

    @Test
    void noLeagueClubSitsOnTheDefault() {
        int def = defaultCapacity();
        List<String> bad = new ArrayList<>();
        int seen = 0;
        for (String league : LEAGUES) {
            DataRecord edition = data.get(GameData.EDITION, league);
            assertNotNull(edition, league);
            for (String id : edition.refs("participants")) {
                Club club = db.getClubByDataId(id);
                assertNotNull(club, id);
                seen++;
                Integer own = recordCapacity(club);
                int cap = club.getStadium().getCapacity();
                if (own == null || cap != own || (cap == def && own != def)) {
                    bad.add(id + "=" + cap + " (record " + own + ")");
                }
            }
        }
        assertEquals(129, seen, "England's four divisions and Scotland's two");
        assertTrue(bad.isEmpty(), "clubs off their ground's 1965 capacity: " + bad);
    }

    @Test
    void namedClubsMatchTheirGround() {
        String[][] cases = { { "leeds-united", "elland-road" }, { "everton", "goodison-park" },
                { "chelsea", "stamford-bridge" }, { "wolverhampton-wanderers", "molineux" } };
        for (String[] c : cases) {
            Club club = db.getClubByDataId(c[0]);
            assertEquals(c[1], club.getStadium().getDataId(), c[0]);
            Integer own = recordCapacity(club);
            assertEquals(own, club.getStadium().getCapacity(), c[0]);
            assertTrue(own != defaultCapacity(), c[0] + " reads the START65-05 estimate, not the flat default");
        }
    }
}
