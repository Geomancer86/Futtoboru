package com.rndmodgames.futtoboru.tables.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * REV65-10: the Home "This week" card also lists the engagements ending with the season (inside the notice window),
 * the transfer deadline when the league's data has one, the injured men's return days, and the table place with the
 * last five results; with no deadline in the data (1888-89) there is no deadline line and no modern word.
 */
@Tag("slow")
class ManagerWeekLinesTests extends BaseTest {

    private SaveGame game;
    private Club club;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        League fl = new League();
        fl.setId(game.getIdAllocator().nextId());
        fl.setName("Football League");
        fl.setDataId("football-league");
        fl.setLevel(1);
        fl.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(fl);
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        Competition record = new Competition();
        record.setId(game.getIdAllocator().nextId());
        record.setName("Football League");
        record.setDataId("football-league");
        game.getAllLeagues().add(record);
        for (Club c : ContractManager.uniqueClubs(game)) {
            fl.getLeagueClubs().add(c);
        }
        club = game.getCurrentClub();
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    private static List<String> kinds(List<ManagerWeek.Line> lines) {
        List<String> out = new ArrayList<>();
        lines.forEach(l -> out.add(l.kind()));
        return out;
    }

    private void injure(LocalDate today, int days) {
        Player p = club.getPlayers().get(0);
        PlayerInjury i = new PlayerInjury();
        i.setUntil(today.plusDays(days).atStartOfDay());
        p.setInjury(i);
    }

    @Test
    void aWeekWithADeadlineAnEndingEngagementAndAnInjury() {
        EraTestOverride.transferDeadline("04-10", "1888-09-09");
        LocalDate today = LocalDate.of(1889, 3, 31);
        injure(today, 9);
        List<ManagerWeek.Line> lines = ManagerWeek.of(game, club, today, null, 0);
        List<String> kinds = kinds(lines);
        assertTrue(kinds.contains("deadline"), kinds.toString());
        assertTrue(kinds.contains("injury"), kinds.toString());
        assertTrue(kinds.contains("engagements"), kinds.toString());
        for (ManagerWeek.Line l : lines) {
            if (l.kind().equals("deadline")) {
                assertTrue(l.text().contains("10 days"), l.text());
                assertEquals(GameScreenId.SHORTLIST, l.screen());
            }
            if (l.kind().equals("injury")) {
                assertTrue(l.text().contains("back in 9 days"), l.text());
            }
            if (l.kind().equals("engagements")) {
                assertEquals(GameScreenId.RETAINED_LIST, l.screen());
            }
            assertFalse(l.text().contains("gp06_"), l.text());
        }
    }

    @Test
    void noDeadlineLineWhereTheDataHasNone() {
        LocalDate today = LocalDate.of(1889, 3, 10);
        for (ManagerWeek.Line l : ManagerWeek.of(game, club, today, null, 0)) {
            assertFalse(l.kind().equals("deadline"), l.text());
            assertFalse(l.text().toLowerCase().contains("transfer"), l.text());
        }
    }

    @Test
    void formIsTheLastFiveResultsOldestFirst() {
        List<Match> played = new ArrayList<>();
        int[][] goals = { { 1, 0 }, { 0, 0 }, { 0, 2 }, { 3, 1 }, { 2, 2 }, { 0, 1 } };
        for (int i = 0; i < goals.length; i++) {
            Match m = new Match();
            m.setHomeClubId(club.getId());
            m.setAwayClubId(-1L);
            m.setHomeGoals(goals[i][0]);
            m.setAwayGoals(goals[i][1]);
            m.setIsPlayed(true);
            m.setMatchDateTime(LocalDate.of(1888, 10, 1).plusDays(7L * i).atTime(15, 0));
            played.add(m);
        }
        club.setPlayedMatches(played);
        assertNotNull(club.getPlayedMatches());
        assertEquals("D L W D L", ManagerWeek.form(club, 5));
    }
}
