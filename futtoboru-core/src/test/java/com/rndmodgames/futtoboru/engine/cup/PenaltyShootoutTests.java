package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * ER66-09: the penalty shoot-out. Before 1970 nothing changes (a play-off and the coin); from 1970-71 a level European
 * tie ends in kicks from the penalty mark, five each then sudden death, the same seed giving the same shoot-out.
 */
@org.junit.jupiter.api.Tag("slow") // loads the era and continental data (about 4 s)
class PenaltyShootoutTests {

    private static ContinentalCompetitions data;

    @BeforeAll
    static void load() throws Exception {
        data = ContinentalCompetitions.parse(List.of(resource("/gamedata/core/continental/european-cup.json"),
                resource("/gamedata/core/continental/cup-winners-cup.json")));
    }

    private static String resource(String path) throws Exception {
        try (InputStream in = PenaltyShootoutTests.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    // ------------------------------------------------------------------------------------------------ the era

    @Test
    void theEraBringsTheShootOutToTheUefaCupsIn1970Only() {
        assertFalse(PenaltyShootout.inForce(LocalDate.of(1969, 9, 30), "cup-winners-cup"), "before 1970: the coin");
        assertTrue(PenaltyShootout.inForce(LocalDate.of(1970, 9, 30), "cup-winners-cup"), "Honved v Aberdeen");
        assertTrue(PenaltyShootout.inForce(LocalDate.of(1970, 9, 30), "european-cup"));
        assertFalse(PenaltyShootout.inForce(LocalDate.of(1971, 1, 2), "fa-cup"), "the FA Cup kept replays");
        assertFalse(PenaltyShootout.inForce(LocalDate.of(1888, 11, 3), "fa-cup"));
    }

    // ------------------------------------------------------------------------------------------------ whole ties

    /** Every match level (1-1), extra time goalless: the tie must go to its last step. */
    private static final CupGroups.Play LEVEL = (home, away, round, neutral, extraTime) -> extraTime
            ? new int[] { 0, 0 } : new int[] { 1, 1 };

    private static CupGroups.Tie tie(int season, long seed) {
        ContinentalCompetitions.Competition c = data.get("cup-winners-cup");
        return CupGroups.tie("1", 1L, 2L, token -> ContinentalCups.tieRules(c, season, token), LEVEL, season,
                RandomSource.seeded(seed), new long[] { 100L });
    }

    @Test
    void aLevelTieFrom1970EndsInAShootOutAndBeforeInAPlayOff() {
        CupGroups.Tie before = tie(1969, 7L);
        assertEquals(3, before.matches(), "1969-70: two legs and a play-off");
        assertEquals("COIN_TOSS", before.how(), "then the coin");

        CupGroups.Tie after = tie(1970, 7L);
        assertEquals(2, after.matches(), "1970-71: no play-off");
        assertEquals("PENALTIES", after.how(), "kicks from the penalty mark");
    }

    @Test
    void theSameSeedGivesTheSameShootOut() {
        for (long seed = 1; seed <= 20; seed++) {
            assertEquals(tie(1970, seed), tie(1970, seed), "seed " + seed);
        }
        boolean aWon = false;
        boolean bWon = false;
        for (long seed = 1; seed <= 40; seed++) {
            long w = tie(1970, seed).winner();
            aWon |= w == 1L;
            bWon |= w == 2L;
        }
        assertTrue(aWon && bWon, "either side can win a shoot-out");
    }

    @Test
    void theResolverAsksForKicksThenReadsThemFromTheMatch() {
        TieRules rules = TieRules.of(1, Integer.MAX_VALUE, "PENALTIES").withShootout(true);
        List<TieResolver.Played> level = List.of(new TieResolver.Played(9L, true, 2, 2, true));
        assertEquals(TieResolver.Kind.SHOOTOUT, TieResolver.resolve(rules, level, null, 1970, null).kind);
        List<TieResolver.Played> kicked = List.of(new TieResolver.Played(9L, true, 2, 2, true, 3, 4));
        TieResolver.Decision d = TieResolver.resolve(rules, kicked, null, 1970, null);
        assertEquals(TieResolver.Kind.DECIDED, d.kind);
        assertFalse(d.aWins);
        assertEquals("PENALTIES", d.how);
        // without the era's shoot-out the step stays the seeded lot it was
        assertEquals(TieResolver.Kind.DECIDED,
                TieResolver.resolve(rules.withShootout(false), level, null, 1965, RandomSource.seeded(1L)).kind);
    }

    @Test
    void aShootOutOnTheMatchIsReadBackFromSideAsView() {
        Match m = new Match();
        m.setId(5L);
        m.setHomeClubId(20L);
        m.setAwayClubId(10L);
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        m.setShootout(5, 4);
        TieResolver.Played p = TieResolver.Played.of(m, 10L); // side A is the away side here
        assertEquals(4, p.shootoutA);
        assertEquals(5, p.shootoutB);
    }

    // ------------------------------------------------------------------------------------------------ the kicks

    @Test
    void fiveEachThenSuddenDeathAndStoppedWhenOneSideCannotBeCaught() {
        for (long seed = 1; seed <= 200; seed++) {
            PenaltyShootout.Result r = PenaltyShootout.play(PenaltyShootout.even(), PenaltyShootout.even(),
                    RandomSource.seeded(seed));
            assertNotEquals(r.home(), r.away(), "a shoot-out always has a winner");
            int kicks = r.kicks().size();
            if (kicks <= 2 * PenaltyShootout.KICKS) {
                assertTrue(Math.abs(r.home() - r.away()) <= PenaltyShootout.KICKS);
            } else {
                assertEquals(0, kicks % 2, "sudden death: one kick each");
                assertEquals(1, Math.abs(r.home() - r.away()), "sudden death ends one apart");
            }
            assertTrue(kicks >= 6, "at least three kicks each before anyone is out of reach");
        }
        assertTrue(PenaltyShootout.decidedEarly(3, 0, 3, 3), "3-0 after three each: out of reach");
        assertFalse(PenaltyShootout.decidedEarly(3, 1, 3, 3));
    }

    @Test
    void theTrainersListPutsTheBestFromTheSpotFirstAndTheKeeperLast() {
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        Map<Long, Player> squad = new HashMap<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = new Player();
            p.setId(100L + s);
            p.setPenaltyKicks((float) (5 + s)); // the keeper (slot 0) worst... and set him best to check he is last
            squad.put(p.getId(), p);
            sheet.setPlayerId(s, p.getId());
        }
        squad.get(100L).setPenaltyKicks(18f);
        List<Player> list = PenaltyShootout.trainerList(sheet, squad);
        assertEquals(TeamShape.SLOTS, list.size());
        assertEquals(110L, list.get(0).getId(), "the best taker first");
        assertEquals(100L, list.get(list.size() - 1).getId(), "the keeper last, however good");

        sheet.setShootoutTakerIds(List.of(103L, 104L));
        List<Player> chosen = PenaltyShootout.takers(sheet, squad);
        assertEquals(103L, chosen.get(0).getId(), "the secretary's choice first");
        assertEquals(104L, chosen.get(1).getId());
        assertEquals(110L, chosen.get(2).getId(), "then the trainer's list");
        List<Long> ids = new ArrayList<>();
        chosen.forEach(p -> ids.add(p.getId()));
        assertEquals(ids.size(), ids.stream().distinct().count(), "no man twice");
    }

    @Test
    void betterTakersWinMoreShootOuts() {
        List<Player> good = new ArrayList<>();
        List<Player> poor = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            Player g = new Player();
            g.setId(1L + i);
            g.setPenaltyKicks(18f);
            g.setKicking(18f);
            g.setConcentration(18f);
            good.add(g);
            Player p = new Player();
            p.setId(100L + i);
            p.setPenaltyKicks(4f);
            p.setKicking(4f);
            p.setConcentration(4f);
            poor.add(p);
        }
        int goodWins = 0;
        for (long seed = 1; seed <= 300; seed++) {
            PenaltyShootout.Result r = PenaltyShootout.play(PenaltyShootout.side(good, 10.5),
                    PenaltyShootout.side(poor, 10.5), RandomSource.seeded(seed));
            goodWins += r.homeWins() ? 1 : 0;
        }
        assertTrue(goodWins > 180, "good takers win most: " + goodWins);
    }
}
