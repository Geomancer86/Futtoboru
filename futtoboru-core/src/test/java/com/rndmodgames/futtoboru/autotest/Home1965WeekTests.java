package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.main.HomeScreenTable;
import com.rndmodgames.futtoboru.tables.main.ManagerWeek;
import com.rndmodgames.futtoboru.tables.main.ManagerWeekCard;

/**
 * REV65-10: the Home "This week" lines of a real England 1965-66 career (Liverpool): an engagement ending with the
 * season, an injured man, the table place, and a deadline line only if the data has a deadline that day; and the
 * full Home screen with them fits at 960x540 and 1280x720.
 */
@Tag("slow")
class Home1965WeekTests extends ScreenHarness {

    private static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    private LocalDate lateSeason() {
        Club club = run.game.getCurrentClub();
        int season = ContractCalendar.seasonOf(club, run.game.getGameDate().toLocalDate());
        LocalDate day = ContractCalendar.seasonEnd(club, season).toLocalDate().minusDays(20);
        run.game.setGameDate(day.atTime(9, 0));
        // ENGREV-19 shows the table place only once a league match is played: twenty days from the end the club has
        // played most of its fixtures, so record them as other table tests do
        if (club.getMatchesPlayed() == null || club.getMatchesPlayed() == 0) {
            club.setMatchesPlayed(36);
        }
        Player p = club.getPlayers().get(0);
        com.rndmodgames.futtoboru.data.PlayerContract c = club.getContractForPlayer(p.getId());
        assertNotNull(c, "the man has an engagement");
        c.setSeason(season); // his engagement ends with this season
        c.setLastSeason(season);
        PlayerInjury i = new PlayerInjury();
        i.setUntil(day.plusDays(6).atStartOfDay());
        p.setInjury(i);
        return day;
    }

    @Test
    void aLateSeasonWeekListsTheEngagementsTheInjuryAndTheTable() {
        LocalDate day = lateSeason();
        Club club = run.game.getCurrentClub();
        List<ManagerWeek.Line> lines = ManagerWeek.of(run.game, club, day, null, 0);
        List<String> kinds = new ArrayList<>();
        lines.forEach(l -> kinds.add(l.kind()));
        assertTrue(kinds.contains("engagements"), kinds.toString());
        assertTrue(kinds.contains("injury"), kinds.toString());
        assertTrue(kinds.contains("table"), kinds.toString());
        assertEquals(TransferDeadline.deadlineFor(run.game, club, day) != null
                && !day.isAfter(TransferDeadline.deadlineFor(run.game, club, day)), kinds.contains("deadline"),
                "a deadline line exactly when the data has one ahead");
        for (ManagerWeek.Line l : lines) {
            assertFalse(l.text().contains("gp06_"), l.text());
        }
    }

    @Test
    void theFullHomeFitsAt960x540And1280x720() {
        lateSeason();
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                HomeScreenTable home = new HomeScreenTable(run.app);
                home.updateDynamicComponents();
                place(stage, size, home);
                String where = where("home 1965", size);
                assertNotNull(home.findActor(ManagerWeekCard.NAME), where + ": the This week card");
                assertFits(stage, home, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
