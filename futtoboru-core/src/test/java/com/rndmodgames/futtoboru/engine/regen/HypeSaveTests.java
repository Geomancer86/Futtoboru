package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.rndmodgames.futtoboru.data.HypeClaim;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-8 on a real 1888-89 save: the hype claims (one said by hand, any the Mondays raise) survive save and load, and
 * save, load, save gives the same text.
 */
@Tag("slow")
class HypeSaveTests {

    private static final String OLD_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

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

    @Test
    void hypeClaimsSurviveSaveAndLoad() throws IOException {
        String text;
        try (InputStream in = new GZIPInputStream(
                HypeSaveTests.class.getClassLoader().getResourceAsStream(OLD_SAVE))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame g = loaded.getGame();
        assertTrue(g.getHypeClaims().isEmpty(), "an older save has no hype");

        Club club = g.getAllClubs().get(0);
        Player man = club.getPlayers().get(0);
        HypeClaim c = new HypeClaim();
        c.setSubject(man.getId());
        c.setKind(HypeClaim.NEXT);
        c.setComparedTo(g.getRegenProfiles().get(0).getId());
        c.setComparedLabel(g.getRegenProfiles().get(0).getLabel());
        c.setBy("paper:england");
        c.setByKind(HypeClaim.BY_PRESS);
        c.setDate(LocalDate.of(1888, 11, 5));
        c.setSeason(1888);
        c.setSize(0.71);
        c.setLo(0.6);
        c.setHi(0.82);
        c.setConfidence(0.5);
        g.getHypeClaims().add(c);
        RandomSource root = RandomSource.seeded(g.getSeed());
        LocalDate day = g.getGameDate().toLocalDate();
        while (day.getDayOfWeek() != DayOfWeek.MONDAY) {
            day = day.plusDays(1);
        }
        for (int w = 0; w < 6; w++) {
            Hype.weekly(g, day.plusWeeks(w).atStartOfDay(), root);
        }

        String saved = SaveCodec.encode(g, "RG-8", AT);
        assertTrue(saved.contains("\"hypeClaims\""));
        LoadResult again = SaveCodec.decode(saved);
        assertTrue(again.isLoaded(), again.toString());
        SaveGame back = again.getGame();
        assertFalse(back.getHypeClaims().isEmpty());
        assertEquals(g.getHypeClaims(), back.getHypeClaims());
        assertEquals(saved, SaveCodec.encode(back, "RG-8", AT), "save, load, save is the same text");
    }

    @Test
    void hypeEffectsSurviveSaveAndLoad() throws IOException {
        String text;
        try (InputStream in = new GZIPInputStream(
                HypeSaveTests.class.getClassLoader().getResourceAsStream(OLD_SAVE))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        SaveGame g = SaveCodec.decode(text).getGame();
        Player man = g.getAllClubs().get(0).getPlayers().get(0);
        assertNull(man.getHypeAsk(), "an older save carries no hype lift (RG-10, no bump)");
        HypeClaim c = new HypeClaim();
        c.setSubject(man.getId());
        c.setKind(HypeClaim.NEXT);
        c.setBy("paper:england");
        c.setByKind(HypeClaim.BY_PRESS);
        c.setSize(0.8);
        c.setLo(0.7);
        c.setHi(0.9);
        c.setConfidence(0.6);
        c.setSettled(true);
        c.setLivedUp(true);
        c.setFameLift(5);
        c.setFameKept(true);
        g.getHypeClaims().add(c);
        man.setHypeAsk(0.12);
        String saved = SaveCodec.encode(g, "RG-10", AT);
        SaveGame back = SaveCodec.decode(saved).getGame();
        HypeClaim b = back.getHypeClaims().get(back.getHypeClaims().size() - 1);
        assertEquals(5, b.getFameLift());
        assertEquals(Boolean.TRUE, b.getFameKept());
        assertEquals(0.12, back.getAllClubs().get(0).getPlayers().get(0).getHypeAsk());
        assertEquals(saved, SaveCodec.encode(back, "RG-10", AT), "save, load, save is the same text");
    }
}
