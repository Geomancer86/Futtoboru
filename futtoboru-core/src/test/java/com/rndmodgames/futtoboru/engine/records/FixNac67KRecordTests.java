package com.rndmodgames.futtoboru.engine.records;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/** NAC67-31: the record-gate letter compares like with like (same competition). */
class FixNac67KRecordTests {

    private static boolean gateLetter(Long recordIn, Long playedIn) {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDateTime.of(1967, 9, 1, 12, 0));
        Club club = new Club("A");
        ClubRecords r = new ClubRecords();
        r.setMatches(RecordBook.SETTLED + 1);
        r.setRecordGate(3000);
        r.setRecordGateCompetitionId(recordIn);
        club.setRecords(r);
        Match m = new Match();
        m.setHomeGoals(0);
        m.setAwayGoals(0);
        m.setAttendance(3909);
        m.setCompetitionId(playedIn);
        m.setMatchDateTime(game.getGameDate());
        boolean fired = RecordBook.count(club, new Club("B"), m, true, game).stream()
                .anyMatch(f -> "record_fell_gate".equals(f.key));
        assertEquals(3909, r.getRecordGate().intValue()); // the figure moves either way
        return fired;
    }

    @Test
    void aGateInAnotherCompetitionMovesTheRecordButSendsNoLetter() {
        assertTrue(!gateLetter(1L, 2L));
        assertTrue(gateLetter(2L, 2L));
        assertTrue(gateLetter(null, 2L)); // an older save compares with any
    }
}
