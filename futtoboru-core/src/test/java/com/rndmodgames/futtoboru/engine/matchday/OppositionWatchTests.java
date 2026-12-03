package com.rndmodgames.futtoboru.engine.matchday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.matchday.OppositionWatchTrip;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.WatchTrips;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.match.preview.OppositionData;

/**
 * OPP-WATCH: a man sent to watch the next opponent: the fare is booked, his ninety minutes narrow our view of their
 * eleven, his line reaches the card, the AI clubs go through the same send, and a save carries the trips.
 */
@Tag("slow")
class OppositionWatchTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame newGame(long seed) {
        application.setSeed(seed);
        return NewGameFixture.newGame(application);
    }

    /** a fixture between two clubs on a day after the game date, on both clubs' lists */
    private static Match fixture(SaveGame g, Club home, Club away, int days) {
        Match m = new Match();
        m.setId(g.getIdAllocator().nextId());
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(g.getGameDate().toLocalDate().plusDays(days).atTime(15, 30));
        for (Club c : List.of(home, away)) {
            if (c.getScheduledMatches() == null) {
                c.setScheduledMatches(new ArrayList<>());
            }
            c.getScheduledMatches().add(m);
        }
        return m;
    }

    /** two other clubs with an eleven, not {@code club} */
    private static List<Club> others(SaveGame g, Club club) {
        List<Club> out = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c != club && !Shortlists.isHuman(g, c) && c.getPlayers().size() >= 11 && out.size() < 2) {
                out.add(c);
            }
        }
        assertEquals(2, out.size());
        return out;
    }

    /** our match in two weeks against A, and A's match against B next week: the one to watch */
    private static Match watchable(SaveGame g, Club club) {
        List<Club> o = others(g, club);
        fixture(g, o.get(0), o.get(1), 7);
        return fixture(g, club, o.get(0), 14);
    }

    private static Observers.Observer trainer(SaveGame g, Club club, RandomSource root) {
        for (Observers.Observer o : WatchTrips.watchers(g, club, root)) {
            if (Observers.TRAINER.equals(o.role())) {
                return o;
            }
        }
        throw new AssertionError("no trainer");
    }

    /** their match is played: their eleven stored on it, a score */
    private static TeamSheet play(Match watched, Club opp) {
        TeamSheet sheet = new TeamSheet(opp.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.DRIBBLING);
        for (int i = 0; i < 11; i++) {
            sheet.setPlayerId(i, opp.getPlayers().get(i).getId());
        }
        if (opp.getId().equals(watched.getHomeClubId())) {
            watched.setHomeSheet(sheet);
        } else {
            watched.setAwaySheet(sheet);
        }
        watched.setHomeGoals(2);
        watched.setAwayGoals(1);
        watched.setIsPlayed(true);
        return sheet;
    }

    private static float widths(ClubJudges judges, Club opp, TeamSheet sheet) {
        float sum = 0;
        for (Long id : sheet.selectedIds()) {
            Player p = TeamSheets.squadById(opp).get(id);
            if (p != null) {
                sum += judges.quality(p).width();
            }
        }
        return sum;
    }

    @Test
    void theFareIsBookedAndTheWatchNarrowsTheSpread() {
        SaveGame g = newGame(1888L);
        RandomSource root = application.random();
        Club mine = g.getCurrentClub();
        Match ours = watchable(g, mine);
        Club opp = OppositionWatch.opponentOf(g, mine, ours);
        Match watched = OppositionWatch.target(g, mine, ours, g.getGameDate().toLocalDate());
        LocalDateTime now = g.getGameDate();

        OppositionWatch.Plan plan = OppositionWatch.plan(g, mine, ours, now, root);
        assertTrue(plan.canSend(), "a man can be sent");
        assertEquals("opp_watch_offer", OppositionData.watchLine(plan, opp, id -> "X").key());

        BigDecimal balance = mine.getClubBalance();
        int fare = OppositionWatch.farePence(g, mine, watched);
        assertTrue(fare > 0);
        Observers.Observer t = trainer(g, mine, root);
        OppositionWatchTrip trip = OppositionWatch.send(g, mine, ours, t.key(), now, root);
        assertNotNull(trip);
        assertEquals(0, balance.subtract(Shortlists.pounds(fare)).compareTo(mine.getClubBalance()), "fare booked");
        assertTrue(mine.getExpensesHistory().stream().anyMatch(e -> Shortlists.ONE_OFF.equals(e.getPeriodType())),
                "in the books");
        assertNull(OppositionWatch.send(g, mine, ours, t.key(), now, root), "one man per match");
        OppositionWatch.Plan pending = OppositionWatch.plan(g, mine, ours, now, root);
        assertFalse(pending.canSend());
        assertEquals("opp_watch_pending", OppositionData.watchLine(pending, opp, id -> "X").key());

        OppositionWatch.resolve(g, now, root);
        assertFalse(trip.isDone(), "their match is not played yet");

        TeamSheet sheet = play(watched, opp);
        float before = widths(ClubJudges.of(g, mine, root), opp, sheet);
        OppositionWatch.resolve(g, now.plusDays(1), root);
        assertTrue(trip.isDone() && trip.isSeen(), "he saw them");
        assertNotNull(trip.getBestId(), "his pick of them");
        float after = widths(ClubJudges.of(g, mine, root), opp, sheet);
        assertTrue(after < before, "narrower: " + before + " -> " + after);
        for (Long id : sheet.selectedIds()) {
            Player p = TeamSheets.squadById(opp).get(id);
            if (p != null) {
                assertTrue(Perception.minutes(g, t, p, null) >= Perception.MATCH_MINUTES, "ninety minutes seen");
            }
        }
        String key = OppositionData.watchLine(OppositionWatch.plan(g, mine, ours, now, root), opp, id -> "X").key();
        assertTrue(key.startsWith("opp_watch_seen"), key);
        String line = OppositionData.render(OppositionData.watchLine(OppositionWatch.plan(g, mine, ours, now, root),
                opp, id -> "X"));
        assertFalse(line.contains("opp_") || line.contains("{"), line);
    }

    @Test
    void noTripForAStrangerOrWithoutTheMoneyAndAnUnplayedMatchLapses() {
        SaveGame g = newGame(1889L);
        RandomSource root = application.random();
        Club mine = g.getCurrentClub();
        Match ours = watchable(g, mine);
        LocalDateTime now = g.getGameDate();
        assertNull(OppositionWatch.send(g, mine, ours, "nobody", now, root), "not one of ours");
        BigDecimal kept = mine.getClubBalance();
        mine.setClubBalance(new BigDecimal("-100000"));
        assertNull(OppositionWatch.send(g, mine, ours, trainer(g, mine, root).key(), now, root), "cannot pay");
        assertTrue(g.getOppositionWatches().isEmpty());
        mine.setClubBalance(kept);

        OppositionWatchTrip trip = OppositionWatch.send(g, mine, ours, trainer(g, mine, root).key(), now, root);
        assertNotNull(trip);
        OppositionWatch.resolve(g, ours.getMatchDateTime().plusDays(1), root);
        assertTrue(trip.isDone());
        assertFalse(trip.isSeen(), "their match was not played: nothing seen");
        Club opp = OppositionWatch.opponentOf(g, mine, ours);
        assertEquals("opp_watch_lapsed",
                OppositionData.watchLine(OppositionWatch.plan(g, mine, ours, now, root), opp, id -> "X").key());
    }

    @Test
    void anAiClubSendsAManThroughTheSameFunctionAndFare() {
        SaveGame g = newGame(1890L);
        LocalDateTime now = g.getGameDate();
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (ai == null && !Shortlists.isHuman(g, c) && !WatchTrips.watchers(g, c, application.random()).isEmpty()) {
                ai = c;
            }
        }
        assertNotNull(ai, "an AI club with a man to send");
        List<Club> o = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (c != ai && c.getPlayers().size() >= 11 && o.size() < 2) {
                o.add(c);
            }
        }
        fixture(g, o.get(0), o.get(1), 3);
        fixture(g, ai, o.get(0), 10);
        assertNotNull(ai, "an AI club with a match to watch before its own");
        final Club club = ai;
        ai.setClubBalance(new BigDecimal("500"));
        BigDecimal balance = ai.getClubBalance();
        // one named draw per club and match decides; find a root whose draw says "send"
        OppositionWatchTrip found = null;
        for (long seed = 0; seed < 200 && found == null; seed++) {
            found = OppositionWatch.aiConsiders(g, ai, now, RandomSource.seeded(seed));
        }
        final OppositionWatchTrip trip = found;
        assertNotNull(trip, "some draw sends a man");
        assertEquals(ai.getId(), trip.getClub());
        Match watched = OppositionWatch.matchOf(g.getClubById(trip.getOpponent()), trip.getWatchedMatch());
        assertNotNull(watched);
        int fare = OppositionWatch.farePence(g, ai, watched);
        assertEquals(fare, trip.getFarePence(), "the same fare as the player's");
        assertEquals(0, balance.subtract(Shortlists.pounds(fare)).compareTo(ai.getClubBalance()), "booked");
        assertEquals(trip, OppositionWatch.tripFor(g, ai.getId(), trip.getForMatch()), "the same record");
        for (long seed = 0; seed < 50; seed++) {
            OppositionWatch.aiConsiders(g, ai, now, RandomSource.seeded(seed));
        }
        long forThisMatch = g.getOppositionWatches().stream()
                .filter(w -> club.getId().equals(w.getClub()) && trip.getForMatch().equals(w.getForMatch())).count();
        assertEquals(1, forThisMatch, "never two men for one match");

        // by its means: a poor club keeps its money
        Club poor = ai;
        g.getOppositionWatches().clear();
        poor.setClubBalance(BigDecimal.ONE);
        for (long seed = 0; seed < 50; seed++) {
            assertNull(OppositionWatch.aiConsiders(g, poor, now, RandomSource.seeded(seed)), "too poor to send");
        }
    }

    @Test
    void aSaveCarriesTheTripsAndAnOldSaveReadsNone() {
        SaveGame g = newGame(1891L);
        RandomSource root = application.random();
        Club mine = g.getCurrentClub();
        Match ours = watchable(g, mine);
        OppositionWatchTrip sent = OppositionWatch.send(g, mine, ours, trainer(g, mine, root).key(), g.getGameDate(),
                root);
        assertNotNull(sent);
        sent.setBestId(7L);
        sent.setConfidenceKey("perceive_conf_fair");
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "OPP-WATCH", LocalDateTime.of(2026, 12, 2, 12, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        List<OppositionWatchTrip> trips = loaded.getGame().getOppositionWatches();
        assertEquals(1, trips.size());
        OppositionWatchTrip t = trips.get(0);
        assertEquals(sent.getForMatch(), t.getForMatch());
        assertEquals(sent.getWatchedMatch(), t.getWatchedMatch());
        assertEquals(sent.getObserver(), t.getObserver());
        assertEquals(sent.getFarePence(), t.getFarePence());
        assertEquals(7L, t.getBestId());
        assertEquals("perceive_conf_fair", t.getConfidenceKey());
        assertEquals(List.of(), new SaveGame().getOppositionWatches());
    }
}
