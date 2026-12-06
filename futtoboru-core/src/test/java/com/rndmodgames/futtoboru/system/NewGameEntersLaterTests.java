package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FIX-ENTERSLATER: a UI New Career with every country ticked (the default of an England start) used to list all 30
 * Scottish clubs from day one, though the Scottish League and its clubs enter on 30 April 1890 (PACK-89,
 * competitions.json {@code entersLater}). They now wait for their founding day, as in the England-only path.
 */
@Tag("slow")
class NewGameEntersLaterTests {

    private static final long SEED = 1888L;
    private static final LocalDateTime FOUNDED = LocalDateTime.of(1890, 4, 30, 0, 0);

    private static Futtoboru app;

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** The New Career flow of the screen: the season's default countries, every one ticked, a club of England. */
    private static SaveGame uiCareer(String seasonId, String clubDataId) {
        app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (seasonId.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, seasonId + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Country> selected = builder.defaultCountries(season, builder.countries(season));
        NewCareerChoices choices = new NewCareerChoices().season(season).countries(selected);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(choices.startingCountry());
        return builder.start(choices.manager(owner).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId(clubDataId)).seed(SEED));
    }

    private static int scots(SaveGame g) {
        return (int) g.getAllClubs().stream().filter(c -> c.getCountry() != null
                && "scotland".equals(c.getCountry().getDataId())).map(Club::getId).distinct().count();
    }

    private static void enterOnTheFoundingDay(SaveGame g, int atStart, int onTheDay) {
        assertEquals(atStart, scots(g), "only the start season's own Scots at the start");
        assertTrue(g.getSelectedCountries().stream().anyMatch(c -> "scotland".equals(c.getDataId())),
                "Scotland is ticked, as by default");
        DatabaseLoader db = DatabaseLoader.getInstance();
        g.setGameDate(FOUNDED.minusDays(1));
        LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, db, app.random(), null), g.getGameDate());
        assertEquals(atStart, scots(g), "no more Scots the day before 30 April 1890");
        g.setGameDate(FOUNDED);
        assertFalse(LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, db, app.random(), null),
                g.getGameDate()).isEmpty(), "the Scottish League is founded");
        StringBuilder missing = new StringBuilder();
        for (String id : db.getFoundedLeagues().stream().filter(f -> "scottish-league".equals(f.competitionDataId()))
                .findFirst().orElseThrow().entering()) {
            Club c = db.getClubByDataId(id);
            if (c == null || g.getClubById(c.getId()) == null) {
                missing.append(' ').append(id).append(c == null ? "(no db club)" : "");
            }
        }
        assertEquals("", missing.toString(), "every club of the founding day is in the world");
        assertEquals(onTheDay, scots(g), "the Scottish clubs of the world on the day; missing:" + missing + " have:" + g.getAllClubs().stream().filter(c -> c.getCountry() != null && "scotland".equals(c.getCountry().getDataId())).map(Club::getDataId).sorted().toList());
        assertNotNull(Leagues.byDataId(g, "scottish-league"));
    }

    @Test
    void anEighteenEightyEightCareerWithEveryCountryTickedHasNoScotBeforeTheFoundingDay() {
        enterOnTheFoundingDay(uiCareer("1888-89", "preston-north-end"), 0, 30);
    }

    @Test
    void anEighteenEightyNineCareerWithEveryCountryTickedHasNoScotBeforeTheFoundingDay() {
        // FIX-ENTERS89: all 30 Scots of the league's founding day (11 founders + 19 league-less, competitions.json
        // scottish-league) enter on 30 April 1890. The 1889-90 squads add two Scottish clubs outside those 30
        // (Newmilns, St Bernard's: in the world from day one), so 32 in all. 11 league-less clubs have only 1888-89
        // squads and are built from them, as the 1888-89 start builds them
        SaveGame g = uiCareer("1889-90", "preston-north-end");
        enterOnTheFoundingDay(g, 2, 32);
        for (String id : List.of("kilmarnock", "mossend-swifts", "montrose", "hurlford", "greenock-morton",
                "raith-rovers", "ayr", "linthouse", "royal-albert", "moffat", "dykebar")) {
            Club c = g.getClubById(DatabaseLoader.getInstance().getClubByDataId(id).getId());
            assertTrue(c.getPlayers().size() >= 11, id + " has its squad: " + c.getPlayers().size());
        }
    }

    @Test
    void aStartPastTheFoundingDayHasTheScottishLeagueFromDayOne() {
        SaveGame g = uiCareer("1892-93", "preston-north-end");
        assertNotNull(Leagues.byDataId(g, "scottish-league"), "founded at the start");
        assertTrue(scots(g) >= 11, "the founders are in from day one: " + scots(g));
    }

    @Test
    void aCareerOfTheLaterCountryAloneKeepsItsClubs() {
        app = new Futtoboru(SEED);
        app.prepareNewGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        SaveGame g = new SaveGame();
        g.setGameStartDate(db.getSeasonByDataId("1888-89").getStartDate());
        NewGameClubs.addTo(g, db.getCompetitions(), List.of(db.getCountryByDataId("scotland")));
        assertTrue(scots(g) >= 30, "scots: " + scots(g));
    }
}
