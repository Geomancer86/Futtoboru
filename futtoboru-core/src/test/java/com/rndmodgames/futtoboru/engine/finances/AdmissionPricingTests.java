package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate.Goal;
import com.rndmodgames.futtoboru.engine.finances.AdmissionDelegate.Pick;

/**
 * PRICE-AI: the committee's pricing-goal logic, as a pure function (no game, no draw). The best-gate goal picks the
 * price that brings the most money; the fill-the-ground goal picks a lower, affordable price that still fills the
 * ground; both are deterministic (the same inputs always give the same price).
 */
class AdmissionPricingTests {

    private static final int LEAGUE = Match.LEAGUE_MATCH;

    /** data League price 2d, the sourced steps 2/3/4/6, a fixture of two average sides (pull 2 => fair price 3d). */
    private static ClubEconomy economy() {
        ClubEconomy e = ClubEconomy.defaults("league");
        e.setLeagueAdmissionPence(2);
        return e;
    }

    @Test
    void theBestGateGoalPicksThePriceThatBringsTheMostMoney() {
        ClubEconomy e = economy();
        double pull = 2.0; // a strong fixture: the dearer step still draws
        int cap = 1_000_000; // a huge ground: nothing caps the sale, so the choice is the crowd's answer alone
        Pick best = AdmissionDelegate.bestPence(e.getAdmissionSteps(), e, LEAGUE, pull, cap, 1.0, Goal.BEST_GATE);

        // the step with the most money (price x attendance) is 3d, not the full 6d (too few would pay) nor 2d (cheap)
        assertEquals(3, (int) best.pence(), "best gate charges 3d");
        double top = AdmissionDelegate.tickets(e, LEAGUE, pull, cap, 1.0, best.pence()) * best.pence();
        for (double s : e.getAdmissionSteps()) {
            double revenue = AdmissionDelegate.tickets(e, LEAGUE, pull, cap, 1.0, s) * s;
            assertTrue(revenue <= top + 1e-6, "no step brings more than the chosen one (" + s + "d: " + revenue + ")");
        }
        assertEquals(AdmissionDelegate.WHY_BEST, best.whyKey());
    }

    @Test
    void theFillTheGroundGoalPicksALowerAffordablePriceThatFillsTheGround() {
        ClubEconomy e = economy();
        double pull = 2.0;
        int cap = 1_000_000;
        Pick fill = AdmissionDelegate.bestPence(e.getAdmissionSteps(), e, LEAGUE, pull, cap, 1.0, Goal.FILL_GROUND);
        Pick best = AdmissionDelegate.bestPence(e.getAdmissionSteps(), e, LEAGUE, pull, cap, 1.0, Goal.BEST_GATE);

        assertTrue(fill.pence() < best.pence(), "fill the ground charges a lower price (" + fill.pence() + "d) than the "
                + "best gate (" + best.pence() + "d)");
        double fillCrowd = AdmissionDelegate.tickets(e, LEAGUE, pull, cap, 1.0, fill.pence());
        double bestCrowd = AdmissionDelegate.tickets(e, LEAGUE, pull, cap, 1.0, best.pence());
        assertTrue(fillCrowd >= bestCrowd, "and draws at least as big a crowd");
        assertEquals(AdmissionDelegate.WHY_FILL, fill.whyKey());
    }

    @Test
    void theFillGoalChargesTheDearestStepThatStillFillsAGroundWithDemandToSpare() {
        ClubEconomy e = economy();
        // a popular, modest ground (demand to spare, other=2) where the two cheapest steps both fill it: the committee
        // charges the dearer of those (fills the ground without giving the gate away)
        int cap = 7_000;
        double other = 2.0;
        Pick fill = AdmissionDelegate.bestPence(e.getAdmissionSteps(), e, LEAGUE, 2.0, cap, other, Goal.FILL_GROUND);
        double atFill = AdmissionDelegate.tickets(e, LEAGUE, 2.0, cap, other, fill.pence());
        assertEquals(cap, (int) Math.round(atFill), "the chosen price fills the ground");
        double cheaper = AdmissionDelegate.tickets(e, LEAGUE, 2.0, cap, other, 2);
        assertEquals(cap, (int) Math.round(cheaper), "a cheaper step (2d) fills it too");
        assertEquals(3, (int) fill.pence(), "so the committee charges the dearest step that still fills it (3d)");
    }

    @Test
    void thePriceIsDeterministicForTheSameInputs() {
        ClubEconomy e = economy();
        for (Goal goal : Goal.values()) {
            double first = AdmissionDelegate.bestPence(e.getAdmissionSteps(), e, LEAGUE, 2.0, 50_000, 1.0, goal).pence();
            double again = AdmissionDelegate.bestPence(e.getAdmissionSteps(), e, LEAGUE, 2.0, 50_000, 1.0, goal).pence();
            assertEquals(first, again, "the same inputs always give the same price for " + goal);
        }
    }
}
