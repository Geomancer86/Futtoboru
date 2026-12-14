package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-ARG68-C ARG68-12: a stage between levels (the Reclasificatorio) gives its clubs a survival aim and a verdict. */
class FixArg68CAimTests {

    private static Club club(long id) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club" + id);
        c.setCommittee(new ClubCommittee());
        return c;
    }

    @Test
    void arg6812EveryClubOfTheStageHoldsTheSeatsAsItsAimAndIsJudgedAtTheEnd() {
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            all.add(club(i));
            ids.add(i);
        }
        game.setAllClubs(all);
        LocalDateTime on = LocalDateTime.of(1968, 3, 10, 9, 0);
        RouteGoals.stageOpened(game, "stage-x", 1967, ids, on, 6);
        assertEquals(6, all.get(8).getCommittee().getStageAim().place, "a place among the six seats");
        assertEquals(10, all.get(8).getCommittee().getStageAim().size);
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            rows.add(LeagueStandingRow.of(i + 1, ids.get(i), 18, 8, 2, 8, 20, 20, 18 - i));
        }
        RouteGoals.stageEnded(game, "stage-x", 1967, rows, on.plusMonths(3), (MessageManager) null, null);
        assertEquals("met", all.get(0).getCommittee().getStageAim().result);
        assertEquals("missed", all.get(8).getCommittee().getStageAim().result);
        assertTrue(RouteGoals.stageVerdictLine(all.get(8), "stage-x", 1967).contains("6"), "the verdict line names the aim");
        assertEquals("", RouteGoals.stageVerdictLine(all.get(8), "stage-y", 1967), "another stage: no line");
    }
}
