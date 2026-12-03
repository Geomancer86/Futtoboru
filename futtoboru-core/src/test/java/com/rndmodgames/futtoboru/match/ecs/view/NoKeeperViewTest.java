package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/**
 * VIEW-NOKEEPER, headless: the viewer finds the keeper through each side's keeper slot. A 7 v 7 without keepers draws
 * no keeper (pose, sprite set, ground ring, celebration); a 5 v 6 whose keepers stand in other original slots draws
 * exactly those two as keepers; an 11 v 11 keeps slot 0 in goal as before.
 */
@Tag("slow")
class NoKeeperViewTest {

    private record Watched(MatchWorld world, MatchViewer viewer, ViewFrame frame) {
    }

    /** Starts a short seeded match of {@code home} v {@code away} and watches a few frames (NoGl installed). */
    private static Watched watch(TeamSheet home, TeamSheet away, String key, int[] homeSwap, int[] awaySwap) {
        EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 5,
                new EcsMatchInput.Side(home, TeamStyle.DRIBBLING), new EcsMatchInput.Side(away, TeamStyle.COMBINATION));
        EcsMatchEngine.Live live = new EcsMatchEngine().start(in, RandomSource.seeded(1889L));
        MatchWorld w = live.world();
        swap(w, Team.HOME, homeSwap);
        swap(w, Team.AWAY, awaySwap);
        ViewFrame frame = new ViewFrame(GraphicsQuality.load());
        MatchViewer viewer = new MatchViewer(w, frame, new ViewerClock(w.tickSeconds(), 16, 60, 1.0, () -> 0L), () -> {
            if (!live.finished()) {
                live.tick();
            }
        });
        for (int i = 0; i < 6; i++) {
            viewer.frame(1.0 / 30);
        }
        return new Watched(w, viewer, frame);
    }

    /** Test setup: the man of original slot {@code swap[1]} takes shape slot 0 (the keeper's) and vice versa. */
    private static void swap(MatchWorld w, Team team, int[] swap) {
        if (swap == null) {
            return;
        }
        TeamTacticsComponent tc = ViewKeepers.tactics(w.engine(), team);
        int a = swap[0];
        int b = swap[1];
        int s = tc.slotOf[a];
        tc.slotOf[a] = tc.slotOf[b];
        tc.slotOf[b] = s;
    }

    /** Who the viewer draws as a keeper: bit (team * 16 + original slot), from pose, sprite set and ground ring. */
    private static int drawnKeepers(Watched v) {
        ActorPass actors = v.world().engine().getSystem(ActorPass.class);
        MarksPass marks = v.world().engine().getSystem(MarksPass.class);
        actors.collect();
        marks.collectSideMarks();
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        int poses = 0;
        int sprites = 0;
        int rings = 0;
        int men = 0;
        try {
            IndexActorSprites set = new IndexActorSprites();
            set.load(atlas);
            ViewFrame f = new ViewFrame(GraphicsQuality.load());
            f.begin(0.1, 1, 0);
            set.begin(f);
            for (Entity e : v.world().engine().getEntitiesFor(Families.all(BodyComponent.class))) {
                BodyComponent b = e.getComponent(BodyComponent.class);
                IdentityComponent id = e.getComponent(IdentityComponent.class);
                ViewTransform t = v.viewer().interpolation().of(e);
                ActorSprites.Pose p = actors.pose(t, id, b.slot, 10);
                int bit = 1 << (b.team.ordinal() * 16 + b.slot);
                if (p.keeps()) {
                    poses |= bit;
                }
                ActorSprites.Frame fr = set.actor(p);
                if (fr != null && fr.animation.startsWith("keeper/")) {
                    sprites |= bit;
                }
                men++;
            }
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
        for (int i = 0; i < marks.sideMarks(); i++) {
            if (marks.sideMarkKeeper(i)) {
                rings++;
            }
        }
        assertEquals(poses, sprites, "the sprite set follows the pose's keeper");
        assertEquals(Integer.bitCount(poses), rings, "one ring per keeper drawn");
        assertEquals(men, marks.sideMarks(), "every man has a mark, none indexed past his side");
        return poses;
    }

    @Test
    void sevenASideWithoutKeepersDrawsNoKeeper() {
        Watched v = watch(TeamSheet.stubSmall(7, false), TeamSheet.stubSmall(7, false), "nokeeper:7v7", null, null);
        assertEquals(ViewKeepers.NONE, ViewKeepers.keeperSlot(v.world().engine(), Team.HOME));
        assertEquals(ViewKeepers.NONE, ViewKeepers.keeperSlot(v.world().engine(), Team.AWAY));
        assertEquals(0, drawnKeepers(v), "no man gets keeper poses or a keeper mark");
        // slot 0 is an outfielder now: he celebrates and droops with the rest
        GoalMoment m = new GoalMoment();
        int scorer = MatchEvent.ref(Team.HOME.ordinal(), 3);
        m.onEvent(new MatchEvent(5L, 12, MatchEventType.GOAL, Team.HOME, scorer, -1, 40.0, 0.0, 0), 10.0, null);
        assertTrue(m.celebrating(Team.HOME, 0, false, 10.5));
        assertTrue(m.dejected(Team.AWAY, 0, false, 10.5));
        assertFalse(m.dejected(Team.AWAY, 0, true, 10.5), "a keeper still does not droop");
    }

    @Test
    void fiveVersusSixWithKeepersInOtherSlots() {
        Watched v = watch(TeamSheet.stubSmall(5, true), TeamSheet.stubSmall(6, true), "nokeeper:5v6",
                new int[] { 0, 2 }, new int[] { 0, 4 });
        assertEquals(2, ViewKeepers.keeperSlot(v.world().engine(), Team.HOME));
        assertEquals(4, ViewKeepers.keeperSlot(v.world().engine(), Team.AWAY));
        assertEquals((1 << 2) | (1 << (16 + 4)), drawnKeepers(v), "home slot 2 and away slot 4 keep goal");
    }

    @Test
    void elevenASideKeepsSlotZeroInGoal() {
        Watched v = watch(TeamSheet.stub(Shape.TWO_THREE_FIVE), TeamSheet.stub(Shape.TWO_THREE_FIVE), "nokeeper:11v11",
                null, null);
        assertEquals(0, ViewKeepers.keeperSlot(v.world().engine(), Team.HOME));
        assertEquals(0, ViewKeepers.keeperSlot(v.world().engine(), Team.AWAY));
        assertEquals(1 | (1 << 16), drawnKeepers(v), "slot 0 of each side, as before");
    }
}
