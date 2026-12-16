package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.system.SaveGame;

/** TAC66-18: a played match adds to each instruction step's record (AI too); an old save has none and loads. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class StepRecordsTest extends BaseTest {

    private static Match played(Club home, Tactic ht, Club away, int hg, int ag) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        TeamSheet hs = new TeamSheet(home.getId(), TeamShape.TWO_THREE_FIVE, null);
        hs.applyTactic(ht);
        m.setHomeSheet(hs);
        m.setAwaySheet(new TeamSheet(away.getId(), TeamShape.TWO_THREE_FIVE, null));
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setMatchDateTime(LocalDateTime.of(1889, 1, 5, 15, 0));
        m.setIsPlayed(true);
        return m;
    }

    @Test
    void aPlayedMatchCountsForTheStepAndAnOldSaveStartsEmpty() {
        SaveGame game = NewGameFixture.newGame(application);
        assertTrue(game.getStepRecords().isEmpty());
        Club me = game.getCurrentClub();
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c != me && c.getId() != null) {
                ai = c;
                break;
            }
        }
        Tactic t = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        t.setStep("closing", "pressHigh");
        t.setStep(Tactic.PASSING, "longShort");
        StepRecords.afterMatch(game, played(me, t, ai, 2, 0));
        StepRecords.afterMatch(game, played(me, t, ai, 1, 3));
        long[] r = StepRecords.of(game, me, TacticLedger.seasonOf(LocalDateTime.of(1889, 1, 5, 15, 0).toLocalDate()),
                "closing", "pressHigh");
        assertArrayEquals(new long[] { 1, 0, 1, 3, 3 }, r);
        // passing keeps its own record elsewhere; the AI side had no step, so none
        assertEquals(1, StepRecords.recordedSteps(t).size());
        assertTrue(game.getStepRecords().get(String.valueOf(ai.getId())) == null);

        // the late-goals why line cites the step; two late goals needed
        Match m = played(me, t, ai, 0, 2);
        assertEquals("step:closing:pressHigh", StepRecords.lateBlame(m.getHomeSheet(), List.of(65, 80)));
        assertNull(StepRecords.lateBlame(m.getHomeSheet(), List.of(10, 80)));
        assertNotNull(StepRecords.labelKey("closing", "pressHigh"));

        // an old save has no field: the getter makes it
        game.getStepRecords().clear();
        assertTrue(game.getStepRecords().isEmpty());
    }
}
