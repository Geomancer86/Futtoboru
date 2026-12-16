package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.RetainedWatch;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** RET-02g and saves: the committee's retained-list regrets and watches are optional fields (saveVersion 3). */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class RetainedMemorySaveTests {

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
    void theRegretsAndWatchesSurviveSaveAndLoadAndAnOldSaveHasNone() throws IOException {
        SaveGame game;
        try (InputStream in = RetainedMemorySaveTests.class.getClassLoader()
                .getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            game = load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        Club club = game.getCurrentClub();
        ClubCommittee c = club.getCommittee() != null ? club.getCommittee()
                : CommitteeManager.ensure(game, club, com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(1L));
        assertTrue(c.getRetainedRegrets().isEmpty(), "an older save has none");
        c.addRetainedRegret(new CommitteeMover(LocalDateTime.of(1889, 5, 1, 0, 0),
                CommitteeMover.RETAINED_KEPT_DECLINED, 2, "John Holmes", null));
        c.getRetainedWatch().add(new RetainedWatch(77L, "John Ross", LocalDateTime.of(1890, 4, 16, 0, 0)));

        SaveGame again = load(SaveCodec.encode(game, "RET-02g", LocalDateTime.of(2026, 12, 2, 12, 0)));
        ClubCommittee back = again.getCurrentClub().getCommittee();
        assertEquals(1, back.getRetainedRegrets().size());
        assertEquals("John Holmes", back.getRetainedRegrets().get(0).getSubject());
        assertEquals(CommitteeMover.RETAINED_KEPT_DECLINED, back.getRetainedRegrets().get(0).getCause());
        assertEquals(1, back.getRetainedWatch().size());
        assertEquals(77L, back.getRetainedWatch().get(0).getPlayerId());
        assertEquals(LocalDateTime.of(1890, 4, 16, 0, 0), back.getRetainedWatch().get(0).getUntil());
    }
}
