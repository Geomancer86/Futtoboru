package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCO-1890 (D58, D60 P2): {@link PlayerBot} at Nottingham Forest from the 1888 new game to June 1891, every invariant
 * checked daily. The Scottish League is founded on 30 April 1890, plays its whole 1890-91 season AI only on
 * Scotland's calendar (110 matches, a final table, a champion), rolls over on Scotland's 1 June with its 1891-92
 * season, and England is the game it was: every English match up to the founding and England's 1890-91 League fixture
 * list are bit-identical to the run without the Scottish League (pinned with {@link EnglandDigest} from develop
 * 2129157c9 (DISMISS-CHECK in) with the `scottish-league` competition and its founders' squads taken out of the data).
 * England's results after the founding do move (shared match ids, AI friendlies and other streams that walk every
 * club): reported in the log, not asserted. A change elsewhere that moves England's own run before May 1890 re-pins
 * these the same way.
 */
@Tag("slow")
class ScottishSeasonBotTest extends BaseTest {

    /** {@link EnglandDigest#played} to 29 April 1890, seed 1888, Forest, without the Scottish League. */
    // PACK-91 (D31): re-pinned: the bot (at Linfield by May 1889) no longer stands for the English Alliance, which
    // the Irish League then raided mid-season; England's run before May 1890 moves with the Alliance's members
    // PACK-89 re-pin (was b3cc94dd3d1460b9/1100, 07b5decc7f2d61bb/278, fd43075f67a1ed03/1758): develop 3a454d7bf alone
    // already gives the first two (England's own run moved after the PACK-91 pin: its 1890 Alliance elects five, 7 -> 12
    // clubs, so 1890-91 has 132 + 132 + 56 Irish League fixtures); PACK-89 leaves them bit-identical. Only the reported
    // 1891 digest moves (develop 3a454d7bf: b9b9a374d0029b1e/1771): the league-less Scots join the AI friendlies
    static final String ENGLAND_TO_FOUNDING = "f2555e3ddc76ddc0/1102";
    /** {@link EnglandDigest#leagueFixtures} 1 Aug 1890 to 31 May 1891, same run. */
    static final String ENGLAND_FIXTURES_1890 = "fb350ad15cb33c32/320";
    /** {@link EnglandDigest#played} to 30 April 1891, same run (reported, not asserted: see the class note). */
    static final String ENGLAND_TO_1891 = "ca3b9ae18f857fb1/1776";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theScottishLeaguePlaysItsFirstSeasonAndEnglandIsUnchanged() {
        GameplayRun.Plan p = GameplayRun.Plan.of(1888L);
        p.strategy.clubDataId = "nottingham-forest";
        p.until = LocalDate.of(1891, 6, 5);
        LocalDate[] founded = new LocalDate[1];
        LocalDate[] nextSeason = new LocalDate[1];
        p.afterDay = r -> {
            League sl = Leagues.byDataId(r.bot.game(), "scottish-league");
            if (sl != null && founded[0] == null) {
                founded[0] = r.bot.today();
            }
            if (sl != null && nextSeason[0] == null && edition(sl, "1891-92") != null) {
                nextSeason[0] = r.bot.today();
            }
        };
        GameplayRun run = GameplayRun.play(p);
        SaveGame g = run.bot.game();

        String toFounding = EnglandDigest.sha(EnglandDigest.played(g, LocalDate.of(1890, 4, 29)));
        String fixtures = EnglandDigest.sha(EnglandDigest.leagueFixtures(g, LocalDate.of(1890, 8, 1),
                LocalDate.of(1891, 5, 31)));
        String to1891 = EnglandDigest.sha(EnglandDigest.played(g, LocalDate.of(1891, 4, 30)));
        Log.info(Log.ENGINE_GAME, "SCO-1890 England digests: to founding " + toFounding + ", fixtures 1890-91 "
                + fixtures + ", to 30 Apr 1891 " + to1891 + (to1891.equals(ENGLAND_TO_1891) ? " (unchanged)"
                        : " (moved since the founding)"));

        assertEquals(LocalDate.of(1890, 4, 30), founded[0], "founded on its day");
        League sl = Leagues.byDataId(g, "scottish-league");
        assertNotNull(sl);
        assertEquals(11, sl.getLeagueClubs().size());
        assertTrue(Leagues.inTwoLeagues(g).isEmpty(), "a club in two leagues");

        CompetitionEdition first = edition(sl, "1890-91");
        assertNotNull(first, "the 1890-91 season");
        assertEquals(11, first.getFinalStandings().size(), "the final table");
        assertNotNull(first.getChampionsId(), "a champion");
        Set<Long> ids = new HashSet<>();
        for (Club c : sl.getLeagueClubs()) {
            int games = 0;
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && !m.getMatchDateTime().toLocalDate().isBefore(LocalDate.of(1890, 8, 16))) {
                    games++;
                    ids.add(m.getId());
                    assertTrue(m.getHomeGoals() != null && m.getAwayGoals() != null);
                }
            }
            assertEquals(20, games, c.getName() + " played 20 League matches");
            assertEquals(0, (int) c.getMatchesPlayed(), c.getName() + ": the table was reset for 1891-92");
        }
        assertEquals(110, ids.size(), "every fixture played once");

        assertEquals(LocalDate.of(1891, 6, 1), nextSeason[0], "the next season on Scotland's rollover day");
        CompetitionEdition second = edition(sl, "1891-92");
        assertEquals(SeasonCalendar.forSeason(1891, "scotland").leagueOpening(), second.getStartDate().toLocalDate());
        assertEquals(11, second.getParticipantClubsIds().size());

        // PACK-89 re-pin: a Scot plays only in a Scottish cup (the Glasgow and East of Scotland charity cups), and the
        // Scottish clubs outside the League do enter them; no Scot is ever in an English cup
        boolean scottishCupPlayed = false;
        for (Competition cup : g.getAllCups()) {
            for (CompetitionEdition e : cup.getEditions()) {
                boolean scots = false;
                boolean others = false;
                for (Long id : e.getParticipantClubsIds()) {
                    Club c = g.getClubById(id);
                    boolean scot = c != null && c.getCountry() != null && "scotland".equals(c.getCountry().getDataId());
                    scots |= scot;
                    others |= !scot;
                }
                assertFalse(scots && others, cup.getName() + " mixed Scots and English clubs");
                scottishCupPlayed |= scots;
            }
        }
        assertTrue(scottishCupPlayed, "a Scottish charity cup was held in May 1891");
        CompetitionEdition fl90 = edition(Leagues.footballLeague(g), "1890-91");
        assertNotNull(fl90);
        assertFalse(fl90.getFinalStandings().isEmpty(), "England's 1890-91 completed too");

        assertEquals(ENGLAND_TO_FOUNDING, toFounding, "England to the founding day is bit-identical");
        assertEquals(ENGLAND_FIXTURES_1890, fixtures, "England's 1890-91 League fixtures are the same");
    }

    static CompetitionEdition edition(League league, String label) {
        for (CompetitionEdition e : league.getEditions()) {
            if (e != null && e.getName() != null && e.getName().endsWith(label)) {
                return e;
            }
        }
        return null;
    }
}
