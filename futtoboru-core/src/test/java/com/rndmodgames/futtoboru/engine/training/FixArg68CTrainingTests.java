package com.rndmodgames.futtoboru.engine.training;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;

/** FIX-ARG68-C ARG68-18: the pre-season plan is not the trainer's choice in the middle of a club's season. */
class FixArg68CTrainingTests {

    @Test
    void arg6818AClubPlayingLeagueMatchesInJulyIsInSeason() {
        Club club = new Club();
        club.setPlayedMatches(new ArrayList<>());
        LocalDate july = LocalDate.of(1967, 7, 17);
        assertFalse(Training.inSeason(club, july), "no match played: pre-season may be chosen");
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1967, 7, 9, 15, 30));
        club.getPlayedMatches().add(m);
        assertTrue(Training.inSeason(club, july), "a league match eight days ago: mid-season");
        assertFalse(Training.inSeason(club, july.plusDays(30)), "a month later with none: not in season");
    }
}
