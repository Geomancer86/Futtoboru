package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Tally;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/** MD-02f: passes, passes found, fair charges and balls won counted from scripted records; T1 and T2 saved forms. */
class MatchStatsTallyTests {

    /** Players 0..10 home, 11..21 away. */
    private static int[] sides() {
        int[] t = new int[22];
        for (int i = 11; i < 22; i++) {
            t[i] = 1;
        }
        return t;
    }

    private static ActionRecord act(long tick, int actor, ActionIntent intent, int outcome) {
        ActionRecord r = new ActionRecord();
        r.tick = tick;
        r.actor = actor;
        r.team = actor < 11 ? 0 : 1;
        r.intent = intent;
        r.outcome = outcome;
        return r;
    }

    private static ActionRecord pass(long tick, int actor) {
        return act(tick, actor, ActionIntent.PASS, ActionRecord.KICKED);
    }

    private static ActionRecord touch(long tick, int actor) {
        return act(tick, actor, ActionIntent.DRIBBLE_TOUCH, ActionRecord.KICKED);
    }

    private static LawRecord out(long tick, RestartType restart, int team) {
        LawRecord r = new LawRecord();
        r.tick = tick;
        r.type = LawRecord.OUT_OF_PLAY;
        r.restartType = restart.ordinal();
        r.restartTeam = team;
        return r;
    }

    @Test
    void passesFoundAndLost() {
        Tally t = new Tally(sides());
        t.action(pass(10, 5));
        t.action(touch(40, 7)); // found a team-mate
        t.action(pass(50, 7));
        t.action(touch(80, 15)); // cut out by the other side
        t.action(act(90, 15, ActionIntent.CROSS, ActionRecord.KICKED));
        t.law(out(120, RestartType.GOAL_KICK, 0)); // a stoppage: the cross found nobody
        t.action(pass(130, 2));
        t.action(touch(140, 2)); // the passer played it again himself: not found
        t.action(pass(150, 3));
        t.action(act(160, 3, ActionIntent.NONE, ActionRecord.RELEASED_CARRY_LIMIT)); // ignored
        t.action(act(170, 4, ActionIntent.NONE, ActionRecord.HEADED)); // a header to a team-mate: found
        t.action(pass(200, 6));
        t.action(pass(202, 6)); // kicked again at once: the ball never left him, one pass
        t.action(act(204, 6, ActionIntent.CLEAR, ActionRecord.KICKED)); // and he cleared it after all: no pass
        MatchStats s = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), t);
        assertEquals(4, s.value(Row.PASSES, true));
        assertEquals(2, s.value(Row.PASSES_FOUND, true));
        assertEquals(50, s.value(Row.PASS_PERCENT, true));
        // PASS-WHY: the away cross is a long ball, not a pass along the ground
        assertEquals(0, s.value(Row.PASSES, false));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.PASS_PERCENT, false));
        assertEquals(1, s.value(Row.LONG_BALLS, false));
        assertEquals(0, s.value(Row.LONG_FOUND, false));
        assertEquals(0, s.value(Row.LONG_BALLS, true));
        assertTrue(Row.PASS_PERCENT.percent());
    }

    @Test
    void noPassesIsADashNotZeroPercent() {
        MatchStats s = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), new Tally(sides()));
        assertEquals(0, s.value(Row.PASSES, true));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.PASS_PERCENT, true));
    }

    @Test
    void ballWonOffTheDribblerWithinTheWindow() {
        Tally t = new Tally(sides());
        t.action(touch(10, 8));
        t.action(touch(20, 16)); // taken off him at once: a ball won for away
        t.action(touch(20 + Tally.TACKLE_WINDOW_TICKS + 5, 16));
        t.action(touch(20 + 2 * Tally.TACKLE_WINDOW_TICKS + 20, 9)); // too late after the last touch: no tackle
        t.action(touch(300, 9));
        t.law(out(305, RestartType.THROW_IN, 1)); // the ball went out: nothing to win
        t.action(touch(310, 17));
        t.action(pass(400, 10));
        t.action(touch(405, 18)); // an interception of a pass, not a tackle
        t.action(touch(410, 18));
        ActionRecord catchIt = act(415, 1, ActionIntent.KEEPER_CATCH, ActionRecord.CAUGHT);
        catchIt.handled = true;
        t.action(catchIt); // a keeper's catch is not a tackle
        MatchStats s = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), t);
        assertEquals(1, s.value(Row.TACKLES, false));
        assertEquals(0, s.value(Row.TACKLES, true));
    }

    @Test
    void fairChargesAndPenalisedOnesApart() {
        Tally t = new Tally(sides());
        ContactRecord fair = new ContactRecord();
        fair.a = 4;
        fair.b = 15;
        fair.aCharged = true; // shoulder to shoulder: fair for home
        t.contact(fair);
        ContactRecord behind = new ContactRecord();
        behind.a = 6;
        behind.b = 18;
        behind.bCharged = true;
        behind.aHitFromBehind = true; // from behind: a foul, not a fair charge
        t.contact(behind);
        ContactRecord keeper = new ContactRecord();
        keeper.a = 0;
        keeper.b = 19;
        keeper.bCharged = true;
        keeper.aKeeper = true; // the keeper is fair game in 1888-89
        t.contact(keeper);
        ContactRecord friends = new ContactRecord();
        friends.a = 2;
        friends.b = 3;
        friends.aCharged = true; // team-mates colliding: not counted
        t.contact(friends);
        MatchStats s = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), t);
        assertEquals(1, s.value(Row.FAIR_CHARGES, true));
        assertEquals(1, s.value(Row.FAIR_CHARGES, false));
    }

    @Test
    void cornersStillCounted() {
        Tally t = new Tally(sides());
        t.law(out(10, RestartType.CORNER_KICK, 1));
        MatchStats s = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), t);
        assertEquals(1, s.value(Row.CORNERS, false));
        assertEquals(0, s.value(Row.CORNERS, true));
    }

    @Test
    void t2RoundTripsAndT1IsStillRead() {
        Tally t = new Tally(sides());
        t.action(pass(10, 5));
        t.action(touch(40, 7));
        MatchStats live = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), t);
        String saved = live.encode();
        assertTrue(saved.startsWith("T4:"), saved); // INST-PAR: T4 adds the substitutes used
        MatchStats back = MatchStats.decode(saved);
        assertNotNull(back);
        for (Row r : Row.values()) {
            assertEquals(live.value(r, true), back.value(r, true), r.name());
            assertEquals(live.value(r, false), back.value(r, false), r.name());
        }
        assertEquals(100, back.value(Row.PASS_PERCENT, true));

        // an F-12 save: possession, goals, shots, on target, corners, free kicks, fouls, charges, offsides, saves,
        // injuries for home, then away
        MatchStats old = MatchStats.decode("T1:55,2,9,5,3,4,6,1,2,3,0,45,1,7,4,2,5,8,2,1,4,1");
        assertNotNull(old);
        assertEquals(55, old.value(Row.POSSESSION, true));
        assertEquals(2, old.value(Row.GOALS, true));
        assertEquals(3, old.value(Row.CORNERS, true));
        assertEquals(1, old.value(Row.CHARGES, true));
        assertEquals(1, old.value(Row.INJURIES, false));
        assertEquals(2, old.value(Row.CHARGES, false));
        assertEquals(MatchStats.UNKNOWN, old.value(Row.PASSES, true));
        assertEquals(MatchStats.UNKNOWN, old.value(Row.FAIR_CHARGES, false));
        assertTrue(old.encode().startsWith("T4:"), "an old form is saved again as T4");
        assertEquals(old.encode(), MatchStats.decode(old.encode()).encode());

        assertNull(MatchStats.decode("T2:1,2"));
        assertNull(MatchStats.decode("T1:55,2,9,5,3,4,6,1,2,3,0,45,1,7,4,2,5,8,2,1,4,1,0,0,0,0,0,0,0,0,0,0"));
        assertNull(MatchStats.decode("T3:1"));
    }
}
