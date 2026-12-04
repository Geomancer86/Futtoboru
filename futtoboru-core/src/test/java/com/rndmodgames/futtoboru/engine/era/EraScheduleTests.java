package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * W-03 (WORLD_SETTINGS section 8): each game's era schedule. {@link EraProfile#withSchedule} moves and holds out
 * events, the schedule and the ledger survive a save, an older save loads with neither, and {@link EraRules} follows
 * the game's schedule.
 */
class EraScheduleTests extends BaseTest {

    private static final String REFEREE = "ifab-1891-referee-linesmen";
    private static final String PENALTY = "ifab-1891-penalty-kick";

    @AfterEach
    void restore() {
        EraRules.useGame(application.getCurrentGame());
        EraRules.alwaysScheduled = false;
    }

    @Test
    void anEmptyScheduleResolvesAsTheShippedProfile() {
        EraProfile shipped = EraProfile.loadDefault();
        EraProfile same = shipped.withSchedule(Map.of());
        assertEquals(shipped.events(), same.events());
        for (LocalDate d = LocalDate.of(1888, 9, 1); d.isBefore(LocalDate.of(1940, 1, 1)); d = d.plusDays(29)) {
            assertEquals(shipped.at(d).asMap(), same.at(d).asMap(), "params on " + d);
            assertEquals(shipped.at(d).appliedEvents(), same.at(d).appliedEvents(), "applied on " + d);
        }
    }

    @Test
    void aScheduleMovesAnEventAndItsAnnouncement() {
        EraProfile shipped = EraProfile.loadDefault();
        EraProfile moved = shipped.withSchedule(Map.of(REFEREE, LocalDate.of(1889, 9, 1)));
        LocalDate winter1889 = LocalDate.of(1890, 1, 1);
        assertEquals("UMPIRES_AND_REFEREE", shipped.at(winter1889).getString("rules.officials"));
        assertNotEquals("UMPIRES_AND_REFEREE", moved.at(winter1889).getString("rules.officials"));
        assertTrue(moved.at(winter1889).appliedEvents().contains(REFEREE));
        // announced in June 1891 for September 1891: moved two years earlier, June 1889
        assertTrue(moved.announcedBetween(LocalDate.of(1889, 6, 1), LocalDate.of(1889, 6, 30)).stream()
                .anyMatch(e -> e.id().equals(REFEREE)));
        assertEquals(shipped.events().size(), moved.events().size());
    }

    @Test
    void pendingAndUnpassedVotesAreHeldOut() {
        EraProfile shipped = EraProfile.loadDefault();
        LocalDate later = LocalDate.of(1895, 1, 1);
        Map<String, LocalDate> schedule = new HashMap<>();
        schedule.put(REFEREE, null); // pending
        EraProfile held = shipped.withSchedule(schedule);
        assertFalse(held.at(later).appliedEvents().contains(REFEREE));
        assertTrue(held.at(later).appliedEvents().contains(PENALTY), "no hold date: other votes keep their dates");

        EraProfile living = shipped.withSchedule(Map.of(REFEREE, LocalDate.of(1892, 9, 1)), LocalDate.of(1889, 4, 1));
        List<String> applied = living.at(later).appliedEvents();
        assertTrue(applied.contains(REFEREE), "scheduled");
        assertFalse(applied.contains(PENALTY), "a V event after the start waits for its vote");
        assertTrue(applied.contains("league-1891-goal-nets"), "a T event keeps its date");
        assertTrue(living.at(later).getBoolean("rules.goalNets"));
        assertTrue(applied.contains("ifab-1889-ball-weight"), "events before the hold date stay");
    }

    @Test
    void eraRulesFollowsTheGamesSchedule() {
        LocalDate winter1889 = LocalDate.of(1890, 1, 1);
        SaveGame game = new SaveGame();
        game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        EraRules.useGame(game);
        assertSame(EraRules.loadedProfile(), EraRules.profile(), "no schedule: the loaded profile untouched");
        assertFalse(EraRules.refereeOnField(winter1889));

        EraSchedule.setForTest(game, Map.of(REFEREE, LocalDate.of(1889, 9, 1)));
        assertTrue(EraRules.refereeOnField(winter1889), "the moved law is in force in 1889-90");
        assertSame(EraRules.profile(), EraRules.profile(), "built once per schedule");
        assertTrue(EraRules.at(LocalDate.of(1892, 1, 1)).getBoolean("rules.penaltyKick"),
                "Historical: other laws keep their dates");

        WorldOptions.recordWorldMode(game, WorldMode.LIVING_HISTORY);
        assertFalse(EraRules.at(LocalDate.of(1892, 1, 1)).getBoolean("rules.penaltyKick"),
                "Living History: the penalty waits for a vote");

        game.getEraSchedule().clear();
        assertSame(EraRules.loadedProfile(), EraRules.profile());
    }

    @Test
    void theScheduleAndTheLedgerSurviveASave() {
        SaveGame game = application.getCurrentGame();
        assertNotNull(game);
        EraSchedule.schedule(game, REFEREE, LocalDate.of(1889, 9, 1));
        EraSchedule.schedule(game, PENALTY, null);
        EraSchedule.record(game, REFEREE, LocalDate.of(1889, 9, 1), EraSchedule.How.VOTE);
        EraSchedule.record(game, "ifab-1889-ball-weight", LocalDate.of(1889, 9, 1), EraSchedule.How.HISTORICAL);
        try {
            String text = SaveCodec.encode(game, "W-03", LocalDateTime.of(2000, 1, 1, 0, 0));
            assertTrue(text.contains("\"eraSchedule\""), "written");
            LoadResult result = SaveCodec.decode(text);
            assertTrue(result.isLoaded(), result.toString());
            SaveGame loaded = result.getGame();
            assertEquals(EraSchedule.dates(game), EraSchedule.dates(loaded));
            assertEquals(LocalDate.of(1889, 9, 1), EraSchedule.dates(loaded).get(REFEREE));
            assertTrue(EraSchedule.dates(loaded).containsKey(PENALTY));
            assertEquals(null, EraSchedule.dates(loaded).get(PENALTY));
            assertEquals(EraSchedule.ledger(game), EraSchedule.ledger(loaded));
            assertEquals(new EraSchedule.Entry(LocalDate.of(1889, 9, 1), EraSchedule.How.VOTE),
                    EraSchedule.ledger(loaded).get(REFEREE));
            assertEquals(text, SaveCodec.encode(loaded, "W-03", LocalDateTime.of(2000, 1, 1, 0, 0)));
        } finally {
            game.getEraSchedule().clear();
            game.getEraLedger().clear();
        }
        String historical = SaveCodec.encode(game, "W-03", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertFalse(historical.contains("eraSchedule"), "a Historical save writes no new key");
        assertFalse(historical.contains("eraLedger"));
    }

    @Test
    void anOlderSaveLoadsWithNoScheduleAndTheLoadedProfile() throws IOException {
        String text;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("saves/v1_1888-89_new_game.json")) {
            assertNotNull(in);
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame old = result.getGame();
        assertTrue(old.getEraSchedule().isEmpty());
        assertTrue(old.getEraLedger().isEmpty());
        assertEquals(WorldMode.HISTORICAL, WorldOptions.worldMode(old));
        EraRules.useGame(old);
        assertSame(EraRules.loadedProfile(), EraRules.profile());
        assertEquals(EraRules.loadedProfile().events().stream().map(EraProfile.Event::id).collect(Collectors.toList()),
                EraRules.profile().events().stream().map(EraProfile.Event::id).collect(Collectors.toList()));
    }
}
