package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.cup.CupEntry;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CUP-02: a seeded game played into 1889-90. The 1889-90 FA Cup is entered by rule from this save's world: its own
 * entrant list (not 1888-89's), exempt clubs from this save's 1888-89 run, qualifying rounds sized to the entry and
 * played before the first round proper; AI clubs and the player's club alike.
 */
@Tag("slow")
class CupEntrySeasonTests extends BaseTest {

    static FullSeasonTests.SeasonRun run;
    static CompetitionEdition next;
    static List<String> errors = new ArrayList<>();

    @BeforeAll
    static void play() {
        run = FullSeasonTests.SeasonRun.play(FullSeasonTests.SEED);
        com.rndmodgames.futtoboru.system.Log.ErrorListener recorder = (category, tag, message, error) ->
                errors.add(category + "/" + tag + ": " + message);
        com.rndmodgames.futtoboru.system.Log.addErrorListener(recorder);
        try {
            LocalDateTime until = LocalDateTime.of(1890, 2, 1, 0, 0);
            for (int step = 0; step < 1200 && run.save.getGameDate().isBefore(until); step++) {
                switch (run.engine.getNextGameAction()) {
                case FuttoboruGameEngine.DRAW_ACTION:
                    run.readDrawMessages();
                    break;
                case FuttoboruGameEngine.MATCH_PREVIEW_ACTION:
                    run.engine.getMatchResult();
                    run.engine.continueGame();
                    break;
                default:
                    run.engine.continueGame();
                    break;
                }
                if (run.engine.getNextGameAction() == FuttoboruGameEngine.DRAW_ACTION) {
                    run.readDrawMessages();
                }
            }
        } finally {
            com.rndmodgames.futtoboru.system.Log.removeErrorListener(recorder);
        }
        for (CompetitionEdition e : run.cup.getEditions()) {
            if (e != run.cupEdition && e.getName() != null && e.getName().contains("1889-90")) {
                next = e;
            }
        }
    }

    @Test
    void the188990CupHasItsOwnEntryByRule() {
        assertTrue(run.save.getGameDate().isAfter(LocalDateTime.of(1890, 1, 31, 0, 0)), "played into 1890");
        assertNotNull(next, "the 1889-90 FA Cup was opened");
        assertNull(next.getDataId(), "made by the game, not read from data (D17)");
        // FIX-CUPBOT: 1888-89 already takes every League club (the data's 32 plus the three out of the real
        // qualifying rounds), so in this small world the entrants may match; the exemptions must not be copied
        assertNotEquals(new HashSet<>(run.cupEdition.getExemptClubsIds()),
                new HashSet<>(next.getExemptClubsIds()), "not a copy of 1888-89's entry");
        // AI parity: every club of the world with an XI and a ground is in (League, Alliance and the rest alike)
        Set<Long> entrants = new HashSet<>(next.getParticipantClubsIds());
        int eligible = 0;
        for (Club c : run.save.getAllClubs()) {
            if (CupEntry.eligible(c) && entrants.contains(c.getId())) {
                eligible++;
            }
        }
        assertEquals(entrants.size(), eligible, "only clubs with an XI and a ground");
        for (Club c : Leagues.topOf(run.save, Leagues.ENGLAND_FL).getLeagueClubs()) {
            if (CupEntry.eligible(c)) {
                assertTrue(entrants.contains(c.getId()), c.getName() + " (League) entered");
            }
        }
    }

    @Test
    void exemptClubsAreThisSavesLastSixteen() {
        Map<Long, Integer> furthest = new HashMap<>();
        int finalRound = 0;
        for (Match m : run.cupMatches) {
            finalRound = Math.max(finalRound, m.getRound());
        }
        for (Match m : run.cupMatches) {
            furthest.merge(m.getHomeClubId(), m.getRound(), Math::max);
            furthest.merge(m.getAwayClubId(), m.getRound(), Math::max);
        }
        Set<Long> lastSixteen = new HashSet<>();
        for (Map.Entry<Long, Integer> e : furthest.entrySet()) {
            if (e.getValue() >= finalRound - 3) {
                lastSixteen.add(e.getKey());
            }
        }
        assertEquals(16, lastSixteen.size(), "1888-89's last sixteen in this save");
        assertFalse(next.getExemptClubsIds().isEmpty());
        // START-89 (dc174d127) put the 1889-90 entry rule in the data: 22 exempt, the League plus the previous run (GD-PACK2).
        // The run's last sixteen are all exempt; the places the run cannot fill go to League clubs by last table.
        assertTrue(next.getExemptClubsIds().containsAll(lastSixteen), "this save's last sixteen are exempt");
        Set<Long> league = new HashSet<>();
        for (Club c : Leagues.topOf(run.save, Leagues.ENGLAND_FL).getLeagueClubs()) {
            league.add(c.getId());
        }
        // the top-up reads the League's last final table (1888-89): a club voted out at the 1889 re-election is
        // still in it (the seeded vote may elect another club in its place)
        for (CompetitionEdition e : Leagues.topOf(run.save, Leagues.ENGLAND_FL).getEditions()) {
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow row : e.getFinalStandings()) {
                league.add(row.getClubId());
            }
        }
        for (Long id : next.getExemptClubsIds()) {
            assertTrue(lastSixteen.contains(id) || league.contains(id), "exempt by this save's run or as a League club: " + id);
        }
        assertTrue(next.getExemptClubsIds().contains(run.cupEdition.getChampionsId()), "the holders are exempt");
    }

    @Test
    void qualifyingRoundsFitTheEntryAndArePlayedBeforeTheProperRounds() {
        int others = next.getParticipantClubsIds().size() - next.getExemptClubsIds().size();
        int places = CupEntry.PROPER_CLUBS - next.getExemptClubsIds().size();
        int q = next.getQualifyingRounds();
        assertTrue((long) places << q >= others, others + " others, " + q + " rounds for " + places + " places");
        assertTrue(q == 0 || (long) places << (q - 1) < others, "no more rounds than the entry needs");

        Map<Long, Match> ties = new HashMap<>();
        for (Club c : run.save.getAllClubs()) {
            for (List<Match> list : List.of(c.getPlayedMatches(), c.getScheduledMatches())) {
                for (Match m : list) {
                    if (next.getId().equals(m.getCompetitionEditionId())) {
                        ties.put(m.getId(), m);
                    }
                }
            }
        }
        assertFalse(ties.isEmpty(), "drawn in January 1890");
        int lastRound = 0;
        for (Match m : ties.values()) {
            lastRound = Math.max(lastRound, m.getRound());
            if (m.getRound() <= q) {
                assertFalse(next.getExemptClubsIds().contains(m.getHomeClubId())
                        || next.getExemptClubsIds().contains(m.getAwayClubId()), "an exempt club in qualifying");
                // POST-01: a tie put off by the ground is replayed later, so the round's own date is the one that counts
                LocalDateTime due = m.getPostponedFrom() != null ? m.getPostponedFrom() : m.getMatchDateTime();
                assertTrue(due.isBefore(LocalDateTime.of(1890, 2, 1, 0, 0)),
                        "a qualifying round before February: " + due);
            }
        }
        assertEquals(q + 5, lastRound, q + " qualifying rounds and five proper rounds");
        assertEquals(List.of(), errors, "no error logged into 1890");
    }

    @Test
    void thePlayersClubHearsHowItEntered() {
        String title = LanguageModLoader.format("msg_cup_entry_title", next.getName());
        boolean found = false;
        for (Message m : run.save.getAllMessages()) {
            found |= title.equals(m.getTitle());
        }
        assertTrue(found, "the entry letter");
    }
}
