package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * ARG67-08b (D85, D80): a career that STARTS in a split year opens it as the rollover does: the Primera's fixtures are
 * the Metropolitano's zones from the printed opening (3 March 1967), not one 22-club double round robin; and an
 * interior club's start step names its road to the Nacional.
 */
@Tag("slow") // D111: 2.1 s, over the 2 s of a per-merge test
class SplitYearStartTests extends BaseTest {

    private static NewCareerChoices choices(String club) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(java.time.LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        return new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId(club)).seed(1967L);
    }

    @Test
    void a1967StartPlaysTheMetropolitanoFromThePrintedOpening() {
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        SaveGame game = new NewCareerBuilder(app).start(choices("boca-juniors"));
        app.getScriptsManager().checkGameScripts();
        League primera = Leagues.byDataId(game, "argentine-primera-division");
        assertNotNull(primera, "the Primera");
        assertTrue(SplitYear.splits(primera, 1967));
        List<Match> zone = new ArrayList<>();
        for (Match m : game.getClubById(DatabaseLoader.getInstance().getClubByDataId("boca-juniors").getId()).getScheduledMatches()) {
            if (m.getBracketPath() != null && m.getBracketPath().startsWith(SplitYear.ZONE)) {
                zone.add(m);
            }
        }
        assertFalse(zone.isEmpty(), "the zone matches are scheduled at the start");
        LocalDate first = zone.stream().map(m -> m.getMatchDateTime().toLocalDate()).min(java.util.Comparator.naturalOrder()).get();
        assertEquals(LocalDate.of(1967, 3, 3).plusDays(2), first, "the first Sunday on or after 3 March 1967");
        assertEquals(2, primera.getEditions().get(primera.getEditions().size() - 1).getSections().size(), "two zones");
    }

    @Test
    void anInteriorClubSeesItsRoadAndAPrimeraClubDoesNot() {
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        NewCareerBuilder builder = new NewCareerBuilder(app);
        assertEquals(null, builder.routeLine(choices("boca-juniors")), "a Primera club plays the split itself");
        String line = builder.routeLine(choices("club-atletico-san-martin-mendoza"));
        assertNotNull(line, "an interior club has a road");
        assertTrue(line.contains("Nacional") && line.startsWith("Plays its"), line);
    }
}
