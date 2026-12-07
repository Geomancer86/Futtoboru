package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePoolsAccess;
import com.rndmodgames.futtoboru.engine.season.Ageing;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-5 on a real 1888-89 save (its pool built on load, RG-4): while every sourced man still plays there are no regens;
 * once men of the player's club and an AI club leave for good, the next season's pools hold regens of them only, and
 * the regens (their {@code regenOf}) and the cooldowns survive save and load.
 */
@Tag("slow")
class RegensSaveTests {

    private static final String OLD_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDateTime MAY_1889 = LocalDateTime.of(1889, 5, 1, 0, 0);

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(1888L), config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame load() throws IOException {
        String text;
        try (InputStream in = new GZIPInputStream(
                RegensSaveTests.class.getClassLoader().getResourceAsStream(OLD_SAVE))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        return loaded.getGame();
    }

    private static List<Candidate> regens(SaveGame g) {
        List<Candidate> out = new ArrayList<>();
        for (Candidate c : g.getCandidates()) {
            if (c.getPlayer().getPerson().getRegenOf() != null) {
                out.add(c);
            }
        }
        return out;
    }

    @Test
    void retireesBecomeRegensOfTheNextSeasonAndTheySurviveSaveAndLoad() throws IOException {
        SaveGame g = load();
        assertFalse(g.getRegenProfiles().isEmpty());
        CandidatePoolsAccess.build(g, 1889, MAY_1889, RandomSource.seeded(1889L));
        assertTrue(regens(g).isEmpty(), "every man of the record still plays in 1888-89");

        // men of England's clubs leave for good: three of the player's club, three of each AI club
        Set<String> gone = new HashSet<>();
        for (Club club : g.getAllClubs()) {
            int n = 0;
            for (Player p : new ArrayList<>(club.getPlayers())) {
                if (n < 3 && p.getPerson() != null && p.getPerson().getCountry() != null
                        && "england".equals(p.getPerson().getCountry().getDataId())) {
                    Ageing.leaveForGood(g, club, p, 1888);
                    gone.add(Regens.key(p.getPerson()));
                    n++;
                }
            }
        }
        assertTrue(gone.size() >= 20, "retirees: " + gone.size());
        CandidatePoolsAccess.build(g, 1889, MAY_1889, RandomSource.seeded(1889L));
        List<Candidate> regens = regens(g);
        assertFalse(regens.isEmpty(), "England's pools take after the retirees");
        Set<String> originals = new HashSet<>();
        for (Candidate c : regens) {
            RegenProfile t = find(g, c.getPlayer().getPerson().getRegenOf());
            assertNotNull(t);
            assertTrue(gone.contains(Regens.original(t)), "only men who left: " + t);
            assertTrue(originals.add(Regens.original(t)), "one regen per man per ten seasons: " + t);
            assertEquals(Integer.valueOf(1889), t.getLastRegenSeason());
            assertFalse(t.getLabel().equalsIgnoreCase(c.getPlayer().getPerson().getName() + " "
                    + c.getPlayer().getPerson().getLastname()), "never his template's name");
        }

        String saved = SaveCodec.encode(g, "RG-5", AT);
        assertTrue(saved.contains("\"regenOf\"") && saved.contains("\"lastRegenSeason\""));
        LoadResult again = SaveCodec.decode(saved);
        assertTrue(again.isLoaded(), again.toString());
        SaveGame back = again.getGame();
        assertEquals(g.getRegenProfiles(), back.getRegenProfiles(), "cooldowns kept");
        List<String> before = new ArrayList<>();
        for (Candidate c : regens) {
            before.add(c.getPlayer().getId() + " " + c.getPlayer().getPerson().getRegenOf());
        }
        List<String> after = new ArrayList<>();
        for (Candidate c : regens(back)) {
            after.add(c.getPlayer().getId() + " " + c.getPlayer().getPerson().getRegenOf());
        }
        assertEquals(before, after);
        assertEquals(saved, SaveCodec.encode(back, "RG-5", AT), "save, load, save is the same text");
    }

    private static RegenProfile find(SaveGame g, String id) {
        for (RegenProfile r : g.getRegenProfiles()) {
            if (r.getId().equals(id)) {
                return r;
            }
        }
        return null;
    }
}
