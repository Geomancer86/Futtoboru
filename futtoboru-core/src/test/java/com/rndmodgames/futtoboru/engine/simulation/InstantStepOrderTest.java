package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;

/**
 * TAC66-14 (INST-PAR): a STEP order given at the interval on the instant result. The secretary's side plays the
 * second half with the step in force (its tactic for the half carries it), the first half never moves, the AI side
 * is untouched, and with no step the match is the old one draw for draw.
 */
class InstantStepOrderTest {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1965, 8, 21, 15, 0);

    private static MatchFixture fixture(String key, Club home, Club away, TeamSheet homeSheet, TeamSheet awaySheet) {
        return new MatchFixture(key, home, away, KICK_OFF, MatchWeather.DRY, false, homeSheet, awaySheet, List.of(),
                List.of(), InjuryRules.current());
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:s" + seed);
    }

    @Test
    void theInstantPathPlaysAHalfTimeStepInTheSecondHalf() {
        Club home = MatchEngineContractTests.club(1, 100, 13);
        Club away = MatchEngineContractTests.club(2, 200, 13);
        TeamSheet homeSheet = MatchEngineContractTests.sheet(home);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        String before = homeSheet.getTactic().getStep("backs");
        int stayHome = TacticSteps.code("backs:stayHome");
        InstantMatchEngine ordered = new InstantMatchEngine(
                IntervalWords.hook(1L, null, Map.of(), null, c -> 0, List.of(stayHome)));
        InstantMatchEngine plain = new InstantMatchEngine(IntervalWords.hook(1L, null, Map.of(), null, c -> 0));
        InstantMatchEngine none = new InstantMatchEngine(
                IntervalWords.hook(1L, null, Map.of(), null, c -> 0, List.of()));
        com.rndmodgames.futtoboru.data.Tactic second = null;
        for (int seed = 0; seed < 8; seed++) {
            MatchFixture f = fixture("s" + seed, home, away, homeSheet, awaySheet);
            MatchOutcome withStep = ordered.play(f, stream(seed));
            MatchOutcome without = plain.play(f, stream(seed));
            assertEquals(without.halfTime(), withStep.halfTime(), "the first half never moves");
            second = withStep.interval().homeTactic();
            assertEquals("stayHome", second.getStep("backs"), "the step is in force");
            assertNull(withStep.interval().awayTactic(), "the AI side is untouched");
            assertNull(without.interval().homeTactic(), "no step: no tactic changed");
            MatchOutcome empty = none.play(f, stream(seed));
            assertEquals(without.homeGoals(), empty.homeGoals());
            assertEquals(without.awayGoals(), empty.awayGoals());
        }
        // the second half's multipliers follow the step (deep line: less attack, more defence)
        TacticContext ctx = TacticContext.of(KICK_OFF);
        TacticCatalogue.Factors stepped = InstantMatchEngine.tactic(TacticCompiler.compile(second, ctx), 2, false,
                false, false, TacticCatalogue.Factors.NEUTRAL);
        TacticCatalogue.Factors sheet = InstantMatchEngine.tactic(TacticCompiler.compile(homeSheet.getTactic(), ctx),
                2, false, false, false, TacticCatalogue.Factors.NEUTRAL);
        assertTrue(stepped.attack() < sheet.attack() && stepped.defence() > sheet.defence(),
                stepped + " against " + sheet);
        assertEquals(before, homeSheet.getTactic().getStep("backs"), "the sheet itself is not changed");
    }
}
