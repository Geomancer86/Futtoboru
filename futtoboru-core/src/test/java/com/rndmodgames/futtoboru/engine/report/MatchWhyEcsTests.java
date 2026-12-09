package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WHY-ECS (Council FUT-04, D31): the why line of a match the ECS engine played leads with what was played (goals and
 * their scorers, a call that led to a goal, men lost, chances, the ball, the ground) read from its stored events and
 * stats; the causes before the kick-off follow "On paper". An instant match keeps its line.
 */
class MatchWhyEcsTests extends BaseTest {

    private static final int HZ = 10;
    private static final int HOME = 0;
    private static final int AWAY = 1;

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

    @BeforeEach
    void world() {
        world = new EngineTestWorld(application, 2);
        home = world.club(0);
        away = world.club(1);
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        match.setHomeSheet(sheet(home, 11));
        match.setAwaySheet(sheet(away, 11));
    }

    private TeamSheet sheet(Club club, int men) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < club.getPlayers().size(); i++) {
            Player p = club.getPlayers().get(i);
            if (p.getId() == null) {
                p.setId(world.game.getIdAllocator().nextId());
            }
            if (i < men) {
                sheet.setPlayerId(i, p.getId());
            }
        }
        return sheet;
    }

    private static long tick(int minute) {
        return (long) (minute - 1) * 60 * HZ; // minute 1 starts at tick 0
    }

    private static MatchEventLog log(Surface surface) {
        return new MatchEventLog(HZ, 45, surface.ordinal(), 0);
    }

    private static void goal(MatchEventLog log, int minute, int side, int slot) {
        log.add(tick(minute), MatchEventType.GOAL, side, MatchEvent.ref(side, slot), -1, 0, 0, 0);
    }

    /** T1 stats: possession, goals, shots, the rest nought; home then away */
    private static String stats(int homeBall, int homeGoals, int homeShots, int awayGoals, int awayShots) {
        return "T1:" + homeBall + "," + homeGoals + "," + homeShots + ",0,0,0,0,0,0,0,0," + (100 - homeBall) + ","
                + awayGoals + "," + awayShots + ",0,0,0,0,0,0,0,0";
    }

    private String name(Club club, Long id) {
        for (int i = 0; i < club.getPlayers().size(); i++) {
            if (id.equals(club.getPlayers().get(i).getId())) {
                return "Man" + i;
            }
        }
        return null;
    }

    /**
     * The contradiction of FUT-04: the home side, three men short and the weaker on paper, won 2-0 on the ECS engine
     * with more chances; its why names the goals, the scorer and the chances first, then "On paper" the men short.
     */
    @Test
    void anEcsWinByTheSideWeakerOnPaperNamesThePlayedCausesFirst() {
        match.setHomeSheet(sheet(home, 8));
        MatchEventLog log = log(Surface.DRY);
        goal(log, 20, HOME, 7);
        goal(log, 70, HOME, 7);
        match.setEventLog(log.encode());
        match.setStats(stats(48, 2, 9, 0, 4));
        EngineTestWorld.score(match, 2, 0);

        MatchWhy.store(match, home, away);
        List<String> why = match.getHomeWhy();
        Long scorer = home.getPlayers().get(7).getId();
        assertEquals(MatchWhy.PLAYED, why.get(0), why.toString());
        assertEquals(MatchWhy.GOALS + ":" + scorer + "," + scorer, why.get(1), why.toString());
        assertEquals(MatchWhy.CHANCES + ":9:4", why.get(2), why.toString());
        assertTrue(why.contains(MatchWhy.SHORT + ":3"), why.toString());
        assertTrue(why.contains(MatchWhy.WEAKER), "the instant model calls them the weaker side: " + why);
        int lastPlayed = 0;
        int firstPaper = why.size();
        for (int i = 0; i < why.size(); i++) {
            if (MatchWhy.isPlayed(why.get(i))) {
                lastPlayed = i;
            } else {
                firstPaper = Math.min(firstPaper, i);
            }
        }
        assertTrue(lastPlayed < firstPaper, "played causes before the paper ones: " + why);

        String line = MatchWhy.line(why, id -> name(home, id));
        String goals = LanguageModLoader.format("match_why_goals",
                LanguageModLoader.format("match_why_goal_brace", "Man7", "2"));
        assertTrue(line.startsWith(goals), line);
        String paper = LanguageModLoader.format("match_why_with_paper", "", "");
        assertTrue(line.indexOf(paper.trim()) > line.indexOf(goals), "On paper after the play: " + line);
        assertTrue(line.indexOf(LanguageModLoader.getValue("match_why_weaker_paper"))
                > line.indexOf(paper.trim()), line);
        assertFalse(line.contains("match_why_"), line);

        // the loser stronger on paper: nothing played to tell, its paper causes are labelled as such
        String awayLine = MatchWhy.line(match.getAwayWhy(), id -> name(away, id));
        assertEquals(MatchWhy.PLAYED, match.getAwayWhy().get(0));
        if (awayLine != null) {
            assertTrue(awayLine.startsWith(LanguageModLoader.format("match_why_paper_only", "")), awayLine);
        }
    }

    @Test
    void anInstantMatchKeepsItsLine() {
        match.setHomeSheet(sheet(home, 8));
        EngineTestWorld.score(match, 0, 2);
        MatchWhy.store(match, home, away);
        List<String> why = match.getHomeWhy();
        assertFalse(why.isEmpty());
        assertTrue(why.stream().noneMatch(MatchWhy::isPlayed), why.toString());
        String line = MatchWhy.line(why, id -> null);
        assertFalse(line.contains(LanguageModLoader.format("match_why_paper_only", "").trim()), line);
        assertTrue(line.contains(LanguageModLoader.getValue("match_why_weaker")), line);
    }

    @Test
    void aFreeKickGivenBeforeAGoalIsTheUmpiresOrTheReferees() {
        MatchEventLog log = log(Surface.DRY);
        // an away man fouls at 30', the home side scores at 31': the umpires agreed
        log.add(tick(30), MatchEventType.FOUL, AWAY, MatchEvent.ref(AWAY, 3), MatchEvent.ref(HOME, 8), 0, 0,
                MatchEvent.appeal(1, 1, false, -1, true, 1));
        goal(log, 31, HOME, 8);
        // an offside upheld for the away side at 60', its goal at 61': the referee was called
        log.add(tick(60), MatchEventType.OFFSIDE_APPEAL, AWAY, MatchEvent.ref(HOME, 9), -1, 0, 0,
                MatchEvent.appeal(0, 1, true, 1, true, 0));
        goal(log, 61, AWAY, 9);
        // a foul long before a goal led to nothing
        log.add(tick(70), MatchEventType.FOUL, HOME, MatchEvent.ref(HOME, 2), MatchEvent.ref(AWAY, 8), 0, 0,
                MatchEvent.appeal(1, 1, false, -1, true, 1));
        goal(log, 80, AWAY, 9);
        match.setHomeGoals(1);
        match.setAwayGoals(2);
        List<String> h = MatchWhy.played(match, log, null, true);
        List<String> a = MatchWhy.played(match, log, null, false);
        assertTrue(h.contains(MatchWhy.DECISION + ":31:u"), h.toString());
        assertTrue(a.contains(MatchWhy.DECISION + ":61:r"), a.toString());
        String line = MatchWhy.line(MatchWhy.withPlayed(h, List.of()), id -> null);
        assertTrue(line.contains(LanguageModLoader.format("match_why_decision_umpires", "31")), line);
        assertTrue(MatchWhy.line(MatchWhy.withPlayed(a, List.of()), id -> null)
                .contains(LanguageModLoader.format("match_why_decision_referee", "61")));
    }

    @Test
    void aDisputedGoalThatStoodAndAPenaltyAreDecisions() {
        MatchEventLog log = log(Surface.DRY);
        log.add(tick(10), MatchEventType.DISPUTED_GOAL, HOME, -1, -1, 0, 0,
                MatchEvent.appeal(1, 0, true, 1, true, 0) | MatchEvent.GOAL_STOOD);
        goal(log, 10, HOME, 9);
        log.add(tick(50), MatchEventType.PENALTY, AWAY, MatchEvent.ref(AWAY, 9), MatchEvent.ref(HOME, 0), 0, 0,
                MatchEvent.PENALTY_SCORED);
        goal(log, 50, AWAY, 9);
        match.setHomeGoals(1);
        match.setAwayGoals(1);
        assertTrue(MatchWhy.played(match, log, null, true).contains(MatchWhy.DECISION + ":10:r"));
        assertTrue(MatchWhy.played(match, log, null, false).contains(MatchWhy.DECISION + ":50:r"));
    }

    @Test
    void menLostThePossessionAndTheGroundOfTheWinner() {
        MatchEventLog log = log(Surface.MUDDY);
        log.add(tick(15), MatchEventType.INJURY, HOME, MatchEvent.ref(HOME, 4), MatchEvent.ref(AWAY, 6), 0, 0,
                MatchEvent.CARRIED_OFF);
        log.add(tick(25), MatchEventType.INJURY, HOME, MatchEvent.ref(HOME, 5), -1, 0, 0, MatchEvent.KNOCK);
        log.add(tick(40), MatchEventType.INJURY, HOME, MatchEvent.ref(HOME, 6), -1, 0, 0, MatchEvent.PASSENGER);
        goal(log, 55, AWAY, 1);
        match.setHomeGoals(0);
        match.setAwayGoals(1);
        MatchStats stats = MatchStats.decode(stats(40, 0, 3, 1, 4));
        List<String> h = MatchWhy.played(match, log, stats, true);
        List<String> a = MatchWhy.played(match, log, stats, false);
        assertEquals(List.of(MatchWhy.MEN_LOST + ":2"), h, "a knock is no man lost; the loser gets no ground");
        Long scorer = away.getPlayers().get(1).getId();
        assertEquals(List.of(MatchWhy.GOALS + ":" + scorer, MatchWhy.POSSESSION + ":60",
                MatchWhy.WEATHER + ":" + Surface.MUDDY.ordinal()), a);
        String line = MatchWhy.line(MatchWhy.withPlayed(a, List.of(MatchWhy.JADED)), id -> name(away, id));
        assertTrue(line.contains("Man1"), line);
        assertTrue(line.contains(LanguageModLoader.format("match_why_possession", "60")), line);
        assertTrue(line.contains(LanguageModLoader.getValue("match_why_weather_muddy")), line);
        assertTrue(line.contains(LanguageModLoader.getValue("match_why_jaded")), line);
        assertTrue(MatchWhy.line(MatchWhy.withPlayed(h, List.of()), id -> null)
                .contains(LanguageModLoader.format("match_why_men_lost", "2")));
    }

    @Test
    void ownGoalsAndUnnamedScorersAreTold() {
        String line = MatchWhy.line(List.of(MatchWhy.PLAYED, MatchWhy.GOALS + ":0,og"), id -> null);
        assertTrue(line.contains(LanguageModLoader.getValue("match_why_own_goal_one")), line);
        assertTrue(line.contains(LanguageModLoader.getValue("match_why_goal_unnamed_one")), line);
        assertNull(MatchWhy.line(List.of(MatchWhy.PLAYED), id -> null), "nothing to tell");
        assertTrue(MatchWhy.played(match, null, null, true).isEmpty());
    }

    @Test
    void everyNewKeyIsInEveryBundle() {
        for (String key : List.of("match_why_with_paper", "match_why_paper_only", "match_why_weaker_paper",
                "match_why_goals", "match_why_goal_brace", "match_why_goal_unnamed_one", "match_why_goal_unnamed",
                "match_why_own_goal_one", "match_why_own_goal", "match_why_decision_referee",
                "match_why_decision_umpires", "match_why_men_lost_one", "match_why_men_lost", "match_why_chances",
                "match_why_possession", "match_why_weather_wet", "match_why_weather_muddy",
                "match_why_weather_frozen")) {
            assertFalse(LanguageModLoader.getValue(key).isBlank(), key);
            assertFalse(LanguageModLoader.getValue(key).equals(key), key);
        }
    }
}
