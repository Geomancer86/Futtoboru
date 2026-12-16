package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-RED3 (D46): the load path of FIX-RED2. A save with a club that has no committee (an older save) gets, through
 * {@code Futtoboru.startLoadedGame}, the committee its first day made (same seeded members), and its wage vote counts
 * every member.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class LoadedCommitteeTests extends BaseTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aLoadedSaveWithoutACommitteeGetsTheFirstDaysOneAndItsVotesCountTheMembers() throws IOException {
        String text;
        try (InputStream raw = LoadedCommitteeTests.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame game = result.getGame();

        Club mine = game.getCurrentClub();
        Club ai = game.getAllClubs().stream().filter(c -> c != null && c != mine).findFirst().orElseThrow();
        ClubCommittee original = ai.getCommittee();
        assertNotNull(original, "the autumn save has the committees its first day made");
        ai.setCommittee(null); // an older save: no committee at this club
        mine.setCommittee(null); // nor at the player's
        Club emptied = game.getAllClubs().stream().filter(c -> c != null && c != mine && c != ai).findFirst()
                .orElseThrow();
        ClubCommittee kept = emptied.getCommittee();
        int confidence = kept.getConfidence();
        kept.getMembers().clear(); // a committee with nobody on it

        application.startLoadedGame(game);

        for (Club club : game.getAllClubs()) {
            assertNotNull(club.getCommittee(), "a committee at " + club.getName() + " after the load");
        }
        ClubCommittee remade = ai.getCommittee();
        assertEquals(original.getMembers().size(), remade.getMembers().size(), "the first day's members");
        for (int i = 0; i < original.getMembers().size(); i++) {
            assertEquals(original.getMembers().get(i).getFullName(), remade.getMembers().get(i).getFullName());
            assertEquals(original.getMembers().get(i).getGenerosity(), remade.getMembers().get(i).getGenerosity());
        }

        // FIX-RED3: the empty committee is seated again (the same object, its confidence kept)
        assertTrue(kept == emptied.getCommittee(), "the same committee, seated again");
        assertEquals(confidence, kept.getConfidence());

        for (Club club : new Club[] { ai, mine, emptied }) {
            int members = club.getCommittee().getMembers().size();
            assertTrue(members >= 4, club.getName() + ": " + members + " members");
            BigDecimal threeBands = Committee.bandWeekly(club).multiply(BigDecimal.valueOf(3));
            Committee.WageDecision vote = Committee.approveWage(game, club, threeBands);
            assertTrue(vote.voted(), club.getName() + ": " + vote);
            assertEquals(members, vote.yes() + vote.no(), club.getName() + ": every member votes, " + vote);
        }
    }
}
