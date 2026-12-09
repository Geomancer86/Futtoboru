package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC-14: a captain's-book switch to the chasing or holding plan (a TACTIC order) is counted by the ledger and by
 * familiarity under the tactic actually played, for the minutes it was in force.
 */
class BookSwitchSegmentsTest {

    private static final long PER_MINUTE = 60L * 30;

    private static Club club() {
        Club c = new Club();
        c.setId(7L);
        return c;
    }

    private static Match match(MatchCommand... orders) {
        Match m = new Match();
        m.setOrders(MatchCommand.encode(List.of(orders)));
        return m;
    }

    @Test
    void theLedgerCountsTheBookPlanFromTheMinuteItWasOrdered() {
        Club c = club();
        Tactic chasing = TacticLibrary.add(c, Tactic.fromLegacy("x", TeamShape.ONE_TWO_SEVEN, null, null));
        TeamSheet sheet = new TeamSheet(7L, TeamShape.TWO_THREE_FIVE, null);
        sheet.editCaptainsBook().setChasingId(chasing.getId());
        Match m = match(MatchCommand.tactic(60 * PER_MINUTE, Team.HOME, CaptainBook.CHASING));

        List<TacticLedger.Segment> segs = TacticLedger.segments(m, true, sheet.getTactic(), 90, c, sheet);
        assertEquals(2, segs.size(), segs.toString());
        assertEquals(60, segs.get(0).minutes());
        assertEquals(chasing.getId(), segs.get(1).tactic().getId(), "counted under the tactic played");
        assertEquals(TeamShape.ONE_TWO_SEVEN, segs.get(1).tactic().getShape());
        assertEquals(30, segs.get(1).minutes());

        // back to the plan: the sheet's tactic again
        Match back = match(MatchCommand.tactic(50 * PER_MINUTE, Team.HOME, CaptainBook.CHASING),
                MatchCommand.tactic(70 * PER_MINUTE, Team.HOME, CaptainBook.PLAN));
        assertEquals(3, TacticLedger.segments(back, true, sheet.getTactic(), 90, c, sheet).size());

        // without the club (the old call) a switch is not followed: one segment
        assertEquals(1, TacticLedger.segments(m, true, sheet.getTactic(), 90).size());
    }

    @Test
    void familiarityGrowsForTheBookPlanByItsMinutes() {
        Club c = club();
        Tactic holding = TacticLibrary.add(c, Tactic.fromLegacy("y", TeamShape.TWO_TWO_SIX, null, null));
        TeamSheet sheet = new TeamSheet(7L, TeamShape.TWO_THREE_FIVE, null);
        sheet.editCaptainsBook().setHoldingId(holding.getId());
        Match m = match(MatchCommand.tactic(75 * PER_MINUTE, Team.HOME, CaptainBook.HOLDING));

        List<Familiarity.Segment> segs = Familiarity.segments(m, true, sheet, 90, c);
        assertEquals(2, segs.size(), segs.toString());
        assertEquals(75, segs.get(0).minutes());
        assertEquals(15, segs.get(1).minutes());
        assertEquals(TeamShape.TWO_TWO_SIX, segs.get(1).tactic().getShape(), "the holding plan's shape");
        assertEquals(TeamShape.TWO_THREE_FIVE, Familiarity.segments(m, true, sheet, 90).get(1).tactic().getShape(),
                "no club: not followed");
    }
}
