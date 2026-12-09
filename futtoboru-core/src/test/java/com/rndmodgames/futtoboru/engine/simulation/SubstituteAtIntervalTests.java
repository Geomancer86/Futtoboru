package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * SUB-04 (D73, ERA_RULES_1946_1966 6.3): the substitute at the interval. Offered only where the rule allows him for the
 * man's reason and the bench is unused; the trainer advises him (every side, D31: an AI side takes him by the same
 * rule); a refused call falls back to the trainer's other advice; and he comes on at the change of ends.
 */
class SubstituteAtIntervalTests {

    private static final InstantSubstitutes.Rule INJURY = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1);
    private static final InstantSubstitutes.Rule KEEPER =
            new InstantSubstitutes.Rule(SubstituteReason.GOALKEEPER_INJURY, 1);
    private static final LocalDateTime POSTWAR = LocalDateTime.of(1965, 9, 4, 15, 0);
    private static final LocalDateTime PREWAR = LocalDateTime.of(1964, 9, 5, 15, 0);

    @AfterEach
    void restore() {
        EraTestOverride.clear();
    }

    private static Club club(long id, long firstPerson) {
        return MatchEngineContractTests.club(id, firstPerson, 13);
    }

    /** The best eleven with every fit reserve on the bench (or none). */
    private static TeamSheet sheet(Club club, boolean bench) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        if (bench) {
            List<Long> reserves = new ArrayList<>();
            for (Player p : TeamSheets.available(club)) {
                if (!s.isSelected(p.getId())) {
                    reserves.add(p.getId());
                }
            }
            s.setBench(reserves);
        }
        return s;
    }

    private static Long personAt(Club club, TeamSheet sheet, int slot) {
        return TeamSheets.squadById(club).get(sheet.getPlayerId(slot)).getPerson().getId();
    }

    private static MatchInjury passenger(Long person, int minute) {
        return new MatchInjury(person, InjuryKind.PASSENGER, minute, null, 7);
    }

    @Test
    void offeredOnlyWhenTheRuleAllowsHimForTheMansReason() {
        Club club = club(1, 100);
        TeamSheet sheet = sheet(club, true);
        Long back = personAt(club, sheet, 3);
        Long keeper = personAt(club, sheet, 0);
        List<MatchInjury> hurt = List.of(passenger(back, 20));

        InstantSubstitutes.AtInterval injury = InstantSubstitutes.atInterval(INJURY, sheet, club, hurt);
        assertTrue(injury.offers(back), "INJURY: a passenger may be replaced");
        assertEquals(1, injury.left());
        assertNull(injury.whyNotKey(back));

        InstantSubstitutes.AtInterval keeperOnly = InstantSubstitutes.atInterval(KEEPER, sheet, club, hurt);
        assertFalse(keeperOnly.offers(back), "GOALKEEPER_INJURY: not an outfield man");
        assertEquals("interval_sub_keeper_only", keeperOnly.whyNotKey(back), "the why line says so");
        assertTrue(InstantSubstitutes.atInterval(KEEPER, sheet, club, List.of(passenger(keeper, 20))).offers(keeper),
                "the hurt keeper may be replaced");

        InstantSubstitutes.AtInterval none = InstantSubstitutes.atInterval(InstantSubstitutes.Rule.NONE, sheet, club,
                hurt);
        assertSame(InstantSubstitutes.AtInterval.NONE, none, "no rule: nothing offered");
        assertNull(none.whyNotKey(back), "nothing to explain before the rule");

        // the bench used in the first half on a man carried off: nobody left
        List<MatchInjury> two = List.of(new MatchInjury(personAt(club, sheet, 5), InjuryKind.CARRIED_OFF, 10, null, 9),
                passenger(back, 20));
        InstantSubstitutes.AtInterval used = InstantSubstitutes.atInterval(INJURY, sheet, club, two);
        assertFalse(used.offers(back));
        assertEquals(0, used.left());
        assertEquals("interval_sub_none_left", used.whyNotKey(back));
        assertTrue(used.replaced().contains(personAt(club, sheet, 5)));

        assertFalse(InstantSubstitutes.atInterval(INJURY, sheet(club, false), club, hurt).offers(back),
                "no bench named");
    }

    @Test
    void theTrainerAdvisesTheSubstituteOnlyWhenOffered() {
        assertEquals(HurtCall.SUBSTITUTE, HurtMen.advice(95, true));
        assertEquals(HurtCall.KEEP, HurtMen.advice(95, false));
        assertEquals(HurtCall.SHORT, HurtMen.advice(10, false));
        assertEquals(0, HurtMen.risk(HurtCall.SUBSTITUTE));
        assertEquals(0, HurtMen.worth(HurtCall.SUBSTITUTE, 0.5));
    }

    @Test
    void theCaptainsBookNeverOffersTheSubstitute() {
        for (CaptainsBooks.ThenChoice c : CaptainsBooks.thenChoices()) {
            assertNotEquals(HurtCall.SUBSTITUTE, c.call());
        }
    }

    private static MatchFixture fixture(String key, Club home, Club away, LocalDateTime when, TeamSheet homeSheet,
            List<MatchInjury> homeHurt) {
        return new MatchFixture(key, home, away, when, MatchWeather.DRY, false, homeSheet, sheet(away, false),
                homeHurt, List.of(), InjuryRules.DEFAULTS);
    }

    @Test
    void anAiSideSendsOnTheSubstituteAtTheInterval() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home, true);
        Long back = personAt(home, sheet, 3);
        for (int seed = 0; seed < 20; seed++) {
            MatchFixture f = fixture("s" + seed, home, away, POSTWAR, sheet, List.of(passenger(back, 20)));
            MatchOutcome o = new InstantMatchEngine(IntervalWords.AI).play(f,
                    RandomSource.seeded(seed).fork("match:s" + seed));
            assertEquals(1, o.substitutions().size(), "the AI trainer sends on the substitute");
            Substitution s = o.substitutions().get(0);
            assertEquals(HurtMen.HALF, s.getMinute(), "at the change of ends");
            assertEquals(sheet.getPlayerId(3), s.getOffId());
            assertEquals(Substitution.Reason.INJURY, s.getReason());
            assertEquals(HurtCall.SUBSTITUTE, o.interval().homeCalls().get(back), "the call is the trainer's");
            assertEquals("SUBSTITUTE", o.homeInjuries().get(0).getCall(), "written on the record");
        }
    }

    @Test
    void theSecretaryMayKeepHimOnInstead() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home, true);
        Long back = personAt(home, sheet, 3);
        MatchFixture f = fixture("k", home, away, POSTWAR, sheet, List.of(passenger(back, 20)));
        MatchOutcome kept = new InstantMatchEngine(IntervalWords.hook(1L, null, Map.of(back, HurtCall.KEEP)))
                .play(f, RandomSource.seeded(3).fork("match:k"));
        assertTrue(kept.substitutions().isEmpty(), "kept on: the bench stays unused");
        assertEquals(HurtCall.KEEP, kept.interval().homeCalls().get(back));
    }

    @Test
    void noSubstituteBeforeTheRuleEvenWhenAsked() {
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home, true);
        Long back = personAt(home, sheet, 3);
        MatchFixture f = fixture("p", home, away, PREWAR, sheet, List.of(passenger(back, 20)));
        MatchOutcome o = new InstantMatchEngine(IntervalWords.hook(1L, null, Map.of(back, HurtCall.SUBSTITUTE)))
                .play(f, RandomSource.seeded(4).fork("match:p"));
        assertTrue(o.substitutions().isEmpty(), "1964: no substitutes");
        HurtCall call = o.interval().homeCalls().get(back);
        assertNotEquals(HurtCall.SUBSTITUTE, call, "the refused call falls to the trainer's other advice");
        assertSame(InstantSubstitutes.AtInterval.NONE, InstantSubstitutes.atInterval(f, true));
    }

    @Test
    void theFirstHalfStandsWhenTheSubstituteComesOn() {
        EraTestOverride.load(EraTestOverride.withSubstitutes(1, "INJURY"));
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home, true);
        Long back = personAt(home, sheet, 3);
        for (int seed = 0; seed < 20; seed++) {
            MatchFixture f = fixture("h" + seed, home, away, POSTWAR, sheet, List.of(passenger(back, 30)));
            MatchOutcome sub = new InstantMatchEngine(IntervalWords.AI).play(f,
                    RandomSource.seeded(seed).fork("match:h" + seed));
            MatchOutcome kept = new InstantMatchEngine(IntervalWords.hook(1L, null, Map.of(back, HurtCall.KEEP)))
                    .play(f, RandomSource.seeded(seed).fork("match:h" + seed));
            assertEquals(kept.halfTime(), sub.halfTime(), "the first half is the same draw for draw, seed " + seed);
        }
    }
}
