package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.cup.ContinentalBackground;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-NAC67-F (D85, D31): NAC67-13 the Reclasificatorio's founding letter names who plays it, why and when; NAC67-14
 * the Competitions row of a league playing the Nacional counts the Nacional's own clubs; NAC67-16 AI friendlies are
 * friendly matches of no competition; NAC67-17 a continental tie with no club of the world is a background result with
 * no event log, which the stats readers take as an instant result.
 */
class FixNac67FTests {

    private static Club club(long id, String name) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private static void own(SaveGame game, Club c) {
        com.rndmodgames.futtoboru.data.Person p = new com.rndmodgames.futtoboru.data.Person();
        p.setCurrentClubId(c.getId());
        game.setOwner(p);
    }

    @Test
    void theFoundingLetterNamesTheClubsTheirPlacesAndTheDates() {
        SaveGame game = new SaveGame();
        List<Club> all = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= 6; i++) {
            all.add(club(i, "Club" + i));
            ids.add(i);
        }
        game.setAllClubs(all);
        own(game, all.get(0));
        League upper = new League();
        upper.setName("Primera");
        League lower = new League();
        lower.setName("Primera B");
        CompetitionEdition ed = new CompetitionEdition();
        ed.setName("Reclasificatorio 1967");
        PyramidSeason.Mechanism m = new PyramidSeason.Mechanism("reclassification", 6, null, null, null, null,
                2, null, null, List.of(9, 10, 11), null, null, null, null, null, null, null, null,
                List.of(1, 2, 3, 4), null, null, null, null, "argentine-reclasificatorio");
        ReclassificationStage.Levels lv = new ReclassificationStage.Levels(upper, lower, null, null);
        String text = ReclassificationStage.foundingText(game, ed, lv, m, ids, LocalDate.of(1967, 8, 20),
                LocalDate.of(1967, 11, 26));
        for (String s : List.of("Club1", "Club6", "Primera B", "9, 10, 11", "1, 2, 3, 4", "1967-08-20", "1967-11-26",
                "play in it")) {
            assertTrue(text.contains(s), "the letter names " + s + ": " + text);
        }
        Club outsiders = club(99, "Outsiders");
        all.add(outsiders);
        own(game, outsiders);
        assertTrue(ReclassificationStage.foundingText(game, ed, lv, m, ids, LocalDate.of(1967, 8, 20),
                LocalDate.of(1967, 11, 26)).contains("do not play in it"), "a club outside it is told so");
    }

    @Test
    void aLeagueNotPlayingTheNacionalCountsItsOwnClubs() {
        SaveGame game = new SaveGame();
        League l = new League();
        l.setLeagueClubs(new ArrayList<>(List.of(club(1, "A"), club(2, "B"), club(3, "C"))));
        assertEquals(3, SplitYear.playingSize(game, l, LocalDate.of(1967, 9, 1)), "no data id: the division's");
        assertEquals(0, SplitYear.playingSize(game, null, LocalDate.of(1967, 9, 1)));
    }

    @Test
    void anAiFriendlyIsAFriendlyMatchOfNoCompetition() {
        SaveGame game = new SaveGame();
        List<Club> clubs = new ArrayList<>();
        for (long i = 1; i <= 8; i++) {
            Club c = club(i, "Regional" + i);
            Stadium s = new Stadium();
            s.setCapacity(5000);
            c.setStadium(s);
            List<Player> men = new ArrayList<>();
            for (int p = 0; p < 12; p++) {
                men.add(new Player());
            }
            c.setPlayers(men);
            c.setScheduledMatches(new ArrayList<>());
            c.setPlayedMatches(new ArrayList<>());
            clubs.add(c);
        }
        game.setAllClubs(clubs);
        game.setGameDate(LocalDateTime.of(1967, 1, 2, 9, 0));
        List<Match> fixed = FriendlyArranger.arrangePractice(game, RandomSource.seeded(7), LocalDate.of(1967, 1, 2),
                LocalDateTime.of(1967, 3, 5, 15, 30));
        assertFalse(fixed.isEmpty(), "the friendly system fixes the clubs' practice matches");
        for (Match m : fixed) {
            assertEquals(Match.FRIENDLY_MATCH, m.getMatchType());
            assertNull(m.getCompetitionId(), "no competition");
            assertNull(m.getCompetitionEditionId());
        }
    }

    @Test
    void aTieWithNoClubOfTheWorldIsBackgroundAndItsStatsReadCleanly() {
        SaveGame game = new SaveGame();
        Club a = club(1, "Foreign A");
        Club b = club(2, "Foreign B");
        Club own = club(3, "Own");
        game.setAllClubs(new ArrayList<>(List.of(a, b, own)));
        own(game, own);
        Match foreign = new Match();
        foreign.setHomeClubId(1L);
        foreign.setAwayClubId(2L);
        foreign.setHomeGoals(2);
        foreign.setAwayGoals(1);
        foreign.setIsPlayed(true);
        assertTrue(ContinentalBackground.background(game, foreign), "neither club is held: settled in the background");
        assertNull(MatchEvents.of(foreign), "no event log");
        MatchStats s = MatchStats.of(foreign);
        assertEquals(2, s.value(MatchStats.Row.GOALS, true));
        Match mine = new Match();
        mine.setHomeClubId(1L);
        mine.setAwayClubId(3L);
        assertFalse(ContinentalBackground.background(game, mine), "the player's club plays on the career's engine");
    }
}
