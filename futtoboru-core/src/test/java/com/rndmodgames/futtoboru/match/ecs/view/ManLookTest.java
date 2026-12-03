package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;
import com.rndmodgames.futtoboru.ui.gfx.atlas.RuntimeAtlas;

/** SPR-01: a man's look is a pure function of his id and age, covers every variant, and the sprites carry it. */
class ManLookTest {

    @Test
    void sameIdGivesTheSameLookEveryTime() {
        for (long id = 1; id < 400; id++) {
            assertEquals(ManLook.of(id, 27, false), ManLook.of(id, 27, false));
            assertEquals(ManLook.of(id, 0, true), ManLook.of(id, 0, true));
        }
        assertNotEquals(ManLook.of(1, 25, false), ManLook.of(2, 25, false));
    }

    @Test
    void theDistributionCoversEveryVariant() {
        Set<Integer> hair = new HashSet<>();
        Set<Integer> facial = new HashSet<>();
        int caps = 0;
        int keeperCaps = 0;
        int minH = 1000;
        int maxH = -1000;
        int minW = 1000;
        int maxW = -1000;
        int n = 20000;
        for (long id = 1; id <= n; id++) {
            int look = ManLook.of(id, (int) (id % 45), false);
            hair.add(ManLook.hair(look));
            facial.add(ManLook.facial(look));
            caps += ManLook.cap(look) ? 1 : 0;
            keeperCaps += ManLook.cap(ManLook.of(id, 30, true)) ? 1 : 0;
            minH = Math.min(minH, ManLook.heightPermille(look));
            maxH = Math.max(maxH, ManLook.heightPermille(look));
            minW = Math.min(minW, ManLook.widthPermille(look));
            maxW = Math.max(maxW, ManLook.widthPermille(look));
            assertTrue(ManLook.hairRgb(look) != 0);
        }
        assertEquals(ManLook.HAIR_COLOURS, hair.size(), "every hair colour, grey included");
        assertEquals(ManLook.FACIAL_KINDS, facial.size());
        assertTrue(caps > n * 0.07 && caps < n * 0.13, "outfield caps are odd: " + caps);
        assertTrue(keeperCaps > n * 0.6 && keeperCaps < n * 0.8, "keepers wear them more: " + keeperCaps);
        assertEquals(-ManLook.MAX_HEIGHT_PERMILLE, minH);
        assertEquals(ManLook.MAX_HEIGHT_PERMILLE, maxH);
        assertEquals(-ManLook.MAX_WIDTH_PERMILLE, minW);
        assertEquals(ManLook.MAX_WIDTH_PERMILLE, maxW);
    }

    @Test
    void greyHairComesOnlyWithAge() {
        int youngGrey = 0;
        int oldGrey = 0;
        for (long id = 1; id <= 4000; id++) {
            youngGrey += ManLook.hair(ManLook.of(id, 24, false)) == ManLook.GREY ? 1 : 0;
            oldGrey += ManLook.hair(ManLook.of(id, 42, false)) == ManLook.GREY ? 1 : 0;
        }
        assertEquals(0, youngGrey);
        assertTrue(oldGrey > 4000 * 0.6);
    }

    @Test
    void theSpritesDrawTheMansOwnLookAndStayTheSameFromMatchToMatch() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites a = new IndexActorSprites();
            IndexActorSprites b = new IndexActorSprites();
            a.load(atlas);
            b.load(atlas);
            ActorSprites.Roster roster = new ActorSprites.Roster() {
                @Override
                public long id(int team, int slot) {
                    return 1000L * (team + 1) + slot;
                }

                @Override
                public int age(int team, int slot) {
                    return 20 + slot;
                }
            };
            a.setRoster(roster);
            b.setRoster(roster);
            ViewFrame view = new ViewFrame(GraphicsQuality.load());
            view.begin(0.1, 1, 0);
            a.begin(view);
            b.begin(view);
            Set<Integer> looks = new HashSet<>();
            for (int slot = 0; slot < 11; slot++) {
                ActorSprites.Pose p = new ActorSprites.Pose().clear();
                p.key = slot;
                p.role = SpawnRole.HOME_PLAYER;
                p.index = slot;
                p.hasFacing = true;
                p.pixelsPerMetre = 10;
                ActorSprites.Frame fa = a.actor(p);
                int look = fa.look;
                float height = fa.texel;
                assertNotNull(fa.hair, "bare head overlay for every man");
                assertEquals(ManLook.hairRgb(look), fa.hairRgb);
                assertEquals(look, b.actor(p).look, "same man, same look in another match");
                assertEquals(height, b.actor(p).texel);
                assertEquals(ManLook.facial(look) == ManLook.CLEAN, fa.facial == null);
                assertEquals(ManLook.cap(look), fa.cap != null);
                if (slot == 0) {
                    assertEquals(IndexActorSprites.KEEPER_CAP_RGB, fa.capRgb);
                }
                looks.add(look);
            }
            assertTrue(looks.size() >= 9, "the eleven do not look alike");
            ActorSprites.Pose ref = new ActorSprites.Pose().clear();
            ref.role = SpawnRole.OFFICIAL;
            ref.pixelsPerMetre = 10;
            ref.hasFacing = true;
            ActorSprites.Frame fo = a.actor(ref);
            assertNull(fo.hair);
            assertNull(fo.cap);
            assertEquals(1f, fo.widthScale);
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }

    @Test
    void choosingAFrameDoesNotAllocate() {
        NoGl.install();
        RuntimeAtlas atlas = new RuntimeAtlas();
        try {
            IndexActorSprites sprites = new IndexActorSprites();
            sprites.load(atlas);
            ViewFrame view = new ViewFrame(GraphicsQuality.load());
            view.begin(0.1, 1, 0);
            sprites.begin(view);
            ActorSprites.Pose p = new ActorSprites.Pose().clear();
            p.role = SpawnRole.AWAY_PLAYER;
            p.index = 4;
            p.key = 15;
            p.hasFacing = true;
            p.pixelsPerMetre = 10;
            for (int i = 0; i < 50; i++) {
                sprites.actor(p);
            }
            com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory
                    .getThreadMXBean();
            long id = Thread.currentThread().getId();
            long before = mx.getThreadAllocatedBytes(id);
            for (int i = 0; i < 500; i++) {
                sprites.actor(p);
            }
            assertTrue(mx.getThreadAllocatedBytes(id) - before < 8192, "looks cost nothing per frame");
        } finally {
            atlas.dispose();
            NoGl.uninstall();
        }
    }
}
