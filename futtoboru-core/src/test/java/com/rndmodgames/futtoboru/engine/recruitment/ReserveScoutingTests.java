package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.ReserveResult;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.SecondEleven;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RES-01b: a man on trial plays in the second eleven (the judges there have seen him, which narrows the spread of what
 * they know, and the trial has its verdict with a why); the second eleven's fixtures include local sides, and a strong
 * showing by a local man puts him on the shortlist; AI clubs follow the same rules.
 */
@Tag("slow") // new games: over 2 s
class ReserveScoutingTests extends BaseTest {

    /** Saturday 13 October 1888 */
    private static final LocalDate SATURDAY = LocalDate.of(1888, 10, 13);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Player stranger(SaveGame g, Club club, int skip) {
        int n = 0;
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p)
                    && Shortlists.entry(g, club.getId(), p.getId()) == null && n++ >= skip) {
                return p;
            }
        }
        throw new AssertionError("no candidate");
    }

    private static Club other(SaveGame g, Club club) {
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c.getId() != null && !c.getId().equals(club.getId())) {
                return c;
            }
        }
        throw new AssertionError("no other club");
    }

    private static Trial trialOf(SaveGame g, Club club, Player p) {
        club.getScheduledMatches().removeIf(x -> x.getMatchType() != null && x.getMatchType() == Match.FRIENDLY_MATCH
                && !Boolean.TRUE.equals(x.getIsPlayed()));
        Match m = new Match();
        m.setId(g.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(club.getId());
        m.setAwayClubId(other(g, club).getId());
        m.setMatchDateTime(SATURDAY.plusDays(7).atTime(15, 0));
        club.getScheduledMatches().add(m);
        Trial t = Trials.offer(g, club, p, SATURDAY.minusDays(5).atTime(9, 0));
        assertNotNull(t);
        return t;
    }

    /** the summed width of the trainer's ranges of the man: the spread his view leaves */
    private static double spread(SaveGame g, RandomSource root, Observers.Observer o, Player p) {
        double sum = 0;
        for (Perception.Range r : CandidateSources.view(g, root, o, p, Perception.candidateOf(g, p)).values()) {
            sum += r.width();
        }
        return sum;
    }

    private static Observers.Observer trainerOf(SaveGame g, Club club, RandomSource root) {
        for (Observers.Observer o : WatchTrips.watchers(g, club, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                return o;
            }
        }
        throw new AssertionError("no trainer");
    }

    @Test
    void aTrialistPlaysInTheSecondElevenAndTheJudgesKnowHimBetter() {
        application.setSeed(3101L);
        SaveGame g = NewGameFixture.newGame(application);
        Club mine = g.getCurrentClub();
        RandomSource root = Futtoboru.randomOf(application);
        Player man = stranger(g, mine, 0);
        Trial t = trialOf(g, mine, man);
        Observers.Observer trainer = trainerOf(g, mine, root);
        double before = spread(g, root, trainer, man);
        long letters = g.getAllMessages().stream().filter(x -> Trials.MSG_TRIAL.equals(x.getMessageType())).count();

        assertNull(ReserveScouting.trialistOf(g, mine, SATURDAY.plusDays(8)), "his friendly is past: it plays there");
        assertEquals(t, ReserveScouting.trialistOf(g, mine, SATURDAY), "the friendly is still to come");
        Trial played = ReserveScouting.playTrialist(g, mine, true, "Bolton Wanderers", SATURDAY, root);

        assertEquals(t, played);
        assertTrue(t.isPlayed(), "the verdict is in");
        assertEquals("Bolton Wanderers", t.getReserveSide());
        assertTrue(t.getMarkTenths() >= 10 && t.getMarkTenths() <= 100);
        double after = spread(g, root, trainer, man);
        assertTrue(after < before, "ninety minutes narrow the spread: " + before + " -> " + after);
        assertTrue(WatchTrips.hasSeen(g, trainer, man));
        String why = ReserveScouting.whyLine(t);
        assertTrue(why.contains("Bolton Wanderers"), why);
        assertEquals(letters + 1, g.getAllMessages().stream()
                .filter(x -> Trials.MSG_TRIAL.equals(x.getMessageType())).count(), "one letter with the why");
        assertNull(ReserveScouting.playTrialist(g, mine, true, "Bolton Wanderers", SATURDAY, root), "not twice");
        if (t.getReserveAttr() != null) {
            assertTrue(why.contains(LanguageModLoader.getValue(ReserveScouting.wordKey(t.getReserveAttr()))), why);
        }
    }

    @Test
    void anAiClubsTrialistPlaysThereToo() {
        application.setSeed(3102L);
        SaveGame g = NewGameFixture.newGame(application);
        Club ai = other(g, g.getCurrentClub());
        RandomSource root = Futtoboru.randomOf(application);
        Player man = stranger(g, ai, 0);
        Trial t = trialOf(g, ai, man);
        int letters = g.getAllMessages().size();
        ReserveScouting.playTrialist(g, ai, false, "Preston", SATURDAY, root);
        assertTrue(t.isPlayed());
        assertEquals(letters, g.getAllMessages().size(), "an AI club reads no letter");
    }

    @Test
    void everyClubWithoutALeaguePartnerMeetsALocalSideInTheSeasonAndNotInTheSummer() {
        application.setSeed(3103L);
        SaveGame g = NewGameFixture.newGame(application);
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        List<SecondEleven.Played> summer = SecondEleven.playDay(g, LocalDate.of(1889, 6, 15),
                Futtoboru.randomOf(application), rules);
        assertTrue(summer.isEmpty(), "no local football in June");

        List<SecondEleven.Played> day = SecondEleven.playDay(g, SATURDAY, Futtoboru.randomOf(application), rules);
        assertFalse(day.isEmpty(), "idle clubs play local sides");
        for (SecondEleven.Played p : day) {
            assertNotNull(p.localSide(), "no first eleven played: all are local fixtures");
            assertNull(p.away());
            ReserveResult r = SecondEleven.last(p.home());
            assertEquals(p.localSide(), r.getOpponentName());
            assertNull(r.getOpponentId());
            assertTrue(p.localSide().contains(SecondEleven.townOf(p.home())), p.localSide());
        }
        boolean ai = false;
        for (SecondEleven.Played p : day) {
            ai |= p.home() != g.getCurrentClub();
        }
        assertTrue(ai, "the AI clubs play them by the same rule");
    }

    @Test
    void aLocalManWhoStandsOutReachesTheShortlistAtThePlayersClubAndAtAiClubs() {
        application.setSeed(3104L);
        SaveGame g = NewGameFixture.newGame(application);
        TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
        Club mine = g.getCurrentClub();
        List<ShortlistEntry> found = new ArrayList<>();
        boolean humanLetter = false;
        for (int week = 0; week < 40 && found.size() < 4; week++) {
            LocalDate day = SATURDAY.plusWeeks(week);
            if (!SecondEleven.playsOn(day) || day.getMonthValue() > 4 && day.getMonthValue() < 9) {
                continue;
            }
            SecondEleven.playDay(g, day, Futtoboru.randomOf(application), rules);
        }
        boolean mineFound = false;
        boolean aiFound = false;
        for (ShortlistEntry e : g.getShortlist()) {
            if (!ShortlistEntry.LOCAL.equals(e.getSource())) {
                continue;
            }
            found.add(e);
            assertNotNull(e.getDetail(), "the side he played for");
            Player man = Shortlists.man(g, e.getPlayer());
            assertNotNull(man);
            if (e.getClub().equals(mine.getId())) {
                mineFound = true;
                assertEquals(ShortlistEntry.OFFERED, e.getStatus(), "a letter to add or ignore");
                assertNotNull(e.getLetter());
                for (Message m : g.getAllMessages()) {
                    humanLetter |= e.getLetter().equals(m.getId()) && m.getTitle() != null
                            && m.getTitle().contains(CandidateSources.name(man.getPerson()));
                }
            } else {
                aiFound = true;
                assertEquals(ShortlistEntry.LISTED, e.getStatus(), "an AI club lists him at once");
            }
        }
        assertFalse(found.isEmpty(), "somebody stood out in 40 Saturdays");
        assertTrue(aiFound, "an AI club found a local man");
        assertTrue(mineFound, "the player's club found a local man");
        assertTrue(humanLetter, "his letter names him");
    }

    @Test
    void theSameSeasonGivesTheSameLocalMen() {
        List<String> first = new ArrayList<>();
        List<String> second = new ArrayList<>();
        for (List<String> out : List.of(first, second)) {
            application.setSeed(3105L);
            SaveGame g = NewGameFixture.newGame(application);
            TrainingRules rules = TrainingRules.of(DatabaseLoader.getInstance());
            for (int week = 0; week < 8; week++) {
                for (SecondEleven.Played p : SecondEleven.playDay(g, SATURDAY.plusWeeks(week),
                        Futtoboru.randomOf(application), rules)) {
                    out.add(p.localSide() + ":" + p.homeGoals() + "-" + p.awayGoals());
                }
            }
            for (ShortlistEntry e : g.getShortlist()) {
                if (ShortlistEntry.LOCAL.equals(e.getSource())) {
                    out.add(e.getClub() + ">" + e.getPlayer());
                }
            }
        }
        assertEquals(first, second, "named streams: a reload cannot reroll them");
    }
}
