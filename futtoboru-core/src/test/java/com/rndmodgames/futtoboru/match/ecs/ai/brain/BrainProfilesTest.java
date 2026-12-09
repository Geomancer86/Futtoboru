package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.ai.AiParams;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;

/** B-06H S1-03 and S1-07: the brains.json loader (phase sets, profiles, lookup, the checks of MATCH_AI_HYBRID 4). */
class BrainProfilesTest {

    private static final int GOAL = Position.Line.GOAL.ordinal(), BACK = Position.Line.BACK.ordinal(),
            HALF = Position.Line.HALF.ordinal(), FORWARD = Position.Line.FORWARD.ordinal();
    private static final int DRIB = TeamStyle.DRIBBLING.ordinal(), COMB = TeamStyle.COMBINATION.ordinal();

    private static String id(BrainProfiles b, int line, int style) {
        return b.profiles().get(b.indexOf(line, style)).id;
    }

    @Test
    void theShippedFileHasFiveProfilesCoveringEveryLineAndStyle() {
        BrainProfiles b = BrainProfiles.loadDefault();
        // TAC-03: plus three passing-game profiles (longShort, longRushes) after the five of stage 1
        assertEquals(8, b.profiles().size());
        assertEquals(java.util.List.of("dribbling", "combination", "longShort", "longRushes"), b.styles());
        int rushes = b.styleIndex("longRushes", COMB);
        assertEquals("longrushes-forward", b.profiles().get(b.indexOf(FORWARD, rushes, DRIB)).id);
        assertEquals("longrushes-back", b.profiles().get(b.indexOf(HALF, rushes, DRIB)).id);
        assertEquals("keeper", b.profiles().get(b.indexOf(GOAL, rushes, DRIB)).id); // no keeper profile: club style's
        assertEquals(COMB, b.styleIndex("combination", COMB)); // a base style is the club style's index
        assertEquals(DRIB, b.styleIndex(null, DRIB));
        assertEquals("dribbling-forward", id(b, FORWARD, DRIB));
        assertEquals("combination-forward", id(b, FORWARD, COMB));
        assertEquals("half-back", id(b, HALF, DRIB));
        assertEquals("half-back", id(b, HALF, COMB));
        assertEquals("back", id(b, BACK, COMB));
        assertEquals("keeper", id(b, GOAL, DRIB));
        BrainProfile cf = b.profiles().get(b.indexOf(FORWARD, COMB));
        assertEquals(4, cf.plans.size());
        assertTrue(b.profiles().get(b.indexOf(BACK, DRIB)).plans.isEmpty(), "backs have no plans");
    }

    @Test
    void stageOneShipsTodaysValues() {
        AiParams p = new AiParams();
        BrainProfiles b = BrainProfiles.loadDefault();
        for (BrainProfile bp : b.profiles()) {
            if (bp.styleKey != null && bp.style < 0) {
                continue; // TAC-03: a passing game's profile has its own character
            }
            for (int r = 0; r < Role.values().length; r++) {
                assertEquals(p.roleHoldS[r], bp.holdS(r, -1), 0, bp.id + " hold " + Role.of(r));
            }
            assertEquals(p.onBallLeaveS, bp.hysteresis(BrainProfile.H_ON_BALL, -1), 0);
            assertEquals(p.firstLeaveS, bp.hysteresis(BrainProfile.H_FIRST, -1), 0);
            assertEquals(p.markLeaveM, bp.hysteresis(BrainProfile.H_MARK_LEAVE, -1), 0);
            assertEquals(p.markSwitchM, bp.hysteresis(BrainProfile.H_MARK_SWITCH, -1), 0);
            assertEquals(p.stick, bp.stick(-1), 0);
            assertEquals(p.dribbleHoldS, bp.dribbleHoldS(-1), 0);
            for (int k = 0; k < BrainProfile.UTILITY.size(); k++) {
                assertEquals(1.0, bp.utility(k), 0, bp.id + " utility " + BrainProfile.UTILITY.get(k));
            }
        }
        double[] base = {p.shiftAttack, p.shiftDefendBacks, p.shiftDefendHalves, p.shiftDefendForwards, p.pushAttackM,
                p.dropDefendM, p.spreadCombination, p.spreadDribbling, p.spreadDefend, p.lateralPull, p.markWeight, 0,
                p.runStartChance};
        for (TeamPhase ph : TeamPhase.values()) {
            for (int k = 0; k < base.length; k++) {
                assertEquals(base[k], b.knob(ph, k, -99), 0, ph + " " + BrainProfiles.KNOBS.get(k));
            }
        }
    }

    @Test
    void aNumberLeftOutFallsBackToTheEngine() {
        BrainProfiles b = BrainProfiles.parse("""
                {"version": 1, "phases": {"PRESS": {"pushAttackM": 11}},
                 "profiles": {"all": {"lines": ["GOAL", "BACK", "HALF", "FORWARD"], "hold": {"MARK": 2.0}}}}""");
        assertEquals(11, b.knob(TeamPhase.PRESS, BrainProfiles.K_PUSH, 8), 0);
        assertEquals(8, b.knob(TeamPhase.BUILD_UP, BrainProfiles.K_PUSH, 8), 0, "a phase left out");
        assertEquals(0.45, b.knob(TeamPhase.PRESS, BrainProfiles.K_MARK_WEIGHT, 0.45), 0, "a knob left out");
        BrainProfile all = b.profiles().get(b.indexOf(HALF, COMB));
        assertEquals(2.0, all.holdS(Role.MARK.ordinal(), 1.5), 0);
        assertEquals(0.5, all.holdS(Role.SHAPE.ordinal(), 0.5), 0);
        assertEquals(0.15, all.stick(0.15), 0);
        assertEquals(1.0, all.utility(BrainProfile.U_SHOT), 0);
        assertEquals(-1, BrainProfiles.NONE.indexOf(BACK, DRIB), "no profiles: the engine defaults");
    }

    @Test
    void theLoaderRejectsWhatTheAiCannotRunWith() {
        String all = "\"lines\": [\"GOAL\", \"BACK\", \"HALF\", \"FORWARD\"]";
        String[] bad = {
            "{\"version\": 2}",
            "{\"version\": 1, \"phases\": {\"TIKI_TAKA\": {}}}",
            "{\"version\": 1, \"phases\": {\"PRESS\": {\"height\": 1}}}",
            "{\"version\": 1, \"phases\": {\"PRESS\": {\"markWeight\": 3}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {" + all + ", \"hold\": {\"SWEEPER\": 1}}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {" + all + ", \"plans\": [\"route-one\"]}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {" + all + ", \"stick\": 2}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {" + all + ", \"utility\": {\"volley\": 1}}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {\"lines\": [\"BACK\"]}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {" + all + "}, \"b\": {\"lines\": [\"BACK\"]}}}",
            "{\"version\": 1, \"profiles\": {\"a\": {" + all + ", \"style\": \"kick-and-rush\"}}}",
        };
        for (String json : bad) {
            assertThrows(IllegalArgumentException.class, () -> BrainProfiles.parse(json), json);
        }
    }
}
