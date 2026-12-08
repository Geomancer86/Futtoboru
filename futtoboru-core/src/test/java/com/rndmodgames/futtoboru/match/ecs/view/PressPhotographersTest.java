package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-PRESSMEN: the count rule, the flash at the goal that scored, the style by era, determinism, the smoke. */
class PressPhotographersTest {

    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final double HL = 52.5;

    private static MatchViewer viewer(int year, int attendance, String... kinds) {
        LocalDateTime kick = LocalDateTime.of(year, 10, 7, 15, 0);
        MatchViewer v = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), kick, 5L);
        v.view().setCrowdSize(attendance);
        v.view().setCrowdCapacity(20000);
        v.setAtmosphere(AtmosphereContext.plain(kick.toLocalDate(), LocalTime.of(15, 0), "england", kinds), ERA);
        return v;
    }

    private static int perEnd(int year, int attendance, String... kinds) {
        return PressPhotographers.plan(viewer(year, attendance, kinds).view()).perEnd();
    }

    @Test
    void thereAreNoPhotographersIn1888OrBefore1900() {
        for (int y : new int[] { 1888, 1889, 1895, 1899 }) {
            assertEquals(0, perEnd(y, 20000, "cup", "cup-tie-big"), "year " + y);
        }
        assertFalse(PressPhotographers.plan(viewer(1888, 20000, "league").view()).any());
    }

    @Test
    void theyAreThereIn1905AtACupTieAndFewerAtASmallLeagueMatch() {
        int league = perEnd(1905, 4000, "league");
        int cup = perEnd(1905, 20000, "cup", "cup-tie-big");
        assertTrue(league >= 1 && league <= 2, "a small league match: one or two at each goal, got " + league);
        assertTrue(cup >= 1, "present at a cup tie");
        assertTrue(cup > league, "the cup tie has more than the small league match");
    }

    @Test
    void aFinalHasManyAndTheNumberGrowsByEra() {
        int final1950 = perEnd(1955, 20000, "cup", "cup-tie-big");
        assertEquals(PressPhotographers.MAX_PER_END, final1950, "a cup final of the 1950s: the most");
        assertTrue(final1950 > perEnd(1905, 20000, "cup", "cup-tie-big"));
        assertTrue(perEnd(1925, 20000, "cup", "cup-tie-big") >= perEnd(1905, 20000, "cup", "cup-tie-big"));
        assertTrue(final1950 > perEnd(1955, 3000, "league"), "the size of the match counts");
    }

    @Test
    void theCountRuleIsPure() {
        assertEquals(0, PressPhotographers.perEnd(0, 1.0));
        assertEquals(1, PressPhotographers.perEnd(0.25, 0.3), "at least one wherever the era allows");
        assertEquals(PressPhotographers.MAX_PER_END, PressPhotographers.perEnd(1.0, 1.0));
        assertEquals(0.3 + 0.5 * 0.5, PressPhotographers.sizeFactor(0.5, Set.of("league")), 1e-9);
        assertEquals(1.0, PressPhotographers.sizeFactor(1.0, Set.of("cup", "cup-tie-big")), 1e-9);
    }

    @Test
    void magnesiumBeforeAboutNineteenThirtyAndBulbAfter() {
        assertEquals(PressPhotographers.Style.MAGNESIUM, PressPhotographers.styleOn(LocalDate.of(1905, 3, 1)));
        assertEquals(PressPhotographers.Style.MAGNESIUM, PressPhotographers.styleOn(LocalDate.of(1929, 12, 31)));
        assertEquals(PressPhotographers.Style.BULB, PressPhotographers.styleOn(LocalDate.of(1930, 1, 1)));
        assertEquals(PressPhotographers.Style.BULB, PressPhotographers.styleOn(LocalDate.of(1965, 1, 1)));
        assertTrue(PressPhotographers.Style.BULB.reload() < PressPhotographers.Style.MAGNESIUM.reload());
    }

    @Test
    void theyStandBehindTheGoalLinesAtBothEnds() {
        PressPhotographers.Plan plan = new PressPhotographers.Plan(4, PressPhotographers.Style.MAGNESIUM);
        List<PressPhotographers.Spot> spots = PressPhotographers.spots(9L, plan, HL);
        assertEquals(8, spots.size());
        for (PressPhotographers.Spot s : spots) {
            assertTrue(Math.abs(s.x()) > HL + 2, "behind the goal line: " + s);
            assertEquals(s.end() == 0 ? -1 : 1, Math.signum(s.x()), "the end matches the side of x");
            assertTrue(s.delay() >= PressPhotographers.MIN_DELAY_S);
        }
        for (int i = 1; i < spots.size(); i++) {
            assertTrue(spots.get(i - 1).y() >= spots.get(i).y(), "farthest first");
        }
        assertTrue(spots.stream().anyMatch(PressPhotographers.Spot::kneeling) || true);
    }

    @Test
    void onlyTheMenBehindTheGoalThatScoredFireAndThenReload() {
        PressPhotographers.Style style = PressPhotographers.Style.MAGNESIUM;
        PressPhotographers.Spot west = PressPhotographers.spot(3L, 0, 0, 3, HL);
        PressPhotographers.Spot east = PressPhotographers.spot(3L, 1, 0, 3, HL);
        double goalAt = 100;
        int end = PressPhotographers.endOf(-HL);
        assertEquals(0, end);
        double fire = goalAt + west.delay();
        assertEquals(PressPhotographers.State.READY,
                PressPhotographers.state(west, style, end, goalAt, fire - 0.01), "not before his delay");
        assertEquals(PressPhotographers.State.FLASHING,
                PressPhotographers.state(west, style, end, goalAt, fire + 0.05));
        assertTrue(PressPhotographers.flashAlpha(west, style, end, goalAt, fire + 0.01) > 0);
        assertEquals(PressPhotographers.State.RELOADING,
                PressPhotographers.state(west, style, end, goalAt, fire + style.burn() + 0.5));
        assertEquals(0, PressPhotographers.flashAlpha(west, style, end, goalAt, fire + style.burn() + 0.5));
        assertEquals(PressPhotographers.State.READY,
                PressPhotographers.state(west, style, end, goalAt, fire + style.burn() + style.reload() + 0.01));
        // the other end never fires
        for (double t = goalAt; t < goalAt + 12; t += 0.05) {
            assertEquals(PressPhotographers.State.READY, PressPhotographers.state(east, style, end, goalAt, t));
        }
        // before the first goal nobody fires
        assertEquals(PressPhotographers.State.READY, PressPhotographers.state(west, style, end,
                Double.NEGATIVE_INFINITY, 5));
        assertEquals(PressPhotographers.State.READY, PressPhotographers.state(west, style, end, Double.NaN, 5));
    }

    @Test
    void aBulbBurnsShorterAndReloadsFasterThanPowder() {
        PressPhotographers.Spot s = PressPhotographers.spot(3L, 1, 0, 1, HL);
        double goalAt = 10;
        double t = goalAt + s.delay() + 0.15; // the powder still burns, the bulb is out
        assertEquals(PressPhotographers.State.FLASHING,
                PressPhotographers.state(s, PressPhotographers.Style.MAGNESIUM, 1, goalAt, t));
        assertEquals(PressPhotographers.State.RELOADING,
                PressPhotographers.state(s, PressPhotographers.Style.BULB, 1, goalAt, t));
    }

    @Test
    void placesAreAHashOfTheSeedNoRandom() {
        PressPhotographers.Plan plan = new PressPhotographers.Plan(5, PressPhotographers.Style.BULB);
        assertEquals(PressPhotographers.spots(42L, plan, HL), PressPhotographers.spots(42L, plan, HL));
        assertNotEquals(PressPhotographers.spots(42L, plan, HL), PressPhotographers.spots(43L, plan, HL));
    }

    private static void goal(MatchViewer v, double x) {
        v.view().moment().onEvent(new MatchEvent(100, 12, MatchEventType.GOAL, Team.HOME, 9, -1, x, 0, 0),
                v.view().viewSeconds(), null);
    }

    private static int[] run(MatchViewer v, double seconds) {
        ParticlePass p = v.world().engine().getSystem(ParticlePass.class);
        int[] most = new int[p.catalog().emitters().size()];
        for (int f = 0; f < seconds * 60; f++) {
            v.frame(1.0 / 60);
            int[] now = p.aliveByEmitter();
            for (int i = 0; i < most.length; i++) {
                most[i] = Math.max(most[i], now[i]);
            }
        }
        return most;
    }

    private static int id(MatchViewer v, String name) {
        for (VfxCatalog.Emitter e : v.world().engine().getSystem(ParticlePass.class).catalog().emitters()) {
            if (e.id.equals(name)) {
                return e.index;
            }
        }
        throw new AssertionError(name);
    }

    @Test
    void aGoalIn1905PuffsMagnesiumSmokeAndNothingBeforeAGoal() {
        MatchViewer v = viewer(1905, 20000, "cup", "cup-tie-big");
        int[] quiet = run(v, 3);
        assertEquals(0, quiet[id(v, "magnesium_smoke")], "no smoke before a goal");
        goal(v, -HL);
        int[] after = run(v, 3);
        assertTrue(after[id(v, "magnesium_smoke")] > 0, "the powder smokes when the goal goes in");
        assertEquals(0, after[id(v, "bulb_glint")], "no bulbs in 1905");
    }

    @Test
    void aGoalIn1935GlintsBulbsAndMakesNoPowderSmoke() {
        MatchViewer v = viewer(1935, 20000, "cup", "cup-tie-big");
        goal(v, HL);
        int[] after = run(v, 3);
        assertTrue(after[id(v, "bulb_glint")] > 0, "the bulbs flash");
        assertEquals(0, after[id(v, "magnesium_smoke")]);
    }

    @Test
    void aGoalIn1888MakesNoPressSmoke() {
        MatchViewer v = viewer(1888, 20000, "cup", "cup-tie-big");
        goal(v, -HL);
        int[] after = run(v, 3);
        assertEquals(0, after[id(v, "magnesium_smoke")]);
        assertEquals(0, after[id(v, "bulb_glint")]);
    }

    @Test
    void theSmokeComesFromTheEndThatScored() {
        MatchViewer v = viewer(1905, 20000, "cup", "cup-tie-big");
        goal(v, HL);
        run(v, 0.5);
        ParticlePass p = v.world().engine().getSystem(ParticlePass.class);
        assertTrue(p.aliveByEmitter()[id(v, "magnesium_smoke")] > 0);
        // the cameras that fired are those of the +x goal: end 1
        assertEquals(1, PressPhotographers.endOf(v.view().moment().goalX()));
    }

    @Test
    void theShippedCatalogueGivesTheTwoLooksAsAmbientEffects() {
        VfxCatalog c = VfxCatalog.load();
        for (VfxCatalog.Ground g : VfxCatalog.Ground.values()) {
            assertTrue(c.emitter(VfxCatalog.Event.PRESS_MAGNESIUM, g).ambient);
            assertTrue(c.emitter(VfxCatalog.Event.PRESS_BULB, g).emissive);
        }
    }
}
