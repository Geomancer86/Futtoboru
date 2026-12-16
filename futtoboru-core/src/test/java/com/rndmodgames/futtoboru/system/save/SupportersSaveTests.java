package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FAN-01 and saves: the supporters' mood is an optional field (saveVersion 3); an older save has none. */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class SupportersSaveTests {

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    private static SaveGame load(String text) {
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }

    @Test
    void theMoodSurvivesSaveAndLoadAndAnOldSaveHasNone() throws IOException {
        SaveGame game;
        try (InputStream in = SupportersSaveTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            game = load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        for (Club c : game.getAllClubs()) {
            assertNull(c.getSupporters(), "a save made before FAN-01 has none");
        }
        Club club = game.getCurrentClub();
        SupportersMood s = Supporters.of(club);
        s.setMood(77);
        s.addCauses(java.util.List.of(new CommitteeMover(LocalDateTime.of(1888, 11, 10, 12, 0), Supporters.WIN, true, 4, 9L)));

        SaveGame again = load(SaveCodec.encode(game, "FAN-01", LocalDateTime.of(2026, 12, 1, 12, 0)));
        SupportersMood back = again.getCurrentClub().getSupporters();
        assertNotNull(back);
        assertEquals(77, back.getMood());
        assertEquals(1, back.getCauses().size());
        assertEquals(Supporters.WIN, back.getCauses().get(0).getCause());
        assertEquals(4, back.getCauses().get(0).getWeight());
    }
}
