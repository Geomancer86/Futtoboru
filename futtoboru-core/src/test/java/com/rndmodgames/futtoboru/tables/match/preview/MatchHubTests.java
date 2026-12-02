package com.rndmodgames.futtoboru.tables.match.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub.State;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub.Step;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub.StepView;

/** MD-01a: the hub's four steps and their states, and when the "Back to the match" bar shows. */
class MatchHubTests {

    private static TeamSheets.Check check(int filled, int fit, List<Integer> outOfPosition, boolean noCaptain,
            List<TeamSheets.Unavailable> out) {
        return new TeamSheets.Check(filled, fit, outOfPosition, noCaptain, out);
    }

    private static TeamSheets.Check full() {
        return check(11, 16, List.of(), false, List.of());
    }

    @Test
    void fourStepsInOrderAndAllFourOpen() {
        List<StepView> steps = MatchHub.steps(MatchHub.otherSide(null, false), full(), false, "Ross", false, false,
                "2-3-5", "dribbling game", null);
        assertEquals(List.of(Step.OTHER_SIDE, Step.TEAM_SHEET, Step.CAPTAIN_ORDERS, Step.WORD_TO_MEN),
                steps.stream().map(StepView::step).toList());
        for (StepView v : steps) {
            assertTrue(v.opens(), v.step() + " opens (MD-01d: none is still coming)");
            assertFalse(v.step().coming(), v.step() + " is built");
        }
    }

    @Test
    void theWordIsToDoUntilChosenThenDoneWithItsName() {
        StepView none = MatchHub.word(null);
        assertEquals(State.TO_DO, none.state());
        assertEquals("hub_word_none", none.lineKey());
        StepView said = MatchHub.word(com.rndmodgames.futtoboru.engine.morale.DressingRoomWord.STEADY);
        assertEquals(State.DONE, said.state());
        assertEquals("hub_word_said", said.lineKey());
        assertEquals(List.of("Steady them"), said.args());
        assertEquals(State.TO_DO, MatchHub.word("shout").state(), "an unknown word is no word");
    }

    @Test
    void ordersAreToDoUntilConfirmedThenDone() {
        StepView todo = MatchHub.orders(full(), false, false, "Ross", "2-3-5", "dribbling game");
        assertEquals(State.TO_DO, todo.state());
        assertEquals("hub_orders_to_do", todo.lineKey());
        assertEquals(List.of("Ross", "2-3-5", "dribbling game"), todo.args());
        StepView done = MatchHub.orders(full(), true, false, "Ross", "2-3-5", "dribbling game");
        assertEquals(State.DONE, done.state());
        assertEquals("hub_orders_done", done.lineKey());
        assertEquals(State.TO_DO, MatchHub.orders(null, true, false, null, null, null).state(), "nobody named");
        StepView changed = MatchHub.orders(full(), false, true, "Ross", "2-2-6", "dribbling game");
        assertEquals(State.TO_DO, changed.state(), "the sheet changed since the orders were given");
        assertEquals("hub_orders_changed", changed.lineKey());
        assertEquals(List.of("Ross", "2-2-6", "dribbling game"), changed.args());
        assertEquals("hub_orders_changed", MatchHub.orders(check(11, 16, List.of(4), false, List.of()), false, true,
                "Ross", "1-2-7", "x").lineKey(), "any change since: to do, even with a man out of position");
    }

    @Test
    void ordersWarnForNoCaptainAShortSideOrAManOutOfPositionEvenWhenConfirmed() {
        assertEquals("hub_sheet_no_captain",
                MatchHub.orders(check(11, 16, List.of(), true, List.of()), true, false, null, "", "x").lineKey());
        assertEquals("hub_sheet_short",
                MatchHub.orders(check(10, 10, List.of(), false, List.of()), true, false, "R", "", "x").lineKey());
        assertEquals("hub_sheet_empty",
                MatchHub.orders(check(9, 16, List.of(), false, List.of()), true, false, "R", "", "x").lineKey());
        StepView out = MatchHub.orders(check(11, 16, List.of(4), false, List.of()), true, false, "R", "", "x");
        assertEquals(State.WARNING, out.state());
        assertEquals("hub_sheet_out_of_position", out.lineKey());
    }

    @Test
    void theOtherSideIsToDoUntilItsCardIsRead() {
        OppositionData.Text line = OppositionData.Text.of("hub_other_side_line", "Preston", "2-3-5", "x", "y");
        StepView before = MatchHub.otherSide(line, false);
        assertEquals(State.TO_DO, before.state());
        assertEquals("hub_other_side_line", before.lineKey());
        assertEquals(line.args(), before.args());
        assertEquals(State.DONE, MatchHub.otherSide(line, true).state());
        assertEquals("hub_other_side_none", MatchHub.otherSide(null, true).lineKey());
    }

    @Test
    void aFullSheetWithACaptainIsDone() {
        StepView v = MatchHub.teamSheet(full(), false, "Ross");
        assertEquals(State.DONE, v.state());
        assertEquals("hub_sheet_ready", v.lineKey());
        assertEquals(List.of("Ross"), v.args());
    }

    @Test
    void nobodyNamedIsToDo() {
        assertEquals(State.TO_DO, MatchHub.teamSheet(null, false, null).state());
        StepView v = MatchHub.teamSheet(check(0, 16, List.of(), true, List.of()), false, null);
        assertEquals(State.TO_DO, v.state());
        assertEquals("hub_sheet_none", v.lineKey());
    }

    @Test
    void aManWhoCannotPlayIsTheFirstWarning() {
        Player hurt = new Player();
        hurt.setId(7L);
        StepView v = MatchHub.teamSheet(check(11, 16, List.of(3), true,
                List.of(new TeamSheets.Unavailable(4, hurt, Availability.Reason.INJURED))), true, null);
        assertEquals(State.WARNING, v.state());
        assertEquals("hub_sheet_unavailable", v.lineKey());
        assertEquals(List.of("7"), v.args(), "named (the id when he has no person)");
    }

    @Test
    void warningsInTheirOrder() {
        assertEquals("hub_sheet_short", MatchHub.teamSheet(check(10, 10, List.of(), false, List.of()), false, "R")
                .lineKey());
        StepView empty = MatchHub.teamSheet(check(10, 16, List.of(), false, List.of()), false, "R");
        assertEquals("hub_sheet_empty", empty.lineKey());
        assertEquals(List.of(10), empty.args());
        assertEquals("hub_sheet_no_captain",
                MatchHub.teamSheet(check(11, 16, List.of(2), true, List.of()), true, null).lineKey());
        StepView out = MatchHub.teamSheet(check(11, 16, List.of(2, 5), false, List.of()), true, "R");
        assertEquals("hub_sheet_out_of_position", out.lineKey());
        assertEquals(List.of(2), out.args());
        StepView night = MatchHub.teamSheet(full(), true, "R");
        assertEquals(State.WARNING, night.state());
        assertEquals("hub_sheet_committee", night.lineKey());
    }

    @Test
    void theBackBarShowsWhereBackLeadsToThePreview() {
        assertTrue(MatchHub.showsBackBar(List.of(GameScreenId.HOME, GameScreenId.MATCH_PREVIEW,
                GameScreenId.MAIN_SQUAD)));
        assertFalse(MatchHub.showsBackBar(List.of(GameScreenId.HOME, GameScreenId.MATCH_PREVIEW)),
                "not on the hub itself");
        assertFalse(MatchHub.showsBackBar(List.of(GameScreenId.MATCH_PREVIEW, GameScreenId.MATCH_RESULT)),
                "not on the result: the match is played");
        assertFalse(MatchHub.showsBackBar(List.of(GameScreenId.MATCH_PREVIEW, GameScreenId.MAIN_SQUAD,
                GameScreenId.PLAYER_DETAIL)), "two steps away: Back leads to the Squad");
        assertFalse(MatchHub.showsBackBar(List.of(GameScreenId.MAIN_SQUAD)));
        assertFalse(MatchHub.showsBackBar(null));
    }
}
