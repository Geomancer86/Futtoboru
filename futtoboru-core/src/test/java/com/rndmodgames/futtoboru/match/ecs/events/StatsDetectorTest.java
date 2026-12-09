package com.rndmodgames.futtoboru.match.ecs.events;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.body.ContactRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** MD-02h: PASS, CHARGE, CORNER, FREE_KICK and BALL_CONTROL events from scripted records, and the stats they give. */
class StatsDetectorTest {

    private final MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
    private final StatsDetector d;

    StatsDetectorTest() {
        int[] teamOf = new int[22];
        int[] slotOf = new int[22];
        for (int i = 0; i < 22; i++) {
            teamOf[i] = i < 11 ? 0 : 1; // players 0..10 home, 11..21 away
            slotOf[i] = i % 11;
        }
        d = new StatsDetector(teamOf, slotOf, log);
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

    private void pass(long tick, int actor) {
        d.action(act(tick, actor, ActionIntent.PASS, ActionRecord.KICKED), tick);
    }

    private void touch(long tick, int actor) {
        d.action(act(tick, actor, ActionIntent.DRIBBLE_TOUCH, ActionRecord.KICKED), tick);
    }

    private void out(long tick, RestartType restart, int team) {
        LawRecord r = new LawRecord();
        r.tick = tick;
        r.type = LawRecord.OUT_OF_PLAY;
        r.restartType = restart.ordinal();
        r.restartTeam = team;
        d.law(r, tick);
    }

    private MatchStats stats() {
        return MatchStats.fromEvents(log, null);
    }

    @Test
    void passesFoundAndLost() {
        pass(10, 5);
        touch(40, 7); // found a team-mate
        pass(50, 7);
        touch(80, 15); // cut out by the other side
        d.action(act(90, 15, ActionIntent.CROSS, ActionRecord.KICKED), 90);
        out(120, RestartType.GOAL_KICK, 0); // a stoppage: the cross found nobody
        pass(130, 2);
        touch(140, 2); // the passer played it again himself: not found
        pass(150, 3);
        d.action(act(160, 3, ActionIntent.NONE, ActionRecord.RELEASED_CARRY_LIMIT), 160); // ignored
        d.action(act(170, 4, ActionIntent.NONE, ActionRecord.HEADED), 170); // a header to a team-mate: found
        pass(200, 6);
        pass(202, 6); // kicked again at once: the ball never left him, one pass
        d.action(act(204, 6, ActionIntent.CLEAR, ActionRecord.KICKED), 204); // and he cleared it after all: no pass

        List<MatchEvent> passes = log.of(MatchEventType.PASS);
        assertEquals(5, passes.size());
        MatchEvent first = passes.get(0);
        assertEquals(40, first.tick(), "logged when settled");
        assertEquals(Team.HOME, first.side());
        assertEquals(MatchEvent.ref(0, 5), first.actor());
        assertEquals(MatchEvent.ref(0, 7), first.other(), "the man it found");
        assertEquals(true, first.passFound());
        assertEquals(false, passes.get(1).passFound());
        assertEquals(MatchEvent.ref(1, 4), passes.get(1).other(), "the man who cut it out");
        assertEquals(Team.AWAY, passes.get(2).side());
        assertEquals(-1, passes.get(2).other(), "play stopped first");
        assertEquals(MatchEventLevel.FULL, first.level());

        MatchStats s = stats(); // the numbers of the live tally on the same script (MatchStatsTallyTests)
        assertEquals(4, s.value(Row.PASSES, true));
        assertEquals(2, s.value(Row.PASSES_FOUND, true));
        assertEquals(50, s.value(Row.PASS_PERCENT, true));
        // PASS-WHY: the away cross is a long ball, marked in the log, not a pass along the ground
        assertEquals(true, passes.get(2).passLong());
        assertEquals(false, first.passLong());
        assertEquals(0, s.value(Row.PASSES, false));
        assertEquals(1, s.value(Row.LONG_BALLS, false));
        assertEquals(0, s.value(Row.LONG_FOUND, false));
    }

    @Test
    void ballWonOffTheDribblerWithinTheWindow() {
        touch(10, 8);
        touch(20, 16); // taken off him at once: a ball won for away
        touch(20 + StatsDetector.TACKLE_WINDOW_TICKS + 5, 16);
        touch(20 + 2 * StatsDetector.TACKLE_WINDOW_TICKS + 20, 9); // too late after the last touch: no tackle
        touch(300, 9);
        out(305, RestartType.THROW_IN, 1); // the ball went out: nothing to win
        touch(310, 17);
        pass(400, 10);
        touch(405, 18); // an interception of a pass, not a tackle
        touch(410, 18);
        ActionRecord catchIt = act(415, 1, ActionIntent.KEEPER_CATCH, ActionRecord.CAUGHT);
        catchIt.handled = true;
        d.action(catchIt, 415); // a keeper's catch is not a tackle

        List<MatchEvent> charges = log.of(MatchEventType.CHARGE);
        assertEquals(1, charges.size());
        MatchEvent won = charges.get(0);
        assertEquals(MatchEvent.BALL_WON, won.chargeKind());
        assertEquals(Team.AWAY, won.side());
        assertEquals(MatchEvent.ref(1, 5), won.actor(), "the winner");
        assertEquals(MatchEvent.ref(0, 8), won.other(), "the dribbler");
        assertEquals(1, stats().value(Row.TACKLES, false));
        assertEquals(0, stats().value(Row.TACKLES, true));
    }

    @Test
    void fairChargesAndForbiddenOnesApart() {
        ContactRecord fair = new ContactRecord();
        fair.tick = 5;
        fair.a = 4;
        fair.b = 15;
        fair.aCharged = true; // shoulder to shoulder: fair for home
        d.contact(fair, 5);
        ContactRecord behind = new ContactRecord();
        behind.tick = 6;
        behind.a = 6;
        behind.b = 18;
        behind.bCharged = true;
        behind.aHitFromBehind = true; // from behind: forbidden
        d.contact(behind, 6);
        ContactRecord keeper = new ContactRecord();
        keeper.tick = 7;
        keeper.a = 0;
        keeper.b = 19;
        keeper.bCharged = true;
        keeper.aKeeper = true; // the keeper is fair game in 1888-89
        d.contact(keeper, 7);
        ContactRecord friends = new ContactRecord();
        friends.tick = 8;
        friends.a = 2;
        friends.b = 3;
        friends.aCharged = true; // team-mates colliding: not counted
        d.contact(friends, 8);

        List<MatchEvent> charges = log.of(MatchEventType.CHARGE);
        assertEquals(3, charges.size());
        assertEquals(MatchEvent.CHARGE_FAIR, charges.get(0).chargeKind());
        assertEquals(MatchEvent.ref(0, 4), charges.get(0).actor());
        assertEquals(MatchEvent.ref(1, 4), charges.get(0).other());
        assertEquals(MatchEvent.CHARGE_FORBIDDEN, charges.get(1).chargeKind());
        assertEquals(Team.AWAY, charges.get(1).side());
        assertEquals(MatchEvent.CHARGE_FAIR, charges.get(2).chargeKind());
        assertEquals(1, stats().value(Row.FAIR_CHARGES, true));
        assertEquals(1, stats().value(Row.FAIR_CHARGES, false));
    }

    @Test
    void cornersFreeKicksAndBallControlTime() {
        for (int t = 0; t < 30; t++) {
            d.ballControl(t < 20 ? 0 : 1);
        }
        d.ballControl(-1); // nobody has touched it: no side's time
        out(10, RestartType.CORNER_KICK, 1);
        LawRecord foul = new LawRecord();
        foul.type = LawRecord.FOUL;
        foul.given = true;
        foul.restartType = RestartType.FREE_KICK.ordinal();
        foul.restartTeam = 0;
        d.law(foul, 20);
        LawRecord ht = new LawRecord();
        ht.type = LawRecord.HALF_TIME;
        d.law(ht, 30);

        assertEquals(1, log.count(MatchEventType.CORNER));
        assertEquals(1, log.count(MatchEventType.FREE_KICK));
        assertEquals(2, log.count(MatchEventType.BALL_CONTROL));
        MatchStats s = stats();
        assertEquals(1, s.value(Row.CORNERS, false));
        assertEquals(0, s.value(Row.CORNERS, true));
        assertEquals(1, s.value(Row.FREE_KICKS, true));
        assertEquals(67, s.value(Row.POSSESSION, true), "20 of 30 ticks");
        assertEquals(MatchStats.UNKNOWN, s.value(Row.PASS_PERCENT, true), "no passes: a dash");
    }

    @Test
    void anOlderLogLeavesTheNewRowsUnknown() {
        MatchEventLog old = new MatchEventLog(30, 45, -1, 0);
        old.add(0, MatchEventType.KICK_OFF, 0, -1, -1, 0, 0, 1);
        old.add(100, MatchEventType.SHOT, 0, MatchEvent.ref(0, 9), -1, 40, 0, 0);
        MatchStats s = MatchStats.fromEvents(old, null);
        assertEquals(1, s.value(Row.SHOTS, true));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.PASSES, true));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.CORNERS, false));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.FAIR_CHARGES, true));
    }

    @Test
    void newCodesRoundTripTheSavedForm() {
        pass(10, 5);
        touch(40, 7);
        out(50, RestartType.CORNER_KICK, 0);
        MatchEventLog back = MatchEventLog.decode(log.encode());
        assertEquals(log, back);
        assertEquals(MatchEventType.PASS, back.get(0).type());
        assertEquals(MatchEventType.CORNER, back.get(1).type());
    }
}
