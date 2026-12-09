package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.laws.OfficialComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;

/**
 * ECS-REF-NAMES, headless: the name labels over the officials carry the referee's and the umpires' names in the
 * viewer's official order, the man under the pointer adds what he is, and the simulation is untouched.
 */
class OfficialLabelsViewTest {

    private static final String[] NAMES = { "Mr Hartley", "Mr Holden", "Mr Ramsay" };
    private static final String[] ROLES = { "Referee", "Preston's umpire", "Aston Villa's umpire" };

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    /** {@link ViewPassesTest#world()} with real officials: the referee off the near touchline, an umpire each half. */
    private static MatchWorld world() {
        MatchWorld w = ViewPassesTest.world();
        int k = 0;
        for (Entity e : w.engine().getEntities()) {
            var id = e.getComponent(com.rndmodgames.futtoboru.match.ecs.IdentityComponent.class);
            if (id == null || id.role != SpawnRole.OFFICIAL) {
                continue;
            }
            e.add(k == 0 ? new OfficialComponent(OfficialComponent.REFEREE, null, 1, 0, 0, -38)
                    : new OfficialComponent(OfficialComponent.UMPIRE, k == 1 ? Team.HOME : Team.AWAY, 1, 0.2,
                            k == 1 ? -25 : 25, k == 1 ? -30 : 30));
            k++;
        }
        assertEquals(3, k);
        return w;
    }

    private static ActorLabels.Names names() {
        return new ActorLabels.Names() {
            public String surname(int team, int slot) {
                return "Player" + slot;
            }

            public String position(int team, int slot) {
                return null;
            }

            @Override
            public String official(int official) {
                return NAMES[official];
            }

            @Override
            public String officialRole(int official) {
                return ROLES[official];
            }
        };
    }

    private static String[] labels(MatchWorld w, MatchViewer v) {
        LabelPass pass = w.engine().getSystem(LabelPass.class);
        return new String[] { pass.officialLabel(0), pass.officialLabel(1), pass.officialLabel(2) };
    }

    @Test
    void labelsCarryTheOfficialsNamesAndTheSameFixtureGivesTheSameNames() {
        MatchWorld headless = world();
        headless.runTicks(60);
        MatchWorld w = world();
        MatchViewer v = ViewPassesTest.viewer(w);
        ArtGuard.forbid(true);
        v.view().setNames(names());
        v.view().setLabelMode(LabelPass.Mode.ALL);
        while (w.tickCount() < 60) {
            v.frame(1.0 / 60);
        }
        String[] first = labels(w, v);
        assertEquals("Mr Hartley", first[0], "the referee");
        assertEquals("Mr Holden", first[1], "the home umpire");
        assertEquals("Mr Ramsay", first[2], "the away umpire");
        assertEquals(headless.stateHash(), w.stateHash(), "labels never touch the simulation");

        MatchWorld again = world();
        MatchViewer v2 = ViewPassesTest.viewer(again);
        v2.view().setNames(names());
        v2.frame(1.0 / 60);
        assertEquals(java.util.Arrays.asList(first), java.util.Arrays.asList(labels(again, v2)));
    }

    @Test
    void theOfficialUnderThePointerIsNamedWithWhatHeIs() {
        MatchWorld w = world();
        MatchViewer v = ViewPassesTest.viewer(w);
        ArtGuard.forbid(true);
        v.view().setNames(names());
        v.view().setLabelMode(LabelPass.Mode.OFF);
        v.frame(1.0 / 60);
        ViewTransform referee = null;
        for (int i = 0; i < v.interpolation().size(); i++) {
            ViewTransform t = v.interpolation().get(i);
            OfficialComponent o = t.entity.getComponent(OfficialComponent.class);
            if (o != null && o.isReferee()) {
                referee = t;
            }
        }
        assertNotNull(referee);
        ViewCamera cam = v.view().viewCamera();
        v.view().setPointer(cam.screenX(referee.x, referee.y), cam.screenY(referee.y, 0) + cam.scale(referee.y));
        v.frame(1.0 / 60);
        LabelPass pass = w.engine().getSystem(LabelPass.class);
        assertEquals("Mr Hartley, Referee", pass.hoverLabel());    }

    @Test
    void officialTextIsPure() {
        assertEquals("Mr Holden", ActorLabels.officialText(names(), 1, false));
        assertEquals("Mr Ramsay, Aston Villa's umpire", ActorLabels.officialText(names(), 2, true));
        assertNull(ActorLabels.officialText(null, 0, false));
        assertNull(ActorLabels.officialText(new ActorLabels.Names() {
            public String surname(int team, int slot) {
                return "x";
            }

            public String position(int team, int slot) {
                return null;
            }
        }, 0, true), "names that know no officials write nothing over them");
        assertEquals(0, ActorLabels.officialIndex(true, -1));
        assertEquals(1, ActorLabels.officialIndex(false, 0));
        assertEquals(2, ActorLabels.officialIndex(false, 1));
    }
}
