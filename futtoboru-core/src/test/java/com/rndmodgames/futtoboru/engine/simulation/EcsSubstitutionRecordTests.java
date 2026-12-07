package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.PenaltyShootout;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ER66-09b: the ECS engine's substitutes go on the match's record as the instant result's do (player ids, minute,
 * reason, the man who took the gloves), so the shoot-out after either engine knows who was on the pitch at the whistle.
 */
class EcsSubstitutionRecordTests {

    private static final MatchWeather WEATHER = new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.DRY,
            com.rndmodgames.futtoboru.match.ecs.PitchConditions.DRY);

    private static Club club(long id, int bench) {
        Club c = new Club();
        c.setId(id);
        TeamSheet sheet = new TeamSheet(id, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        List<Player> men = new ArrayList<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            men.add(man(id * 100 + s));
            sheet.setPlayerId(s, id * 100 + s);
        }
        List<Long> names = new ArrayList<>();
        for (int b = 0; b < bench; b++) {
            men.add(man(id * 100 + 50 + b));
            names.add(id * 100 + 50 + b);
        }
        sheet.setBench(names);
        c.setPlayers(men);
        c.setTeamSheet(sheet);
        return c;
    }

    private static Player man(long id) {
        Player p = new Player();
        p.setId(id);
        p.setPosition(Position.INSIDE_RIGHT);
        return p;
    }

    @Test
    void theEnginesChangesBecomeTheMatchsSubstitutions() {
        Club home = club(1, 2);
        Club away = club(2, 1);
        MatchFixture fixture = new MatchFixture("t", home, away, LocalDateTime.of(1970, 10, 21, 19, 30), WEATHER, false,
                home.getTeamSheet(), away.getTeamSheet());
        MatchEventLog log = new MatchEventLog(30, 45, 0, 0);
        int tactical = Substitution.Reason.TACTICAL.ordinal() << 8;
        int keeper = Substitution.Reason.KEEPER.ordinal() << 8;
        log.add(100, MatchEventType.SHOT, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0); // not a change
        // home: slot 9 off for bench 1, then that substitute off for bench 0
        log.add(30 * 60 * 60, MatchEventType.SUBSTITUTION, Team.HOME.ordinal(), MatchEvent.ref(0, 9), -1, 0, 0,
                1 | tactical);
        log.add(30 * 60 * 80, MatchEventType.SUBSTITUTION, Team.HOME.ordinal(), MatchEvent.ref(0, 9), -1, 0, 0,
                tactical);
        // away: the keeper off, an outfield substitute on, the man in slot 4 takes the gloves
        log.add(30 * 60 * 85, MatchEventType.SUBSTITUTION, Team.AWAY.ordinal(), MatchEvent.ref(1, 0),
                MatchEvent.ref(1, 4), 0, 0, keeper);
        List<Substitution> subs = EcsMatchEngineAdapter.substitutions(fixture, log);
        assertEquals(3, subs.size());
        Substitution first = subs.get(0);
        assertEquals(1L, first.getClubId());
        assertEquals(109L, first.getOffId());
        assertEquals(151L, first.getOnId());
        assertEquals(Substitution.Reason.TACTICAL, first.getReason());
        assertNull(first.getKeeperId());
        assertEquals(151L, subs.get(1).getOffId(), "a substitute of a substitute: the man then in the slot goes off");
        assertEquals(150L, subs.get(1).getOnId());
        Substitution gloves = subs.get(2);
        assertEquals(2L, gloves.getClubId());
        assertEquals(200L, gloves.getOffId());
        assertEquals(250L, gloves.getOnId());
        assertEquals(204L, gloves.getKeeperId());
        assertEquals(Substitution.Reason.KEEPER, gloves.getReason());
        // the shoot-out reads the whistle's men from them
        PenaltyShootout.OnPitch homeOn = PenaltyShootout.onPitch(home.getTeamSheet(), subs, 1L);
        assertEquals(9, homeOn.slotOf(150L));
        assertEquals(-1, homeOn.slotOf(109L));
        assertEquals(-1, homeOn.slotOf(151L));
        assertEquals(204L, PenaltyShootout.onPitch(away.getTeamSheet(), subs, 2L).keeper());
    }

    @Test
    void aMatchWithoutChangesRecordsNone() {
        Club home = club(1, 0);
        Club away = club(2, 0);
        MatchFixture fixture = new MatchFixture("t", home, away, LocalDateTime.of(1888, 9, 8, 15, 0), WEATHER, false,
                home.getTeamSheet(), away.getTeamSheet());
        assertTrue(EcsMatchEngineAdapter.substitutions(fixture, new MatchEventLog(30, 45, 0, 0)).isEmpty());
    }
}
