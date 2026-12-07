package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FIX-ET-WATCH: a man sent off has left the pitch for good: he is no shoot-out taker and keeps no goal. The ECS
 * engine's sendings-off are read from the match's event log, a substitute in the slot found through the record.
 */
class PenaltyShootoutSentOffTests {

    private static final long HOME = 7L;
    private static final long AWAY = 8L;
    private static final int HZ = 10;

    private final TeamSheet homeSheet = sheet(HOME, 100L);
    private final TeamSheet awaySheet = sheet(AWAY, 300L);
    private final Map<Long, Player> squad = new HashMap<>();

    private static TeamSheet sheet(long club, long first) {
        TeamSheet s = new TeamSheet(club, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            s.setPlayerId(i, first + i);
        }
        return s;
    }

    private Player man(long id, float penalties) {
        Player p = new Player();
        p.setId(id);
        p.setPenaltyKicks(penalties);
        squad.put(id, p);
        return p;
    }

    private Match match(MatchEventLog log, List<Substitution> subs) {
        Match m = new Match();
        m.setHomeClubId(HOME);
        m.setAwayClubId(AWAY);
        m.setHomeSheet(homeSheet);
        m.setAwaySheet(awaySheet);
        m.setEventLog(log.encode());
        for (Substitution s : subs) {
            m.addSubstitution(s);
        }
        return m;
    }

    private static MatchEventLog log() {
        return new MatchEventLog(HZ, 45, 0, 0);
    }

    private static void sendOff(MatchEventLog log, int minute, Team team, int slot) {
        log.add(minute * 60L * HZ, MatchEventType.SENDING_OFF, team.ordinal(), MatchEvent.ref(team.ordinal(), slot), -1,
                0, 0, 0);
    }

    @Test
    void aManSentOffIsReadFromTheLogAndIsNoTaker() {
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            man(100L + s, 8 + s); // slot 10 the best from the spot
        }
        MatchEventLog log = log();
        sendOff(log, 70, Team.HOME, 10);
        Match m = match(log, List.of());

        assertEquals(Set.of(110L), PenaltyShootout.sentOff(m));
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(m, homeSheet, HOME);
        assertFalse(on.men().contains(110L), "he left the pitch");
        assertEquals(10, on.men().size());
        List<Long> takers = new ArrayList<>();
        PenaltyShootout.takers(homeSheet, on, squad).forEach(p -> takers.add(p.getId()));
        assertFalse(takers.contains(110L), "the best kicker, sent off, does not kick");
        assertEquals(10, takers.size());
        assertEquals(TeamShape.SLOTS, PenaltyShootout.onPitch(m, awaySheet, AWAY).men().size(), "the other side whole");
    }

    @Test
    void aSubstituteSentOffIsFoundInHisSlot() {
        MatchEventLog log = log();
        log.add(60 * 60L * HZ, MatchEventType.SUBSTITUTION, Team.AWAY.ordinal(), MatchEvent.ref(Team.AWAY.ordinal(), 4),
                -1, 0, 0, 0);
        sendOff(log, 80, Team.AWAY, 4);
        Match m = match(log, List.of(new Substitution(AWAY, 60, 304L, 399L, Substitution.Reason.INJURY)));

        assertEquals(Set.of(399L), PenaltyShootout.sentOff(m), "the man in the slot then: the substitute");
        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(m, awaySheet, AWAY);
        assertFalse(on.men().contains(399L));
        assertFalse(on.men().contains(304L), "the man he replaced stays off");
    }

    @Test
    void aKeeperSentOffLeavesNobodyInGoal() {
        PenaltyShootout.OnPitch whole = PenaltyShootout.onPitch(homeSheet, List.of(), HOME);
        Long keeper = whole.keeper();
        int slot = whole.slotOf(keeper);
        assertTrue(slot >= 0);
        MatchEventLog log = log();
        sendOff(log, 30, Team.HOME, slot);
        Match m = match(log, List.of());

        PenaltyShootout.OnPitch on = PenaltyShootout.onPitch(m, homeSheet, HOME);
        assertNull(on.keeper(), "he left the goal");
        assertTrue(on.keeperSentOff());
    }

    @Test
    void forAKeeperSentOffTheManRankedLowestKeepsGoalAndTakesNoKick() {
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            man(100L + s, 8 + s);
        }
        PenaltyShootout.OnPitch whole = PenaltyShootout.onPitch(homeSheet, List.of(), HOME);
        int keeperSlot = whole.slotOf(whole.keeper());
        MatchEventLog log = log();
        sendOff(log, 30, Team.HOME, keeperSlot);
        Match m = match(log, List.of());
        PenaltyShootout.OnPitch bare = PenaltyShootout.onPitch(m, homeSheet, HOME);
        List<Player> ranked = PenaltyShootout.trainerList(bare, squad);
        Long lowest = ranked.get(ranked.size() - 1).getId();

        PenaltyShootout.OnPitch on = PenaltyShootout.withKeeper(bare, squad);
        assertEquals(lowest, on.keeper(), "the man the trainer ranks last goes in goal");
        assertTrue(on.standIn());
        assertTrue(on.men().contains(lowest), "he is still on the pitch (the viewer shows him in goal)");
        assertTrue(PenaltyShootout.keeperSkill(on, squad) != com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks.NO_KEEPER,
                "never an empty goal");
        List<Long> takers = new ArrayList<>();
        PenaltyShootout.takers(homeSheet, on, squad).forEach(p -> takers.add(p.getId()));
        assertFalse(takers.contains(lowest), "the man in goal takes no kick");
        assertEquals(9, takers.size(), "eleven less the keeper sent off and the man in goal");

        // a man the match itself put in goal (a swap at a substitution) stays there
        PenaltyShootout.OnPitch swapped = PenaltyShootout.onPitch(homeSheet, List.of(new Substitution(HOME, 50,
                whole.keeper(), 199L, Substitution.Reason.INJURY, 105L)), HOME, Set.of());
        assertEquals(swapped, PenaltyShootout.withKeeper(swapped, squad));
        assertEquals(105L, swapped.keeper());
    }

    @Test
    void noLogOrNoSendingOffChangesNothing() {
        Match instant = new Match();
        instant.setHomeSheet(homeSheet);
        assertTrue(PenaltyShootout.sentOff(instant).isEmpty(), "the instant result keeps no events");
        assertTrue(PenaltyShootout.sentOff(match(log(), List.of())).isEmpty());
        assertEquals(PenaltyShootout.onPitch(homeSheet, List.of(), HOME),
                PenaltyShootout.onPitch(match(log(), List.of()), homeSheet, HOME));
    }
}
