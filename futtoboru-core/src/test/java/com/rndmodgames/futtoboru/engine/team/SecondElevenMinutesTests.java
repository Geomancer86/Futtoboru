package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.engine.recruitment.WatchTrips;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RES-02: who plays in the second eleven matters. The committee's pick (the player's club and AI clubs alike) favours
 * the men left out with no game, the men back from injury and the man on trial, each with a why line; the minutes count
 * for match fitness (the condition the next match costs), for marks (words + stars) and for what the judges have seen
 * of a trialist; the same seed gives the same marks.
 */
@Tag("slow") // new games: over 2 s
class SecondElevenMinutesTests extends BaseTest {

    /** Saturday 13 October 1888 */
    private static final LocalDate SATURDAY = LocalDate.of(1888, 10, 13);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static List<Club> aiClubs(SaveGame game) {
        Map<Club, Boolean> seen = new IdentityHashMap<>();
        List<Club> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && c != game.getCurrentClub() && seen.put(c, Boolean.TRUE) == null
                    && TeamSheets.available(c).size() >= 11 + SecondEleven.MIN_MEN) {
                out.add(c);
            }
        }
        return out;
    }

    private static Match played(SaveGame game, long id, Club home, Club away, LocalDate day) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(day.atTime(15, 0));
        TeamSheets.kickOff(m, home, true, game, Futtoboru.randomOf(application));
        TeamSheets.kickOff(m, away, false, game, Futtoboru.randomOf(application));
        m.setIsPlayed(true);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    /** Every man of the club played three days ago (nobody is left out), and nobody is back from injury. */
    private static void allPlayedLately(Club club) {
        for (Player p : club.getPlayers()) {
            if (p != null) {
                p.setLastGameOn(SATURDAY.minusDays(3).atStartOfDay());
                p.setFitAgainOn(null);
            }
        }
    }

    /** The committee favours a man left out with no game: he goes in over the best man for the place. */
    private static void leftOutManGoesIn(Club club) {
        allPlayedLately(club);
        TeamSheet empty = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        TeamSheet plain = SecondEleven.pick(club, empty, SATURDAY);
        Player left = null;
        for (Player p : TeamSheets.available(club)) {
            if (!plain.isSelected(p.getId()) && SecondEleven.need(p, SATURDAY).reason() == SecondEleven.Need.NONE) {
                left = p;
                break;
            }
        }
        assertNotNull(left, club.getName() + ": a man the plain pick leaves out");
        left.setLastGameOn(SATURDAY.minusDays(SecondEleven.LEFT_OUT_DAYS + 6).atStartOfDay());
        SecondEleven.Minutes need = SecondEleven.need(left, SATURDAY);
        assertEquals(SecondEleven.Need.LEFT_OUT, need.reason(), club.getName());
        assertTrue(SecondEleven.pick(club, empty, SATURDAY).isSelected(left.getId()),
                club.getName() + ": the committee puts the man left out in");
        String why = SecondEleven.whyLine(left, SATURDAY, false);
        assertTrue(why.contains(String.valueOf(SecondEleven.LEFT_OUT_DAYS + 6)), "the why line has the days: " + why);
        // back from injury is more pressing than left out
        left.setFitAgainOn(SATURDAY.minusDays(2).atStartOfDay());
        assertEquals(SecondEleven.Need.BACK_FROM_INJURY, SecondEleven.need(left, SATURDAY).reason());
        left.setFitAgainOn(null);
    }

    @Test
    void theCommitteeFavoursTheManLeftOutAtThePlayersClubAndAtAnAiClub() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        leftOutManGoesIn(game.getCurrentClub());
        List<Club> ai = aiClubs(game);
        assertFalse(ai.isEmpty());
        leftOutManGoesIn(ai.get(0));
        // a man with nothing pressing is there as the best man left for the place, or as the player's choice
        Player any = TeamSheets.available(game.getCurrentClub()).get(0);
        any.setLastGameOn(SATURDAY.minusDays(1).atStartOfDay());
        if (SecondEleven.need(any, SATURDAY).reason() == SecondEleven.Need.NONE) {
            assertFalse(SecondEleven.whyLine(any, SATURDAY, false).equals(SecondEleven.whyLine(any, SATURDAY, true)));
        }
    }

    @Test
    void minutesKeepMatchFitnessSoTheNextMatchCostsLessCondition() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        List<Player> men = TeamSheets.available(club);
        Player sharp = men.get(0);
        Player rusty = men.get(1);
        sharp.setCondition(80.0);
        rusty.setCondition(80.0);
        sharp.setLastGameOn(SATURDAY.minusDays(7).atStartOfDay());
        rusty.setLastGameOn(SATURDAY.minusDays(35).atStartOfDay());
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        sheet.setPlayerId(0, sharp.getId());
        sheet.setPlayerId(1, rusty.getId());
        Training.afterSheet(club, sheet, rules, SATURDAY);
        double sharpCost = 80 - Training.conditionOf(sharp, rules);
        double rustyCost = 80 - Training.conditionOf(rusty, rules);
        assertEquals(rules.value("condition-match"), sharpCost, 0.01, "a match fit man pays the usual cost");
        assertTrue(rustyCost > sharpCost, "a man short of a game pays more: " + sharpCost + " vs " + rustyCost);
        assertEquals(SATURDAY.atStartOfDay(), rusty.getLastGameOn(), "the game counts as his last");
        assertEquals(100, MatchFitness.of(rusty, SATURDAY.plusDays(7)), "match fit for next Saturday");
    }

    @Test
    void reserveMinutesGiveMarksMatchFitnessAndAreTheSameOnTheSameSeed() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        List<Club> ai = aiClubs(game);
        Club a = ai.get(0);
        Club b = ai.get(1);
        played(game, 990201L, a, b, SATURDAY);
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        SecondEleven.playDay(game, SATURDAY, Futtoboru.randomOf(application), rules);
        List<Integer> marksA = new ArrayList<>();
        for (Club c : List.of(a, b)) {
            ReserveResult r = SecondEleven.last(c);
            assertNotNull(r, c.getName() + " played");
            assertNotNull(r.getMarks());
            assertEquals(r.getPlayerIds().size(), r.getMarks().size(), "a mark for every man");
            Map<Long, Player> squad = TeamSheets.squadById(c);
            for (Long id : r.getPlayerIds()) {
                Integer mark = SecondEleven.lastMark(c, id);
                assertNotNull(mark);
                assertTrue(mark >= 10 && mark <= 100, "a mark in tenths: " + mark);
                assertNotNull(Trials.wordsKey(mark));
                assertEquals(SATURDAY.atStartOfDay(), squad.get(id).getLastGameOn(), "the minutes are counted");
                if (c == a) {
                    marksA.add(mark);
                }
            }
        }

        application.setSeed(1888L);
        SaveGame again = NewGameFixture.newGame(application);
        List<Club> ai2 = aiClubs(again);
        played(again, 990201L, ai2.get(0), ai2.get(1), SATURDAY);
        SecondEleven.playDay(again, SATURDAY, Futtoboru.randomOf(application), rules);
        assertEquals(marksA, SecondEleven.last(ai2.get(0)).getMarks(), "the same seed gives the same marks");
    }

    private static Player stranger(SaveGame g, Club club) {
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p)
                    && Shortlists.entry(g, club.getId(), p.getId()) == null) {
                return p;
            }
        }
        throw new AssertionError("no candidate");
    }

    private static Trial trialOf(SaveGame g, Club club, Club other, Player p) {
        club.getScheduledMatches().removeIf(x -> x.getMatchType() != null && x.getMatchType() == Match.FRIENDLY_MATCH
                && !Boolean.TRUE.equals(x.getIsPlayed()));
        Match m = new Match();
        m.setId(g.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(club.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(SATURDAY.plusDays(7).atTime(15, 0));
        club.getScheduledMatches().add(m);
        Trial t = Trials.offer(g, club, p, SATURDAY.minusDays(5).atTime(9, 0));
        assertNotNull(t);
        return t;
    }

    @Test
    void theManOnTrialGetsAPlaceAndTheJudgesSeeHim() {
        application.setSeed(3101L);
        SaveGame g = NewGameFixture.newGame(application);
        Club mine = g.getCurrentClub();
        RandomSource root = Futtoboru.randomOf(application);
        Club other = null;
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && !c.getId().equals(mine.getId())
                    && TeamSheets.available(c).size() >= 11 + SecondEleven.MIN_MEN) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        Player man = stranger(g, mine);
        Trial t = trialOf(g, mine, other, man);
        assertEquals(man, SecondEleven.trialistOn(g, mine, SATURDAY));

        TeamSheet empty = new TeamSheet(mine.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        TeamSheet without = SecondEleven.pick(mine, empty, SATURDAY);
        TeamSheet with = SecondEleven.pick(g, mine, empty, SATURDAY);
        if (without.selectedCount() == TeamShape.SLOTS) {
            assertEquals(TeamShape.SLOTS - 1, with.selectedCount(), "a full sheet leaves the trialist a place");
        }
        assertFalse(SecondEleven.trialistWhy().isBlank());

        Observers.Observer trainer = null;
        for (Observers.Observer o : WatchTrips.watchers(g, mine, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                trainer = o;
            }
        }
        played(g, 990301L, mine, other, SATURDAY);
        SecondEleven.playDay(g, SATURDAY, root, TrainingRules.of(DatabaseLoader.getInstance()));
        assertTrue(t.isPlayed(), "the trialist played for the reserves");
        assertNotNull(t.getReserveSide());
        if (trainer != null) {
            assertTrue(WatchTrips.hasSeen(g, trainer, man), "the trainer has seen his minutes");
        }
        assertNull(SecondEleven.trialistOn(g, mine, SATURDAY), "his trial is done");
    }
}
