package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCOT-PLAY-1: the Scottish 1890-91 start leaves an English career as it was. A bot career at Nottingham Forest from
 * 1 April 1888 (England only, seed 1888) is digested on its start day (every club, its men and wages, its balance) and
 * after its first months (every match played to 30 September 1888 and the League's 1888-89 fixtures). Only existing
 * APIs, so the same probe ran on plain develop (9cd8ccd1e): the pinned values come from there.
 */
@Tag("slow")
class ScotlandStartEnglandUnchangedTest extends BaseTest {

    static final LocalDate UNTIL = LocalDate.of(1888, 9, 30);

    // FIX-PIN-1216 re-pin (was 37edd75520ac828d/35/35), bisected on first-parent develop, club rows compared, all intended:
    // FIX-REV88-09c (98f17701d: day-one bills trimmed to the means), ECO88-01 (302380d94: means and asks), ECO-COVER
    // (c255aa9dc: sourced balances back to 300), CAL-GATE88 (be5d79aa3: crowds fit to the sourced gates, so lower bills)
    static final String START_DIGEST = "c4a7aadeceb92fb3/35/35";
    // SCOT-PLAY-2 re-pin (was d9a7ef70d99f4909/126/126): plain develop 4c7ab8ec5, after the WS money merges (ECO-06/08/11,
    // FIX-ECORATE), already gives 86e82a6751db6dfc/127/127 (run in a detached develop worktree); this branch the same
    // FIX-SCOTPIN re-pin (was 86e82a6751db6dfc/127/127): MGR-04 (0c9ce09ea) gives a tied committee wage vote to the
    // chairman's casting vote, so some tied wage votes now carry (AI clubs alike): intended rule change, reseeds play
    // GALA-01 (D31): develop itself already gave c50f591424ad03e7/127/127 here (checked with this lane stashed, and with the gala
    // AI chance at 0 and at the shipped 0.04: the same); the stale pin is re-pinned, the gala data moves nothing in this run
    // FIX-SCOT88 (D31) re-pin (was c50f591424ad03e7/127/127): this run ticks no other country, so no Scottish coupling can
    // move it: develop drift only. Develop 3ce6e7ccc already gave 22a627c0e6a83b95/128/128 (moved after DC-04a 31f4b1c97);
    // batch 29's GAPS-1 merge (a3e62de02: youth-minded managers lean young in AiOffers, AI-to-AI transfers, H-10a/GP-02
    // with it) gives a70ddaf2ba87a011/129/129 (bisected on first-parent develop); start and fixtures digests unchanged
    // FIX-START-HOLIDAY re-pin (was a70ddaf2ba87a011/129/129): close-season days before the desk day are lighter (instant
    // results, no open-market AiOffers.weekly bids, no regen hype, AI squads filled not strengthened), so the pre-season
    // AI market that GAPS-1 had moved no longer runs before the desk day
    // FIX-PINS41 re-pin (was 6ca8695ec85a9cde/128/128): bisected to batch 40's FIX-REQUESTS-FLOOD merge (f8c4ffeac; green
    // on 0ce16c068 before it): low spirits alone no longer raise a transfer or unrest request (a real cause, a cap of two
    // a month, no new signing or man just picked), so AI squads keep other men and the AI play moves; intended rule change
    // STAFF-HIRE-2 (8 Dec): every short list now holds a man within the committee band, so AI clubs engage staff sooner and AI play moves
    // batch 42 (8 Dec), attributed by FIX-PINS42 (bisect): the whole move is POS-b (merged via POS-c, 545a675d4): ContractManager, Poaching, TrialMatches and PositionAssigner read each club's own shape, so 1888 2-2-6/1-2-7 AI clubs sign for it; intended. SUCC-05/08/13/17, H-02b, H03-DATA, SUCC-02/03 and H16-DATA moved nothing here (pin is identical at 545a675d4 and at the tip)
    // FIX-PIN-1216 re-pin (was ebe7feb92ef129c6/129/129): the other start world above and the week's AI merges; the League
    // fixtures are unchanged
    static final String PLAYED_DIGEST = "f2c77d360f9163da/124/124";
    static final String FIXTURES_DIGEST = "a556eb7bf3c3a148/132";

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anEnglishCareerIsBitIdentical() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        PlayerBot bot = PlayerBot.newGame(1888L, s);
        SaveGame g = bot.game();
        List<String> start = new ArrayList<>();
        for (Club c : g.getAllClubs()) {
            BigDecimal wages = BigDecimal.ZERO;
            for (PlayerContract pc : c.getPlayerContracts()) {
                if (pc.getWeeklyWage() != null) {
                    wages = wages.add(pc.getWeeklyWage());
                }
            }
            start.add(c.getDataId() + " " + c.getId() + " men " + c.getPlayers().size() + " wages "
                    + wages.stripTrailingZeros().toPlainString() + " balance "
                    + (c.getClubBalance() == null ? "-" : c.getClubBalance().stripTrailingZeros().toPlainString()));
        }
        for (int i = 0; i < 400 && g.getGameDate().toLocalDate().isBefore(UNTIL.plusDays(1)); i++) {
            bot.playDay();
        }
        String startSha = EnglandDigest.sha(start);
        String playedSha = EnglandDigest.sha(EnglandDigest.played(g, UNTIL));
        String fixturesSha = EnglandDigest.sha(EnglandDigest.leagueFixtures(g, LocalDate.of(1888, 9, 1),
                LocalDate.of(1889, 4, 30)));
        System.out.println("ENGLAND-DIGEST start " + startSha + "/" + start.size() + " played " + playedSha + "/"
                + EnglandDigest.played(g, UNTIL).size() + " fixtures " + fixturesSha);
        assertEquals(START_DIGEST, startSha + "/" + start.size(), "the English start world");
        assertEquals(PLAYED_DIGEST, playedSha + "/" + EnglandDigest.played(g, UNTIL).size(), "matches to " + UNTIL);
        assertEquals(FIXTURES_DIGEST, fixturesSha, "the 1888-89 League fixtures");
    }
}
