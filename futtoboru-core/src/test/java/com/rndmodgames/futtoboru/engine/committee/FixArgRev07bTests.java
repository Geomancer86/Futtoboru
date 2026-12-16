package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.season.LeagueSections;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;

/**
 * FIX-ARGREV-07b (D31): in a division in sections the place on the Home card and the committee's target are the club's
 * own zone's, not the merged table's; an unsectioned league (Primera C 1967; Primera B has sourced zones) keeps its one table.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FixArgRev07bTests extends BaseTest {

    /** FIX-ARGM-08: a 1967 career leaves the static contract calendar on the calendar year; give it back */
    @AfterAll
    static void restoreCalendar() {
        com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.useEngland();
    }

    private static SaveGame start(Futtoboru app, String club) {
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967"))
                .manager(owner).countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId(club)).seed(1967L));
        app.getScriptsManager().checkGameScripts();
        return game;
    }

    @Test
    void boca1967IsPlacedAndTargetedInItsZone() {
        Futtoboru app = new Futtoboru(1967L);
        SaveGame game = start(app, "boca-juniors");
        Club boca = game.getCurrentClub();
        League primera = Leagues.byDataId(game, "argentine-primera-division");
        LeagueSections.Zone zone = LeagueSections.zoneOf(primera, boca, game.getGameDate());
        assertNotNull(zone, "Boca plays in a zone of the Metropolitano");
        int size = zone.view().getLeagueClubs().size();
        assertTrue(size < 22 && size >= 10, "a zone, not the 22-club table: " + size);
        HomeDashboard.LeaguePosition place = HomeDashboard.leaguePosition(game, boca);
        assertNotNull(place);
        assertEquals(size, place.clubs());
        assertTrue(place.league().contains(zone.name()) && place.league().contains("Metropolitano"), place.league());
        assertEquals(size, HomeDashboard.leagueSlice(game, boca).totalClubs());
        ClubCommittee c = boca.getCommittee();
        CommitteeManager.setExpectations(game, boca, c, 1967, game.getGameDate());
        assertEquals(size, c.getLeagueSize());
        assertTrue(c.getTargetPosition() >= 1 && c.getTargetPosition() <= size, "target on the zone table");
    }

    @Test
    void theAimOfAZonedDivisionNamesTheZone() {
        // BIG67-02: "top 3 of the Argentine Primera Division" read as the whole league; the place is judged in the zone
        Futtoboru app = new Futtoboru(1967L);
        SaveGame game = start(app, "boca-juniors");
        Club boca = game.getCurrentClub();
        ClubCommittee c = boca.getCommittee();
        CommitteeManager.setExpectations(game, boca, c, 1967, game.getGameDate());
        String aim = CommitteeManager.expectationLines(game, c, boca).get(0);
        assertTrue(aim.contains("your zone"), aim);
        assertTrue(aim.contains("" + c.getTargetPosition()), aim);
    }

    @Test
    void anUnsectionedLeagueKeepsItsOneTable() {
        Futtoboru app = new Futtoboru(1967L);
        SaveGame game = start(app, "boca-juniors");
        League primeraC = Leagues.byDataId(game, "argentine-primera-c");
        Club any = primeraC.getLeagueClubs().get(0);
        assertNull(LeagueSections.zoneOf(primeraC, any, game.getGameDate().plusMonths(3)));
        HomeDashboard.LeaguePosition place = HomeDashboard.leaguePosition(game, any);
        assertEquals(primeraC.getLeagueClubs().size(), place.clubs());
    }
}
