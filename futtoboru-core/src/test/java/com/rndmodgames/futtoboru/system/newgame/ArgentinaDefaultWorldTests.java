package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.era.Meetings;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.authority.AuthorityOverview;
import com.rndmodgames.futtoboru.tables.authority.AuthorityScreenTable;

/**
 * FIX-ARG-WORLD (ARG-PLAYTEST run 3): an Argentina 1893 career started the way the New Career screen starts it, World
 * step left at its default, is the Argentine world only: no English cup draw stops the Lomas secretary on 1 January
 * (time moves past day one), the Authority screen's bodies are the AAFL's and its season reads "1893", Lomas joins
 * the AAFL league on its date. An England start still ticks every country with clubs.
 */
@Tag("slow")
class ArgentinaDefaultWorldTests extends BaseTest {

    private static final long SEED = 1893L;

    static List<String> defaultCountries = new ArrayList<>();
    static boolean calendarYear;
    static List<String> cups = new ArrayList<>();
    static List<String> blockingDraws = new ArrayList<>();
    static LocalDateTime dayTwo;
    static String labelOnDayOne;
    static String labelInMay;
    static List<String> bodies;
    static boolean offices;
    static String homePool;
    static int homeMen;
    static List<String> builtRegions = new ArrayList<>();
    static String lomasLeague;
    static String lomasLeagueCountry;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1893".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1893 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        calendarYear = NewCareerBuilder.calendarYearStart(season);
        // the screen's own default (NewCareerScreen.pickSeason): no country picked by hand
        List<Country> selected = builder.defaultCountries(season, builder.countries(season));
        for (Country c : selected) {
            defaultCountries.add(c.getDataId());
        }
        NewCareerChoices choices = new NewCareerChoices().season(season).countries(selected);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(choices.startingCountry());
        SaveGame game = builder.start(choices.manager(owner)
                .profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("lomas-athletic")).seed(SEED));
        for (Competition cup : game.getAllCups()) {
            cups.add(cup.getDataId());
        }
        labelOnDayOne = AuthorityScreenTable.seasonLabel(game);
        Club lomas = game.getCurrentClub();
        String country = lomas.getCountry().getDataId();
        bodies = AuthorityOverview.bodiesFor(Meetings.data(), country);
        offices = AuthorityOverview.officesInCountry(Meetings.data(), country,
                com.rndmodgames.futtoboru.engine.era.Council.BODY);
        homePool = CandidatePools.homeRegionOf(lomas) == null ? null : CandidatePools.homeRegionOf(lomas).dataId();
        homeMen = homePool == null ? 0 : CandidatePools.inRegion(game, homePool).size();
        for (com.rndmodgames.futtoboru.data.recruitment.PoolRegion r : CandidatePools.regions(game)) {
            builtRegions.add(r.dataId());
        }

        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = LocalDate.of(1893, 5, 1);
        for (int step = 0; step < 200 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
            if (engine.getNextGameAction() == FuttoboruGameEngine.DRAW_ACTION) {
                for (Message m : game.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        if (!concernsLomas(game, m, lomas)) {
                            blockingDraws.add(m.getMessageTime() + " " + m.getTitle());
                        }
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            if (dayTwo == null) {
                dayTwo = game.getGameDate();
            }
        }
        labelInMay = AuthorityScreenTable.seasonLabel(game);
        League league = Leagues.of(game, lomas);
        lomasLeague = league == null ? null : league.getName();
        lomasLeagueCountry = league == null ? null : league.getCountryDataId();
    }

    /** a draw of the AAFL league (Lomas plays in it) is his business; any other one is not */
    private static boolean concernsLomas(SaveGame game, Message m, Club lomas) {
        if ("LEAGUE_DRAW".equals(m.getMessageType())) {
            for (League l : Leagues.all(game)) {
                if (l.getId() != null && l.getId().equals(m.getActionData())) {
                    return l.getLeagueClubs() != null && l.getLeagueClubs().contains(lomas);
                }
            }
        }
        return false;
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theWorldStepTicksOnlyArgentina() {
        assertTrue(calendarYear, "1893 is a calendar-year start");
        assertEquals(List.of("argentina"), defaultCountries, "the start season's own countries only");
        assertFalse(cups.contains("fa-cup"), "no FA Cup in an Argentine career: " + cups);
    }

    @Test
    void noForeignDrawStopsTheSecretary() {
        assertTrue(blockingDraws.isEmpty(), "draws of competitions Lomas is not in: " + blockingDraws);
        assertNotNull(dayTwo);
        assertTrue(dayTwo.toLocalDate().isAfter(LocalDate.of(1893, 1, 1)), "time moves past day one: " + dayTwo);
    }

    @Test
    void theAuthorityScreenIsTheAaflsAndTheCalendarYear() {
        assertEquals(List.of("aafl"), bodies, "the player's own body");
        assertFalse(offices, "no League committee or FA council seat for an Argentine club");
        assertEquals("1893", labelOnDayOne, "the season before the league exists");
        assertEquals("1893", labelInMay, "the AAFL's season");
    }

    @Test
    void lomasJoinsTheAaflLeague() {
        assertNotNull(lomasLeague, "Lomas is in a league by May");
        assertEquals("argentina", lomasLeagueCountry);
    }

    /** ARG-POOL: the Candidates screen opens on Buenos Aires (no "these are the British regions" line), with men */
    @Test
    void theCandidatesScreenOpensOnAnArgentinePoolWithMen() {
        assertEquals("buenos-aires", homePool, "Lomas's own pool region");
        assertTrue(homeMen > 0, "Buenos Aires has men on day one");
        assertTrue(builtRegions.contains("rosario"), "the career builds the Argentine regions: " + builtRegions);
    }
}
