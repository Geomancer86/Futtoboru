package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.gdx.graphics.g2d.Batch;

/** ANIM-02: draws a trainer ({@link TrainerLife}) from the people sheet: {@code trainer/<idle|walk|attend>/<dir>/<frame>}. */
final class TrainerFigures {

    static final String[] ANIMS = { "idle", "walk", "attend" };
    private static final double[] FPS = { 4, 8, 3 };

    private ActorSprites built;
    /** [anim][scale 1..2][dir][frame]. */
    private ActorSprites.Sprite[][][][] frames;

    void draw(Batch batch, ViewArt art, ViewFrame view, double x, double y, int anim, int dir) {
        ActorSprites sprites = art.sprites();
        table(sprites);
        ViewCamera cam = view.viewCamera();
        int mag = cam.magnification();
        int choice = SpriteScale.choose(cam.scale(y), mag, 2, cam.pixelsPerMetre());
        float texel = SpriteScale.figureSize(cam.scale(y), mag, 2, cam.pixelsPerMetre()); // VIEW-SCALE: as the players
        double sx = cam.screenX(x, y);
        double sy = cam.screenY(y, 0);
        ActorSprites.Sprite[] f = frames == null ? null : frames[anim][SpriteScale.sheet(choice)][dir];
        if (f == null || f.length == 0) {
            float k = texel * SpriteScale.sheet(choice) / (float) mag;
            ViewColors.set(batch, ArtMath.SOOT, 1f);
            batch.draw(art.white(), SpriteScale.snap(sx, mag) - 2 * k, SpriteScale.snap(sy, mag), 4 * k, 8 * k);
            ViewColors.white(batch);
            return;
        }
        ViewColors.white(batch);
        SpriteScale.draw(batch, f[Math.floorMod((int) Math.floor(view.viewSeconds() * FPS[anim]), f.length)], sx, sy,
                texel, mag);
    }

    private void table(ActorSprites sprites) {
        if (sprites == built) {
            return;
        }
        built = sprites;
        frames = new ActorSprites.Sprite[ANIMS.length][3][ActorSprites.DIRECTIONS][];
        boolean any = false;
        for (int a = 0; a < ANIMS.length; a++) {
            for (int s = 1; s <= 2; s++) {
                for (int d = 0; d < ActorSprites.DIRECTIONS; d++) {
                    frames[a][s][d] = CrowdPass.frames(sprites, "people",
                            "trainer/" + ANIMS[a] + "/" + TouchlinePass.DIRS[d] + "/", s);
                    any |= frames[a][s][d].length > 0;
                }
            }
        }
        if (!any) {
            frames = null;
        }
    }
}
