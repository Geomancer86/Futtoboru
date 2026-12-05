package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/** S2-SHAKE: what must be true of a game that is in its second season (1889-90). */
final class SeasonTwo {
    private SeasonTwo() {
    }

    static void check(SaveGame g, Club mine, Map<Long, Integer> ageBefore, int squadBefore) {
        assertEquals(Integer.valueOf(1889), g.getContractsSeason(), "the contracts season rolled to 1889");
        // the player's club keeps its men (a few may leave or join, not a clear-out), ages +1
        Set<Long> kept = new HashSet<>();
        for (Player p : mine.getPlayers()) {
            if (ageBefore.containsKey(p.getId())) {
                kept.add(p.getId());
                int now = (int) java.time.temporal.ChronoUnit.YEARS.between(p.getPerson().getBirthDate(),
                        g.getGameDate());
                int was = ageBefore.get(p.getId());
                assertTrue(now >= was + 1 && now <= was + 2, p.getId() + " was " + was + ", is " + now);
            }
        }
        assertTrue(kept.size() * 2 >= squadBefore, "only " + kept.size() + " of " + squadBefore + " men kept");
        assertTrue(mine.getPlayers().size() >= 11, "squad of " + mine.getPlayers().size());
        // leagues: season 1888-89 played, 1889-90 under way with its fixtures
        boolean sawLeague = false;
        for (League l : g.getMainAuthority().getLeagues()) {
            if (l.isLapsed() || l.getEditions().isEmpty() || !inLeague(l, mine)) {
                continue;
            }
            sawLeague = true;
            List<CompetitionEdition> eds = l.getEditions();
            assertEquals(2, eds.size(), l.getName() + " has " + eds.size() + " editions");
            CompetitionEdition first = eds.get(0);
            CompetitionEdition second = eds.get(1);
            assertNotNull(first.getChampionsId(), l.getName() + " 1888-89 has a champion (the History page)");
            assertNotNull(first.getRunnersUpId(), l.getName() + " 1888-89 has a runner-up");
            assertTrue(first.getFinalStandings().size() >= 12, "final standings of 1888-89: "
                    + first.getFinalStandings().size());
            assertTrue(second.getChampionsId() == null, "1889-90 has no champion yet");
            assertEquals(l.getLeagueClubs().size(), second.getParticipantClubsIds().size());
            if (l.getDataId() != null && l.getDataId().contains("football-league")) {
                assertEquals(12, second.getParticipantClubsIds().size(), "twelve clubs after re-election");
            }
            // fixtures of 1889-90 exist: every club has matches of the new edition, each pair twice
            int count = 0;
            for (Club c : l.getLeagueClubs()) {
                for (Match m : concat(c)) {
                    // league fixtures carry no edition id: league type, in the edition's window, between its clubs
                    if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                            && c.getId().equals(m.getHomeClubId())
                            && second.getParticipantClubsIds().contains(m.getAwayClubId())
                            && m.getMatchDateTime() != null && second.getStartDate() != null
                            && !m.getMatchDateTime().isBefore(second.getStartDate())
                            && (second.getEndDate() == null || !m.getMatchDateTime().isAfter(second.getEndDate()))) {
                        count++;
                    }
                }
            }
            for (Club c : l.getLeagueClubs()) {
                long inAll = g.getAllClubs().stream().filter(x -> x == c).count();
                long byIdAll = g.getAllClubs().stream().filter(x -> x.getId().equals(c.getId())).count();
                assertEquals(1, inAll, c.getName() + ": the league's club object is the one in allClubs (copies by id: "
                        + byIdAll + ")");
            }
            int mineCount = 0;
            for (Match m : concat(mine)) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && m.getMatchDateTime() != null
                        && !m.getMatchDateTime().isBefore(second.getStartDate())) {
                    mineCount++;
                }
            }
            assertEquals(2 * (second.getParticipantClubsIds().size() - 1), mineCount,
                    "the player's own club (getCurrentClub) holds its 1889-90 league fixtures");
            int n = second.getParticipantClubsIds().size();
            assertEquals(n * (n - 1), count, l.getName() + " 1889-90 fixtures");
        }
        assertTrue(sawLeague, "the player's club is in a league");
        LocalDate today = g.getGameDate().toLocalDate();
        assertTrue(!today.isBefore(ContractCalendar.nextSeasonStart(1888).toLocalDate()));
    }

    private static boolean inLeague(League l, Club c) {
        return l.getLeagueClubs().contains(c);
    }

    private static java.util.List<Match> concat(Club c) {
        java.util.List<Match> all = new java.util.ArrayList<>(c.getScheduledMatches());
        all.addAll(c.getPlayedMatches());
        return all;
    }
}
