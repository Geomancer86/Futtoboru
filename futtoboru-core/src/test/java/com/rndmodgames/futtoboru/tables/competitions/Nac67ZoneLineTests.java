package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.season.LeagueSections;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/** REV-NAC67 (D31): the Competitions line and the league welcome name the club's zone of the Metropolitano, not 22 clubs. */
class Nac67ZoneLineTests extends BaseTest {

    @Test
    void theMetropolitanoLineAndWelcomeCountTheZone() {
        Futtoboru app = new Futtoboru(1967L);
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
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors")).seed(1967L));
        Club boca = game.getCurrentClub();
        League primera = Leagues.byDataId(game, "argentine-primera-division");
        int size = LeagueSections.zoneOf(primera, boca, game.getGameDate()).view().getLeagueClubs().size();
        String line = CompetitionStand.leagueLine(game, primera, boca, DateTimeFormatter.ISO_DATE, argentina);
        assertTrue(line.contains(" of " + size), line);
        assertFalse(line.contains("22"), line);
        assertFalse(line.contains("matches are played"), line);
        for (Message m : game.getAllMessages()) {
            if (m != null && "LEAGUE_WELCOME".equals(m.getMessageType())) {
                assertFalse(m.getPlainTextMessage().contains("22 clubs"), m.getPlainTextMessage());
                assertTrue(m.getPlainTextMessage().contains("Zone"), m.getPlainTextMessage());
            }
        }
    }
}
