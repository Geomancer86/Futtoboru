package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.cup.NationalCups;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.tables.competitions.LeagueTableData;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-ARGREV-07 (ARGREV-06, -07, -08; D31): a 1967 Argentine career. The Metropolitano is played inside the Primera's
 * edition and never founded as an empty league; the table and the Home card carry its name; leagues running before
 * the start send no "formed with N founding clubs" letter; an interior club (Talleres) is told its league's road to the
 * Nacional and is asked for no cup tie in a year with no cup.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixArgRev07Tests extends BaseTest {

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
    void boca1967PlaysTheMetropolitanoUnderItsNameAndNoEmptyLeagueIsFounded() {
        Futtoboru app = new Futtoboru(1967L);
        SaveGame game = start(app, "boca-juniors");
        LeagueFoundingDay.daily(new LeagueFoundingDay.Context(game, DatabaseLoader.getInstance(),
                Futtoboru.randomOf(app), null), LocalDateTime.of(1967, 3, 4, 12, 0));
        assertNull(Leagues.byDataId(game, "argentine-metropolitano"), "the Metropolitano is no league of its own");
        League primera = Leagues.byDataId(game, "argentine-primera-division");
        assertEquals(22, primera.getLeagueClubs().size(), "the Metropolitano's 22 clubs play in the Primera's table");
        assertEquals("Metropolitano", Leagues.shownName(game, primera));
        Club boca = game.getCurrentClub();
        HomeDashboard.LeaguePosition place = HomeDashboard.leaguePosition(game, boca);
        assertNotNull(place);
        assertTrue(place.league().startsWith("Metropolitano"), "the Home card names the tournament being played");
        List<LeagueTableData.Section> zones = LeagueTableData.sections(primera, boca, game.getGameDate().plusMonths(3));
        assertEquals(2, zones.size());
        assertEquals(LanguageModLoader.format("league_section_name", "A"), zones.get(0).name());
        for (Message m : game.getAllMessages()) {
            assertFalse(LeagueFoundingDay.MSG_FOUNDED.equals(m.getMessageType()), m.getTitle());
        }
    }

    @Test
    void leaguesRunningBeforeTheStartSendNoFoundingLetter() {
        Futtoboru app = new Futtoboru(1967L);
        SaveGame game = start(app, "boca-juniors");
        assertNotNull(Leagues.byDataId(game, "argentine-primera-b"), "the leagues are made");
        boolean welcome = false;
        for (Message m : game.getAllMessages()) {
            assertFalse("LEAGUE_CREATION".equals(m.getMessageType()), "no founding letter: " + m.getTitle());
            welcome |= "LEAGUE_WELCOME".equals(m.getMessageType());
        }
        assertTrue(welcome, "the same step still welcomes the club to its league (the letters were written)");
    }

    @Test
    void talleresIsToldItsLeaguesRoadAndAskedForNoCupTie() {
        Futtoboru app = new Futtoboru(1967L);
        SaveGame game = start(app, "talleres-cordoba");
        Club talleres = game.getCurrentClub();
        ClubCommittee c = talleres.getCommittee();
        assertNotNull(c);
        CommitteeManager.setExpectations(game, talleres, c, 1967, game.getGameDate());
        assertTrue(NationalCups.noneOpen(game, talleres, 1967), "no Copa Argentina edition in 1967");
        assertEquals(0, c.getCupTiesExpected());
        List<String> lines = CommitteeManager.expectationLines(game, c, talleres);
        assertFalse(lines.contains(LanguageModLoader.getValue("committee_exp_cup")), lines.toString());
        String road = lines.stream().filter(l -> l.contains("Torneo Regional")).findFirst().orElse(null);
        assertNotNull(road, "a route line: " + lines);
        assertTrue(road.contains("Liga Cordobesa") && road.contains("Nacional") && road.contains("Instituto"), road);
        assertTrue(lines.stream().anyMatch(l -> l.startsWith(talleres.getName() + " is not among")), lines.toString());
    }
}
