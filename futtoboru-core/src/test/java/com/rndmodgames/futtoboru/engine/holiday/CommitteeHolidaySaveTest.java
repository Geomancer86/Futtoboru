package com.rndmodgames.futtoboru.engine.holiday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * S2-HOLIDAY (D46 headless): the v0.6.1 autumn 1888 save handed to the committee until the 1889-90 League opening:
 * the holiday reaches it through one season rollover, Preston have a valid sheet for the day, and the "While you were
 * away" letter is in the inbox.
 */
@Tag("slow") // most of a season of days
class CommitteeHolidaySaveTest extends BaseTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theCommitteeRunsPrestonToTheNextLeagueOpening() throws IOException {
        SaveGame game = load();
        NewGameFixture.bind(application, game);
        Club preston = game.getCurrentClub();
        assertNotNull(preston);
        assertTrue(preston.getName().contains("Preston"), preston.getName());
        LocalDate start = game.getGameDate().toLocalDate();

        CommitteeHoliday holiday = application.getGameEngine().startHoliday(CommitteeHoliday.Until.LEAGUE_OPENING, null);
        LocalDate target = holiday.until();
        assertEquals(1889, target.getYear(), "the 1889-90 opening: " + target);
        assertTrue(target.isAfter(start));

        assertEquals(CommitteeHoliday.End.REACHED, holiday.run(), "stopped at " + game.getGameDate());
        LocalDate now = game.getGameDate().toLocalDate();
        assertFalse(now.isAfter(target), "not past the opening: " + now);
        assertTrue(now.isAfter(LocalDate.of(1889, 8, 31)), "in the new season: " + now);
        assertEquals(1, holiday.rolloversPassed(), "one season rollover");

        Club club = game.getCurrentClub();
        assertEquals(preston.getId(), club.getId(), "still Preston's secretary");
        TeamSheet sheet = TeamSheets.standing(club);
        TeamSheets.Check check = TeamSheets.check(sheet, club);
        assertFalse(check.hasEmptyPlaces(), "eleven on the sheet");
        assertFalse(check.noCaptain(), "a captain named");
        for (Long id : sheet.selectedIds()) {
            Player p = TeamSheets.squadById(club).get(id);
            assertNotNull(p, "a man of the club: " + id);
            assertTrue(TeamSheets.isAvailable(p), "fit: " + id);
        }

        Message letter = holiday.letter();
        assertNotNull(letter);
        assertTrue(game.getAllMessages().contains(letter), "the summary letter is in the inbox");
        assertEquals(HolidaySummary.MSG_HOLIDAY, letter.getMessageType());
        assertFalse(Boolean.TRUE.equals(letter.getIsRead()));
        String text = letter.getPlainTextMessage();
        assertTrue(text.contains("Preston"), "the results are told: " + text);
        assertFalse(text.contains("first ") && text.contains("jump ended"), "a normal holiday names no milestone: " + text);
        assertFalse(text.contains("was founded on"), "a normal holiday names no milestone: " + text);
        assertFalse(text.contains("holiday_"), "every key is in the bundle: " + text);
        // the season closed while he was away: the final table, all 22 games (the live counters reset that day)
        assertTrue(text.contains("from 22 games"), "the final table of 1888-89: " + text);

        // a second, short holiday leaves its own letter (MessageManager drops a same type + title letter)
        CommitteeHoliday again = application.getGameEngine().startHoliday(CommitteeHoliday.Until.DATE, now.plusDays(2));
        again.run();
        Message second = again.letter();
        assertNotNull(second);
        assertTrue(game.getAllMessages().contains(second), "the second letter is in the inbox too");
        assertTrue(game.getAllMessages().contains(letter), "and the first stays");
    }

    private static SaveGame load() throws IOException {
        String text;
        try (InputStream raw = CommitteeHolidaySaveTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }
}
