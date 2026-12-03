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

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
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
