package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;

/**
 * FIX-CUPSHARE: a game played with the loaded data's competition objects, so the cup script's changes to the FA Cup
 * edition (dates, the FIX-CUPBOT entrants, exempt list and qualifying round) leaked into the loaded data, into later
 * tests (35 FA Cup entrants instead of 32) and into a second game on the same data. Each game now has its own copies.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CompetitionCopyTests extends BaseTest {

    @AfterAll
    static void reloadDatabase() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theCupScriptChangesTheGamesCopyAndNeverTheLoadedData() {
        SaveGame a = NewGameFixture.newGame(application);
        Competition dataCup = DatabaseLoader.getInstance().getCompetitionByDataId("fa-cup");
        assertNotNull(dataCup);
        CompetitionEdition data = playEdition(dataCup);
        List<Long> dataEntrants = new ArrayList<>(data.getParticipantClubsIds());
        LocalDateTime dataStart = data.getStartDate();
        assertEquals(32, dataEntrants.size());

        CompetitionEdition ofA = openCup(a, data.getId());
        assertNotSame(data, ofA, "the game's own edition");
        assertEquals(1, ofA.getQualifyingRounds(), "FIX-CUPBOT: League clubs left out qualify");
        assertTrue(ofA.getParticipantClubsIds().size() > 32);
        assertFalse(ofA.getExemptClubsIds().isEmpty());

        assertEquals(dataEntrants, data.getParticipantClubsIds(), "the loaded data keeps its 32");
        assertTrue(data.getExemptClubsIds().isEmpty(), "no exempt list in the data");
        assertEquals(0, data.getQualifyingRounds(), "no qualifying round in the data");
        assertEquals(dataStart, data.getStartDate());

        // a second game on the same loaded data gets its own qualifying round, not A's draw state
        SaveGame b = NewGameFixture.newGameOnLoadedData(application);
        CompetitionEdition ofB = openCup(b, data.getId());
        assertNotSame(ofA, ofB);
        assertNotSame(data, ofB);
        assertEquals(1, ofB.getQualifyingRounds());
        assertEquals(ofA.getParticipantClubsIds().size(), ofB.getParticipantClubsIds().size());
        assertEquals(dataEntrants, data.getParticipantClubsIds());
        assertNotSame(a.getMainAuthority(), b.getMainAuthority(), "leagues: each game its own authority");
        assertNotSame(DatabaseLoader.getInstance().getMainAuthority(), b.getMainAuthority());
    }

    /**
     * Runs the game's League and cup creation scripts on the cup's opening day (6 Oct 1888) and returns the game's
     * edition of the data's. The scripts are season objects every game on the same loaded data lists (the real New
     * Game rebuilds the data first, P2-10), so they are marked not run for the second game.
     */
    private static CompetitionEdition openCup(SaveGame game, Long editionId) {
        for (BasicScript s : game.getGameScripts()) {
            s.setIsExecuted(false);
        }
        game.setGameDate(SeasonCalendar.forSeason(1888).withCup("fa-cup").cupOpens().atTime(12, 0));
        application.getScriptsManager().checkGameScripts();
        for (Competition cup : game.getAllCups()) {
            for (CompetitionEdition e : cup.getEditions()) {
                if (editionId.equals(e.getId())) {
                    return e;
                }
            }
        }
        throw new AssertionError("no FA Cup edition in the game");
    }

    private static CompetitionEdition playEdition(Competition cup) {
        for (CompetitionEdition e : cup.getEditions()) {
            if (DatabaseLoader.getInstance().isPlayEdition(e)) {
                return e;
            }
        }
        throw new AssertionError("no play edition");
    }
}
