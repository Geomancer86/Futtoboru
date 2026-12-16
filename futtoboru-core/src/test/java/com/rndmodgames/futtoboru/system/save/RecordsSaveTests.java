package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** AN-02 and saves: the record book and the career are optional fields (saveVersion 3); an older save has none. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class RecordsSaveTests {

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
    void recordsAndCareerSurviveSaveAndLoadAndAnOldSaveHasNone() throws Exception {
        SaveGame game;
        try (InputStream in = RecordsSaveTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            game = load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        for (Club c : game.getAllClubs()) {
            assertNull(c.getRecords(), "a save made before AN-02 has none");
        }
        assertNull(game.getCareerRecord());
        Club club = game.getCurrentClub();
        ClubRecords r = new ClubRecords();
        r.setMatches(12);
        r.setBiggestWinFor(6);
        r.setBiggestWinAgainst(0);
        r.setBiggestWinOpponentId(club.getId());
        r.setBiggestWinDate(LocalDateTime.of(1888, 10, 6, 15, 0));
        r.setRecordGate(4200);
        r.setSeasonYear(1888);
        r.setSeasonGoals(20);
        r.setBestSeasonGoals(20);
        r.setBestSeasonYear(1888);
        r.setUnbeatenNow(3);
        r.setUnbeatenBest(7);
        club.setRecords(r);
        game.careerRecord().setSeasons(2);
        game.careerRecord().setCups(1);
        game.careerRecord().setMenSigned(9);
        game.careerRecord().getDismissedBy().add(club.getId());

        SaveGame again = load(SaveCodec.encode(game, "AN-02", LocalDateTime.of(2026, 12, 2, 12, 0)));
        ClubRecords back = again.getCurrentClub().getRecords();
        assertNotNull(back);
        assertEquals(12, back.getMatches());
        assertEquals(6, back.getBiggestWinFor());
        assertEquals(LocalDateTime.of(1888, 10, 6, 15, 0), back.getBiggestWinDate());
        assertEquals(4200, back.getRecordGate());
        assertEquals(20, back.getBestSeasonGoals());
        assertEquals(7, back.getUnbeatenBest());
        assertEquals(3, back.getUnbeatenNow());
        assertEquals(2, again.getCareerRecord().getSeasons());
        assertEquals(1, again.getCareerRecord().getCups());
        assertEquals(9, again.getCareerRecord().getMenSigned());
        assertEquals(1, again.getCareerRecord().getDismissedBy().size());
    }
}
