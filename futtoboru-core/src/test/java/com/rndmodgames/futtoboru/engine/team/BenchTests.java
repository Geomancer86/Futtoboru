package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;

/**
 * SUB-01: the bench of a match sheet on made-up squads: sized by the caller (the era), never a man of the eleven or an
 * unfit one, only a keeper when only the keeper may be replaced (SUB-02), copied with the sheet, empty in today's eras.
 */
class BenchTests {

    /** The 16-man squad of {@link TeamSheetTests#squad}: ids 100..110 the eleven, 111 keeper, 112-115 reserves. */
    private static TeamSheet eleven(Club club) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            sheet.setPlayerId(i, 100L + i);
        }
        return sheet;
    }

    @Test
    void noNamedSubstitutesMeansAnEmptyBench() {
        Club club = TeamSheetTests.squad(1);
        TeamSheet sheet = eleven(club);
        sheet.setBench(List.of(112L));
        Bench.name(sheet, club, 0, SubstituteReason.NONE);
        assertTrue(sheet.getBench().isEmpty());
        assertEquals(0, sheet.benchCount());
    }

    @Test
    void theBenchTakesFitReservesUpToTheEraSize() {
        Club club = TeamSheetTests.squad(1);
        club.getPlayers().get(11).setSuspendedUntil(LocalDateTime.of(1966, 1, 1, 0, 0)); // the reserve keeper is out
        TeamSheet sheet = eleven(club);
        Bench.name(sheet, club, 2, SubstituteReason.INJURY);
        assertEquals(List.of(112L, 113L), sheet.getBench(), "fit reserves in squad order, nobody of the eleven");
        Bench.name(sheet, club, 1, SubstituteReason.INJURY);
        assertEquals(List.of(112L), sheet.getBench(), "a smaller era size trims the bench");
    }

    @Test
    void onlyTheKeeperMayBeReplacedSoOnlyAKeeperIsNamed() {
        Club club = TeamSheetTests.squad(1);
        TeamSheet sheet = eleven(club);
        sheet.setBench(List.of(114L));
        Bench.name(sheet, club, 2, SubstituteReason.GOALKEEPER_INJURY);
        assertEquals(List.of(111L), sheet.getBench(), "SUB-02: keepers only; the outfield man named leaves the bench");
        Bench.name(sheet, club, 1, SubstituteReason.ANY);
        assertEquals(List.of(111L), sheet.getBench(), "the keeper named may stay under any rule");
    }

    @Test
    void theBenchNeverHoldsAManOfTheElevenAndCopiesWithTheSheet() {
        Club club = TeamSheetTests.squad(1);
        TeamSheet sheet = eleven(club);
        sheet.setBench(Arrays.asList(105L, null, 112L, 112L, 113L));
        assertEquals(List.of(112L, 113L), sheet.getBench(), "no man of the eleven, no null, no repeat");
        TeamSheet frozen = sheet.copy();
        sheet.setPlayerId(5, 112L); // the bench man goes into the eleven of the standing sheet
        assertFalse(sheet.isOnBench(112L));
        assertEquals(List.of(113L), sheet.getBench());
        assertEquals(List.of(112L, 113L), frozen.getBench(), "the frozen copy keeps its bench");
        sheet.getBench().clear();
        assertEquals(1, sheet.benchCount(), "getBench is a copy");
    }

    @Test
    void aMatchStartsWithNoSubstitutions() {
        Match m = new Match();
        assertTrue(m.getSubstitutions().isEmpty());
    }
}
