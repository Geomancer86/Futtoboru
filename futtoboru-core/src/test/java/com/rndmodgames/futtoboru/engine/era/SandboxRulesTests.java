package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Mode;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Pick;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.newgame.RealismPreset;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** W-11: the Sandbox rule book: picks become the schedule, an S event fires on its date, never stays off, labels, saves. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class SandboxRulesTests extends BaseTest {

    private static final String PENALTY = "ifab-1891-penalty-kick";
    private static final String REFEREE = "ifab-1891-referee-linesmen";
    private static final String NETS = "league-1891-goal-nets";
    private static final String SUBS = "sandbox-substitutes";
    private static final LocalDate START = LocalDate.of(1888, 9, 1);

    @AfterEach
    void restore() {
        EraRules.testLoaded = null;
        EraRules.useGame(application.getCurrentGame());
    }

    private static SaveGame game(WorldMode mode) {
        SaveGame g = new SaveGame();
        g.setGameStartDate(START.atTime(4, 0));
        g.setGameDate(START.atTime(4, 0));
        WorldOptions.recordWorldMode(g, mode);
        return g;
    }

    private static EraProfile withSubstitutes() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String s = "[{\"id\":\"" + SUBS + "\",\"kind\":\"rule\",\"authority\":\"ifab\",\"announced\":\"1900-01-01\","
                + "\"effective\":\"1900-09-01\",\"effects\":[{\"param\":\"rules.restartDistanceYd\",\"op\":\"set\","
                + "\"value\":10}],\"message\":{\"key\":\"era.sandbox-substitutes\"},\"activation\":\"S\"}]";
        return EraProfile.parse(base, List.of(events, s));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = SandboxRulesTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static EraProfile.Event event(String id) {
        return SandboxRules.rows().stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void picksBecomeTheSchedule() {
        SaveGame g = game(WorldMode.SANDBOX);
        Picks picks = new Picks().put(PENALTY, Pick.of(Mode.START)).put(REFEREE, Pick.of(Mode.NEVER));
        assertEquals(2, SandboxRules.seed(g, picks));
        Map<String, LocalDate> dates = EraSchedule.dates(g);
        LocalDate first = EraRules.loadedProfile().baselineDate().plusDays(1);
        assertEquals(first, dates.get(PENALTY), "from the start (the day after the baseline)");
        assertTrue(dates.containsKey(REFEREE));
        assertNull(dates.get(REFEREE), "never is held out");
        assertEquals(event(NETS).effective(), dates.get(NETS), "untouched rules keep their historical date");
        assertEquals(EraSchedule.How.SANDBOX, EraSchedule.ledger(g).get(PENALTY).how());
        assertEquals(EraSchedule.How.HISTORICAL, EraSchedule.ledger(g).get(NETS).how());
        assertFalse(EraSchedule.ledger(g).containsKey(REFEREE));

        EraRules.useGame(g);
        assertTrue(EraRules.at(first).getBoolean("rules.penaltyKick"), "the engine param follows");
        assertFalse(EraRules.refereeOnField(LocalDate.of(1900, 1, 1)), "never keeps it off");
    }

    @Test
    void aFloorLiftsAPickUnlessTheFloorsAreIgnored() {
        EraProfile.Event nets = event(NETS);
        assertEquals("T", nets.activation());
        LocalDate early = LocalDate.of(1888, 10, 1);
        SaveGame g = game(WorldMode.SANDBOX);
        SandboxRules.seed(g, new Picks().put(NETS, Pick.on(early)));
        assertEquals(nets.earliest(), EraSchedule.dates(g).get(NETS), "no invention before its floor");

        SaveGame free = game(WorldMode.SANDBOX);
        SandboxRules.seed(free, new Picks().ignoreFloors(true).put(NETS, Pick.on(early)));
        assertEquals(early, EraSchedule.dates(free).get(NETS), "floors ignored");
        EraRules.useGame(free);
        assertTrue(EraRules.goalNets(early.plusDays(1)), "goal nets in 1888");
        assertTrue(SandboxRules.ignoreFloors(free));
    }

    @Test
    void anSEventFiresOnItsPickedDateAndNeverOtherwise() throws IOException {
        EraRules.testLoaded = withSubstitutes();
        assertEquals(Mode.NEVER, SandboxRules.defaultPick(event(SUBS)).mode());
        LocalDate day = LocalDate.of(1892, 1, 1);

        SaveGame g = game(WorldMode.SANDBOX);
        SandboxRules.seed(g, new Picks().put(SUBS, Pick.on(day)));
        EraRules.useGame(g);
        assertFalse(EraRules.at(day.minusDays(1)).appliedEvents().contains(SUBS), "not before");
        assertTrue(EraRules.at(day).appliedEvents().contains(SUBS), "on its date it is applied");
        assertEquals(10, EraRules.at(day).getInt("rules.restartDistanceYd"), "and the param changes");
        assertTrue(EraRules.profile().announcedBetween(day.minusYears(1), day).stream()
                .anyMatch(e -> e.id().equals(SUBS)), "announced through the same ledger path");

        SaveGame off = game(WorldMode.SANDBOX);
        SandboxRules.seed(off, new Picks());
        EraRules.useGame(off);
        assertFalse(EraRules.at(LocalDate.of(1950, 1, 1)).appliedEvents().contains(SUBS), "default never");

        EraRules.useGame(game(WorldMode.HISTORICAL));
        assertFalse(EraRules.at(LocalDate.of(1950, 1, 1)).appliedEvents().contains(SUBS), "hidden in Historical");
    }

    @Test
    void historicalAndLivingAreUnchanged() {
        SaveGame h = game(WorldMode.HISTORICAL);
        assertEquals(0, SandboxRules.seed(h, new Picks().put(PENALTY, Pick.of(Mode.NEVER))));
        assertTrue(h.getEraSchedule().isEmpty());
        assertTrue(h.getEraLedger().isEmpty());
        assertNull(h.getWorld().get(SandboxRules.RULES_KEY));
        EraRules.useGame(h);
        assertSame(EraRules.loadedProfile(), EraRules.profile(), "the shipped profile untouched");
        assertNull(SandboxRules.tag(h));
        assertTrue(SandboxRules.labels(h).isEmpty());

        SaveGame living = game(WorldMode.LIVING_HISTORY);
        Meetings.ensureSeeded(living);
        Map<String, String> before = new TreeMap<>(living.getEraSchedule());
        Map<String, String> ledger = new TreeMap<>(living.getEraLedger());
        assertFalse(before.isEmpty());
        assertEquals(0, SandboxRules.seed(living, new Picks().put(PENALTY, Pick.of(Mode.START))));
        assertEquals(before, new TreeMap<>(living.getEraSchedule()), "same seed, same schedule as before");
        assertEquals(ledger, new TreeMap<>(living.getEraLedger()));
    }

    @Test
    void aCareerUnderWayKeepsWhatIsInForce() {
        SaveGame g = game(WorldMode.SANDBOX);
        SandboxRules.seed(g, new Picks());
        LocalDate today = LocalDate.of(1891, 10, 1);
        g.setGameDate(today.atTime(4, 0));
        EraProfile.Event nets = event(NETS);
        assertTrue(SandboxRules.locked(g, nets, today), "in force since 1891");
        SandboxRules.edit(g, SandboxRules.picks(g).put(NETS, Pick.of(Mode.NEVER)), today);
        assertEquals(nets.effective(), EraSchedule.dates(g).get(NETS), "history is not rewritten");
        assertEquals(Mode.HISTORICAL, SandboxRules.picks(g).get(nets).mode());

        EraProfile.Event later = SandboxRules.rows().stream().filter(e -> e.effective().isAfter(today)).findFirst()
                .orElseThrow();
        SandboxRules.edit(g, SandboxRules.picks(g).put(later.id(), Pick.of(Mode.START)), today);
        assertEquals(today.plusDays(1), EraSchedule.dates(g).get(later.id()),
                "from the start of a career under way is tomorrow");
    }

    @Test
    void labelsNameTheChangedRulesInWords() {
        SaveGame g = game(WorldMode.SANDBOX);
        assertEquals("Sandbox", SandboxRules.tag(g));
        SandboxRules.seed(g, new Picks().put(PENALTY, Pick.on(LocalDate.of(1888, 9, 1))));
        assertEquals("Sandbox: the penalty kick from 1888", SandboxRules.tag(g));
        assertEquals(List.of("the penalty kick from 1888"), SandboxRules.labels(g));
        SandboxRules.seed(g,
                new Picks().put(PENALTY, Pick.on(LocalDate.of(1888, 9, 1))).put(REFEREE, Pick.of(Mode.NEVER)));
        assertEquals("Sandbox: 2 rules changed", SandboxRules.tag(g));
        assertEquals(2, SandboxRules.changedCount(g));
        // the load list reads only the world map of the save header
        assertEquals("Sandbox: 2 rules changed", SandboxRules.tag(g.getWorld()));
        assertNull(SandboxRules.tag(Map.of()));
    }

    @Test
    void picksAndTheirLabelSurviveASave() {
        SaveGame g = game(WorldMode.SANDBOX);
        SandboxRules.seed(g, new Picks().ignoreFloors(true).put(PENALTY, Pick.on(LocalDate.of(1888, 9, 1)))
                .put(REFEREE, Pick.of(Mode.NEVER)));
        String text = SaveCodec.encode(g, "W-11", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame loaded = result.getGame();
        assertEquals(EraSchedule.dates(g), EraSchedule.dates(loaded));
        assertEquals(EraSchedule.ledger(g), EraSchedule.ledger(loaded));
        assertEquals(SandboxRules.labels(g), SandboxRules.labels(loaded));
        assertEquals(SandboxRules.picks(g).get(event(PENALTY)), SandboxRules.picks(loaded).get(event(PENALTY)));
        assertTrue(SandboxRules.ignoreFloors(loaded));
        assertNotNull(SandboxRules.tag(loaded));
        assertEquals(text, SaveCodec.encode(loaded, "W-11", LocalDateTime.of(2000, 1, 1, 0, 0)));
    }

    @Test
    void theSandboxPresetStartsTheRuleBook() {
        assertNotNull(RealismPreset.SANDBOX.sandboxRules());
        assertNull(RealismPreset.HISTORICAL.sandboxRules());
        assertNull(RealismPreset.LIVING.sandboxRules());
    }
}
