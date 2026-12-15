package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.StartDate;

/**
 * NAC67-08 (D85): an Argentina 1967 start names one opening and one close for the Metropolitano: the New Game card's
 * first League day, the first zone fixture and the welcome letter agree (5 March 1967, the first Sunday on or after
 * the printed 3 March), and the welcome closes on the final's day (6 August 1967), not on the last zone round.
 */
class Nac67DatesTests extends BaseTest {

    @Test
    void cardFixturesAndWelcomeNameTheSameDays() {
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(java.time.LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>(List.of(argentina));
        NewCareerChoices choices = new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("racing-club-avellaneda")).seed(1967L);
        LocalDate card = StartDate.openingDay(choices.season().getStartDate(), "argentina").toLocalDate();

        SaveGame game = new NewCareerBuilder(app).start(choices);
        app.getScriptsManager().checkGameScripts();
        League primera = Leagues.byDataId(game, "argentine-primera-division");
        LocalDate first = null;
        for (Club c : primera.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                LocalDate d = m.getMatchDateTime().toLocalDate();
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && (first == null || d.isBefore(first))) {
                    first = d;
                }
            }
        }
        LocalDate opening = LocalDate.of(1967, 3, 5);
        assertEquals(opening, first, "the first zone round");
        assertEquals(opening, card, "the New Game card's first League day");
        LocalDate end = primera.getEditions().get(primera.getEditions().size() - 1).getEndDate().toLocalDate();
        assertEquals(LocalDate.of(1967, 8, 6), end, "the edition closes on the final's day");

        Message welcome = game.getAllMessages().stream().filter(m -> "LEAGUE_WELCOME".equals(m.getMessageType()))
                .findFirst().orElse(null);
        assertNotNull(welcome, "the welcome letter");
        String text = welcome.getPlainTextMessage();
        assertTrue(text.contains(MessageManager.formatDay(5, 3, 1967)), text);
        assertTrue(text.contains(MessageManager.formatDay(6, 8, 1967)), text);
    }
}
