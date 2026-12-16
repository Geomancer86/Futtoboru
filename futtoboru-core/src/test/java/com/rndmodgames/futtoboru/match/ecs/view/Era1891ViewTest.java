package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;

/**
 * ERA-1891-VIEW, headless: the viewer follows the Laws of the season. Goal nets and the referee on the field with two
 * linesmen come in with 1891-92 (the era table), never before; a match world draws its own three officials as actors
 * (placed by the season's Laws), so the touchline adds no second referee or extra linesmen; a world without them keeps
 * the touchline stand-ins of the season. The view never touches the simulation.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class Era1891ViewTest {

    private static final LocalDate UMPIRE_DAY = LocalDate.of(1890, 9, 6);
    private static final LocalDate LAST_UMPIRE_DAY = LocalDate.of(1891, 8, 31);
    private static final LocalDate LINESMEN_DAY = LocalDate.of(1891, 9, 5);
    private static final AtmosphereEra ATMOSPHERE = GameData.loadDefault().atmosphere();

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    @Test
    void netsAndTheRefereeOnTheFieldComeInWith1891To92() {
        assertFalse(EraRules.goalNets(UMPIRE_DAY), "no nets in 1890-91");
        assertFalse(EraRules.goalNets(LAST_UMPIRE_DAY), "none the day before");
        assertTrue(EraRules.goalNets(LINESMEN_DAY), "nets from 1891-92");
        assertFalse(EraRules.refereeOnField(null), "no date: 1888-89");
        assertFalse(EraRules.refereeOnField(UMPIRE_DAY));
        assertFalse(EraRules.refereeOnField(LAST_UMPIRE_DAY));
        assertTrue(EraRules.refereeOnField(LINESMEN_DAY));
        assertEquals(RulesProfile.forSeason(1890).refereeOnField(), EraRules.refereeOnField(UMPIRE_DAY),
                "the viewer's era agrees with the engine's Laws");
        assertEquals(RulesProfile.forSeason(1891).refereeOnField(), EraRules.refereeOnField(LINESMEN_DAY));
        assertFalse(new ViewFrame(com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality.load()).nets(),
                "a frame has no nets until the match day says so");
    }

    /** {@link ViewPassesTest#world()} with the three officials as the engine spawns them (referee, two club men). */
    private static MatchWorld worldWithOfficials() {
        MatchWorld w = ViewPassesTest.world();
        int k = 0;
        for (Entity e : w.engine().getEntities()) {
            IdentityComponent id = e.getComponent(IdentityComponent.class);
            if (id == null || id.role != SpawnRole.OFFICIAL) {
                continue;
            }
            e.add(k == 0 ? new OfficialComponent(OfficialComponent.REFEREE, null, 1, 0, 0, -12)
                    : new OfficialComponent(OfficialComponent.UMPIRE, k == 1 ? Team.HOME : Team.AWAY, 1, 0.2,
                            k == 1 ? -25 : 25, k == 1 ? -36 : 36));
            k++;
        }
        assertEquals(3, k);
        return w;
    }

    private static TouchlineLife.Plan plan(MatchWorld w, LocalDate day) {
        MatchViewer v = ViewPassesTest.viewer(w);
        v.view().setAtmosphere(AtmosphereContext.plain(day, LocalTime.of(15, 30), "england", "league"),
                ATMOSPHERE);
        return w.engine().getSystem(TouchlinePass.class).plan();
    }

    @Test
    void aMatchWorldDrawsItsOwnOfficialsAndTheTouchlineAddsNoSecondCrew() {
        ArtGuard.forbid(true);
        for (LocalDate day : new LocalDate[] { UMPIRE_DAY, LINESMEN_DAY }) {
            MatchWorld w = worldWithOfficials();
            TouchlineLife.Plan p = plan(w, day);
            assertTrue(w.engine().getSystem(TouchlinePass.class).hasOfficialActors());
            assertFalse(p.umpires(), day + ": no second referee off the pitch");
            assertFalse(p.linesmen(), day + ": no extra linesmen");
            assertTrue(TouchlineLife.figures(p, 7, 52, 34, 0.5, 10).stream()
                    .noneMatch(f -> f.kind() == TouchlineLife.Kind.REFEREE || f.kind() == TouchlineLife.Kind.LINESMAN));
        }
    }

    @Test
    void aWorldWithoutOfficialsKeepsTheSeasonsTouchlineStandIns() {
        TouchlineLife.Plan before = plan(ViewPassesTest.world(), UMPIRE_DAY);
        assertTrue(before.umpires(), "1890-91: the referee stands off the pitch");
        assertFalse(before.linesmen());
        TouchlineLife.Plan after = plan(ViewPassesTest.world(), LINESMEN_DAY);
        assertFalse(after.umpires());
        assertTrue(after.linesmen(), "1891-92: two linesmen on the touchline");
    }

    @Test
    void theViewerRunsHeadlessWithTheOfficialsAndTheNetsAndNeverTouchesTheMatch() {
        MatchWorld headless = worldWithOfficials();
        headless.runTicks(30);
        MatchWorld w = worldWithOfficials();
        MatchViewer v = ViewPassesTest.viewer(w);
        v.view().setAtmosphere(AtmosphereContext.plain(LINESMEN_DAY, LocalTime.of(15, 30), "england", "league"),
                ATMOSPHERE);
        v.view().setNets(EraRules.goalNets(LINESMEN_DAY));
        ArtGuard.forbid(true);
        while (w.tickCount() < 30) {
            v.frame(1.0 / 60);
        }
        assertTrue(v.view().nets());
        assertFalse(w.engine().getSystem(TouchlinePass.class).plan().linesmen());
        assertEquals(headless.stateHash(), w.stateHash(), "the view never touches the simulation");
    }
}
