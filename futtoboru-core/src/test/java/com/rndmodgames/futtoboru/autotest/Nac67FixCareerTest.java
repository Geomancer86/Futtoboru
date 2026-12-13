package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SplitYear;

/**
 * FIX-NAC67-A (D31, D85, D80): Racing 1967 played day by day on the instant result, seed 1965, through the Metropolitano
 * and the Nacional into January 1968.
 * <ul>
 * <li>NAC67-02: no league champion, completion letter or prize before the Metropolitano's final (6 August 1967, later
 * when a zone match is postponed); the final's winner is the champion and takes the prize.</li>
 * <li>NAC67-01: no re-election vote in a pyramid that moves its clubs by the tables (the AFA's data): the Primera of
 * 1968 is 22 clubs, 20 of 1967's and Primera B's two promoted, and no club of C or D.</li>
 * </ul>
 * Days are pressed as the Continue button does; the run takes about ten minutes (long tier).
 */
@Tag("long")
class Nac67FixCareerTest {

    /** the final is 6 August 1967 unless a postponed zone match moves the knock-out on (Postponements) */
    private static final LocalDate LAST = LocalDate.of(1967, 8, 31);

    @Test
    void racing1967ChampionAfterTheFinalAndNoVote() {
        Career1965 run = Career1965.start("1967", "argentina", "racing-club-avellaneda", List.of("argentina"), false);
        try {
            League primera = Leagues.byDataId(run.game, "argentine-primera-division");
            League b = Leagues.byDataId(run.game, "argentine-primera-b");
            assertNotNull(primera);
            Set<Long> primera67 = ids(primera.getLeagueClubs());
            Set<Long> b67 = ids(b.getLeagueClubs());
            CompetitionEdition metro = primera.getEditions().get(primera.getEditions().size() - 1);

            List<Club> clubs = new ArrayList<>(primera.getLeagueClubs());
            BigDecimal[] before = new BigDecimal[clubs.size()];
            while (metro.getChampionsId() == null && run.game.getGameDate().toLocalDate().isBefore(LAST)) {
                for (Message m : run.game.getAllMessages()) {
                    String t = m.getMessageType();
                    assertTrue(!"LEAGUE_CHAMPION".equals(t) && !SplitYear.MSG_SPLIT_CHAMPION.equals(t)
                            && !("LEAGUE_COMPLETE".equals(t) && m.getTitle() != null && m.getTitle().contains("Primera")),
                            run.game.getGameDate() + ": no champion before the final: " + t + " " + m.getTitle());
                }
                for (int i = 0; i < clubs.size(); i++) {
                    before[i] = clubs.get(i).getSeasonPrizeIncome();
                }
                playTo(run, run.game.getGameDate().toLocalDate());
            }
            Long champion = metro.getChampionsId();
            assertNotNull(champion, "the final names the champion by " + LAST);
            assertTrue(metro.getSections().size() == 2, "two zones");
            boolean finalPlayed = false;
            for (Club c : clubs) {
                for (com.rndmodgames.futtoboru.data.Match m : c.getPlayedMatches()) {
                    if ("MF".equals(m.getBracketPath()) && metro.getId().equals(m.getCompetitionEditionId())) {
                        finalPlayed = true;
                        Long won = m.getHomeGoals() > m.getAwayGoals() ? m.getHomeClubId()
                                : m.getAwayGoals() > m.getHomeGoals() ? m.getAwayClubId() : champion;
                        assertEquals(won, champion, "the champion is the final's winner");
                    }
                }
            }
            assertTrue(finalPlayed, "the champion comes after the final");
            boolean letter = run.game.getAllMessages().stream()
                    .anyMatch(m -> SplitYear.MSG_SPLIT_CHAMPION.equals(m.getMessageType()));
            assertTrue(letter, "the champion's letter after the final");
            for (int i = 0; i < clubs.size(); i++) {
                if (clubs.get(i).getId().equals(champion)) {
                    assertTrue(clubs.get(i).getSeasonPrizeIncome().compareTo(before[i]) > 0,
                            "the final's winner takes the prize");
                }
            }

            playTo(run, LocalDate.of(1968, 1, 10));
            for (Message m : run.game.getAllMessages()) {
                assertTrue(m.getMessageType() == null || !m.getMessageType().startsWith("REELECTION"),
                        "no re-election in the AFA: " + m.getTitle());
            }
            CompetitionEdition next = null;
            for (CompetitionEdition e : primera.getEditions()) {
                if (e.getStartDate() != null && e.getStartDate().getYear() == 1968) {
                    next = e;
                }
            }
            assertNotNull(next, "the Primera's 1968 season");
            List<Long> members = next.getParticipantClubsIds();
            assertEquals(22, members.size(), "Primera 1968 stays 22 (the AFA pyramid's data): " + members);
            int stayed = 0;
            int up = 0;
            for (Long id : members) {
                if (primera67.contains(id)) {
                    stayed++;
                } else if (b67.contains(id)) {
                    up++;
                }
            }
            assertEquals(20, stayed, "two of 1967's Primera go down");
            assertEquals(2, up, "Primera B's two come up, nobody from C or D");
        } finally {
            Career1965.finish();
            com.rndmodgames.futtoboru.engine.finances.CareerCurrency.useGame(null);
        }
    }

    private static Set<Long> ids(List<Club> clubs) {
        Set<Long> out = new HashSet<>();
        for (Club c : clubs) {
            out.add(c.getId());
        }
        return out;
    }

    /** presses Continue (mandatory letters read, the day's match played) until {@code last} is over */
    private static void playTo(Career1965 run, LocalDate last) {
        FuttoboruGameEngine engine = run.engine;
        while (!run.game.getGameDate().toLocalDate().isAfter(last)) {
            LocalDateTime before = run.game.getGameDate();
            for (int press = 0; press < 8 && !run.game.getGameDate().isAfter(before); press++) {
                for (Message m : run.game.getAllMessages()) {
                    if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                        m.setIsRead(true);
                        m.setIsMandatory(false);
                    }
                }
                if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    engine.playMatchAndContinue();
                } else {
                    engine.continueGame();
                }
            }
            assertTrue(run.game.getGameDate().isAfter(before), "the day moved: " + before);
        }
    }
}
