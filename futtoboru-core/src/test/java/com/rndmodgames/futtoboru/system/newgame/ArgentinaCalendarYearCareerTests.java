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
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-PLAY-1 (D43): a player career started in Argentina 1893 runs its engagements on the calendar year: the start
 * squads are engaged for 1893 to 31 December 1893, nothing rolls over on 1 May, the retained list opens in December
 * and the engagements roll over to 1894 when the year turns. An England build afterwards is back on May to April.
 *
 * <p>ARG-PLAY-2: the season windows follow the Argentine year too: the committee's season is 1893 all year and is
 * reviewed once the league is over (never a "1892" season from England's April turn), no candidate arrives in the
 * Argentine close season (September on), the "not retained" lists come in January (1893's at the start, 1894's
 * when the year turns), never in May.
 */
@Tag("slow")
class ArgentinaCalendarYearCareerTests extends BaseTest {

    private static final long SEED = 1893L;

    static boolean calendarYear;
    static Integer startSeason;
    static LocalDateTime startEnd;
    static Integer seasonOnFirstJune;
    static Integer retainedListSeason;
    static Integer seasonOnNewYear;
    static LocalDateTime reached;
    static List<String> clubsNotRolled = new ArrayList<>();
    static boolean englandAfter;
    static List<Integer> committeeYears = new ArrayList<>();
    static Integer firstReviewed;
    static LocalDate firstReviewedOn;
    static LocalDate notRetained1893On;
    static Integer notRetainedAtEnd;
    static String arrivalsInOctober;
    static Integer committeeYearAtEnd;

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
        calendarYear = ContractCalendar.isCalendarYear();
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        Club lomas = db.getClubByDataId("lomas-athletic");
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(lomas).seed(SEED));
        Club mine = game.getCurrentClub();
        for (PlayerContract c : mine.getPlayerContracts()) {
            if (c != null && Boolean.TRUE.equals(c.getIsActive())) {
                startSeason = c.getSeason();
                startEnd = c.getEndDate();
                break;
            }
        }

        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = LocalDate.of(1894, 1, 10);
        for (int step = 0; step < 500 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            LocalDate today = game.getGameDate().toLocalDate();
            if (seasonOnFirstJune == null && !today.isBefore(LocalDate.of(1893, 6, 1))) {
                seasonOnFirstJune = game.getContractsSeason();
            }
            if (retainedListSeason == null && !today.isBefore(LocalDate.of(1893, 12, 31))) {
                retainedListSeason = game.getRetainedListSeason();
            }
            // ARG-PLAY-2: the committee's season, its review, the candidates and the not-retained lists
            com.rndmodgames.futtoboru.data.ClubCommittee committee = mine.getCommittee();
            if (committee != null && today.getYear() == 1893 && committee.getSeasonYear() != null
                    && !committeeYears.contains(committee.getSeasonYear())) {
                committeeYears.add(committee.getSeasonYear());
            }
            if (committee != null && firstReviewed == null && committee.getReviewedYear() != null) {
                firstReviewed = committee.getReviewedYear();
                firstReviewedOn = today;
            }
            if (notRetained1893On == null && Integer.valueOf(1893).equals(game.getNotRetainedListSeason())) {
                notRetained1893On = today;
            }
            if (arrivalsInOctober == null && !today.isBefore(LocalDate.of(1893, 10, 15))) {
                arrivalsInOctober = String.valueOf(game.getCandidateArrivalsMonth());
            }
        }
        reached = game.getGameDate();
        seasonOnNewYear = game.getContractsSeason();
        notRetainedAtEnd = game.getNotRetainedListSeason();
        committeeYearAtEnd = mine.getCommittee() != null ? mine.getCommittee().getSeasonYear() : null;
        for (PlayerContract c : mine.getPlayerContracts()) {
            if (c != null && Boolean.TRUE.equals(c.getIsActive()) && c.getSeason() != null && c.getSeason() < 1894) {
                clubsNotRolled.add(String.valueOf(c.getPlayerId()));
            }
        }

        // an England build afterwards is back on England's year
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        new Futtoboru(SEED).prepareNewGame();
        englandAfter = !ContractCalendar.isCalendarYear();
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theStartSquadsAreEngagedForTheCalendarYear() {
        assertTrue(calendarYear, "an Argentine start runs engagements on the calendar year");
        assertEquals(1893, startSeason);
        assertEquals(LocalDateTime.of(1893, 12, 31, 23, 59, 59), startEnd);
    }

    @Test
    void nothingRollsOverOnTheFirstOfMay() {
        assertEquals(1893, seasonOnFirstJune, "still the 1893 engagements in June");
    }

    @Test
    void theRetainedListOpensInDecember() {
        assertEquals(1893, retainedListSeason);
    }

    @Test
    void theEngagementsRollOverWhenTheYearTurns() {
        assertFalse(reached.toLocalDate().isBefore(LocalDate.of(1894, 1, 10)), "reached " + reached);
        assertEquals(1894, seasonOnNewYear);
        assertTrue(clubsNotRolled.isEmpty(), "men still on 1893 engagements: " + clubsNotRolled);
    }

    @Test
    void theCommitteeSeasonIsTheCalendarYearReviewedAfterTheLeague() {
        assertEquals(List.of(1893), committeeYears, "the committee's season in 1893");
        assertEquals(1893, firstReviewed, "first review on " + firstReviewedOn);
        assertFalse(firstReviewedOn.isBefore(LocalDate.of(1893, 8, 1)), "reviewed before the league ended: "
                + firstReviewedOn);
        assertEquals(1894, committeeYearAtEnd);
    }

    @Test
    void noCandidateArrivesInTheArgentineCloseSeason() {
        assertEquals("1893-08", arrivalsInOctober);
    }

    @Test
    void theNotRetainedListsComeInJanuaryNotMay() {
        assertNotNull(notRetained1893On, "the 1893 not-retained lists");
        assertEquals(java.time.Month.JANUARY, notRetained1893On.getMonth(), "1893 lists on " + notRetained1893On);
        assertEquals(1894, notRetainedAtEnd);
    }

    @Test
    void anEnglandBuildIsBackOnMayToApril() {
        assertTrue(englandAfter);
    }
}
