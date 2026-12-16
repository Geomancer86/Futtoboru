package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.DuesEntry;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ECO-15: a club's membership books are an optional save field: an old save has none, a new one keeps them. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class MembershipSaveTests {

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
    void membershipSurvivesSaveAndLoad() throws IOException {
        SaveGame game;
        try (InputStream in = MembershipSaveTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in, SaveGameTests.FIXTURE);
            game = load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        Club club = game.getCurrentClub();
        assertNull(club.getMembership(), "an old save has no membership books");
        ClubMembership m = new ClubMembership();
        m.setSocios(321);
        m.setSociosBefore(300);
        m.setLastMonth(1894 * 12 + 10);
        m.addDues(new DuesEntry(LocalDateTime.of(1894, 10, 1, 0, 0), new BigDecimal("367.52"), 321));
        m.setElection(42.5, "eco15_why_results");
        m.setDirectorsLoans(new BigDecimal("12.50"));
        club.setMembership(m);

        SaveGame again = load(SaveCodec.encode(game, "ECO-15", LocalDateTime.of(2026, 12, 6, 12, 0)));
        ClubMembership back = again.getCurrentClub().getMembership();
        assertNotNull(back);
        assertEquals(321, back.getSocios());
        assertEquals(300, back.getSociosBefore());
        assertEquals(1, back.getDues().size());
        assertEquals(0, new BigDecimal("367.52").compareTo(back.getDues().get(0).getAmount()));
        assertEquals(LocalDateTime.of(1894, 10, 1, 0, 0), back.getDues().get(0).getDay());
        assertEquals(42.5, back.getElectionRisk(), 1e-9);
        assertEquals("eco15_why_results", back.getElectionWhy());
        assertEquals(0, new BigDecimal("12.50").compareTo(back.getDirectorsLoans()));
    }
}
