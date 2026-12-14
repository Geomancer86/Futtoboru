package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks;
import com.rndmodgames.futtoboru.engine.tactics.ClubIdentities;

/**
 * TAC66-17: an AI club on the modern sheet writes a captain's book from its trait (chasing from 60' behind, holding
 * from 70' ahead, as STEP triggers); the instant result reads it at the interval; before the modern sheet nothing.
 */
class AiCaptainsBookTests {

    private static final LocalDateTime D1966 = LocalDateTime.of(1966, 3, 10, 15, 0);
    private static final LocalDateTime D1890 = LocalDateTime.of(1890, 10, 4, 15, 0);
    private static final Set<String> CHASING = Set.of("closing:pressHigh", "tempo:quick", "transition:buildUp");
    private static final Set<String> HOLDING = Set.of("leadPlay:keepBall", "backs:stayHome");
    private static final Set<String> SHORT_HANDED = Set.of("backs:stayHome", "transition:counter", "tempo:patient");

    private static TeamSheet sheetOf(Club club, LocalDateTime day) {
        AiTactics.ensure(club, day, ClubIdentities.loadDefault());
        AiTactics.Choice c = AiTactics.choose(null, club, null, day, TeamSheets.available(club), null, null);
        assertNotNull(c);
        return c.sheet();
    }

    private static Club club(long id, String trait) {
        Club club = new Club("Club " + id);
        club.setId(id);
        club.setDataId("unknown-" + id);
        Country c = new Country();
        c.setDataId("england");
        club.setCountry(c);
        BoardBook board = new BoardBook();
        board.setManagerTrait(trait);
        club.setBoard(board);
        Position[] squad = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.CENTRE_HALF,
                Position.CENTRE_HALF, Position.WING_HALF, Position.WING_HALF, Position.WING_HALF,
                Position.RIGHT_WING, Position.LEFT_WING, Position.STRIKER, Position.STRIKER, Position.GOALKEEPER,
                Position.FULL_BACK, Position.CENTRE_HALF, Position.WING_HALF };
        for (Position p : squad) {
            club.getPlayers().add(TeamSheetTests.player(id * 100 + club.getPlayers().size(), p, 12f));
        }
        return club;
    }

    @Test
    void aModernAiBookChasesFromTheHourBehindAndHoldsFromSeventyAhead() {
        long id = 1;
        for (String trait : List.of("attacking", "cautious", "youth-minded", "wheeler-dealer")) {
            TeamSheet sheet = sheetOf(club(id++, trait), D1966);
            List<BookTrigger> triggers = sheet.getCaptainsBook().getTriggers();
            assertFalse(triggers.isEmpty(), trait);
            for (BookTrigger t : triggers) {
                assertEquals(BookTrigger.Then.STEP, t.getThen());
                String ref = t.getSetting() + ":" + t.getStep();
                if (t.getWhen() == BookTrigger.When.BEHIND_AFTER) {
                    assertEquals(60, t.getMinute());
                    assertTrue(CHASING.contains(ref), ref);
                } else if (t.getWhen() == BookTrigger.When.MAN_HURT) {
                    assertTrue(SHORT_HANDED.contains(ref), ref); // TAC66AI-09: a man down, no substitute left
                } else {
                    assertEquals(BookTrigger.When.AHEAD_AFTER, t.getWhen());
                    assertEquals(70, t.getMinute());
                    assertTrue(HOLDING.contains(ref), ref);
                }
            }
        }
    }

    @Test
    void theInstantResultPlaysTheChasingStepsOneDownAndTheHoldingStepsAhead() {
        Club club = club(7, "attacking");
        TeamSheet sheet = sheetOf(club, D1966);
        Player captain = TeamSheets.squadById(club).values().iterator().next();
        int down = 0, up = 0;
        for (int seed = 0; seed < 60; seed++) {
            CaptainsBooks.AtInterval behind = CaptainsBooks.atInterval(sheet, club,
                    new CaptainsBooks.Situation(0, 1, false, false, false, false), captain,
                    RandomSource.seeded(seed).fork("book"));
            if (behind.tactic() != null) {
                down++;
                assertNull(behind.word());
                assertTrue(behind.tactic().getSettings().entrySet().stream()
                        .anyMatch(e -> CHASING.contains(e.getKey() + ":" + e.getValue())), "chasing steps");
            }
            CaptainsBooks.AtInterval ahead = CaptainsBooks.atInterval(sheet, club,
                    new CaptainsBooks.Situation(1, 0, false, false, false, false), captain,
                    RandomSource.seeded(seed).fork("book"));
            if (ahead.tactic() != null) {
                up++;
                assertTrue(ahead.tactic().getSettings().entrySet().stream()
                        .anyMatch(e -> HOLDING.contains(e.getKey() + ":" + e.getValue())), "holding steps");
            }
        }
        assertTrue(down > 0 && up > 0, down + " / " + up);
    }

    @Test
    void anOldSheetGetsNoBook() {
        TeamSheet old = sheetOf(club(9, "attacking"), D1890);
        assertFalse(old.hasCaptainsBook());
        assertTrue(old.getCaptainsBook().isEmpty());
    }
}
