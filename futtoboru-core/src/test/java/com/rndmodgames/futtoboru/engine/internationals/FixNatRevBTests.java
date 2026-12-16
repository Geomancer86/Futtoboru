package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-NATREV-B: AI tours and friendlies keep to the travel rule (NATREV-01), the national history counts the record's
 * scorers (NATREV-04), and a side with no men in data is made up with generated men so its fixture is played (NATREV-05).
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixNatRevBTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static AwayWindows shipped() {
        GameData data = GameData.load(BASE);
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        return AwayWindows.of(data);
    }

    @Test
    void aiMatchesKeepDaysBetweenLegsStayInARegionOnATourAndNeverTravelBeforeATournament() {
        AwayWindows w = shipped();
        List<CallUps.Fixture> all = AiWindows.upcoming(w, RandomSource.seeded(9L), LocalDate.of(1965, 1, 1), 730,
                List.of(), 1000.0);
        assertFalse(all.isEmpty());
        for (CallUps.Fixture f : all) {
            if (AiWindows.KIND_TOUR.equals(f.competition())) {
                String a = w.region(f.home(), f.date());
                String b = w.region(f.away(), f.date());
                assertTrue(a == null || b == null || a.equals(b), "a tour stays in one region: " + f);
            }
            // nobody is away from home inside the freeze before a tournament match of its own
            assertFalse(w.playsTournamentWithin(f.away(), f.date(), f.date().plusDays(AiWindows.FREEZE_DAYS)), f.toString());
        }
        List<String> sides = new ArrayList<>();
        for (CallUps.Fixture f : all) {
            for (String s : List.of(f.home(), f.away())) {
                if (!sides.contains(s)) {
                    sides.add(s);
                }
            }
        }
        for (String s : sides) {
            List<CallUps.Fixture> mine = all.stream().filter(f -> f.home().equals(s) || f.away().equals(s))
                    .sorted(Comparator.comparing(CallUps.Fixture::date)).toList();
            CallUps.Fixture prev = null;
            for (CallUps.Fixture f : mine) {
                if (prev != null) {
                    long days = f.date().toEpochDay() - prev.date().toEpochDay();
                    assertTrue(days >= AiWindows.GAP_NEAR_DAYS, s + ": " + prev + " then " + f);
                    boolean farTrip = f.away().equals(s) && !sameRegion(w, f);
                    boolean prevFar = prev.away().equals(s) && !sameRegion(w, prev);
                    if (farTrip && prevFar) {
                        assertTrue(days >= AiWindows.GAP_FAR_DAYS, s + ": two far trips " + prev + " then " + f);
                    }
                }
                prev = f;
            }
        }
        // England hosts warm-ups before the 1966 World Cup but is not sent away inside the month before it
        assertTrue(all.stream().noneMatch(f -> f.away().equals("england") && f.date().isAfter(LocalDate.of(1966, 6, 10))
                && f.date().isBefore(LocalDate.of(1966, 7, 12))));
    }

    private static boolean sameRegion(AwayWindows w, CallUps.Fixture f) {
        String a = w.region(f.home(), f.date());
        String b = w.region(f.away(), f.date());
        return a == null || b == null || a.equals(b);
    }

    @Test
    void theHistoryCountsTheScorersTheRecordKeepsEvenForMenNotInTheLists() {
        List<NationalRecord.Entry> record = List.of(
                new NationalRecord.Entry("a", "1966-05-01", "friendly", "", "mexico", "peru", 3, 1,
                        List.of("Lopez", "Lopez", "Ruiz"), List.of("Diaz"), List.of(10, 20, 30), List.of(40), "instant"),
                new NationalRecord.Entry("b", "1966-05-09", "friendly", "", "chile", "mexico", 0, 1, List.of(),
                        List.of("Lopez"), List.of(), List.of(50), "instant"));
        NationalHistory.Page page = NationalHistory.of("mexico", record, List.of(), List.of());
        assertEquals(2, page.scorers().size());
        assertEquals("Lopez", page.scorers().get(0).name());
        assertEquals(3, page.scorers().get(0).goals());
        assertEquals(1, page.scorers().get(1).goals());
    }

    @Test
    void aSideWithNoMenInDataIsMadeUpAndItsFixtureIsPlayedWithScorers() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        LocalDate day = game.getGameDate().toLocalDate().plusDays(3);
        CallUps.Fixture f = new CallUps.Fixture("natrevb-test", day, "no-men-a", "no-men-b", "", "friendly");
        List<NationalRecord.Entry> played = InternationalPlay.daily(game, day.atStartOfDay(), RandomSource.seeded(4L),
                List.of(f));
        assertEquals(1, played.size(), "a side with no men called up is played with generated men");
        NationalRecord.Entry e = played.get(0);
        assertTrue(e.homeScorers().size() <= e.homeGoals() && e.awayScorers().size() <= e.awayGoals());
        assertEquals(e.homeGoals() + e.awayGoals() > 0, !e.homeScorers().isEmpty() || !e.awayScorers().isEmpty());
    }
}
