package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-SQUIBS: the excursion rule, squibs only on excursion days, in the away pocket, a closed form of the seed. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class SquibsTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final LocalDateTime DAY_1895 = LocalDateTime.of(1895, 2, 9, 15, 0);
    private static final LocalDate D1895 = DAY_1895.toLocalDate();

    private static MatchViewer viewer(LocalDateTime day, long seed, boolean neutral, String... kinds) {
        MatchViewer v = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), day, seed);
        v.setAtmosphere(AtmosphereContext.plain(day.toLocalDate(), LocalTime.of(day.getHour(), day.getMinute()),
                "england", kinds), ERA);
        v.view().setCrowdNeutral(neutral);
        v.view().setMatchState(0.0, 1, 0, 0, false);
        return v;
    }

    private static Squibs run(MatchViewer v, double seconds, int awayGoalsAtEnd) {
        for (int f = 0; f < seconds * 60; f++) {
            if (f == (int) (seconds * 30) && awayGoalsAtEnd > 0) {
                v.view().setMatchState(0.3, 1, 0, awayGoalsAtEnd, false);
            }
            v.frame(1.0 / 60);
        }
        return v.world().engine().getSystem(VfxEventPass.class).squibs();
    }

    // ---- the rule ----------------------------------------------------------------------------------------------------

    @Test
    void aCupTieFarAwayIsAnExcursionAndALocalFriendlyIsNot() {
        assertTrue(AwayExcursion.is(D1895, Match.CUP_MATCH, false, 180, false), "a cup tie far away");
        assertTrue(AwayExcursion.is(D1895, Match.LEAGUE_MATCH, false, 260, false), "a long rail trip");
        assertTrue(AwayExcursion.is(D1895, Match.LEAGUE_MATCH, false, 8, true), "a derby");
        assertFalse(AwayExcursion.is(D1895, Match.FRIENDLY_MATCH, false, 300, false), "a friendly never");
        assertFalse(AwayExcursion.is(D1895, Match.LEAGUE_MATCH, false, 30, false), "a short league trip");
        assertFalse(AwayExcursion.is(D1895, Match.CUP_MATCH, false, 5, false), "a local cup tie");
        assertFalse(AwayExcursion.is(D1895, Match.CUP_MATCH, true, 300, false), "a neutral ground has no away end");
        assertFalse(AwayExcursion.is(D1895, Match.CUP_MATCH, false, Double.NaN, false), "unknown distance");
    }

    @Test
    void theRuleHasNoDateOfItsOwn() { // D80: the date gate is the fireworks-squibs era row
        assertTrue(AwayExcursion.is(LocalDate.of(1888, 9, 8), Match.CUP_MATCH, false, 300, true));
        assertFalse(AwayExcursion.is(null, Match.CUP_MATCH, false, 300, false));
    }

    @Test
    void theKindIsStampedOnlyWhereTheRuleSaysAndWithoutClubsNone() {
        Match m = new Match();
        m.setMatchType(Match.CUP_MATCH);
        m.setMatchDateTime(DAY_1895);
        assertFalse(AtmosphereContext.of(m, "g", "england", 10000, 0).eventKinds().contains(AwayExcursion.KIND),
                "no clubs, no excursion");
    }

    @Test
    void theRowIsActiveFrom1893OnlyOnAnExcursion() {
        java.util.Set<String> kinds = java.util.Set.of("cup", AwayExcursion.KIND);
        assertTrue(ERA.allow(Squibs.EFFECT, D1895, "england", kinds).allowed());
        assertFalse(ERA.allow(Squibs.EFFECT, LocalDate.of(1892, 12, 31), "england", kinds).allowed());
        assertFalse(ERA.allow(Squibs.EFFECT, D1895, "england", java.util.Set.of("cup")).allowed());
    }

    // ---- the view ----------------------------------------------------------------------------------------------------

    @Test
    void squibsGoOffAtKickOffOnAnExcursionDay() {
        Squibs s = run(viewer(DAY_1895, 5L, false, "league", AwayExcursion.KIND), 4, 0);
        assertTrue(s.pushed() >= Squibs.BASE, "a volley at kick-off: " + s.pushed());
    }

    @Test
    void noSquibsOnAPlainDayABeforeTheEraOrNeutralGround() {
        assertEquals(0, run(viewer(DAY_1895, 5L, false, "league"), 4, 1).pushed(), "not an excursion");
        assertEquals(0, run(viewer(LocalDateTime.of(1892, 2, 9, 15, 0), 5L, false, "league", AwayExcursion.KIND), 4, 1)
                .pushed(), "before 1893");
        assertEquals(0, run(viewer(DAY_1895, 5L, true, "cup", AwayExcursion.KIND), 4, 1).pushed(), "neutral ground");
    }

    @Test
    void anAwayGoalLetsOffAnotherVolleyButAHomeGoalDoesNot() {
        Squibs kickOff = run(viewer(DAY_1895, 5L, false, "league", AwayExcursion.KIND), 6, 0);
        Squibs goal = run(viewer(DAY_1895, 5L, false, "league", AwayExcursion.KIND), 6, 1);
        assertTrue(goal.pushed() > kickOff.pushed(), "away goal " + goal.pushed() + " vs " + kickOff.pushed());
        MatchViewer home = viewer(DAY_1895, 5L, false, "league", AwayExcursion.KIND);
        for (int f = 0; f < 360; f++) {
            if (f == 180) {
                home.view().setMatchState(0.3, 1, 1, 0, false);
            }
            home.frame(1.0 / 60);
        }
        assertEquals(kickOff.pushed(), home.world().engine().getSystem(VfxEventPass.class).squibs().pushed());
    }

    @Test
    void everySquibStandsInTheAwayPocketBehindThePlusXGoal() {
        var g = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), DAY_1895, 1L).view().pitch();
        double[] at = new double[4];
        for (long seed = 1; seed < 20; seed++) {
            for (int v = 0; v < 4; v++) {
                for (int i = 0; i < Squibs.BASE + Squibs.MAX_EXTRA; i++) {
                    Squibs.squib(seed, v, i, g, at);
                    assertTrue(at[1] >= g.halfLength() + Squibs.POCKET_FROM_M
                            && at[1] <= g.halfLength() + Squibs.POCKET_FROM_M + Squibs.POCKET_DEPTH_M, "x " + at[1]);
                    assertTrue(Math.abs(at[2]) < g.halfWidth() && at[3] >= 1.6 && at[3] <= 3.8);
                    assertTrue(at[0] >= 0 && at[0] <= Squibs.SPREAD_SECONDS);
                    assertTrue(CrowdLayout.homeShareAt(at[1], g.halfLength(), false) < 0.5, "away section");
                }
            }
        }
    }

    @Test
    void hashGivesVarietyAndTheSameSeedTheSameSquibs() {
        var g = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), DAY_1895, 1L).view().pitch();
        double[] a = new double[4];
        double[] b = new double[4];
        Squibs.squib(3L, 0, 0, g, a);
        Squibs.squib(3L, 0, 0, g, b);
        assertArrayEquals(a, b);
        Squibs.squib(3L, 0, 1, g, b);
        assertTrue(a[1] != b[1] || a[2] != b[2], "two squibs differ");
        long[] prints = new long[2];
        for (int k = 0; k < 2; k++) {
            MatchViewer v = viewer(DAY_1895, 9L, false, "league", AwayExcursion.KIND);
            run(v, 3, 0);
            prints[k] = v.world().engine().getSystem(ParticlePass.class).fingerprint();
        }
        assertEquals(prints[0], prints[1], "the same match shows the same squibs");
    }

    @Test
    void theCatalogueHoldsTheSquibEmitters() {
        VfxCatalog c = VfxCatalog.load();
        assertTrue(c.emitter(VfxCatalog.Event.SQUIB_CRACK, VfxCatalog.Ground.DRY).emissive);
        assertTrue(c.emitter(VfxCatalog.Event.SQUIB_SMOKE, VfxCatalog.Ground.DRY) != null);
    }
}
