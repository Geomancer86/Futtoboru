package com.rndmodgames.futtoboru.engine.officials;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * REF-01: every match the simulator plays, two AI clubs' included, records its officials' names at the whistle, the
 * same men the fixture names; a match from an older save (no record) still has its officials.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class OfficialsRecordedGameTest extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 9, 8, 15, 30);

    @Test
    void anAiMatchRecordsItsOfficialsAndAnOlderMatchStillHasThem() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(DAY);
        Club home = club(game, "bolton-wanderers");
        Club away = club(game, "derby-county");
        Match m = new Match();
        m.setId(982_001L);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY);
        MatchOfficials.Crew before = MatchOfficials.of(game, m);
        assertTrue(new MatchSimulator(application, RandomSource.seeded(7)).simulateMatch(m));
        assertNotNull(m.getOfficials(), "the names are recorded at the whistle");
        assertEquals(MatchOfficials.encode(before), m.getOfficials(), "the men the fixture named");
        assertEquals(before, MatchOfficials.of(game, m));

        m.setOfficials(null); // as an older save loads it
        assertEquals(before, MatchOfficials.of(game, m), "worked out from the fixture");
    }

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }
}
