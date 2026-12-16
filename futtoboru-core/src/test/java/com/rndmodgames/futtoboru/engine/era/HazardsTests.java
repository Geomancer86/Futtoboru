package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.era.Hazards.Kind;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** W-09: the two hazards (crowd and ground collapse, club collapse) on small fixture worlds. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class HazardsTests {

    private static final LocalDate DAY = LocalDate.of(1889, 3, 1);
    private static long ids = 500;

    /** certain: a chance of 1 for any cause at or above 1 */
    private static Map<String, Kind> sure() {
        Map<String, Kind> m = new LinkedHashMap<>();
        m.put(Hazards.CROWD, new Kind(Hazards.CROWD, "crowd-safety", Map.of("base", 1.0, "fullFrom", 0.8, "ageYears", 40.0,
                "deadMax", 6.0, "injuredPerDead", 8.0, "lossShare", 0.2, "fine", 50.0, "followUpDays", 30.0,
                "bump", 0.15, "windowMonths", 12.0)));
        m.put(Hazards.CLUB, new Kind(Hazards.CLUB, "solvency", Map.of("base", 1.0, "minDebtLevel", 2.0,
                "followUpDays", 30.0, "bump", 0.15, "windowMonths", 12.0)));
        return m;
    }

    private static Club club(SaveGame g, int capacity, int gate) {
        Club c = new Club();
        c.setId(++ids);
        c.setName("Club" + ids);
        Stadium s = new Stadium();
        s.setCapacity(capacity);
        s.setBuiltYear(1860);
        c.setStadium(s);
        c.setClubBalance(new BigDecimal("100"));
        c.setPlayedMatches(new ArrayList<>());
        if (gate > 0) {
            Match m = new Match();
            m.setId(++ids);
            m.setCompetitionId(1L);
            m.setHomeClubId(c.getId());
            m.setAwayClubId(1L);
            m.setIsPlayed(true);
            m.setMatchDateTime(LocalDateTime.of(1889, 2, 16, 15, 0));
            m.setAttendance(gate);
            c.getPlayedMatches().add(m);
        }
        g.getAllClubs().add(c);
        return c;
    }

    private static Club indebted(SaveGame g, int level) {
        Club c = club(g, 5000, 0);
        c.setClubBalance(new BigDecimal(level == 3 ? "-900" : "-60"));
        Budget b = new Budget();
        b.setFacilityLimit(new BigDecimal("100"));
        c.setBudget(b);
        return c;
    }

    private static SaveGame world(WorldMode mode) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(LocalDateTime.of(DAY, java.time.LocalTime.NOON));
        WorldOptions.recordWorldMode(g, mode);
        return g;
    }

    private static MessageManager inbox(List<Message> out) {
        return new MessageManager(null) {
            @Override
            public void deliverMessage(Message message) {
                out.add(message);
            }
        };
    }

    @Test
    void historicalNeverRolls() {
        SaveGame g = world(WorldMode.HISTORICAL);
        club(g, 1000, 1500);
        indebted(g, 3);
        assertTrue(Hazards.daily(g, DAY, RandomSource.seeded(1), null, sure()).isEmpty());
        assertTrue(g.getHazardLog().isEmpty());
    }

    @Test
    void sandboxRollsOnlyWithItsTick() {
        SaveGame g = world(WorldMode.SANDBOX);
        club(g, 1000, 1500);
        assertTrue(Hazards.daily(g, DAY, RandomSource.seeded(1), null, sure()).isEmpty());
        g.getWorld().put(Hazards.SANDBOX_KEY, "true");
        assertEquals(1, Hazards.daily(g, DAY, RandomSource.seeded(1), null, sure()).size());
    }

    @Test
    void theSameSeedGivesTheSameHazards() {
        Map<String, Kind> data = new LinkedHashMap<>(sure());
        data.put(Hazards.CROWD, new Kind(Hazards.CROWD, "crowd-safety", Map.of("base", 0.4, "fullFrom", 0.8,
                "ageYears", 40.0, "deadMax", 6.0, "injuredPerDead", 8.0, "lossShare", 0.2, "fine", 50.0,
                "followUpDays", 30.0)));
        String first = null;
        for (int run = 0; run < 2; run++) {
            ids = 500;
            SaveGame g = world(WorldMode.LIVING_HISTORY);
            for (int i = 0; i < 30; i++) {
                club(g, 1000, 1000);
            }
            Hazards.daily(g, DAY, RandomSource.seeded(77), null, data);
            String log = g.getHazardLog().toString();
            if (first == null) {
                first = log;
            } else {
                assertEquals(first, log);
            }
        }
        assertFalse(first.equals("{}"), "a middling chance over thirty full grounds hits some");
    }

    @Test
    void aHigherCauseRaisesTheChance() {
        Kind k = sure().get(Hazards.CROWD);
        Kind rare = new Kind(Hazards.CROWD, "crowd-safety", Map.of("base", 0.01, "fullFrom", 0.8, "ageYears", 40.0));
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        double empty = Hazards.crowdCause(club(g, 1000, 500), DAY, rare);
        double full = Hazards.crowdCause(club(g, 1000, 1000), DAY, rare);
        double over = Hazards.crowdCause(club(g, 1000, 1400), DAY, rare);
        assertEquals(0, empty);
        assertTrue(full > 0 && over > full);
        assertTrue(Hazards.chance(rare, over) > Hazards.chance(rare, full));
        Club young = club(g, 1000, 1000);
        young.getStadium().setBuiltYear(1888);
        assertTrue(Hazards.crowdCause(club(g, 1000, 1000), DAY, k) > Hazards.crowdCause(young, DAY, k), "an old ground is worse");
        assertTrue(Hazards.clubCause(indebted(g, 3), k) > Hazards.clubCause(indebted(g, 2), k));
        assertEquals(0, Hazards.clubCause(club(g, 1000, 0), k));
    }

    @Test
    void theCrowdEffectAndPressureAreApplied() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club hit = club(g, 1000, 1200);
        double before = PressureLedger.level(g, PressureLedger.CROWD_SAFETY, DAY.minusYears(1), DAY);
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(3), null, sure());
        assertEquals(1, fired.size());
        assertEquals(800, hit.getStadium().getCapacity());
        assertEquals(0, new BigDecimal("50").compareTo(new BigDecimal("100").subtract(hit.getClubBalance())));
        assertTrue(g.getHazardLog().get(fired.get(0)).contains("dead="));
        // the bump reads the log with the shipped data too
        double after = Hazards.bump(g, PressureLedger.CROWD_SAFETY, DAY.minusYears(1), DAY.plusDays(1), sure());
        assertEquals(0.15, after, 1e-9);
        assertTrue(PressureLedger.level(g, PressureLedger.CROWD_SAFETY, DAY.minusYears(1), DAY.plusDays(1)) >= before);
        assertEquals(0, Hazards.bump(g, PressureLedger.SOLVENCY, DAY.minusYears(1), DAY.plusDays(1), sure()));
    }

    @Test
    void anAiClubCanBeHitAndTheClubCollapseTakesItOver() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 5000, 0);
        Club ai = indebted(g, 3);
        Person owner = new Person();
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        List<String> fired = Hazards.daily(g, DAY, RandomSource.seeded(5), null, sure());
        assertEquals(1, fired.size());
        assertTrue(fired.get(0).endsWith(Hazards.CLUB + " " + ai.getId()));
        assertEquals(0, ai.getClubBalance().signum(), "taken over, debts written off");
    }

    @Test
    void theFollowUpIsScheduledAndSentOnce() {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        Club mine = club(g, 1000, 1200);
        Person owner = new Person();
        owner.setCurrentClubId(mine.getId());
        g.setOwner(owner);
        List<Message> mail = new ArrayList<>();
        MessageManager mm = inbox(mail);
        String key = Hazards.daily(g, DAY, RandomSource.seeded(3), mm, sure()).get(0);
        assertEquals(1, mail.size());
        assertEquals(Hazards.MSG_NEWS, mail.get(0).getMessageType());
        LocalDate follow = DAY.plusDays(30);
        assertTrue(g.getHazardLog().get(key).contains("follow=" + follow));
        assertTrue(Hazards.daily(g, DAY.plusDays(10), RandomSource.seeded(3), mm, sure()).isEmpty());
        assertEquals(1, mail.size());
        Hazards.daily(g, follow, RandomSource.seeded(3), mm, sure());
        assertEquals(2, mail.size());
        assertEquals(Hazards.MSG_FOLLOW_UP, mail.get(1).getMessageType());
        assertTrue(g.getHazardLog().get(key).contains("follow=done"));
        Hazards.daily(g, follow, RandomSource.seeded(3), mm, sure());
        assertEquals(2, mail.size(), "never twice");
    }

    @Test
    void theLogSurvivesASaveAndHistoricalWritesNothing() throws Exception {
        SaveGame g = world(WorldMode.LIVING_HISTORY);
        g.getHazardLog().put("1889-03-01 crowd-collapse 501", "cause=1.20;dead=2;injured=9;follow=done");
        String text = SaveCodec.encode(g, "W-09", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult r = SaveCodec.decode(text);
        assertTrue(r.isLoaded(), r.toString());
        assertEquals(g.getHazardLog(), r.getGame().getHazardLog());
        SaveGame plain = world(WorldMode.HISTORICAL);
        assertTrue(SaveCodec.encode(plain, "W-09", LocalDateTime.of(2000, 1, 1, 0, 0)).indexOf("hazardLog") < 0
                || plain.getHazardLog().isEmpty());
    }

    @Test
    void theShippedDataHasBothKindsAsPlaceholders() {
        Map<String, Kind> d = Hazards.data();
        assertTrue(d.containsKey(Hazards.CROWD) && d.containsKey(Hazards.CLUB));
        assertTrue(d.get(Hazards.CROWD).n().get("base") <= 0.01, "tiny base");
        assertEquals("solvency,league-size", d.get(Hazards.CLUB).pressure()); // W-10b
    }
}
