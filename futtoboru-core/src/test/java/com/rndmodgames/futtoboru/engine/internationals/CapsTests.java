package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.CapRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** NAT-09: caps and international goals go to the XI and the scorers, survive a save, and read in words. */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class CapsTests extends BaseTest {

    private static SaveGame game;

    @BeforeAll
    static void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static List<Player> men() {
        Club c = game.getCurrentClub();
        return c.getPlayers().subList(0, 11);
    }

    @Test
    void anInternationalGivesTheXiACapAndTheScorersAGoal() {
        List<Player> xi = men();
        Player scorer = xi.get(0);
        Player quiet = xi.get(1);
        int before = quiet.getPerson().getReputation();
        Long id = scorer.getPerson().getId();
        Caps.award(xi, List.of(id, id), "scotland", "wales", "1965-02-06");
        Caps.award(xi, List.of(), "scotland", "england", "1965-04-10");

        CapRecord r = scorer.getCapRecords().get(0);
        assertEquals(2, r.getCaps());
        assertEquals(2, r.getGoals());
        assertEquals("1965-02-06", r.getFirstDate());
        assertEquals("wales", r.getFirstOpponent());
        assertEquals("1965-04-10", r.getLastDate());
        assertEquals("england", r.getLastOpponent());
        assertEquals(0, quiet.getCapRecords().get(0).getGoals());
        assertEquals(before + 2 * Caps.FAME_PER_CAP, quiet.getPerson().getReputation());
    }

    @Test
    void aManNeverCappedHasNoLine() {
        Player man = game.getCurrentClub().getPlayers().get(12);
        assertTrue(man.getCapRecords().isEmpty());
        assertTrue(Caps.lines(man).isEmpty());
    }

    @Test
    void theRecordSurvivesASaveAndTheLineSaysCapsGoalsAndFirst() {
        Player man = game.getCurrentClub().getPlayers().get(13);
        Caps.award(List.of(man), List.of(man.getPerson().getId()), "scotland", "wales", "1965-02-06");
        Caps.award(List.of(man), List.of(), "scotland", "wales", "1965-03-06");
        Long personId = man.getPerson().getId();

        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "NAT-09", LocalDateTime.of(2026, 12, 9, 12, 0)));
        assertTrue(loaded.isLoaded(), loaded.toString());
        Player again = null;
        for (Club c : loaded.getGame().getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                    again = p;
                }
            }
        }
        assertFalse(again == null);
        CapRecord r = again.getCapRecords().get(0);
        assertEquals(2, r.getCaps());
        assertEquals(1, r.getGoals());
        assertEquals("1965-02-06", r.getFirstDate());
        assertEquals("1965-03-06", r.getLastDate());

        String line = Caps.lines(again).get(0);
        assertTrue(line.startsWith("2 caps, 1 goal for "), line);
        assertTrue(line.contains("(first 1965 v "), line);
        assertFalse(line.contains("nat09_"), line);
    }
}
