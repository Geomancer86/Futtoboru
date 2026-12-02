package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ORD-01: the day's order is a contract. One real {@code continueGame()} on the v0.6.1 autumn save, its step names
 * recorded through the step clock, must follow {@code day_order.txt} line by line (a "?" line may be absent).
 */
class DayOrderTest extends BaseTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final String CONTRACT = "day_order.txt";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    record Entry(String name, boolean optional) {
    }

    @Test
    void oneDayRunsItsStepsInTheContractsOrder() throws IOException {
        List<Entry> contract = contract();
        assertTrue(contract.size() > 20, "the contract lists the day: " + contract.size());

        SaveGame game = load();
        NewGameFixture.bind(application, game);
        FuttoboruGameEngine engine = application.getGameEngine();
        readMandatory(game, engine);
        LocalDate before = game.getGameDate().toLocalDate();

        List<String> recorded = new ArrayList<>();
        engine.setStepClock((name, nanos) -> recorded.add(name));
        try {
            engine.continueGame();
        } finally {
            engine.setStepClock(null);
        }
        assertEquals(before.plusDays(1), game.getGameDate().toLocalDate(), "the day moved on: " + recorded);

        String problem = compare(contract, recorded);
        if (problem != null) {
            fail("the day's order differs from " + CONTRACT + " (" + problem + ")\n" + diff(contract, recorded));
        }
    }

    @Test
    void anOptionalStepMayBeAbsentButNeverOutOfPlace() {
        List<Entry> c = List.of(new Entry("a", false), new Entry("b", true), new Entry("c", false));
        assertNull(compare(c, List.of("a", "c")));
        assertNull(compare(c, List.of("a", "b", "c")));
        assertNotNull(compare(c, List.of("a", "c", "b")));
        assertNotNull(compare(c, List.of("c", "a")));
        assertNotNull(compare(c, List.of("a")));
        assertNotNull(compare(c, List.of("a", "c", "d")));
    }

    /** null when {@code recorded} follows the contract, else what went wrong first */
    static String compare(List<Entry> contract, List<String> recorded) {
        int r = 0;
        for (Entry e : contract) {
            if (r < recorded.size() && recorded.get(r).equals(e.name())) {
                r++;
            } else if (!e.optional()) {
                return "expected '" + e.name() + "' at step " + (r + 1) + ", got "
                        + (r < recorded.size() ? "'" + recorded.get(r) + "'" : "the end of the day");
            }
        }
        return r == recorded.size() ? null : "unlisted step '" + recorded.get(r) + "' at step " + (r + 1);
    }

    /** the contract and the recording side by side ("*" where they part) */
    static String diff(List<Entry> contract, List<String> recorded) {
        StringBuilder out = new StringBuilder(String.format("  %-28s | %s%n", CONTRACT, "recorded"));
        for (int i = 0; i < Math.max(contract.size(), recorded.size()); i++) {
            String want = i < contract.size() ? contract.get(i).name() + (contract.get(i).optional() ? "?" : "") : "";
            String got = i < recorded.size() ? recorded.get(i) : "";
            String mark = want.replace("?", "").equals(got) ? " " : "*";
            out.append(String.format("%s %-28s | %s%n", mark, want, got));
        }
        return out.toString();
    }

    static List<Entry> contract() throws IOException {
        List<Entry> entries = new ArrayList<>();
        try (InputStream in = DayOrderTest.class.getClassLoader().getResourceAsStream(CONTRACT)) {
            assertNotNull(in, CONTRACT + " is missing");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                String t = line.strip();
                if (t.isEmpty() || t.startsWith("#")) {
                    continue;
                }
                boolean optional = t.endsWith("?");
                entries.add(new Entry(optional ? t.substring(0, t.length() - 1).strip() : t, optional));
            }
        }
        return entries;
    }

    private static SaveGame load() throws IOException {
        String text;
        try (InputStream raw = DayOrderTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    /** a mandatory draw letter stops the day; the player reads it first */
    private static void readMandatory(SaveGame game, FuttoboruGameEngine engine) {
        if (game.getScheduledMessages() != null) {
            for (Message m : new ArrayList<>(game.getScheduledMessages())) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                    engine.getMessageManager().deliverMessage(m);
                }
            }
        }
        for (Message m : game.getAllMessages()) {
            if (Boolean.TRUE.equals(m.getIsMandatory())) {
                m.setIsRead(true);
            }
        }
    }
}
