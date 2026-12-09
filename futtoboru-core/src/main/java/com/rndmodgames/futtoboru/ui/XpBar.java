package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.VisUI;

/** SUCC-18: a thin progress bar in the theme's colours (a muted track, the accent fill), a fraction 0..1. */
public class XpBar extends Widget {

    private final float fraction;

    public XpBar(double fraction) {
        this.fraction = (float) Math.max(0, Math.min(1, fraction));
        setName("xp_bar");
    }

    /** @return the filled part, 0..1 */
    public float fraction() {
        return fraction;
    }

    @Override
    public float getPrefWidth() {
        return UiTheme.size("col.label");
    }

    @Override
    public float getPrefHeight() {
        return UiTheme.space("sm");
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        Drawable white = VisUI.getSkin().getDrawable("white");
        float before = batch.getPackedColor();
        Color track = UiTheme.color("text.muted");
        batch.setColor(track.r, track.g, track.b, 0.4f * parentAlpha);
        white.draw(batch, getX(), getY(), getWidth(), getHeight());
        Color fill = UiTheme.color("accent");
        batch.setColor(fill.r, fill.g, fill.b, fill.a * parentAlpha);
        white.draw(batch, getX(), getY(), getWidth() * fraction, getHeight());
        batch.setPackedColor(before);
    }
}
