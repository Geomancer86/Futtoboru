package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.ai.Captain;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/** ECS-CMD: which orders the era opens, and each order's why and judgement (words + stars, D46). */
class EcsOrdersTest {

    private static final MatchCommand.Kind SHAPE = MatchCommand.Kind.SHAPE;
    private static final MatchCommand.Kind STYLE = MatchCommand.Kind.STYLE;
    private static final MatchCommand.Kind INSTRUCTION = MatchCommand.Kind.INSTRUCTION;

    @Test
    void the1888BenchChangesShapeAndStyleOnlyAtTheBreak() {
        assertTrue(OrderMenu.intervalOnly(true, 0), "1888: no touchline orders");
        assertFalse(OrderMenu.intervalOnly(true, 1));
        assertFalse(OrderMenu.intervalOnly(false, 0), "without the voice layer every order at any dead ball");
        assertFalse(OrderMenu.open(SHAPE, true, false));
        assertFalse(OrderMenu.open(STYLE, true, false));
        assertTrue(OrderMenu.open(INSTRUCTION, true, false), "an instruction goes through the captain");
        assertTrue(OrderMenu.open(SHAPE, true, true));
        assertTrue(OrderMenu.open(STYLE, false, false));
        assertFalse(OrderMenu.open(MatchCommand.Kind.TALK, false, true), "the talk has its own panel");
    }

    @Test
    void theBreakOffersEveryOrderAndPlayOnlyTheInstructions() {
        // ERA-25: the W-M is not an in-match order (it comes from the tactic); TAC65-02: nor the modern shapes yet
        int shapes = (int) java.util.Arrays.stream(Shape.values()).filter(Shape::inMatchOrder).count();
        int modern = (int) java.util.Arrays.stream(Shape.values()).filter(Shape::modern).count();
        assertEquals(Shape.values().length - 1 - modern, shapes);
        int all = shapes + TeamStyle.values().length + TeamInstruction.values().length;
        assertEquals(all, OrderMenu.all().size());
        assertEquals(all, OrderMenu.open(true, true).size());
        List<OrderMenu.Choice> inPlay = OrderMenu.open(true, false);
        assertEquals(TeamInstruction.values().length, inPlay.size());
        for (OrderMenu.Choice c : inPlay) {
            assertEquals(INSTRUCTION, c.kind());
        }
        assertEquals(new OrderMenu.Choice(SHAPE, 0), OrderMenu.all().get(0), "shapes first");
    }

    @Test
    void theCaptainsOwnCallIsJustRight() {
        for (int diff = -3; diff <= 3; diff++) {
            for (double minute : new double[] { 10, 45, 70, 89 }) {
                TeamInstruction call = Captain.order(diff, minute, 0.5);
                int band = OrderAdvice.band(INSTRUCTION, call.ordinal(), diff, minute);
                assertEquals(call == TeamInstruction.NONE ? 4 : 5, band, diff + " at " + minute);
                for (TeamInstruction i : TeamInstruction.values()) {
                    int b = OrderAdvice.band(INSTRUCTION, i.ordinal(), diff, minute);
                    assertTrue(b >= 1 && b <= 5, i + " " + b);
                    assertTrue(b <= band, i + " judged above the captain's call");
                }
            }
        }
    }

    @Test
    void anOrderAgainstTheScoreIsJudgedDown() {
        assertEquals(5, OrderAdvice.band(INSTRUCTION, TeamInstruction.BACKS_UP.ordinal(), -1, 70));
        assertEquals(1, OrderAdvice.band(INSTRUCTION, TeamInstruction.STAY_HOME.ordinal(), -1, 70),
                "sitting back a goal down late on");
        assertEquals(2, OrderAdvice.band(INSTRUCTION, TeamInstruction.STAY_HOME.ordinal(), -1, 30));
        assertEquals(4, OrderAdvice.band(INSTRUCTION, TeamInstruction.PRESS.ordinal(), -1, 70), "pulls the right way");
        assertEquals(2, OrderAdvice.band(INSTRUCTION, TeamInstruction.NONE.ordinal(), 2, 80),
                "leaving it when the captain would order");
        assertEquals(3, OrderAdvice.band(INSTRUCTION, TeamInstruction.WINGS.ordinal(), 1, 70));
        assertEquals(3, OrderAdvice.band(INSTRUCTION, TeamInstruction.LONG_KICKS.ordinal(), 0, 45));
    }

    @Test
    void theShapeFollowsTheScore() {
        int a = Shape.TWO_THREE_FIVE.ordinal();
        int b = Shape.TWO_TWO_SIX.ordinal();
        int c = Shape.ONE_TWO_SEVEN.ordinal();
        assertEquals(5, OrderAdvice.band(SHAPE, a, 1, 45), "guard a lead");
        assertEquals(1, OrderAdvice.band(SHAPE, c, 1, 45));
        assertEquals(4, OrderAdvice.band(SHAPE, a, 0, 45));
        assertEquals(5, OrderAdvice.band(SHAPE, c, -2, 75), "all out, two down late");
        assertEquals(4, OrderAdvice.band(SHAPE, b, -1, 70));
        assertEquals(2, OrderAdvice.band(SHAPE, a, -2, 45));
    }

    @Test
    void aStyleHasNoJudgementButAWhy() {
        assertEquals(OrderAdvice.NONE, OrderAdvice.band(STYLE, TeamStyle.COMBINATION.ordinal(), -2, 80));
        assertNull(OrderAdvice.wordKey(OrderAdvice.NONE));
        assertFalse(OrderAdvice.stars(OrderAdvice.NONE).seen(), "no opinion, no stars");
        assertEquals(PerceptionStars.whole(3), OrderAdvice.stars(3));
        assertTrue(OrderAdvice.stars(5).exact(), "the score is seen alike by all");
    }

    @Test
    void everyOrderHasItsWhyAndEveryBandItsWordInTheFourBundles() throws Exception {
        for (OrderMenu.Choice c : OrderMenu.all()) {
            String why = OrderAdvice.whyKey(c.kind(), c.arg());
            assertNotNull(why, c.toString());
            LanguageBundleKeysTest.assertKeyInAllBundles(why);
            assertNotNull(OrderMenu.label(c), c.toString());
        }
        for (int band = 1; band <= 5; band++) {
            LanguageBundleKeysTest.assertKeyInAllBundles(OrderAdvice.wordKey(band));
        }
        for (String key : new String[] { "watch_orders_half", "watch_orders_half_tip", "watch_tip_orders_half",
                "watch_order_none", "watch_order_judged", "watch_order_judged_tip",
                MatchWatchView.ordersButtonKey(true), MatchWatchView.ordersButtonKey(false) }) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
        assertTrue(MatchWatchView.whyText(SHAPE, 0, true).length() > MatchWatchView.whyText(SHAPE, 0, false).length(),
                "a shape's why carries the era's interval note in 1888");
        assertEquals(MatchWatchView.whyText(INSTRUCTION, 1, true), MatchWatchView.whyText(INSTRUCTION, 1, false));
    }
}
