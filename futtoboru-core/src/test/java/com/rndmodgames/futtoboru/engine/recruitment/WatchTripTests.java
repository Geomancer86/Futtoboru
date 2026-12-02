package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.WatchTrip;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** SCT-01: a man sent to watch a candidate: the fare is booked, the range narrows on Monday, the AI uses the same path. */
@Tag("slow")
class WatchTripTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame newGame(long seed) {
        application.setSeed(seed);
        return NewGameFixture.newGame(application);
    }

    private static Player stranger(SaveGame g, Club club) {
        Observers.Observer first = WatchTrips.watchers(g, club, application.random()).get(0);
        for (Candidate c : g.getCandidates()) {
            Player p = c.getPlayer();
            if (p != null && p.getId() != null && p.getPerson() != null && !Perception.isOwn(g, p)
                    && Perception.minutes(g, first, p, c) < 1) {
                return p;
            }
        }
        throw new AssertionError("no unseen candidate");
    }

    private static LocalDateTime nextMonday(LocalDateTime d) {
        LocalDateTime m = d.plusDays(1);
        while (m.getDayOfWeek() != DayOfWeek.MONDAY) {
            m = m.plusDays(1);
        }
        return m;
    }

    private static float width(SaveGame g, Player p, String observer) {
        for (Perception.ObserverView v : Perception.report(g, p, application.random()).observers()) {
            if (v.observer().key().equals(observer)) {
                float sum = 0;
                for (Perception.Range r : v.ranges().values()) {
                    sum += r.seen() ? r.width() : 0;
                }
                return sum;
            }
        }
        return -1;
    }

    @Test
    void theRangeNarrowsAfterTheTripAndTheFareIsBooked() {
        SaveGame g = newGame(1888L);
        Club mine = g.getCurrentClub();
        RandomSource root = application.random();
        Player p = stranger(g, mine);
        Observers.Observer trainer = WatchTrips.watchers(g, mine, root).get(0);
        assertEquals(Observers.TRAINER, trainer.role());
        float before = width(g, p, trainer.key());
        BigDecimal balance = mine.getClubBalance();
        int fare = WatchTrips.farePence(g, mine, p);
        assertTrue(fare > 0);

        LocalDateTime now = g.getGameDate();
        WatchTrip trip = WatchTrips.send(g, mine, p, trainer.key(), now, root);
        assertNotNull(trip);
        assertEquals(0, balance.subtract(Shortlists.pounds(fare)).compareTo(mine.getClubBalance()), "fare booked");
        assertNull(WatchTrips.send(g, mine, p, trainer.key(), now, root), "one trip at a time");

        LocalDateTime monday = nextMonday(now);
        WatchTrips.daily(g, monday.minusDays(1), root);
        assertFalse(trip.isDone(), "not back before Monday");
        long lettersBefore = g.getAllMessages().stream().filter(m -> WatchTrips.MSG_WATCH.equals(m.getMessageType()))
                .count();
        WatchTrips.daily(g, monday, root);
        assertTrue(trip.isDone());
        assertEquals(lettersBefore + 1, g.getAllMessages().stream()
                .filter(m -> WatchTrips.MSG_WATCH.equals(m.getMessageType())).count(), "his report by letter");
        float after = width(g, p, trainer.key());
        assertEquals(0f, before, "nobody had seen him: no range");
        assertTrue(after > 0f, "he has seen him now: a range");

        // a second look narrows it further (more minutes)
        WatchTrips.send(g, mine, p, trainer.key(), monday, root);
        WatchTrips.daily(g, nextMonday(monday), root);
        float again = width(g, p, trainer.key());
        assertTrue(again < after, "narrower: " + after + " -> " + again);
    }

    @Test
    void noTripWithoutTheMoney() {
        SaveGame g = newGame(1889L);
        Club mine = g.getCurrentClub();
        RandomSource root = application.random();
        Player p = stranger(g, mine);
        mine.setClubBalance(new BigDecimal("-100000"));
        assertNull(WatchTrips.send(g, mine, p, WatchTrips.watchers(g, mine, root).get(0).key(), g.getGameDate(), root));
        assertTrue(g.getWatchTrips().isEmpty());
    }

    @Test
    void anAiClubSendsItsTrainerThroughTheSameFunctionAndFare() {
        SaveGame g = newGame(1890L);
        RandomSource root = application.random();
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(g)) {
            if (!Shortlists.isHuman(g, c) && StaffRoles.trainerOf(g, c) != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        Player p = stranger(g, ai);
        BigDecimal balance = ai.getClubBalance();
        int fare = WatchTrips.farePence(g, ai, p);
        assertTrue(WatchTrips.trainerWatches(g, ai, p, g.getGameDate(), root, ClubJudges.of(g, ai, root)));
        WatchTrip trip = WatchTrips.pending(g, ai.getId(), p.getId());
        assertNotNull(trip);
        assertEquals(Observers.TRAINER, trip.getRole());
        assertEquals(fare, trip.getFarePence());
        assertEquals(0, balance.subtract(Shortlists.pounds(fare)).compareTo(ai.getClubBalance()));
        WatchTrips.daily(g, nextMonday(g.getGameDate()), root);
        Observers.Observer t = WatchTrips.watchers(g, ai, root).get(0);
        assertTrue(WatchTrips.hasSeen(g, t, p), "ninety minutes seen");
        assertFalse(WatchTrips.trainerWatches(g, ai, p, g.getGameDate(), root, ClubJudges.of(g, ai, root)),
                "he has seen him: the offer may go");
    }

    @Test
    void aSaveCarriesTheTripsAndAnOldSaveReadsEmpty() {
        SaveGame g = newGame(1891L);
        Club mine = g.getCurrentClub();
        RandomSource root = application.random();
        Player p = stranger(g, mine);
        WatchTrips.send(g, mine, p, WatchTrips.watchers(g, mine, root).get(0).key(), g.getGameDate(), root);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "SCT-01", LocalDateTime.of(2026, 12, 1, 12, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(1, loaded.getGame().getWatchTrips().size());
        assertEquals(List.of(), new SaveGame().getWatchTrips());
    }
}
