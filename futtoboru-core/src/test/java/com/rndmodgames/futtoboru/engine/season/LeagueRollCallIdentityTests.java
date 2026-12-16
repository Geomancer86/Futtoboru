package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-SOUTHERN-ROLL (D31): a club the roll call moves between divisions is the game's own club object, found by its
 * data id when the database does not know it by the game's id. A fresh copy (no fixtures, no matches) listed in
 * Division One never reached its 18 games, so the Southern League's 1895-96 season never completed and the 1896-97
 * edition (12 clubs) never came.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class LeagueRollCallIdentityTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Club inWorld(SaveGame save, DatabaseLoader db, String dataId) {
        if (db.getClubByDataId(dataId) == null) {
            db.foundingClubFromRecord(dataId, 1894, save.getIdAllocator()); // the database's own copy
        }
        Club club = new Club(); // the game's own club, under an id the database does not know it by
        club.setId(save.getIdAllocator().nextId());
        club.setDataId(dataId);
        club.setName(dataId);
        save.addClub(club);
        return club;
    }

    private static League league(String dataId, SaveGame save, DatabaseLoader db, String... members) {
        League league = new League();
        league.setId(save.getIdAllocator().nextId());
        league.setName(dataId);
        league.setDataId(dataId);
        league.setCountryDataId("england");
        league.setLeagueClubs(new ArrayList<>());
        for (String id : members) {
            Leagues.join(save, league, inWorld(save, db, id));
        }
        return league;
    }

    @Test
    void aClubMovedUpIsTheGamesOwnClubNotACopy() {
        SaveGame save = new SaveGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        League one = league("southern-league", save, db, "chatham-town", "clapton", "ilford", "luton-town",
                "millwall-athletic", "reading", "royal-ordnance-factories", "southampton", "swindon-town");
        league("southern-league-second", save, db, "bromley", "chesham-town", "maidenhead",
                "new-brompton", "old-st-stephens", "sheppey-united", "uxbridge");
        Club brompton = ClubArrivals.inGame(save, "new-brompton");
        int clubs = save.getAllClubs().size();

        LeagueRollCall.apply(save, db, one, 1895, LocalDateTime.of(1895, 4, 20, 0, 0),
                DatabaseLoader.getRandom());

        Club listed = one.getLeagueClubs().stream().filter(c -> "new-brompton".equals(c.getDataId())).findFirst()
                .orElseThrow();
        assertSame(brompton, listed, "New Brompton goes up as the game's own club (its fixtures and table row)");
        assertSame(one, brompton.getCurrentLeague());
        assertEquals(10, one.getLeagueClubs().size());
        assertEquals(clubs, save.getAllClubs().size(), "no copy of a club already in the world");
    }

    /** Division One finished first: it waits for Division Two's season before taking New Brompton out of it */
    @Test
    void theRollCallWaitsForTheSeasonItWouldTakeAClubFrom() {
        SaveGame save = new SaveGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        League one = league("southern-league", save, db, "chatham-town", "clapton", "ilford", "luton-town",
                "millwall-athletic", "reading", "royal-ordnance-factories", "southampton", "swindon-town");
        League two = league("southern-league-second", save, db, "bromley", "chesham-town", "maidenhead",
                "new-brompton", "old-st-stephens", "sheppey-united", "uxbridge");
        CompetitionEdition season = new CompetitionEdition();
        season.setStartDate(LocalDateTime.of(1894, 9, 1, 0, 0));
        season.setEndDate(LocalDateTime.of(1895, 4, 20, 23, 59));
        two.getEditions().add(season);

        assertTrue(LeagueRollCall.waitsForAnotherSeason(save, db, one, 1895, LocalDateTime.of(1895, 4, 13, 0, 0)),
                "Division Two is still playing: Division One waits");
        assertFalse(LeagueRollCall.waitsForAnotherSeason(save, db, one, 1895, LocalDateTime.of(1895, 4, 21, 0, 0)),
                "past Division Two's end date it waits no longer");
        season.setFinalStandings(List.of(new LeagueStandingRow()));
        assertFalse(LeagueRollCall.waitsForAnotherSeason(save, db, one, 1895, LocalDateTime.of(1895, 4, 13, 0, 0)),
                "Division Two's table is final: Division One rolls on");
    }
}
