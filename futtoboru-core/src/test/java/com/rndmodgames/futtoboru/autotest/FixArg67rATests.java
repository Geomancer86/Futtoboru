package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.club.ChairmanLetter;
import com.rndmodgames.futtoboru.engine.era.EraEventScheduler;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.StartDate;
import com.rndmodgames.futtoboru.tables.authority.BodyTree;
import com.rndmodgames.futtoboru.engine.era.Meetings;

/**
 * FIX-ARG67R-A (D85 + D31): the review cards of the 1967 interior start (Talleres of Cordoba): era events by country,
 * the career's country first among the bodies with their dated name, start labels from the season's data, letters only
 * for the player's own bodies, the league's own match days, country-dated law lines.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class FixArg67rATests extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1967", "argentina", "talleres-cordoba", List.of("argentina"), false);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void anEnglishEventNeverReachesAnArgentineInbox() { // ARG67R-05
        EraProfile.Event cup = EraRules.profile().events().stream()
                .filter(e -> e.id().equals("league-1966-cup-single-final")).findFirst().orElseThrow();
        assertFalse(EraEventScheduler.reaches(run.game, cup), "the League Cup final at Wembley is England's news");
        long reaching = EraRules.profile().events().stream()
                .filter(e -> e.competitions().isEmpty() && e.countries().isEmpty())
                .filter(e -> EraEventScheduler.reaches(run.game, e)).count();
        assertTrue(reaching > 0, "an unscoped event still reaches everyone");
        for (EraProfile.Event e : EraRules.profile().events()) {
            if (!e.countries().isEmpty() && !e.countries().contains("argentina")) {
                assertFalse(EraEventScheduler.reaches(run.game, e), e.id());
            }
        }
    }

    @Test
    void theCareersCountryComesFirstAndTheAfaBearsItsDatedName() { // ARG67R-06
        LivingHistoryData data = Meetings.data();
        LocalDate day = LocalDate.of(1967, 3, 6);
        List<BodyTree.Node> tree = BodyTree.build(data, day, false, "argentina");
        int afa = -1;
        int fa = -1;
        for (int i = 0; i < tree.size(); i++) {
            if (tree.get(i).body().id().equals("aafl")) {
                afa = i;
            }
            if (tree.get(i).body().country() != null && tree.get(i).body().country().equals("england") && fa < 0) {
                fa = i;
            }
        }
        assertTrue(afa >= 0 && fa >= 0 && afa < fa, "the AFA (" + afa + ") before England's bodies (" + fa + ")");
        assertEquals("Asociación del Fútbol Argentino", data.nameOn("aafl", day));
    }

    @Test
    void theStartLinesNameTheDayEachStartRunsTo() { // ARG67R-09
        LocalDateTime seasonStart = LocalDateTime.of(1967, 1, 1, 4, 0);
        String opening = StartDate.OPENING.why(seasonStart, "argentina");
        String desk = StartDate.APRIL.why(seasonStart, "argentina");
        assertTrue(opening.contains("1967") && opening.contains("Mar 5"), opening); // NAC67-08: the first League day is Sunday 5 March, the Metropolitano's first round after the printed 3 March
        assertFalse(opening.contains("Saturday"), opening);
        assertFalse(opening.contains("{"), opening);
        assertFalse(desk.contains("April"), "a calendar-year season does not start in April: " + desk);
        assertTrue(desk.contains("1967"), desk);
    }

    @Test
    void theOtherBodiesLeaguesSendNoSeasonLetterToTalleres() { // ARG67R-10
        Club talleres = run.game.getCurrentClub();
        League own = Leagues.of(run.game, talleres);
        assertNotNull(own);
        assertTrue(Leagues.isNewsFor(run.game, own));
        League primera = null;
        for (League l : run.game.getMainAuthority().getLeagues()) {
            if (l.getName().startsWith("Argentine Primera Division")) {
                primera = l;
            }
        }
        assertNotNull(primera, "the AFA's Primera is in the game");
        assertFalse(Leagues.isNewsFor(run.game, primera), "Talleres is not in the AFA's Primera");
    }

    @Test
    void aLeagueOpensOnItsSourcedDayAndPlaysOnItsMatchDay() { // ARG67R-03
        SeasonCalendar cal = SeasonCalendar.forSeason(1967, "argentina");
        List<LocalDateTime> days = cal.leagueMatchDays(16, null);
        // FIX-NAC67-A: the game's first League day is the first Sunday on or after the printed 3 March (5 March): one day for card, letter and fixtures
        assertEquals(DayOfWeek.SUNDAY, days.get(0).getDayOfWeek(), "the opening, first Sunday on or after 3 March 1967");
        assertEquals(LocalDate.of(1967, 3, 5), days.get(0).toLocalDate());
        for (LocalDateTime d : days.subList(1, days.size())) {
            assertEquals(DayOfWeek.SUNDAY, d.getDayOfWeek(), "mostly Sundays (the calendar's matchDay): " + d);
        }
    }

    @Test
    void theWageLineReadsTheCountrysOwnLawRows() { // ARG67R-12
        LocalDate day = LocalDate.of(1967, 3, 6);
        assertEquals(Integer.valueOf(1961), ChairmanLetter.freeSince(day, "england", "football-league"));
        assertEquals(null, ChairmanLetter.freeSince(day, "argentina", "argentine-primera-division"));
    }
}
