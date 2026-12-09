package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RatingBasis;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.season.Ceiling;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * RG-3a: the hidden ceiling is an optional field of the saved man: an older save loads with a ceiling derived from
 * ability and age (no dice, no version bump), a save round-trips it unchanged, and every generator of a new game sets
 * one in range from its own seeded fork.
 */
@Tag("slow") // a headless new game: over 2 s
class CeilingSaveTests {

    private static final String OLD_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final LocalDateTime STAMP = LocalDateTime.of(2000, 1, 1, 0, 0);

    private static Futtoboru application;

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        application = new Futtoboru(1888L);
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static String oldSave() throws IOException {
        try (InputStream in = new GZIPInputStream(CeilingSaveTests.class.getClassLoader().getResourceAsStream(OLD_SAVE))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<Long, Double> ceilings(SaveGame game) {
        Map<Long, Double> out = new HashMap<>();
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                out.put(p.getId(), p.getCeiling());
            }
        }
        return out;
    }

    @Test
    void anOldSaveLoadsWithDerivedCeilingsAndRoundTrips() throws IOException {
        String text = oldSave();
        assertFalse(text.contains("\"ceiling\""), "written before RG-3a");
        LoadResult old = SaveCodec.decode(text);
        assertTrue(old.isLoaded(), old.toString());
        SaveGame game = old.getGame();
        LocalDate day = game.getGameDate().toLocalDate();
        int men = 0;
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                assertNotNull(p.getCeiling(), club.getDataId());
                assertEquals(Ceiling.derive(p, ContractTerms.age(p, day)), p.getCeiling(), 0.0, "derived, no dice");
                men++;
            }
        }
        assertTrue(men > 500, "men: " + men);
        for (Candidate c : game.getCandidates()) {
            assertNotNull(c.getPlayer().getCeiling(), "a pool man too");
        }
        // the same old save loads to the same ceilings every time
        assertEquals(ceilings(game), ceilings(SaveCodec.decode(text).getGame()));

        // old -> new: written with its ceilings, read back unchanged, written again byte for byte
        String saved = SaveCodec.encode(game, "RG-3a", STAMP);
        assertTrue(saved.contains("\"ceiling\""));
        LoadResult again = SaveCodec.decode(saved);
        assertTrue(again.isLoaded(), again.toString());
        assertEquals(ceilings(game), ceilings(again.getGame()));
        assertEquals(saved, SaveCodec.encode(again.getGame(), "RG-3a", STAMP));
        assertEquals(14, SaveCodec.SAVE_VERSION, "an optional field: no version bump (v12 RG-4, v13 DC-02, v14 SUCC-05)");
    }

    @Test
    void aNewGameGivesEveryManACeilingAndASavedOneSurvives() {
        SaveGame game = NewGameFixture.newGame(application);
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                Double c = p.getCeiling();
                assertNotNull(c, club.getDataId() + " " + (p.getPerson() == null ? p.getId() : p.getPerson().getDataId()));
                assertTrue(c >= 0 && c <= 1, String.valueOf(c));
                RatingBasis basis = p.getRatingBasis();
                if (basis != null && basis.kind() == RatingBasis.Kind.EVIDENCE && basis.r() != null) {
                    assertTrue(c >= basis.r() - 1e-9, "a sourced man's ceiling is never under his R");
                }
            }
        }
        for (Player p : game.getFreeAgents()) {
            assertNotNull(p.getCeiling(), "free agent");
        }
        for (Candidate c : game.getCandidates()) {
            assertNotNull(c.getPlayer().getCeiling(), "candidate");
        }

        // a saved ceiling is the one that loads (nothing re-derives it); one taken out is derived again
        Player first = game.getCurrentClub().getPlayers().get(0);
        first.setCeiling(0.987);
        JsonValue root = new JsonReader().parse(SaveCodec.encode(game, "RG-3a", STAMP));
        Long cut = null;
        for (JsonValue p = root.get("players").child; p != null; p = p.next) {
            if (p.getLong("id") != first.getId() && p.has("ceiling") && inAClub(game, p.getLong("id"))) {
                cut = p.getLong("id");
                p.remove("ceiling");
                break;
            }
        }
        assertNotNull(cut);
        LoadResult loaded = SaveCodec.decode(root.toJson(OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        Player back = null;
        Player derived = null;
        for (Club club : loaded.getGame().getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (first.getId().equals(p.getId())) {
                    back = p;
                }
                if (cut.equals(p.getId())) {
                    derived = p;
                }
            }
        }
        assertEquals(0.987, back.getCeiling(), 0.0);
        assertEquals(Ceiling.derive(derived, ContractTerms.age(derived, loaded.getGame().getGameDate().toLocalDate())),
                derived.getCeiling(), 0.0);
    }

    @Test
    void candidatePoolsGiveTheSameCeilingsForTheSameSeed() {
        SaveGame a = new SaveGame();
        CandidatePools.build(a, 1888, LocalDateTime.of(1888, 9, 8, 0, 0), RandomSource.seeded(1888L));
        SaveGame b = new SaveGame();
        CandidatePools.build(b, 1888, LocalDateTime.of(1888, 9, 8, 0, 0), RandomSource.seeded(1888L));
        assertFalse(a.getCandidates().isEmpty());
        java.util.Set<Double> distinct = new java.util.HashSet<>();
        for (int i = 0; i < a.getCandidates().size(); i++) {
            Double ca = a.getCandidates().get(i).getPlayer().getCeiling();
            assertNotNull(ca);
            assertTrue(ca >= 0 && ca <= 1);
            assertEquals(ca, b.getCandidates().get(i).getPlayer().getCeiling());
            distinct.add(ca);
        }
        assertTrue(distinct.size() > a.getCandidates().size() / 4, "spread, not one value: " + distinct.size());
    }

    @Test
    void theAttributeGeneratorSetsItFromTheSeedWithoutMovingTheAttributes() {
        Person person = new Person();
        person.setBirthDate(LocalDateTime.of(1870, 4, 1, 0, 0));
        Player a = new Player();
        Player b = new Player();
        new PlayerAttributeGenerator().generatePlayerAttributes(a, person, LocalDateTime.of(1888, 9, 1, 0, 0),
                RandomSource.seeded(42).fork("attributes"));
        new PlayerAttributeGenerator().generatePlayerAttributes(b, person, LocalDateTime.of(1888, 9, 1, 0, 0),
                RandomSource.seeded(42).fork("attributes"));
        assertNotNull(a.getCeiling());
        assertEquals(a.getCeiling(), b.getCeiling());
        assertEquals(a.getSpeed(), b.getSpeed());
        assertTrue(a.getCeiling() >= Ceiling.currentR(a) && a.getCeiling() <= 1);
        List<Double> seen = new java.util.ArrayList<>();
        for (long s = 0; s < 20; s++) {
            Player p = new Player();
            new PlayerAttributeGenerator().generatePlayerAttributes(p, person, LocalDateTime.of(1888, 9, 1, 0, 0),
                    RandomSource.seeded(s).fork("attributes"));
            seen.add(p.getCeiling());
        }
        assertTrue(new java.util.HashSet<>(seen).size() > 10);
    }

    private static boolean inAClub(SaveGame game, long id) {
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                if (p.getId() != null && p.getId() == id) {
                    return true;
                }
            }
        }
        return false;
    }
}
