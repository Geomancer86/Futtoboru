package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-SCO65-B (SCO65-01): a club in a cup's sections reads "Section N", never "Round ?". */
class FixSco65BCupLineTests extends BaseTest {

    @Test
    void aSectionClubReadsItsSection() {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDateTime.of(1965, 8, 20, 9, 0));
        Club own = new Club();
        own.setId(1L);
        Competition cup = new Competition();
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(7L);
        edition.setStartDate(LocalDateTime.of(1965, 7, 26, 0, 0));
        edition.setEndDate(LocalDateTime.of(1965, 10, 23, 0, 0));
        edition.setSections(new ArrayList<>(List.of(new CupSection(3, List.of(1L, 2L), 2, 1))));
        cup.setEditions(new ArrayList<>(List.of(edition)));
        Match m = new Match();
        m.setMatchType(Match.CUP_MATCH);
        m.setCompetitionEditionId(7L);
        m.setBracketPath("G3M1");
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(LocalDateTime.of(1965, 8, 21, 15, 0));
        own.getScheduledMatches().add(m);
        String line = CompetitionStand.cupLine(game, cup, own, DateTimeFormatter.ISO_LOCAL_DATE, null);
        assertTrue(line.contains("Section 3"), line);
        assertFalse(line.contains("?"), line);
    }
}
