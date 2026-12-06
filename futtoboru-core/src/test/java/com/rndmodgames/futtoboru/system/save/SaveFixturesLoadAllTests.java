package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * SAVE-02: every save fixture under {@code saves/} (one per release tag, SAVE-01; {@code .json} or {@code .json.gz})
 * goes through the normal load path and comes back whole: its clubs with the player's club, every fixture it lists,
 * every letter of its inbox and its own date. The counts come from the file itself, so a new fixture needs no change
 * here. Slow tier: a headless start and a 15 MB decode.
 */
@Tag("slow")
class SaveFixturesLoadAllTests {

    /**
     * SAVE-FIX-ECS: the fixture of a world that was ECS from its first day (Preston North End, seed 1888, played by
     * the bot to 8 April 1889; remade with {@code EcsWorldFixtureWriter}, docs/BUILD.md).
     */
    static final String ECS_WORLD = "v0.6.2_1888-89_spring_ecs-world.json.gz";
    static final LocalDateTime AT = LocalDateTime.of(1889, 4, 8, 12, 0);

    @TempDir
    static Path folder;

    private static Futtoboru app;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        app = new Futtoboru(SeasonMemo.SEED);
        new HeadlessApplication(app, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
    }

    static List<Path> fixtures() throws IOException, URISyntaxException {
        URL dir = SaveFixturesLoadAllTests.class.getClassLoader().getResource("saves");
        assertNotNull(dir, "test/resources/saves is missing");
        try (Stream<Path> files = Files.list(Paths.get(dir.toURI()))) {
            return files.filter(p -> p.toString().endsWith(".json") || p.toString().endsWith(".json.gz")).sorted()
                    .collect(Collectors.toList());
        }
    }

    static String read(Path file) throws IOException {
        try (InputStream raw = Files.newInputStream(file)) {
            InputStream in = file.toString().endsWith(".gz") ? new GZIPInputStream(raw) : raw;
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everyFixtureLoadsWhole() throws IOException, URISyntaxException {
        List<Path> files = fixtures();
        assertTrue(files.size() >= 2, "the fixtures: " + files);
        List<String> broken = new ArrayList<>();
        for (Path file : files) {
            String name = file.getFileName().toString();
            String text = read(file);
            JsonValue raw = new JsonReader().parse(text);
            LoadResult result = SaveCodec.decode(text);
            if (!result.isLoaded()) {
                broken.add(name + ": " + result);
                continue;
            }
            checkWhole(name, raw, result, broken);
        }
        assertEquals(new ArrayList<String>(), broken);
    }

    /**
     * SAVE-FIX-ECS: the ECS-world fixture saves again to the same text twice over, its last recorded match plays again
     * from its engine snapshot (to the recorded result while the engine version is the same), and the career plays on
     * a week from the load with no error logged.
     */
    @Test
    void theEcsWorldFixtureRoundTripsReplaysItsLastMatchAndPlaysOnAWeek() throws IOException, URISyntaxException {
        Path file = fixtures().stream().filter(p -> p.getFileName().toString().equals(ECS_WORLD)).findFirst()
                .orElseThrow(() -> new AssertionError(ECS_WORLD + " is missing"));
        String text = read(file);
        LoadResult first = SaveCodec.decode(text);
        assertTrue(first.isLoaded(), first.toString());
        assertTrue(com.rndmodgames.futtoboru.system.newgame.WorldOptions.enginePicked(first.getGame()),
                "the world was ECS from its first day");
        assertEquals(com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS,
                com.rndmodgames.futtoboru.engine.simulation.MatchEngines.idFor(first.getGame()));
        // save -> load -> save: the same text
        String once = SaveCodec.encode(first.getGame(), "ecs-world", AT);
        LoadResult again = SaveCodec.decode(once);
        assertTrue(again.isLoaded(), again.toString());
        assertEquals(once, SaveCodec.encode(again.getGame(), "ecs-world", AT), "a second save is the same text");

        // a fresh load, as the player's Load: the last match with an engine snapshot plays again
        SaveGame game = SaveCodec.decode(text).getGame();
        com.rndmodgames.futtoboru.autotest.PlayerBot bot = com.rndmodgames.futtoboru.autotest.PlayerBot.loaded(app,
                game, SeasonMemo.SEED);
        Match last = null;
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getEngineSnapshot() != null
                        && com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.canWatchAgain(m)
                        && (last == null || m.getMatchDateTime().isAfter(last.getMatchDateTime())
                                || m.getMatchDateTime().equals(last.getMatchDateTime()) && m.getId() > last.getId())) {
                    last = m;
                }
            }
        }
        assertNotNull(last, "a recorded ECS match with its engine snapshot");
        com.rndmodgames.futtoboru.engine.simulation.MatchSimulator.Replay replay =
                new com.rndmodgames.futtoboru.engine.simulation.MatchSimulator(app).replay(last);
        assertNotNull(replay, "match " + last.getId() + " can be watched again");
        if (com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.ENGINE_VERSION.equals(last.getEngineVersion())) {
            assertTrue(replay.matchesRecord(), "match " + last.getId() + " on " + last.getMatchDateTime()
                    + " replays to its recorded result and events");
            assertNotNull(app.getGameEngine().startRewatch(last), "Watch again opens it");
        } else {
            // a later engine: the replay is report-only, but it still plays to its end
            com.rndmodgames.futtoboru.engine.simulation.WatchedMatch w = replay.start();
            w.playToEnd();
            assertNotNull(w.outcome());
        }

        // the career plays on a week from the load
        List<String> errors = new ArrayList<>();
        com.rndmodgames.futtoboru.system.Log.ErrorListener listener = (category, tag, message, error) -> errors
                .add(category + "/" + tag + ": " + message + (error != null ? " (" + error + ")" : ""));
        com.rndmodgames.futtoboru.system.Log.addErrorListener(listener);
        try {
            LocalDateTime start = game.getGameDate();
            for (int day = 0; day < 7; day++) {
                bot.playDay();
            }
            assertEquals(start.toLocalDate().plusDays(7), bot.game().getGameDate().toLocalDate());
        } finally {
            com.rndmodgames.futtoboru.system.Log.removeErrorListener(listener);
            app.getGameEngine().getAutosave().setEnabled(false);
            app.awaitAutosave();
        }
        assertEquals(new ArrayList<String>(), errors, "errors logged in the week after the load");
    }

    private static void checkWhole(String name, JsonValue raw, LoadResult result, List<String> broken) {
        SaveGame game = result.getGame();
        // today's date: the file's own
        LocalDateTime date = LocalDateTime.parse(raw.get("game").getString("gameDate"));
        if (!date.equals(game.getGameDate())) {
            broken.add(name + ": date " + game.getGameDate() + ", the file says " + date);
        }
        // the clubs, and the player's among them
        int clubs = raw.get("clubs").size;
        if (game.getAllClubs().isEmpty() || clubs == 0) {
            broken.add(name + ": no clubs");
        }
        Club own = game.getCurrentClub();
        if (own == null || !game.getAllClubs().contains(own)) {
            broken.add(name + ": the player's club is missing");
        }
        // every fixture the file's clubs list (scheduled or played) is back in a club's list (an offered friendly
        // not yet accepted is in the matches table only, so the clubs' lists are the count)
        Map<Match, Boolean> matches = new IdentityHashMap<>();
        for (Club c : game.getAllClubs()) {
            c.getScheduledMatches().forEach(m -> matches.put(m, Boolean.TRUE));
            c.getPlayedMatches().forEach(m -> matches.put(m, Boolean.TRUE));
        }
        java.util.Set<Long> listed = new java.util.HashSet<>();
        for (JsonValue c = raw.get("clubs").child; c != null; c = c.next) {
            for (String list : new String[] { "scheduledMatches", "playedMatches" }) {
                for (JsonValue id = c.has(list) ? c.get(list).child : null; id != null; id = id.next) {
                    listed.add(id.asLong());
                }
            }
        }
        if (matches.size() != listed.size()) {
            broken.add(name + ": " + matches.size() + " fixtures reach the clubs, the file's clubs list "
                    + listed.size());
        }
        // the inbox: every letter
        int letters = raw.get("game").has("allMessages") ? raw.get("game").get("allMessages").size : 0;
        // E06-FLIP (D53 C-6): a fixture from before the ECS default plays on it from its next match, with one letter
        JsonValue world = raw.get("game").get("world");
        boolean picked = world != null && world.has(com.rndmodgames.futtoboru.system.newgame.WorldOptions.MATCH_ENGINE_CHOICE);
        if (!picked) {
            if (!com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS.equals(
                    com.rndmodgames.futtoboru.engine.simulation.MatchEngines.idFor(game))) {
                broken.add(name + ": an older career does not play on the ECS engine after load");
            }
            boolean wasEcs = world != null && com.rndmodgames.futtoboru.engine.simulation.MatchEngine.ECS
                    .equals(world.getString(com.rndmodgames.futtoboru.system.newgame.WorldOptions.MATCH_ENGINE, null));
            letters += wasEcs ? 0 : 1;
        }
        // CLUB-ARRIVALS re-pin: a fixture saved past an arrival day (the spring 1889 one, past 22 March and 1 April)
        // takes in the clubs formed since at load, with one "clubs formed since" item
        letters += (int) game.getAllMessages().stream().filter(m -> m != null
                && com.rndmodgames.futtoboru.engine.season.ClubArrivals.MSG_SINCE.equals(m.getMessageType())).count();
        if (game.getAllMessages().size() != letters) {
            broken.add(name + ": " + game.getAllMessages().size() + " letters, the file has " + letters);
        }
        // no reference to a game object the file does not hold
        for (String p : result.getProblems()) {
            if (p.contains("referenced but not saved")) {
                broken.add(name + ": " + p);
            }
        }
    }
}
