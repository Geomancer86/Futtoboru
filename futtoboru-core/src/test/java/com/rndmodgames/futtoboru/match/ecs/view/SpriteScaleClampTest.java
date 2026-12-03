package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** VIEW-TOUR crash fix: a ball almost on the camera must not overflow its texel into the sheet bits. */
class SpriteScaleClampTest {

    @Test
    void hugeScaleKeepsTheFinestSheet() {
        int choice = SpriteScale.chooseBall(100000, 3, 10.0);
        assertEquals(1, SpriteScale.sheet(choice));
        assertEquals(SpriteScale.MAX_TEXEL, SpriteScale.texel(choice));
        assertEquals(2, SpriteScale.sheet(SpriteScale.choose(100000, 3, 2, 10.0)));
    }
}
