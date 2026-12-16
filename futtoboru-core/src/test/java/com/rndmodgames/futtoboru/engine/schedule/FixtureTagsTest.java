package com.rndmodgames.futtoboru.engine.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCHED-TAGS: the shared fixture-tag classifier. A cup tie reads "Cup"; a fixture of two listed local rivals reads
 * "Derby"; a plain league game neither. Cup is pure (no save needed); derby reads the rivals data through a new game.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixtureTagsTest extends BaseTest {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 10, 6, 15, 0);

    private static Club club(SaveGame game, String dataId) {
        for (Club c : game.getAllClubs()) {
            if (c != null && dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new AssertionError("no club " + dataId);
    }

    private static Match match(Club home, Club away, int type) {
        Match m = new Match();
        m.setMatchType(type);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(KICK_OFF);
        return m;
    }

    // ------------------------------------------------------------------- cup (pure)

    @Test
    void cupTieIsTaggedCupAndNothingElseIs() {
        Match cup = new Match();
        cup.setMatchType(Match.CUP_MATCH);
        assertTrue(FixtureTags.isCup(cup));

        Match league = new Match();
        league.setMatchType(Match.LEAGUE_MATCH);
        assertFalse(FixtureTags.isCup(league));

        Match friendly = new Match();
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        assertFalse(FixtureTags.isCup(friendly));

        assertFalse(FixtureTags.isCup(null));
    }

    @Test
    void aDivisionalTestMatchIsNotACupTie() {
        Match testMatch = new Match();
        testMatch.setMatchType(Match.CUP_MATCH);
        testMatch.setTestMatch(true);
        assertFalse(FixtureTags.isCup(testMatch), "a promotion/relegation test match is not a cup tie");
    }

    // ------------------------------------------------------------------- derby (rivals data)

    @Test
    void listedRivalsMakeADerby() {
        SaveGame game = NewGameFixture.newGame(application);
        Club burnley = club(game, "burnley");
        Club blackburn = club(game, "blackburn-rovers");
        Club stoke = club(game, "stoke");

        assertTrue(FixtureTags.isDerby(game, match(burnley, blackburn, Match.LEAGUE_MATCH)));
        assertTrue(FixtureTags.isDerby(game, match(blackburn, burnley, Match.LEAGUE_MATCH)), "either way round");
        assertFalse(FixtureTags.isDerby(game, match(burnley, stoke, Match.LEAGUE_MATCH)), "not listed rivals");
    }

    @Test
    void tagsCombineDerbyThenCup() {
        SaveGame game = NewGameFixture.newGame(application);
        Club burnley = club(game, "burnley");
        Club blackburn = club(game, "blackburn-rovers");
        Club stoke = club(game, "stoke");

        assertEquals(List.of(FixtureTags.Tag.DERBY),
                FixtureTags.of(game, match(burnley, blackburn, Match.LEAGUE_MATCH)));
        assertEquals(List.of(FixtureTags.Tag.CUP),
                FixtureTags.of(game, match(burnley, stoke, Match.CUP_MATCH)));
        assertEquals(List.of(FixtureTags.Tag.DERBY, FixtureTags.Tag.CUP),
                FixtureTags.of(game, match(burnley, blackburn, Match.CUP_MATCH)), "a local derby in the cup");
        assertTrue(FixtureTags.of(game, match(burnley, stoke, Match.LEAGUE_MATCH)).isEmpty());
    }

    // ------------------------------------------------------------------- null / no-data safety

    @Test
    void nullsAndClubsWithoutDataAreNeverADerby() {
        assertFalse(FixtureTags.isDerby(null, null));
        assertTrue(FixtureTags.of(null, null).isEmpty());

        SaveGame bare = new SaveGame();
        Club a = new Club("A");
        a.setId(1L);
        Club b = new Club("B");
        b.setId(2L);
        bare.getAllClubs().addAll(new ArrayList<>(List.of(a, b)));
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        assertFalse(FixtureTags.isDerby(bare, m), "clubs with no data id hold no rivals, so no derby");
    }
}
