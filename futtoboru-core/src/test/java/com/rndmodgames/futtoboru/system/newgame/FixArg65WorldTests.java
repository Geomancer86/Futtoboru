package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-ARG65-WORLD (D31): an Argentina 1965 career with England and Scotland ticked plays their 1965-66 world (the
 * season-1965-66 pack's clubs, leagues and cups), never the 1888 clubs; a country no pack holds near the start has no
 * clubs and is greyed (the no-data line), never filled with 1888 clubs.
 */
@Tag("slow") // D111: 25 s, over the 2 s of a per-merge test
class FixArg65WorldTests extends BaseTest {

    private static final long SEED = 1965L;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame start(List<String> countryIds) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        assertNotNull(season);
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Manager");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        for (String id : countryIds) {
            selected.add(db.getCountryByDataId(id));
        }
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .seed(SEED));
    }

    @Test
    void britishWorldIsThe196566One() {
        SaveGame game = start(List.of("argentina", "england", "scotland"));
        List<String> ids = new ArrayList<>();
        int english = 0;
        for (Club c : game.getAllClubs()) {
            ids.add(c.getDataId());
            if (c.getCountry() != null && "england".equals(c.getCountry().getDataId())) {
                english++;
                assertFalse(c.getPlayers().isEmpty(), c.getDataId() + " has a squad");
            }
        }
        assertTrue(ids.contains("liverpool"), "Liverpool's 1965-66 club is in the world");
        for (String old : List.of("accrington", "notts-county-1888", "preston-north-end-1888")) {
            assertFalse(ids.contains(old), old + " is an 1888 club");
        }
        for (Club c : game.getAllClubs()) {
            if ("liverpool".equals(c.getDataId())) {
                assertTrue(c.getPlayers().size() >= 20, "a 1965 squad");
            }
        }
        assertTrue(english >= 90, "the Football League and cup clubs of 1965-66: " + english);
    }

    @Test
    void faCup1965HasItsRealEntrants() {
        SaveGame game = start(List.of("argentina", "england", "scotland"));
        int entrants = 0;
        // FIX-COMPANION-SEASON: the FA Cup joins the game by its script on England's 1965-66 calendar, not on day one
        assertTrue(game.getAllCups().stream().noneMatch(c -> "fa-cup".equals(c.getDataId())), "no FA Cup yet");
        for (Competition cup : DatabaseLoader.getInstance().getCompetitions()) {
            if ("fa-cup".equals(cup.getDataId())) {
                for (CompetitionEdition e : cup.getEditions()) {
                    entrants = Math.max(entrants, e.getParticipantClubsIds().size());
                }
            }
        }
        assertTrue(entrants > 0, "FA Cup entrants: " + entrants);
        assertTrue(game.getGameScripts().stream().anyMatch(s -> s.getName() != null && s.getName().contains("FA Cup")),
                "the FA Cup creation script is in the game");
    }

    /** FIX-FACUP-252: Welsh clubs in English divisions load with the ticked England; the cup edition resolves all */
    @Test
    void welshClubsOfEnglishLeaguesLoadAndCupResolvesAll() {
        SaveGame game = start(List.of("argentina", "england", "scotland"));
        List<String> ids = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            ids.add(c.getDataId());
        }
        for (String id : List.of("cardiff-city", "swansea-town", "newport-county", "wrexham")) {
            assertTrue(ids.contains(id), id + " plays in the English divisions");
        }
        for (Competition cup : DatabaseLoader.getInstance().getCompetitions()) {
            if ("fa-cup".equals(cup.getDataId())) {
                for (CompetitionEdition e : cup.getEditions()) {
                    if (e.getDataId() != null && e.getDataId().contains("1965")) {
                        assertEquals(252, e.getParticipantClubsIds().size(), e.getDataId());
                    }
                }
            }
        }
    }

    @Test
    void argentinaAloneBringsNoBritishClubs() {
        SaveGame game = start(List.of("argentina"));
        for (Club c : game.getAllClubs()) {
            assertEquals("argentina", c.getCountry().getDataId(), c.getDataId());
        }
        assertTrue(game.getAllCups().stream().noneMatch(c -> "fa-cup".equals(c.getDataId())));
        assertTrue(game.getGameScripts().stream().noneMatch(s -> s.getName() != null && s.getName().contains("FA Cup")));
    }

    @Test
    void irelandAndWalesAreGreyedNotFilledWith1888Clubs() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season season = DatabaseLoader.getInstance().getSeasonByDataId("1965");
        boolean british = false;
        for (NewCareerBuilder.CountryOption o : builder.countries(season)) {
            String id = o.country().getDataId();
            if ("england".equals(id) || "scotland".equals(id)) {
                assertTrue(o.available(), id + " is offered");
                british = true;
            }
            if ("ireland".equals(id) || "wales".equals(id) || "northern-ireland".equals(id)) {
                assertFalse(o.available(), id + " has no 1965 pack: greyed");
                assertEquals(0, o.clubs());
            }
        }
        assertTrue(british);
    }
}
