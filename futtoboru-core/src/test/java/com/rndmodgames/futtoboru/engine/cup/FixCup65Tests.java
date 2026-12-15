package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.FixtureClash;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.watch.MatchWatchView;

/** FIX-CUP65 (CUP65-03, -04, -05): a third club's ground for a replay, extra-time scorers, the fixture-clash note. */
class FixCup65Tests extends BaseTest {

    private static Club squad(long clubId) {
        Club club = new Club("Test " + clubId);
        club.setId(clubId);
        Position[] positions = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING };
        for (int i = 0; i < positions.length; i++) {
            Person person = new Person();
            person.setId(clubId * 100 + i);
            person.setLastname("Man" + (clubId * 100 + i));
            Player p = new Player();
            p.setId(clubId * 100 + i);
            p.setPerson(person);
            p.setPosition(positions[i]);
            Float r = 12f;
            p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
            p.setAreaPositioning(r); p.setTackling(r); p.setMarking(r); p.setHeading(r); p.setStrength(r);
            p.setPositioning(r); p.setKicking(r); p.setPassing(r); p.setTeamwork(r); p.setEndurance(r);
            p.setStamina(r); p.setDribbling(r); p.setSpeed(r); p.setAcceleration(r); p.setTrickShots(r);
            p.setOneTwos(r); p.setLongShots(r); p.setDexterity(r); p.setLeadership(r); p.setDetermination(r);
            club.getPlayers().add(p);
        }
        return club;
    }

    @Test
    void everyExtraTimeGoalHasAScorerAndAMinuteAndTheGoalsAddUp() {
        Club home = squad(1);
        Club away = squad(2);
        Match m = new Match();
        m.setHomeSheet(TeamSheets.standing(home));
        m.setAwaySheet(TeamSheets.standing(away));
        m.setHomeGoals(1); // the ninety minutes: 1-1
        m.setAwayGoals(1);
        m.getHomeScorerIds().add(101L);
        m.getHomeGoalMinutes().add(30);
        m.getAwayScorerIds().add(201L);
        m.getAwayGoalMinutes().add(60);
        m.setHomeGoals(3); // after extra time: 3-2
        m.setAwayGoals(2);
        m.setExtraTime(Boolean.TRUE);
        ExtraTimeScorers.credit(m, home, away, 2, 1, RandomSource.seeded(5L));

        assertEquals(3, m.getHomeScorerIds().size());
        assertEquals(2, m.getAwayScorerIds().size());
        assertTrue(GoalMinutes.hasMinutes(m), "a minute for every goal of the score after extra time");
        List<ExtraTimeScorers.Goal> et = ExtraTimeScorers.of(m, 1, 1);
        assertEquals(3, et.size());
        for (ExtraTimeScorers.Goal g : et) {
            assertTrue(g.minute() >= 91 && g.minute() <= 120, "minute " + g.minute());
            assertNotNull(g.scorerId());
        }
        assertTrue(m.getHomeGoalMinutes().get(1) < m.getHomeGoalMinutes().get(2), "ascending");
        String line = MatchWatchView.extraTimeScorersLine(m, 1, 1, id -> "Man" + id);
        assertNotNull(line);
        assertTrue(line.contains("'"), line);
        // the same stream, the same goals
        Match again = new Match();
        ExtraTimeScorers.credit(again, home, away, 2, 1, RandomSource.seeded(5L));
        assertEquals(m.getHomeGoalMinutes().subList(1, 3), again.getHomeGoalMinutes());
        assertNull(MatchWatchView.extraTimeScorersLine(new Match(), 0, 0, id -> "x"), "no extra time: no line");
    }

    @Test
    void aReplayOfAnOrdinaryRoundIsPlayedAtAThirdClubsGroundNeverASides() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        for (int i = 0; i < 4; i++) {
            world.club(i).getStadium().setDataId("ground-" + i);
        }
        Match tie = new Match();
        tie.setId(77L);
        tie.setHomeClubId(world.club(0).getId());
        tie.setAwayClubId(world.club(1).getId());
        Match other = new Match();
        other.setHomeClubId(world.club(2).getId());
        other.setAwayClubId(world.club(3).getId());
        String ground = NeutralVenues.thirdClubGround(world.game, tie, List.of(tie, other), RandomSource.seeded(3L));
        assertTrue(ground.equals("ground-2") || ground.equals("ground-3"), ground);
        assertEquals(ground, NeutralVenues.thirdClubGround(world.game, tie, List.of(tie, other), RandomSource.seeded(3L)));
        assertNull(NeutralVenues.thirdClubGround(world.game, tie, List.of(tie), RandomSource.seeded(3L)),
                "no third club in the edition: no ground");
    }

    @Test
    void twoCompetitiveMatchesWithinTwoDaysAreAClashAFriendlyIsNot() {
        EngineTestWorld world = new EngineTestWorld(application, 3);
        Club own = world.club(0);
        LocalDateTime tue = LocalDateTime.of(1965, 9, 28, 19, 30);
        Match replay = world.leagueMatch(own, world.club(1));
        replay.setMatchType(Match.CUP_MATCH);
        replay.setMatchDateTime(tue);
        Match europe = world.leagueMatch(world.club(2), own);
        europe.setMatchType(Match.CUP_MATCH);
        europe.setMatchDateTime(tue.plusDays(1));
        Match friendly = world.leagueMatch(own, world.club(2));
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setMatchDateTime(tue.plusDays(2));
        List<Match[]> clashes = FixtureClash.clashes(own, tue.toLocalDate());
        assertEquals(1, clashes.size());
        assertEquals(replay, clashes.get(0)[0]);
        assertEquals(europe, clashes.get(0)[1]);
        Match later = world.leagueMatch(own, world.club(1));
        later.setMatchType(Match.LEAGUE_MATCH);
        later.setMatchDateTime(tue.plusDays(5));
        assertEquals(1, FixtureClash.clashes(own, tue.toLocalDate()).size(), "three days apart is no clash");
        assertTrue(FixtureClash.clashes(own, LocalDate.of(1965, 9, 29)).isEmpty(), "the first is behind us");
    }

    @Test
    void otherClubsCupTiesSittingInHisListAreNoClash() { // CUP65-06
        EngineTestWorld world = new EngineTestWorld(application, 3);
        Club own = world.club(0);
        LocalDateTime sat = LocalDateTime.of(1966, 3, 26, 15, 0);
        Match mine = world.leagueMatch(own, world.club(1));
        Match foreign1 = world.leagueMatch(world.club(1), world.club(2));
        Match foreign2 = world.leagueMatch(world.club(2), world.club(1));
        for (Match m : List.of(mine, foreign1, foreign2)) {
            m.setMatchType(Match.CUP_MATCH);
            m.setMatchDateTime(sat);
            if (!own.getScheduledMatches().contains(m)) {
                own.getScheduledMatches().add(m);
            }
        }
        assertTrue(FixtureClash.clashes(own, sat.toLocalDate()).isEmpty());
    }
}
