package com.rndmodgames.futtoboru.ui;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;

/**
 * TB-R2: one player token of the tactics board, drawn by itself (no table of labels): a disc in the club's shirt colour
 * with a rim and a highlight, the era's place word inside it, a name plate below ("E. Marsland"), a role pill and the
 * fit word. Selected (the keyboard's or the clicked place) or held it is lifted: a bigger softer shadow and an accent
 * ring set off the disc by a gap. Dragged it is a ghost: translucent, a size bigger, with a tag saying what the drop
 * does. The shapes come from {@link TokenArt}; the words are {@code BitmapFontCache}s laid out in {@link #arrange}.
 * The small marks (captain, takers) are child actors, so they keep their tooltips.
 */
public final class TokenActor extends Group {

    /** the colours a token is drawn in; the board builds them from the skin and the shirt */
    /** {@code fitColoured}: the fit word takes its band's colour (dark skins); else the plate ink (light skins) */
    public record Look(Color shirt, Color ground, Color plate, Color plateInk, Color accent, Color held,
            boolean fitColoured) {
    }

    /** the disc takes this share of the token's width (up to {@code token.disc.max}) */
    private static final float DISC_SHARE = 0.8f;
    private static final float GHOST_SCALE = 1.1f, GHOST_ALPHA = 0.72f, FONT_FLOOR = 0.4f;

    private final TokenArt art;
    private final int index;
    private final String place, plateText, pillText;
    private final boolean ghost;
    private final List<TacticBoard.Mark> marks;
    private Look look;
    private int band;
    private String fitWord = "";
    private boolean selected, held, dropHint;
    private String tag = "";

    private float diameter, plateH, pillH, fitH, gap, discCy;
    private final Words placeCache = new Words(), nameCache = new Words(), pillCache = new Words(), fitCache = new Words(),
            tagCache = new Words();
    private float pillW, tagW;

    public TokenActor(TokenArt art, int index, String place, String man, String role, List<TacticBoard.Mark> marks,
            boolean ghost) {
        this.art = art;
        this.index = index;
        this.place = TokenLayout.placeWord(place);
        this.plateText = man == null ? "" : man;
        this.pillText = TokenLayout.pill(role);
        this.marks = marks == null ? List.of() : List.copyOf(marks);
        this.ghost = ghost;
        setTransform(false);
        setTouchable(ghost ? com.badlogic.gdx.scenes.scene2d.Touchable.disabled
                : com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        setName(TacticBoard.DISC + index);
        for (TacticBoard.Mark m : this.marks) {
            VisLabel g = new WrapLabel(m.glyph());
            g.setWrap(false);
            g.setName(TacticBoard.MARK + index + "-" + m.id());
            g.setEllipsis(true);
            g.setAlignment(Align.center);
            g.setColor(UiTheme.color("state.warning"));
            g.setFontScale(UiTheme.fontScale("small"));
            UiTooltips.tip(g, m.tipKey());
            addActor(g);
        }
    }

    // ------------------------------------------------------------------------------------------------- state

    public void setLook(Look next) {
        look = next;
    }

    public Look look() {
        return look;
    }

    /** the fit band (0 none) and the word saying it */
    public void setBand(int band, String word) {
        this.band = band;
        this.fitWord = band >= 1 && word != null ? word : "";
    }

    public int band() {
        return band;
    }

    /** selected: the place the keyboard or the click is on; held: the man picked up to be placed */
    public void setState(boolean selected, boolean held) {
        this.selected = selected;
        this.held = held;
    }

    public boolean selected() {
        return selected;
    }

    public boolean held() {
        return held;
    }

    /** the dashed accent ring of the place a dragged man is over */
    public void setDropHint(boolean on) {
        dropHint = on;
    }

    public boolean dropHint() {
        return dropHint;
    }

    /** a ghost's tag ("Swap with X, a poor fit"); no effect on a token that is not a ghost */
    public void setTag(String text) {
        tag = ghost && text != null ? text : "";
        arrangeTag();
    }

    public String tag() {
        return tag;
    }

    public boolean isGhost() {
        return ghost;
    }

    public int index() {
        return index;
    }

    public String placeWord() {
        return place;
    }

    public String plateText() {
        return plateText;
    }

    public String pillText() {
        return pillText;
    }

    public String fitWord() {
        return fitWord;
    }

    public List<TacticBoard.Mark> marks() {
        return marks;
    }

    /** the disc's diameter, as arranged */
    public float diameter() {
        return diameter;
    }

    /** the heights of the name plate and the role pill, as arranged */
    public float plateHeight() {
        return plateH;
    }

    public float pillHeight() {
        return pillH;
    }

    /** the disc's centre in this actor's own coordinates (y up) */
    public float discCentreX() {
        return getWidth() / 2f;
    }

    public float discCentreY() {
        return discCy;
    }

    /** a copy to be dragged: translucent, a size bigger, sharing the art */
    public TokenActor ghost() {
        TokenActor g = new TokenActor(art, index, place, plateText, pillText, List.of(), true);
        g.look = look;
        g.band = band;
        g.fitWord = fitWord;
        g.arrange(getWidth() * GHOST_SCALE);
        return g;
    }

    // ------------------------------------------------------------------------------------------------ layout

    /** the height a token {@code width} wide takes (the same as {@link #arrange} gives it) */
    public static float heightFor(float width) {
        float d = Math.min(width * DISC_SHARE, UiTheme.size("token.disc.max"));
        float ph = Math.max(UiTheme.size("token.plate.min"), d * 0.36f);
        float g = UiTheme.space("xxs") / 2f;
        return d + g + ph + g + ph * 0.9f + g + ph * 0.8f;
    }

    /** lays the token out in a box {@code width} wide: the disc on top, then plate, pill and fit word; sets its size */
    public void arrange(float width) {
        diameter = Math.min(width * DISC_SHARE, UiTheme.size("token.disc.max"));
        plateH = Math.max(UiTheme.size("token.plate.min"), diameter * 0.36f);
        pillH = plateH * 0.9f;
        fitH = plateH * 0.8f;
        gap = UiTheme.space("xxs") / 2f;
        float h = heightFor(width);
        setSize(width, h);
        discCy = h - diameter / 2f;
        BitmapFont font = font();
        float cx = width / 2f;
        placeCache.set(font, place, diameter * 0.30f, diameter * 0.88f, FONT_FLOOR, cx, discCy);
        float plateY = h - diameter - gap - plateH;
        nameCache.set(font, plateText, plateH * 0.62f, width - 2 * gap - plateH * 0.5f, FONT_FLOOR, cx, plateY + plateH / 2f);
        float pillY = plateY - gap - pillH;
        float fitY = pillText.isEmpty() ? pillY + pillH - fitH : pillY - gap - fitH;
        pillCache.set(font, pillText, pillH * 0.6f, width * 0.86f - pillH, FONT_FLOOR, cx, pillY + pillH / 2f);
        pillW = pillText.isEmpty() ? 0f : Math.min(width * 0.86f, pillCache.width() + pillH);
        fitCache.set(font, fitWord, fitH * 0.62f, width, FONT_FLOOR, cx, fitY + fitH / 2f);
        arrangeTag();
        float x = width; // the marks sit along the top edge, from the right
        for (com.badlogic.gdx.scenes.scene2d.Actor a : getChildren()) {
            if (a instanceof VisLabel g) {
                float gw = Math.max(1f, Math.min(g.getPrefWidth(), width * 0.4f / Math.max(1, marks.size())));
                float gh = Math.max(1f, Math.min(g.getPrefHeight(), diameter * 0.45f));
                x -= gw;
                g.setBounds(x, h - gh, gw, gh);
            }
        }
    }

    private void arrangeTag() {
        if (diameter <= 0f) {
            return;
        }
        float w = Math.max(getWidth(), diameter * 2.4f);
        tagCache.set(font(), tag, plateH * 0.6f, w - plateH, FONT_FLOOR, getWidth() / 2f, -plateH * 0.9f);
        tagW = tag.isEmpty() ? 0f : Math.min(w, tagCache.width() + plateH);
    }

    private static BitmapFont font() {
        return VisUI.getSkin().getFont(UiTheme.font("small"));
    }

    // ------------------------------------------------------------------------------------------------- draw

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if (look == null) {
            super.draw(batch, parentAlpha);
            return;
        }
        art.ensure();
        float saved = batch.getPackedColor();
        float a = getColor().a * parentAlpha * (ghost ? GHOST_ALPHA : 1f);
        boolean lifted = selected || held || ghost;
        float lift = lifted ? Math.max(2f, diameter * 0.09f) : 0f;
        float cx = getX() + getWidth() / 2f, cy = getY() + discCy;
        Color none = UiTheme.color("tint.none");

        // shadow: soft and close at rest, bigger and lower when lifted
        Color sh = UiTheme.color("token.shadow");
        float sd = diameter * (lifted ? 2.0f : 1.4f);
        tint(batch, sh, a * (lifted ? 0.5f : 0.3f));
        batch.draw(art.shadowTex(), cx - sd / 2f, cy - sd / 2f - diameter * (lifted ? 0.2f : 0.08f), sd, sd);

        float ring = Math.max(2f, diameter * 0.06f);
        if (selected || held) { // a gap of the ground, then the accent ring
            float outer = diameter + 2 * (ring + ring);
            tint(batch, held ? look.held() : look.accent(), a);
            batch.draw(art.discTex(), cx - outer / 2f, cy + lift - outer / 2f, outer, outer);
            float inner = diameter + 2 * ring;
            tint(batch, look.ground(), a);
            batch.draw(art.discTex(), cx - inner / 2f, cy + lift - inner / 2f, inner, inner);
        }
        float x0 = cx - diameter / 2f, y0 = cy + lift - diameter / 2f;
        tint(batch, look.shirt(), a);
        batch.draw(art.discTex(), x0, y0, diameter, diameter);
        tint(batch, TokenLayout.rim(look.shirt()), a);
        batch.draw(art.ringTex(), x0, y0, diameter, diameter);
        tint(batch, UiTheme.color("token.highlight"), a * 0.5f);
        batch.draw(art.highlightTex(), x0, y0, diameter, diameter);
        if (dropHint) {
            float rd = diameter * 1.4f;
            tint(batch, look.accent(), a);
            batch.draw(art.dashTex(), cx - rd / 2f, cy - rd / 2f, rd, rd);
        }
        placeCache.draw(batch, getX(), getY() + lift, TokenLayout.ink(look.shirt()), a);

        float px = getX(), plateY = getY() + getHeight() - diameter - gap - plateH;
        tint(batch, look.plate(), a);
        art.plate().draw(batch, px, plateY, getWidth(), plateH);
        nameCache.draw(batch, getX(), getY(), look.plateInk(), a);
        if (pillW > 0f) {
            float pillY = plateY - gap - pillH;
            tint(batch, look.plateInk(), a * 0.22f);
            art.plate().draw(batch, px + (getWidth() - pillW) / 2f, pillY, pillW, pillH);
            pillCache.draw(batch, getX(), getY(), look.plateInk(), a);
        }
        if (!fitWord.isEmpty()) {
            fitCache.draw(batch, getX(), getY(),
                    look.fitColoured() ? UiTheme.color("fit.glow." + Math.min(5, band)) : look.plateInk(), a);
        }
        if (ghost && tagW > 0f) {
            tint(batch, look.plate(), a);
            art.plate().draw(batch, getX() + (getWidth() - tagW) / 2f, getY() - plateH * 1.4f, tagW, plateH);
            tagCache.draw(batch, getX(), getY(), look.plateInk(), a);
        }
        batch.setColor(none);
        batch.setPackedColor(saved);
        super.draw(batch, parentAlpha);
    }

    private static void tint(Batch batch, Color c, float alpha) {
        batch.setColor(c.r, c.g, c.b, c.a * alpha);
    }

    /** one word, laid out once for a box and drawn from its cache */
    private static final class Words {
        private final GlyphLayout layout = new GlyphLayout();
        private BitmapFontCache cache;
        private boolean empty = true;
        private float width;

        float width() {
            return width;
        }

        /**
         * @param size    the height the lettering aims for, px
         * @param avail   the width it may take: the text shrinks to it (down to {@code floor} of its size), then truncates
         * @param cx, cy  the middle of the text, in the token's own coordinates
         */
        void set(BitmapFont font, String text, float size, float avail, float floor, float cx, float cy) {
            empty = text == null || text.isEmpty();
            width = 0f;
            if (cache == null || cache.getFont() != font) {
                cache = new BitmapFontCache(font, false);
            }
            cache.clear();
            if (empty) {
                return;
            }
            BitmapFont.BitmapFontData data = font.getData();
            float sx = data.scaleX, sy = data.scaleY;
            try {
                float s = Math.max(0.05f, size / Math.max(1f, font.getLineHeight() / sy));
                data.setScale(s);
                layout.setText(font, text);
                float k = TokenLayout.fitScale(layout.width, avail, floor);
                if (k < 1f) {
                    data.setScale(s * k);
                }
                layout.setText(font, text, 0, text.length(), UiTheme.color("tint.none"), avail, Align.center, false, "...");
                width = layout.width;
                cache.addText(layout, cx - avail / 2f, cy + layout.height / 2f);
            } finally {
                data.setScale(sx, sy);
            }
        }

        void draw(Batch batch, float x, float y, Color c, float alpha) {
            if (empty || cache == null) {
                return;
            }
            cache.setColors(c.r, c.g, c.b, c.a * alpha);
            cache.setPosition(x, y);
            cache.draw(batch);
        }
    }
}
