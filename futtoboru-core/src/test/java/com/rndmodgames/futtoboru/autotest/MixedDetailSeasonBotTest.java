package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.DetailChange;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.foreign.DetailChanges;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.SecondDivision;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;
import com.rndmodgames.futtoboru.system.newgame.LeagueDetail;

/**
 * LD-14 (D73, LEAGUE_DETAIL section 3.7): one headless season in a mixed world. A bot career at Nottingham Forest from
 * the 1893-94 new game (seed 1893), in which on day one the player asks Argentina (a background league at Scores) to
 * run at Squads and the Football League's Second Division (Full, AI) to run Quick, both from their next season. The
 * bot plays to 15 June 1894: Argentina's 1894 season opens (its clubs get squads) and England's rollover applies the
 * Second Division's change (PACK-94: the Southern League is founded on 1 June 1894 from some of its clubs, so the
 * Second Division's next season is made on 2 June, not at the 1 May rollover). {@link LeagueDetailInvariants} holds on the first of every month and at the end.
 * Slow tier: Jenkins nightly runs it.
 */
@Tag("slow")
class MixedDetailSeasonBotTest extends BaseTest {

    static final long SEED = 1893L;
    static final LocalDate STOP = LocalDate.of(1894, 6, 15);
    static final String ARG = ForeignLeagues.ARGENTINA;

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aMixedDetailSeasonKeepsItsInvariantsEveryMonth() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        PlayerBot bot = PlayerBot.newGame(SEED, s, "1893-94");
        SaveGame g = bot.game();
        LocalDate start = bot.today();

        assertEquals(Detail.SCORES, DetailChanges.current(g, ARG), "Argentina starts at its Scores baseline");
        DetailChange argentina = DetailChanges.request(g, ARG, Detail.SQUADS, start, DetailChange.BY_PLAYER);
        assertNotNull(argentina);
        League second = SecondDivision.of(g);
        String secondId = second == null ? null : Leagues.dataIdOf(g, second);
        DetailChange quick = null;
        if (secondId != null && !second.getLeagueClubs().contains(g.getCurrentClub())) {
            quick = DetailChanges.request(g, secondId, Detail.QUICK, start, DetailChange.BY_PLAYER);
            assertNotNull(quick);
        }
        LeagueDetailInvariants.check(bot.where(), g, start);

        int months = 0;
        for (int i = 0; i < 500 && bot.today().isBefore(STOP); i++) {
            bot.playDay();
            if (bot.today().getDayOfMonth() == 1) {
                LeagueDetailInvariants.check(bot.where(), bot.game(), bot.today());
                months++;
            }
        }
        g = bot.game();
        assertFalse(bot.today().isBefore(STOP), "the season reached " + STOP + ", stopped on " + bot.today());
        assertTrue(months >= 10, months + " monthly checks");
        LeagueDetailInvariants.check(bot.where(), g, bot.today());

        DetailChange argRow = row(g, ARG);
        assertNotNull(argRow, "Argentina's change is in the ledger");
        assertFalse(argRow.isPending(), "Argentina's change applied: " + argRow);
        assertEquals(Detail.SQUADS, DetailChanges.current(g, ARG));
        assertTrue(g.getAiSquads().stream().map(AiSquad::getLeague).anyMatch(ARG::equals),
                "Argentina's clubs have squads");
        if (quick != null) {
            DetailChange secondRow = row(g, secondId);
            assertNotNull(secondRow, "the Second Division's change is in the ledger");
            assertFalse(secondRow.isPending(), "the Second Division's change applied at the rollover: " + secondRow);
            assertEquals(Detail.QUICK, LeagueDetail.of(g, secondId).detail());
        }
        if (g.getCurrentClub() != null) {
            assertTrue(LeagueDetail.of(g, g.getCurrentClub()).detail().canBePlayable(),
                    "the player's league stays playable");
        }
    }

    private static DetailChange row(SaveGame g, String league) {
        DetailChange last = null;
        for (DetailChange c : g.getDetailLedger()) {
            if (league.equals(c.getLeague())) {
                last = c;
            }
        }
        return last;
    }
}
