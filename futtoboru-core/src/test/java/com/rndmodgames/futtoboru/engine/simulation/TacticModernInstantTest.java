package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.AiLeanings;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;

/**
 * TAC66-29 (CAL-WATCH, small and seeded): the instant result answers the modern tactics in the direction the ECS effect
 * tests show (SweeperEcsEffectTest, ManMarkingEcsEffectTest, OverlapEcsEffectTest, InterchangeEcsEffectTest,
 * SpoilingEcsEffectTest, PlannedSetPiecesTest). Paired matches (same seeds, only the home tactic differs) in 1967; no
 * calibration bands. Numbers are placeholders (D30); the assertions are signs.
 */
@org.junit.jupiter.api.Tag("slow")
class TacticModernInstantTest {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1967, 9, 9, 15, 0);
    private static final int N = 4000;

    /** home goals for, against and the squared goal difference over N paired matches. */
    private static int[] play(TeamShape shape, Consumer<Tactic> change, Consumer<TeamSheet> onSheet) {
        InstantMatchEngine engine = new InstantMatchEngine();
        int gf = 0;
        int ga = 0;
        long sq = 0;
        for (int i = 0; i < N; i++) {
            Club home = MatchEngineContractTests.club(1, 100, 13);
            Club away = MatchEngineContractTests.club(2, 200, 13);
            TeamSheet hs = MatchEngineContractTests.sheet(home);
            Tactic t = Tactic.fromLegacy("t1", shape, ClubStyle.COMBINATION, KICK_OFF);
            change.accept(t);
            hs.applyTactic(t);
            onSheet.accept(hs);
            MatchFixture f = new MatchFixture("mod" + i, home, away, KICK_OFF, MatchWeather.DRY, false, hs,
                    MatchEngineContractTests.sheet(away), java.util.List.of(), java.util.List.of(),
                    InjuryRules.current());
            MatchOutcome o = engine.play(f, RandomSource.seeded(4200 + i).fork("match:mod" + i));
            gf += o.homeGoals();
            ga += o.awayGoals();
            long d = o.homeGoals() - o.awayGoals();
            sq += d * d;
        }
        return new int[] {gf, ga, (int) sq};
    }

    private static int[] play(TeamShape shape, Consumer<Tactic> change) {
        return play(shape, change, s -> {
        });
    }

    private static TacticEffect compile(Tactic t) {
        return TacticCompiler.compile(t, TacticContext.of(KICK_OFF));
    }

    @Test
    void shapesAnswerTheirEra() {
        int[] fourTwoFour = play(TeamShape.FOUR_TWO_FOUR, t -> {
        });
        // libero line: fewer conceded and fewer scored than the open 4-2-4 (the libero takes the balls behind the line)
        int[] libero = play(TeamShape.ONE_THREE_THREE_THREE, t -> {
        });
        assertTrue(libero[1] < fourTwoFour[1], "libero line concedes fewer: " + libero[1] + " vs " + fourTwoFour[1]);
        assertTrue(libero[0] < fourTwoFour[0], "and scores fewer: " + libero[0] + " vs " + fourTwoFour[0]);
        // wingless 4-4-2 is the safer shape beside 4-2-4
        int[] wingless = play(TeamShape.FOUR_FOUR_TWO, t -> {
        });
        assertTrue(wingless[1] < fourTwoFour[1], "wingless 4-4-2 concedes fewer: " + wingless[1]);
        assertTrue(wingless[0] < fourTwoFour[0], "and scores fewer: " + wingless[0]);
        // W-M against the 2-3-5: surer at the back, a touch less forward
        int[] twoThreeFive = play(TeamShape.TWO_THREE_FIVE, t -> {
        });
        int[] wm = play(TeamShape.W_M, t -> {
        });
        assertTrue(wm[1] < twoThreeFive[1], "W-M concedes fewer: " + wm[1] + " vs " + twoThreeFive[1]);
        // fluid 4-3-3 beside the 4-2-4: the shape steps give it the safer midfield
        int[] fourThreeThree = play(TeamShape.FOUR_THREE_THREE, t -> {
        });
        assertTrue(fourThreeThree[1] < fourTwoFour[1], "4-3-3 concedes fewer: " + fourThreeThree[1]);
    }

    @Test
    void liberoAndStopperRolesLowerGoalsAgainst() {
        int[] base = play(TeamShape.FOUR_TWO_FOUR, t -> {
        });
        int[] libero = play(TeamShape.FOUR_TWO_FOUR, t -> t.setRole(2, "sweeper"));
        assertTrue(libero[1] < base[1], "a libero lets in fewer: " + libero[1] + " vs " + base[1]);
        assertTrue(libero[0] < base[0], "and costs a little going forward: " + libero[0] + " vs " + base[0]);
        int[] stopper = play(TeamShape.FOUR_TWO_FOUR, t -> t.setRole(2, "stopper"));
        assertTrue(stopper[1] < base[1], "a stopper lets in fewer: " + stopper[1] + " vs " + base[1]);
    }

    @Test
    void manMarkingNamedMarkerLowersGoalsAgainst() {
        int[] base = play(TeamShape.FOUR_TWO_FOUR, t -> {
        });
        int[] marked = play(TeamShape.FOUR_TWO_FOUR, t -> {
        }, hs -> {
            Long marker = hs.getPlayerId(2);
            Long target = hs.getPlayerId(3);
            hs.setSetPieceTakers(new SetPieceTakers(null, null, null, marker, target));
        });
        assertTrue(marked[1] < base[1], "a man-marker lets in fewer: " + marked[1] + " vs " + base[1]);
        assertTrue(marked[0] < base[0], "and is a little less free: " + marked[0] + " vs " + base[0]);
        // before the dated row nothing moves: the marker is read from its season
        assertEquals(1.0, MarkerSkill.factors(null, 1957, false)[1]);
    }

    @Test
    void overlappingFullBacksGoForwardAndLeaveSpace() {
        int[] stay = play(TeamShape.FOUR_TWO_FOUR, t -> t.setStep("fullBacks", "stay"));
        int[] overlap = play(TeamShape.FOUR_TWO_FOUR, t -> t.setStep("fullBacks", "overlap"));
        assertTrue(overlap[0] > stay[0], "overlap scores more: " + overlap[0] + " vs " + stay[0]);
        assertTrue(overlap[1] > stay[1], "and leaves the space behind: " + overlap[1] + " vs " + stay[1]);
        int[] role = play(TeamShape.FOUR_TWO_FOUR, t -> t.setRole(1, "overlap"));
        int[] roleStay = play(TeamShape.FOUR_TWO_FOUR, t -> t.setRole(1, "stay-back"));
        assertTrue(role[0] > roleStay[0], "the overlap role scores more: " + role[0] + " vs " + roleStay[0]);
    }

    @Test
    void fluidInterchangeGoesForwardEarlyAndTires() {
        Tactic hold = Tactic.fromLegacy("t", TeamShape.FOUR_THREE_THREE, ClubStyle.COMBINATION, KICK_OFF);
        Tactic fluid = Tactic.fromLegacy("t", TeamShape.FOUR_THREE_THREE, ClubStyle.COMBINATION, KICK_OFF);
        fluid.setStep("interchange", "fluid");
        TacticEffect h = compile(hold);
        TacticEffect f = compile(fluid);
        assertTrue(f.instant(1, false, false, false).attack() > h.instant(1, false, false, false).attack());
        assertTrue(f.instant(2, false, false, false).attack() < f.instant(1, false, false, false).attack(),
                "the side tires in the second half");
        assertTrue(f.variance() > h.variance(), "a wider day");
        int[] holding = play(TeamShape.FOUR_THREE_THREE, t -> {
        });
        int[] fluidPlay = play(TeamShape.FOUR_THREE_THREE, t -> t.setStep("interchange", "fluid"));
        assertTrue(fluidPlay[2] > holding[2], "a more open day: " + fluidPlay[2] + " vs " + holding[2]);
    }

    @Test
    void spoilingWhenAheadStallsTheGame() {
        int[] playOn = play(TeamShape.FOUR_FOUR_TWO, t -> t.setStep("leadPlay", "playOn"));
        int[] spoil = play(TeamShape.FOUR_FOUR_TWO, t -> t.setStep("leadPlay", "spoil"));
        assertTrue(spoil[0] < playOn[0], "a side that spoils scores fewer: " + spoil[0] + " vs " + playOn[0]);
        assertTrue(spoil[0] + spoil[1] < playOn[0] + playOn[1], "fewer goals in all");
    }

    @Test
    void plannedCornersAttackAndDefendingSetUpsAreOpenFrom1958() {
        int[] asTaker = play(TeamShape.FOUR_TWO_FOUR, t -> {
        });
        int[] near = play(TeamShape.FOUR_TWO_FOUR, t -> t.setStep("corners", "nearPost"));
        assertTrue(near[0] > asTaker[0], "a near-post routine scores more: " + near[0] + " vs " + asTaker[0]);
        Tactic zonal = Tactic.fromLegacy("t", TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION, KICK_OFF);
        zonal.setStep("cornerDefence", "zonal");
        TacticEffect e = compile(zonal);
        // TAC66-27b reopened the corner set-ups from 1958 (they play on both engines): a 1967 side keeps zonal
        assertEquals("zonal", e.step("cornerDefence"), "the defending set-up is open in 1967 (TAC66-27b)");
    }

    @Test
    void identitiesCompileToTheirSideAndMoveTheInstantResult() {
        LocalDate day = LocalDate.of(1966, 6, 1);
        AiLeanings.Identity racing = AiLeanings.loadDefault().identity("racing-club-avellaneda", day);
        assertNotNull(racing, "Racing 1966 is an identity row");
        Tactic plain = Tactic.fromLegacy("t", TeamShape.FOUR_TWO_FOUR, ClubStyle.COMBINATION, KICK_OFF);
        Tactic identity = plain.copy();
        racing.settings().forEach(identity::setStep);
        TacticContext ctx = TacticContext.neutral(1966);
        TacticEffect p = TacticCompiler.compile(plain, ctx);
        TacticEffect i = TacticCompiler.compile(identity, ctx);
        assertTrue(i.attack() > p.attack(), "overlapping, pressing Racing goes forward: " + i.attack());
        int[] base = play(TeamShape.FOUR_TWO_FOUR, t -> {
        });
        int[] racingPlay = play(TeamShape.FOUR_TWO_FOUR, t -> racing.settings().forEach(t::setStep));
        assertTrue(racingPlay[0] > base[0], "and scores more: " + racingPlay[0] + " vs " + base[0]);
    }

}
