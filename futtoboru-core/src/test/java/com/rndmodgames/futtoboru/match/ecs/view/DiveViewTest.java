package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** VIEW-DIVE: the keeper's dive, parry and getting up from the sim's dive state, through the baked sheets. */
class DiveViewTest {

    private static ActorSprites.Pose keeper() {
        ActorSprites.Pose p = new ActorSprites.Pose().clear();
        p.key = 0;
        p.role = SpawnRole.HOME_PLAYER;
        p.index = 0;
        p.hasFacing = true;
        p.pixelsPerMetre = 10;
        return p;
    }

    @Test
    void parryIsAppendedAndASideSaveThatWasParriedIsAParry() {
        Cue[] all = Cue.values();
        assertEquals(Cue.PARRY, all[Cue.PARRY.ordinal()]);
        assertEquals(Cue.PASS, all[Cue.PARRY.ordinal() - 1], "replays store ordinals: nothing moved");
        ActionRecord r = new ActionRecord();
        r.outcome = ActionRecord.PARRIED;
        r.intent = ActionIntent.KEEPER_CATCH;
        assertEquals(Cue.PARRY, PoseCues.forAction(r, true, 2.0));
        assertEquals(Cue.PUNCH, PoseCues.forAction(r, true, 0.0));
    }

    @Test
    void aDivingKeeperFliesThenLiesThenGetsUp() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame frame = new ViewFrame(GraphicsQuality.load());
            frame.begin(0.1, 1, 0);
            sprites.begin(frame);

            ActorSprites.Pose p = keeper();
            p.diving = true;
            p.vy = 4.5; // launched to his left (+y)
            ActorSprites.Frame f = sprites.actor(p);
            assertEquals("keeper/dive", f.animation);
            assertNotNull(f.sprite);
            assertEquals(IndexActorSprites.direction(Math.PI / 2), f.direction);

            p.cue = Cue.PARRY;
            p.cueAge = 0.1;
            assertEquals("keeper/parry", sprites.actor(p).animation);

            p = keeper();
            p.dived = true;
            p.down = true; // the sim counts the recovery as down
            f = sprites.actor(p);
            assertEquals("keeper/dive_land", f.animation);
            assertEquals(IndexActorSprites.direction(Math.PI / 2), f.direction, "keeps the dive's side");
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }
}
