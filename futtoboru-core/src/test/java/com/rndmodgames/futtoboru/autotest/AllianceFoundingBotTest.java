package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueFounding;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.AuthorityManager;
import com.rndmodgames.futtoboru.engine.season.AllianceFounding;
import com.rndmodgames.futtoboru.engine.season.FoundingRule;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ALL-01b: {@link PlayerBot} at Nottingham Forest (outside the League, on the Alliance's invitation list) from the new game
 * to June 1889, every invariant checked daily: the bot answers the invitation (join), the Football Alliance is founded
 * after the League's annual meeting with 6-12 clubs, none of them in the League, with its 1889-90 season and fixture
 * list on its own dates; the founding survives a save round trip.
 */
@Tag("slow")
class AllianceFoundingBotTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theAllianceIsFoundedInMay1889WithItsClubsAndFixtures() {
        GameplayRun.Plan p = GameplayRun.Plan.of(1888L);
        p.strategy.clubDataId = "nottingham-forest";
        p.days = 435; // 1 April 1888 to about 10 June 1889
        GameplayRun run = GameplayRun.play(p);
        SaveGame g = run.bot.game();

        League alliance = Leagues.byDataId(g, FoundingRule.ALLIANCE);
        assertNotNull(alliance, "the Alliance is founded by June 1889: " + state(g));
        LeagueFounding f = g.getAllianceFounding();
        assertEquals(LeagueFounding.FOUNDED, f.getState());
        assertEquals(1889, f.getYear());
        assertTrue(f.getOpened().getMonthValue() >= 5, "not before May 1889: " + f.getOpened());
        int n = alliance.getLeagueClubs().size();
        assertTrue(n >= 6 && n <= 12, n + " clubs");
        for (Club c : alliance.getLeagueClubs()) {
            assertFalse(Leagues.lists(Leagues.topOf(g, "england-fl"), c), c.getName() + " is in the League");
            // FIX-ALLIANCE-AM (D31): no amateur club by stance (Corinthians, the old boys') is a founder
            assertFalse(ReElectionManager.amateurClub(c, 1889), c.getName() + " is an amateur club by stance");
        }
        assertTrue(Leagues.inTwoLeagues(g).isEmpty(), "a club in two leagues");

        Club own = g.getCurrentClub();
        if (f.isPlayerInvited()) {
            assertEquals(LeagueFounding.JOIN, f.getPlayerAnswer(), "the bot joined");
            assertTrue(Leagues.lists(alliance, own), "the bot's club is a founder");
        }

        CompetitionEdition first = alliance.getEditions().get(0);
        assertEquals("Football Alliance 1889-90", first.getName());
        LocalDateTime opens = AuthorityManager.nextSeasonStart(1889);
        int fixtures = 0;
        for (Club c : alliance.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && Leagues.ofMatchCompetition(g, m.getCompetitionId()) == alliance) {
                    fixtures++;
                    assertFalse(m.getMatchDateTime().isBefore(opens), "an Alliance match before its season");
                }
            }
        }
        assertEquals(n * (n - 1) * 2, fixtures, "a full home-and-away fixture list (in both clubs' lists)");
        assertTrue(hasLetter(g, AllianceFounding.MSG_FOUNDED), "the player heard of the founding");

        LoadResult back = SaveCodec.decode(SaveCodec.encode(g, "alliance", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), "the round trip loads: " + back);
        SaveGame loaded = back.getGame();
        assertNotNull(loaded.getAllianceFounding());
        assertEquals(f.getAcceptedIds(), loaded.getAllianceFounding().getAcceptedIds());
        League again = Leagues.byDataId(loaded, FoundingRule.ALLIANCE);
        assertNotNull(again, "the Alliance is in the loaded save");
        assertEquals(n, again.getLeagueClubs().size());
    }

    private static boolean hasLetter(SaveGame g, String type) {
        return g.getAllMessages().stream().anyMatch(m -> type.equals(m.getMessageType()));
    }

    private static String state(SaveGame g) {
        LeagueFounding f = g.getAllianceFounding();
        return f == null ? "never opened (" + g.getGameDate() + ")"
                : f.getState() + " " + f.getYear() + " invited " + f.getInvitedIds() + " accepted " + f.getAcceptedIds();
    }
}
