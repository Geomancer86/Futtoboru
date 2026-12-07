package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-ET-WATCH: a watched tie that went to extra time shows the score after it (a.e.t.) once the match is over, and
 * the full-time card gives the extra time's own goals (the record less the ninety minutes; the rewatch: RewatchTests).
 */
class ExtraTimeWatchTests extends BaseTest {

    private static Match match(int home, int away, Boolean extraTime) {
        Match m = new Match();
        m.setHomeGoals(home);
        m.setAwayGoals(away);
        m.setExtraTime(extraTime);
        return m;
    }

    @Test
    void theScoreAfterExtraTimeShowsOnceTheMatchIsOver() {
        Match m = match(2, 1, Boolean.TRUE);
        assertArrayEquals(new int[] { 1, 1, 0 }, MatchWatchView.shownScore(m, 1, 1, false), "still playing: 90'");
        assertArrayEquals(new int[] { 2, 1, 1 }, MatchWatchView.shownScore(m, 1, 1, true), "over: a.e.t.");
        assertArrayEquals(new int[] { 1, 1, 0 }, MatchWatchView.shownScore(match(1, 1, null), 1, 1, true),
                "no extra time: the ninety minutes");
        assertArrayEquals(new int[] { 1, 1, 0 }, MatchWatchView.shownScore(new Match(), 1, 1, true),
                "not yet recorded");
        assertArrayEquals(new int[] { 1, 1, 1 }, MatchWatchView.shownScore(match(1, 1, Boolean.TRUE), 1, 1, true),
                "level after extra time (then kicks): still a.e.t.");

        String mark = LanguageModLoader.getValue("fix_et_watch_aet_mark");
        assertEquals("Hull 2 - 1 Leeds " + mark, MatchWatchView.scoreLine("Hull", 2, 1, "Leeds", true));
        assertEquals("Hull 1 - 1 Leeds", MatchWatchView.scoreLine("Hull", 1, 1, "Leeds", false));
    }

    @Test
    void theExtraTimeCardGivesItsOwnGoals() {
        assertArrayEquals(new int[] { 1, 0 }, ExtraTimeScore.goals(match(2, 1, Boolean.TRUE), 1, 1));
        assertNull(ExtraTimeScore.goals(match(1, 1, Boolean.TRUE), 2, 1), "a record below the ninety minutes");
        assertNull(ExtraTimeScore.goals(match(2, 1, null), 1, 1));
        String line = MatchWatchView.extraTimeLine(match(2, 1, Boolean.TRUE), 1, 1);
        assertNotNull(line);
        assertTrue(line.contains("2 - 1") && line.contains("1 - 0") && line.contains("1 - 1"), line);
        assertNull(MatchWatchView.extraTimeLine(match(1, 1, null), 1, 1));
    }
}
