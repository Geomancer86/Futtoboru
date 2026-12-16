package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * W-05: Living History meetings on fixture worlds (the shipped era events and bodies, pressures written straight into
 * the ledger): high pressure passes a law early, a neutral pressure follows its anchor, the long stop, the 3-a-year
 * cap, the save, and Historical/Sandbox never meeting.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class MeetingsTests {

    private static final String PENALTY = "ifab-1891-penalty-kick"; // scoring, coded
    private static final String KEEPER = "ifab-1892-keeper-charge"; // injuries, coded
    private static final String LINESMEN = "ifab-1891-referee-linesmen"; // officiating-disputes: no reader
    private static final String OFFSIDE_1907 = "ifab-1907-offside-own-half"; // scoring, coded

    private static final EraProfile ERA = EraProfile.loadDefault();
    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();
    private static final Body IFAB = DATA.body("ifab");

    private static SaveGame living(WorldMode mode) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        g.setGameDate(g.getGameStartDate());
        WorldOptions.recordWorldMode(g, mode);
        Meetings.ensureSeeded(g, ERA, DATA);
        return g;
    }

    private static void pressure(SaveGame g, String word, int level, int months) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < months; i++) {
            sb.append(i == 0 ? "" : ",").append(level);
        }
        g.getPressureLedger().put(word, sb.toString());
    }

    private static Meetings.Meeting ifab(SaveGame g, int year) {
        return Meetings.meet(g, IFAB, IFAB.meeting(year), RandomSource.seeded(1888), DATA.constants(), ERA);
    }

    @Test
    void theDataLoads() {
        assertNotNull(IFAB);
        assertEquals(4, IFAB.members().size());
        assertNotNull(DATA.body("football-league"));
        assertNotNull(DATA.body("fa"));
        assertEquals(8, DATA.constants().boundSeasons());
        assertEquals(3, DATA.constants().lawsPerBodyYear());
    }

    @Test
    void aLivingCareerStartsWithEveryLaterVotePending() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        assertTrue(EraSchedule.dates(g).containsKey(PENALTY));
        assertNull(EraSchedule.dates(g).get(PENALTY));
        for (EraProfile.Event e : ERA.events()) {
            if ("V".equals(e.activation()) && e.effective().isAfter(LocalDate.of(1888, 4, 1))) {
                assertTrue(EraSchedule.dates(g).containsKey(e.id()), e.id());
            }
        }
    }

    @Test
    void highScoringPressurePassesTheLawEarly() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.SCORING, 90, 6); // far from baseline: urgent
        Meetings.Meeting m = ifab(g, 1889);
        assertEquals(LocalDate.of(1889, 9, 1), EraSchedule.dates(g).get(PENALTY), m.toString());
        assertEquals(new EraSchedule.Entry(LocalDate.of(1889, 9, 1), EraSchedule.How.VOTE),
                EraSchedule.ledger(g).get(PENALTY));
        assertTrue(g.getMeetingLog().get("1889-06-02 ifab").contains(PENALTY + "=passed"));
        assertNull(EraSchedule.dates(g).get(KEEPER), "no injury pressure measured: no motion");
        // the game's rules follow: a penalty kick in 1889-90
        EraProfile p = ERA.withSchedule(EraSchedule.dates(g), LocalDate.of(1888, 4, 1));
        assertTrue(p.at(LocalDate.of(1890, 1, 1)).getBoolean("rules.penaltyKick"));
    }

    @Test
    void scoringTooLowCountsAsPressureToo() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.SCORING, 10, 6); // goals far below baseline
        ifab(g, 1889);
        assertEquals(LocalDate.of(1889, 9, 1), EraSchedule.dates(g).get(PENALTY));
    }

    @Test
    void aBaselineWorldFormsNoMotion() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.SCORING, 52, 12);
        ifab(g, 1889);
        assertNull(EraSchedule.dates(g).get(PENALTY));
        assertTrue(EraSchedule.dates(g).containsKey(PENALTY), "still pending");
    }

    @Test
    void aNeutralPressureArrivesOnItsAnchorDate() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.SCORING, 95, 12);
        for (int year = 1888; year <= 1890; year++) {
            ifab(g, year);
            assertNull(EraSchedule.dates(g).get(LINESMEN), "not before the meeting before its anchor: " + year);
        }
        ifab(g, 1891);
        assertEquals(LocalDate.of(1891, 9, 1), EraSchedule.dates(g).get(LINESMEN));
        assertEquals(EraSchedule.How.HISTORICAL, EraSchedule.ledger(g).get(LINESMEN).how());
    }

    @Test
    void neverMoreThanEightSeasonsEarly() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.SCORING, 95, 12);
        for (int year = 1888; year <= 1898; year++) {
            ifab(g, year);
            assertNull(EraSchedule.dates(g).get(OFFSIDE_1907), "too early at " + year);
        }
        ifab(g, 1899);
        assertEquals(LocalDate.of(1899, 9, 1), EraSchedule.dates(g).get(OFFSIDE_1907), "anchor 1907 minus 8");
    }

    @Test
    void theLongStopCarriesTheLawByCustom() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.INJURIES, 30, 12); // a safe world: no motion ever forms
        for (int year = 1888; year <= 1899; year++) {
            ifab(g, year);
            assertNull(EraSchedule.dates(g).get(KEEPER), "no motion at " + year);
        }
        ifab(g, 1900);
        assertEquals(LocalDate.of(1900, 9, 1), EraSchedule.dates(g).get(KEEPER), "anchor 1892 plus 8");
        assertEquals(EraSchedule.How.CUSTOM, EraSchedule.ledger(g).get(KEEPER).how());
    }

    @Test
    void atMostThreeLawsPerBodyPerYear() throws IOException {
        StringBuilder events = new StringBuilder("[");
        for (int i = 1; i <= 5; i++) {
            events.append(i == 1 ? "" : ",").append("{\"id\":\"ifab-test-").append(i)
                    .append("\",\"kind\":\"rule\",\"authority\":\"ifab\",\"announced\":\"1892-06-01\",")
                    .append("\"effective\":\"1892-09-01\",\"effects\":[],\"message\":{\"key\":\"era.test\"},")
                    .append("\"confidence\":\"placeholder\",\"activation\":\"V\",\"pressure\":\"scoring\",")
                    .append("\"coded\":true}");
        }
        events.append(']');
        EraProfile era = EraProfile.parse(resource("gamedata/core/era/baseline.json"), List.of(events.toString()));
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        assertEquals(5, Meetings.ensureSeeded(g, era, DATA));
        pressure(g, PressureLedger.SCORING, 95, 12);

        Meetings.Meeting first = Meetings.meet(g, IFAB, IFAB.meeting(1889), RandomSource.seeded(7),
                DATA.constants(), era);
        assertEquals(3, first.motions().stream().filter(Meetings.Motion::carried).count(), first.toString());
        assertEquals(2, first.motions().stream().filter(m -> Meetings.DEFERRED.equals(m.outcome())).count());
        Meetings.Meeting second = Meetings.meet(g, IFAB, IFAB.meeting(1890), RandomSource.seeded(7),
                DATA.constants(), era);
        assertEquals(2, second.motions().stream().filter(Meetings.Motion::carried).count(), second.toString());
        List<LocalDate> dates = new ArrayList<>(EraSchedule.dates(g).values());
        assertEquals(3, dates.stream().filter(LocalDate.of(1889, 9, 1)::equals).count());
        assertEquals(2, dates.stream().filter(LocalDate.of(1890, 9, 1)::equals).count());
    }

    @Test
    void aSaveMidSeasonKeepsPendingLawsAndTheSameFuture() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        pressure(g, PressureLedger.SCORING, 70, 6); // a proposal: the vote is drawn
        pressure(g, PressureLedger.INJURIES, 75, 6);
        ifab(g, 1889);
        g.setGameDate(LocalDateTime.of(1889, 11, 16, 15, 0));

        String text = SaveCodec.encode(g, "W-05", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame loaded = result.getGame();
        assertEquals(EraSchedule.dates(g), EraSchedule.dates(loaded));
        assertEquals(EraSchedule.ledger(g), EraSchedule.ledger(loaded));
        assertEquals(g.getMeetingLog(), loaded.getMeetingLog());
        assertTrue(EraSchedule.dates(loaded).containsKey(LINESMEN));
        assertNull(EraSchedule.dates(loaded).get(LINESMEN), "pending survives");
        assertEquals(text, SaveCodec.encode(loaded, "W-05", LocalDateTime.of(2000, 1, 1, 0, 0)));

        for (int year = 1890; year <= 1893; year++) {
            ifab(g, year);
            ifab(loaded, year);
        }
        assertEquals(EraSchedule.dates(g), EraSchedule.dates(loaded), "a seed and a save give the same meetings");
        assertEquals(g.getMeetingLog(), loaded.getMeetingLog());
    }

    @Test
    void historicalAndSandboxNeverMeet() {
        for (WorldMode mode : new WorldMode[] { WorldMode.HISTORICAL, WorldMode.SANDBOX }) {
            SaveGame g = living(mode);
            pressure(g, PressureLedger.SCORING, 95, 12);
            for (LocalDate d = LocalDate.of(1889, 5, 1); d.isBefore(LocalDate.of(1889, 7, 1)); d = d.plusDays(1)) {
                assertTrue(Meetings.daily(g, d, RandomSource.seeded(1)).isEmpty());
            }
            assertTrue(g.getEraSchedule().isEmpty(), mode + ": no schedule");
            assertTrue(g.getEraLedger().isEmpty());
            assertTrue(g.getMeetingLog().isEmpty());
            assertTrue(SaveCodec.encode(g, "W-05", LocalDateTime.of(2000, 1, 1, 0, 0)).indexOf("meetingLog") < 0);
        }
    }

    @Test
    void aFailedMotionReturnsWithExtraPressure() {
        SaveGame g = living(WorldMode.LIVING_HISTORY);
        g.getMeetingLog().put("1889-06-02 ifab", PENALTY + "=failed 1/4;" + PENALTY + "=failed 2/4");
        assertEquals(2, Meetings.failures(g, PENALTY));
        pressure(g, PressureLedger.SCORING, 70, 3);
        List<Double> levels = Meetings.levels(g, PressureLedger.SCORING, 0.10);
        assertEquals(0.80, levels.get(2), 1e-9);
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = MeetingsTests.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
