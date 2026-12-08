package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * POL-27: the full-time panel's words: "after extra time" and the a.e.t. tag, "won 4-3 on aggregate", and "level on
 * aggregate; won on <the rule the competition's tie rules settled it by>" with no year in the words.
 */
class FullTimeWordsTests extends BaseTest {

    private static final long A = 1L;
    private static final long B = 2L;
    private static final RandomSource RNG = RandomSource.seeded(1965L);

    @AfterEach
    void clear() {
        TieRules.testBlocks(null, null);
    }

    private static String name(Long id) {
        return id == A ? "Arsenal" : "Chelsea";
    }

    private static Match m(long id, long home, Integer hg, Integer ag) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.CUP_MATCH);
        m.setHomeClubId(home);
        m.setAwayClubId(home == A ? B : A);
        m.setCompetitionEditionId(1L);
        m.setRound(1);
        m.setBracketPath(id == 10 ? "R1M1" : "R1M1L2");
        if (hg != null) {
            m.setHomeGoals(hg);
            m.setAwayGoals(ag);
            m.setIsPlayed(true);
        }
        return m;
    }

    private static String tie(TieRules rules, int season, Match... chain) {
        return FullTimeWords.tieLine(TieState.of(rules, List.of(chain), season, RNG), FullTimeWordsTests::name);
    }

    @Test
    void aScoreAfterExtraTimeSaysSoAndCarriesTheTag() {
        assertEquals("Arsenal won after extra time", FullTimeWords.resultLine("Arsenal", "Chelsea", 3, 2, true));
        assertEquals("Chelsea won after extra time", FullTimeWords.resultLine("Arsenal", "Chelsea", 2, 3, true));
        assertEquals("a.e.t.", FullTimeWords.scoreTag(true));
        assertNull(FullTimeWords.scoreTag(false));
    }

    @Test
    void aScoreInNinetyMinutesKeepsTheOldWords() {
        assertEquals("Arsenal won", FullTimeWords.resultLine("Arsenal", "Chelsea", 3, 2, false));
        assertEquals("Draw", FullTimeWords.resultLine("Arsenal", "Chelsea", 1, 1, false));
    }

    @Test
    void anAggregateWinIsWonOnAggregateWithTheWinnersGoalsFirst() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "COIN_TOSS");
        assertEquals("Arsenal won 4-3 on aggregate", tie(rules, 1965, m(10, A, 3, 2), m(11, B, 1, 1)));
        assertEquals("Chelsea won 4-3 on aggregate", tie(rules, 1965, m(10, A, 1, 2), m(11, B, 2, 2)));
    }

    @Test
    void aLevelAggregateNamesTheRuleThatSettledIt() {
        TieRules away = TieRules.of(2, 1965, "AWAY_GOALS", "COIN_TOSS");
        assertEquals("Level on aggregate (2-2); Chelsea won on away goals (1-0)",
                tie(away, 1965, m(10, A, 2, 1), m(11, B, 1, 0)));
        // the same legs before the rule's season fall to the next step of that era's rules
        String before = tie(away, 1964, m(10, A, 2, 1), m(11, B, 1, 0));
        assertTrue(before.startsWith("Level on aggregate (2-2); ") && before.endsWith(" won on the toss of a coin"),
                before);
        TieRules lots = TieRules.of(2, Integer.MAX_VALUE, "LOTS");
        String line = tie(lots, 1991, m(10, A, 1, 1), m(11, B, 0, 0));
        assertTrue(line.startsWith("Level on aggregate (1-1); ") && line.endsWith(" won by drawing lots"), line);
    }

    @Test
    void anOpenTieKeepsTheEarlierWords() {
        TieRules rules = TieRules.of(2, Integer.MAX_VALUE, "COIN_TOSS");
        assertEquals("First leg: Arsenal 2-1 Chelsea; aggregate 2-1.",
                tie(rules, 1965, m(10, A, 2, 1), m(11, B, null, null)));
    }
}
