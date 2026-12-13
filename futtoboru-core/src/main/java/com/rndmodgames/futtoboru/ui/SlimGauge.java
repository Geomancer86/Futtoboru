package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * TB-R3: a slim gauge of the tactics board: its label (small, dim) and its word (body) on one line, a thin bar under
 * them filled by the 1-5 stars (D46), so a word is never alone and no figure is shown. An unsure reading fills to the
 * stars it is sure of; no reading leaves the bar empty. Pure view: the screen hands the word and the rating it worked
 * out.
 */
public class SlimGauge extends VisTable {

    private final VisLabel label;
    private final VisLabel word;
    private final PerceptionStars.Rating rating;

    public SlimGauge(String labelText, String wordText, PerceptionStars.Rating rating) {
        this.rating = rating;
        label = new WrapLabel(labelText);
        label.setFontScale(UiTheme.fontScale("board.small"));
        label.setColor(UiTheme.color("board.ink.2"));
        word = new WrapLabel(wordText == null ? "" : wordText);
        word.setFontScale(UiTheme.fontScale("board.body"));
        word.setColor(UiTheme.color("board.ink"));
        word.setEllipsis(true);
        add(label).left().padRight(UiTheme.space("g1"));
        add(word).left().growX().minWidth(UiTheme.size("col.short"));
        if (rating != null && rating.seen()) { // D46: the word and its stars; the bar is the same reading, slim
            add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(rating)).right()
                    .padLeft(UiTheme.space("g1"));
        }
        row();
        add(new Bar()).colspan(3).growX().height(UiTheme.size("board.bar.h")).padTop(UiTheme.space("g1"));
    }

    /** the word label (the screens name it for their tests) */
    public VisLabel wordLabel() {
        return word;
    }

    /** the label ("Fit") */
    public VisLabel labelLabel() {
        return label;
    }

    /** the share of the bar that is filled, 0..1 */
    public float fill() {
        return fillOf(rating);
    }

    /** @return the filled share for a rating (half stars out of ten): what he is sure of; 0 when nobody has seen it */
    public static float fillOf(PerceptionStars.Rating r) {
        if (r == null || !r.seen()) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, r.lo() / 10f));
    }

    private final class Bar extends com.badlogic.gdx.scenes.scene2d.ui.Widget {
        @Override
        public float getPrefHeight() {
            return UiTheme.size("board.bar.h");
        }

        @Override
        public float getPrefWidth() {
            return UiTheme.size("col.short");
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            Drawable track = VisUI.getSkin().newDrawable("white", UiTheme.color("board.surface.2"));
            Drawable fill = VisUI.getSkin().newDrawable("white", UiTheme.color("board.accent"));
            batch.setColor(tint(parentAlpha));
            track.draw(batch, getX(), getY(), getWidth(), getHeight());
            float f = fill();
            if (f > 0f) {
                fill.draw(batch, getX(), getY(), getWidth() * f, getHeight());
            }
        }
    }

    private static com.badlogic.gdx.graphics.Color tint(float alpha) {
        com.badlogic.gdx.graphics.Color c = UiTheme.color("tint.none").cpy();
        c.a = alpha;
        return c;
    }
}
