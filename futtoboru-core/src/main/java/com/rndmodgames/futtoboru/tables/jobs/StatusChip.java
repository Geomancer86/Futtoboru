package com.rndmodgames.futtoboru.tables.jobs;

import com.badlogic.gdx.graphics.Color;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * U-20 lane D: a status chip (Vacant, Filled, Offer received...): the word in the small font and a state colour, on a
 * faint wash of that colour inside a thin rim of it. The state tokens are made readable on every theme (ThemeTokens),
 * so the chip reads on the light theme too. It stays a Label, so the in-game walker still sees the row it sits in as
 * a row of text (bands, header) and gives it the theme's small font.
 */
public class StatusChip extends WrapLabel {

    private static final float PAD_X = 7f;
    private static final float PAD_Y = 2f;
    private static final float WASH = 0.14f;
    private static final float RIM = 0.65f;

    private final Color tone;

    public StatusChip(String text, String colorToken) {
        super(text, UiTheme.style("label.small"));
        tone = UiTheme.color(colorToken);
        setColor(tone);
        setAlignment(Align.center);
    }

    /** the colour token of an application's state: an offer green, a refusal red, waiting amber, the rest muted */
    public static String token(ApplicationStatus status) {
        if (status == null) {
            return "text.muted";
        }
        switch (status) {
        case OFFER_RECEIVED:
        case ACCEPTED:
            return "application.offer";
        case REJECTED:
            return "application.rejected";
        case PENDING:
            return "state.warning";
        default:
            return "text.muted";
        }
    }

    /** the chip of an application's state */
    public static StatusChip of(ApplicationStatus status) {
        return new StatusChip(JobBoardScreenTable.statusName(status), token(status));
    }

    @Override
    public float getPrefWidth() {
        return super.getPrefWidth() + 2 * PAD_X;
    }

    @Override
    public float getPrefHeight() {
        return super.getPrefHeight() + 2 * PAD_Y;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        Drawable white = VisUI.getSkin().getDrawable("white");
        float x = getX();
        float y = getY();
        float w = getWidth();
        float h = getHeight();
        float alpha = parentAlpha * getColor().a;
        float before = batch.getPackedColor();
        batch.setColor(tone.r, tone.g, tone.b, WASH * alpha);
        white.draw(batch, x, y, w, h);
        batch.setColor(tone.r, tone.g, tone.b, RIM * alpha);
        white.draw(batch, x, y, w, 1f);
        white.draw(batch, x, y + h - 1f, w, 1f);
        white.draw(batch, x, y, 1f, h);
        white.draw(batch, x + w - 1f, y, 1f, h);
        batch.setPackedColor(before);
        super.draw(batch, parentAlpha);
    }
}
