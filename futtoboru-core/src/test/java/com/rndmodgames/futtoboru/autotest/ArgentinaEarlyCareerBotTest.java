package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.era.Amateurism;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.engine.holiday.Milestones;
import com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ARG-LONG (c): the early Argentine starts played day by day: 1893 (Lomas Athletic) for three seasons, 1891 (St.
 * Andrew's) for one with the strict amateur rule and the under-the-table lever on for every club, and 1890 (St.
 * Andrew's), whose jump ahead (ARG-PLAY-8) reaches the league's founding and its first match before the year is
 * played on. Each prints one LONG65 line. Jenkins nightly only ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class ArgentinaEarlyCareerBotTest extends BaseTest {

    static final LocalDateTime OLD_MAN = LocalDateTime.of(1860, 7, 14, 0, 0);

    private static void sane(Career1965 run, String what) {
        assertTrue(run.problems.isEmpty(), what + ": " + run.problems);
        assertFalse(run.finalTables().isEmpty(), what + ": a league finished its table");
        double goals = run.leagueGoalsPerGame();
        assertTrue(goals > 1.0 && goals < 9.0, what + ": goals per game " + goals);
        Club own = run.game.getCurrentClub();
        assertTrue(own.getPlayers().size() >= 11 && own.getPlayers().size() <= 60,
                what + ": squad " + own.getPlayers().size());
        assertNotNull(own.getClubBalance(), what + ": balance");
        assertTrue(own.getClubBalance().abs().compareTo(Career1965.BALANCE_LIMIT) < 0,
                what + ": balance " + own.getClubBalance());
    }

    @Test
    void the1893StartPlaysThreeSeasons() {
        LocalDate end = LocalDate.of(1896, 1, 31);
        try {
            Career1965 run = Career1965.start("1893", "argentina", "lomas-athletic", List.of("argentina"), false,
                    OLD_MAN);
            run.playTo(end);
            System.out.println(run.longReport("ArgentinaEarly1893Bot"));
            sane(run, "1893");
            assertEquals(end.plusDays(1), run.today());
            assertEquals(List.of(), run.unplayedLeagueFixtures(end));
        } finally {
            Career1965.finish();
        }
    }

    @Test
    void the1891StartIsStrictAmateurWithTheLeverOnAndPlaysAYear() {
        LocalDate end = LocalDate.of(1892, 1, 31);
        try {
            Career1965 run = Career1965.start("1891", "argentina", "st-andrews-athletic-ar", List.of("argentina"),
                    false, OLD_MAN);
            LocalDate day = run.today();
            int clubs = 0;
            for (Club c : run.game.getAllClubs()) {
                if (c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                    clubs++;
                    assertTrue(Amateurism.strict(run.game, c, day), c.getDataId() + " is strictly amateur on " + day);
                    assertTrue(AmateurismoMarron.openTo(run.game, c, day),
                            c.getDataId() + " has the lever open on " + day);
                }
            }
            assertTrue(clubs > 0, "Argentine clubs in the world");
            run.playTo(end);
            System.out.println(run.longReport("ArgentinaEarly1891Bot") + ", clubs " + clubs);
            sane(run, "1891");
            assertEquals(end.plusDays(1), run.today());
        } finally {
            Career1965.finish();
        }
    }

    @Test
    void the1890StartJumpsAheadToTheFirstLeagueMatchAndPlaysOn() {
        LocalDate end = LocalDate.of(1892, 1, 31);
        try {
            Career1965 run = Career1965.start("1890", "argentina", "st-andrews-athletic-ar", List.of("argentina"),
                    false, OLD_MAN);
            DatabaseLoader db = DatabaseLoader.getInstance();
            Milestones.Milestone first = Milestones.next(run.game, db.getFoundedLeagues(), db::getCompetitionByDataId,
                    run.today());
            assertNotNull(first, "a milestone after the start");
            jump(run, first.day());
            assertEquals(first.day(), run.today(), "the first jump reaches the founding");
            // the founding day itself, as the player would: Continue until the day has passed
            run.playTo(run.today());
            Milestones.Milestone second = Milestones.next(run.game, db.getFoundedLeagues(), db::getCompetitionByDataId,
                    run.today());
            assertNotNull(second, "a milestone after the founding");
            jump(run, second.day());
            assertEquals(second.day(), run.today(), "the second jump reaches the first League match");
            assertFalse(second.day().isBefore(LocalDate.of(1891, 4, 12)), "not before 12 April 1891: " + second.day());
            run.playTo(end);
            System.out.println(run.longReport("ArgentinaEarly1890Bot") + ", milestones " + first.day() + " then "
                    + second.day());
            sane(run, "1890");
            assertEquals(end.plusDays(1), run.today());
        } finally {
            Career1965.finish();
        }
    }

    private static void jump(Career1965 run, LocalDate day) {
        CommitteeHoliday holiday = run.engine.startHoliday(CommitteeHoliday.Until.MILESTONE, day);
        CommitteeHoliday.End result;
        int steps = 0;
        while ((result = holiday.step()) == null && steps++ < 800) {
            // one day a step
        }
        assertEquals(CommitteeHoliday.End.REACHED, result, "the jump to " + day);
        holiday.finish();
    }
}
