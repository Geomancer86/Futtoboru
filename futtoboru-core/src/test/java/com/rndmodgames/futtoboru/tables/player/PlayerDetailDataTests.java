package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.history.HistoryFacts;
import com.rndmodgames.futtoboru.system.data.GameData;

/** F-17: the headless data behind the player page. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PlayerDetailDataTests {

    private static Player player() {
        Person person = new Person();
        person.setId(500L);
        Player p = new Player();
        p.setId(7L);
        p.setPerson(person);
        return p;
    }

    /** A played match of club 1 (home or away), the player in slot 3 rated {@code tenths}, scoring {@code goals}. */
    private static Match match(long id, LocalDateTime when, boolean home, int own, int other, int tenths, int goals) {
        Match m = new Match();
        m.setId(id);
        m.setMatchDateTime(when);
        m.setHomeClubId(home ? 1L : 2L);
        m.setAwayClubId(home ? 2L : 1L);
        m.setHomeGoals(home ? own : other);
        m.setAwayGoals(home ? other : own);
        m.setCompetitionId(9L);
        TeamSheet sheet = new TeamSheet();
        sheet.setPlayerId(3, 7L);
        if (home) {
            m.setHomeSheet(sheet);
        } else {
            m.setAwaySheet(sheet);
        }
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < 22; i++) {
            r.append(i == 0 ? "" : ",").append(i == (home ? 3 : 14) ? tenths : 0);
        }
        m.setRatings(r + ";-1");
        List<Long> scorers = new ArrayList<>();
        for (int g = 0; g < goals; g++) {
            scorers.add(500L);
        }
        if (home) {
            m.setHomeScorerIds(scorers);
        } else {
            m.setAwayScorerIds(scorers);
        }
        return m;
    }

    private static Club club(Match... matches) {
        Club c = new Club();
        c.setId(1L);
        c.setPlayedMatches(new ArrayList<>(java.util.Arrays.asList(matches)));
        return c;
    }

    @Test
    void seasonBlockCountsOnlyTheCurrentSeason() {
        Club c = club(
                match(1, LocalDateTime.of(1888, 5, 1, 15, 0), true, 1, 0, 90, 1), // last season
                match(2, LocalDateTime.of(1888, 9, 8, 15, 0), true, 2, 1, 70, 2),
                match(3, LocalDateTime.of(1888, 9, 15, 15, 0), false, 0, 0, 60, 0));
        PlayerDetailData.Season s = PlayerDetailData.season(c, player(), LocalDate.of(1888, 10, 1));
        assertEquals(2, s.apps);
        assertEquals(2, s.goals);
        assertEquals(6.5, s.average, 1e-9);
        assertEquals(List.of(9.0, 7.0, 6.0), s.lastRatings); // oldest first, all seasons
    }

    @Test
    void sparklineKeepsTheLastTen() {
        Match[] ms = new Match[12];
        for (int i = 0; i < ms.length; i++) {
            ms[i] = match(i + 1, LocalDateTime.of(1888, 9, 1 + i, 15, 0), true, 1, 0, 50 + i, 0);
        }
        PlayerDetailData.Season s = PlayerDetailData.season(club(ms), player(), LocalDate.of(1888, 10, 1));
        assertEquals(PlayerDetailData.SPARK, s.lastRatings.size());
        assertEquals(5.2, s.lastRatings.get(0), 1e-9);
        assertEquals(6.1, s.lastRatings.get(9), 1e-9);
    }

    @Test
    void matchLogIsNewestFirstFromTheOwnSide() {
        Club c = club(
                match(1, LocalDateTime.of(1888, 9, 8, 15, 0), true, 2, 1, 70, 2),
                match(2, LocalDateTime.of(1888, 9, 15, 15, 0), false, 0, 3, 40, 0));
        List<PlayerDetailData.LogRow> log = PlayerDetailData.log(c, player(), id -> "Club" + id, id -> "League", 10);
        assertEquals(2, log.size());
        assertEquals(2L, log.get(0).match.getId());
        assertEquals("Club2", log.get(0).opponent);
        assertEquals("0-3", log.get(0).result);
        assertEquals(-1, log.get(0).outcome);
        assertEquals(4.0, log.get(0).rating, 1e-9);
        assertEquals("2-1", log.get(1).result);
        assertEquals(1, log.get(1).outcome);
        assertEquals(2, log.get(1).goals);
        assertEquals("League", log.get(1).competition);
        assertEquals(1, PlayerDetailData.log(c, player(), id -> "x", id -> "y", 1).size());
    }

    @Test
    void aMatchWithoutHimIsSkipped() {
        Match m = match(1, LocalDateTime.of(1888, 9, 8, 15, 0), true, 1, 0, 70, 0);
        m.setHomeSheet(new TeamSheet());
        PlayerDetailData.Season s = PlayerDetailData.season(club(m), player(), LocalDate.of(1888, 10, 1));
        assertEquals(0, s.apps);
        assertEquals(0.0, s.average, 0);
        assertTrue(PlayerDetailData.log(club(m), player(), id -> "x", id -> "y", 5).isEmpty());
    }

    @Test
    void attributeBands() {
        assertEquals("rating.exceptional", PlayerDetailData.bandToken(20f));
        assertEquals("rating.excellent", PlayerDetailData.bandToken(18f));
        assertEquals("rating.good", PlayerDetailData.bandToken(15f));
        assertEquals("rating.average", PlayerDetailData.bandToken(12f));
        assertEquals("rating.below", PlayerDetailData.bandToken(9f));
        assertEquals("rating.poor", PlayerDetailData.bandToken(8f));
        assertEquals("text.muted", PlayerDetailData.bandToken(null));
        assertEquals(0f, PlayerDetailData.barFraction(null));
        assertEquals(1f, PlayerDetailData.barFraction(30f));
        assertEquals("rating.exceptional", PlayerDetailData.ratingBandToken(9.0));
    }

    @Test
    void fanTierAndBioInBothLanguages() {
        GameData data = GameData.loadDefault();
        HistoryFacts en = new HistoryFacts(data, HistoryFacts.dataLanguage("en_UK"));
        HistoryFacts es = new HistoryFacts(data, HistoryFacts.dataLanguage("sp_SP"));
        assertEquals(4, en.fanTier("fred-dewhurst-1863", "preston-north-end"));
        String bioEn = en.person("fred-dewhurst-1863", "preston-north-end").bio;
        String bioEs = es.person("fred-dewhurst-1863", "preston-north-end").bio;
        assertNotNull(bioEn);
        assertNotNull(bioEs);
        assertTrue(!bioEn.equals(bioEs));
        assertEquals("fan_tier_4", HistoryFacts.tierKey(4));
    }
}
