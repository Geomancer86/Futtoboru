package com.rndmodgames.futtoboru.tables.competitions;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellTheme;
import com.rndmodgames.futtoboru.ui.shell.ThemeTokens;

/**
 * U-20 lane C: the small building blocks the competition, draw, match preview/result and authority screens share so
 * they read alike on every front-end theme: a left-aligned section heading over a hairline, label/value rows, thin
 * rimmed cards (cup bracket boxes, header cards) and the W/D/L form chips.
 *
 * <p>The chip colours are plain logic ({@link #chipColors}, unit tested): a faint wash of the state colour on the
 * panel, a rim in the state colour and the letter in the state colour pushed (toward white on a dark theme, toward
 * black on a light one) until it reads at {@link ThemeTokens#MIN_CONTRAST}:1 on the wash.
 */
public final class CompetitionUi {

    /** how much of the state colour the chip's wash takes (the rest is the panel) */
    static final float CHIP_WASH = 0.22f;
    /** the thickness of a hairline, in pixels */
    public static final float HAIRLINE = 1f;
    /** the alpha of a hairline drawn in the secondary text colour */
    private static final float HAIRLINE_ALPHA = 0.35f;
    /** the readable width of a report paragraph in pixels (about 70 characters of the body font) */
    public static final float PARAGRAPH_WIDTH = 560f;

    private CompetitionUi() {
    }

    // ------------------------------------------------------------------ headings and rows

    /** a section heading: the text left in the heading role and colour, a hairline under it across the width */
    public static Table heading(String text) {
        VisTable heading = new VisTable();
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale("subheading"));
        label.setColor(UiTheme.color("text.heading"));
        heading.add(label).left().row();
        heading.add(hairline()).growX().height(HAIRLINE).padTop(UiTheme.space("xxs"));
        return heading;
    }

    /** a screen title, left aligned in the title role */
    public static VisLabel title(String text) {
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale("title"));
        return label;
    }

    /** a one-pixel line in the secondary text colour, faint (add it with {@code .growX().height(1)}) */
    public static Image hairline() {
        Color c = UiTheme.color("text.secondary");
        c.a = HAIRLINE_ALPHA;
        return new Image(VisUI.getSkin().newDrawable("white", c));
    }

    /** a dim line of small text (an info line under a title) */
    public static VisLabel dim(String text) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color("text.secondary"));
        return label;
    }

    /** a header cell of a data table: small, dim */
    public static VisLabel header(String text, int align) {
        VisLabel label = new WrapLabel(text, align);
        label.setFontScale(UiTheme.fontScale("small"));
        label.setColor(UiTheme.color("text.secondary"));
        return label;
    }

    /** a label/value row: the label dim in a fixed column, the value in the text colour */
    public static Table infoRow(String label, String value) {
        VisTable row = new VisTable();
        row.add(dim(label)).width(UiTheme.size("col.label")).left().top();
        VisLabel v = new WrapLabel(value == null ? "" : value);
        v.setWrap(true);
        row.add(v).growX().left();
        return row;
    }

    /** the VisUI button style the in-game walker dresses as the theme's primary button */
    public static final String PRIMARY = "blue";

    /**
     * a fixture line in a three-column table: home right-aligned, {@code middle} (a dash or a score) centred, away
     * left-aligned; the player's club ({@code own}) in the accent
     */
    public static void fixture(Table table, Club home, Club away, String middle, Club own) {
        float gap = UiTheme.space("xxs");
        fixtureRow(table, club(home, own, Align.right), dim(middle), club(away, own, Align.left),
                UiTheme.size("col.club"), 0f);
        var cells = table.getCells();
        for (int i = Math.max(0, cells.size - 3); i < cells.size; i++) {
            cells.get(i).padTop(gap);
        }
        table.row();
    }

    /**
     * QOL-DASH: the one place a "Home – Away" (or "Home 2 - 1 Away", "Home v Away") line is laid out. Home sits
     * right-aligned in a {@code clubWidth} cell, the middle (dash, score or "v") is centred in a {@code col.score} cell
     * with {@code sidePad} on both sides, away sits left-aligned in an equal cell, so the dash is the line's centre with
     * an even gap to both names.
     *
     * <p>The playtest bug this closes ("Wolverhampton Wanderers–", then a wide gap): a cell's {@code width(...)} sizes
     * the label to the whole cell and a label draws its text left-aligned by default, so the dash hugged the home name.
     * The middle label is centred here; {@code FixtureRowGuardTest} fails a screen that lays a {@code col.score} middle
     * out by hand. Returns the away cell; the row is not ended, so callers may add more columns.
     */
    public static Cell<?> fixtureRow(Table table, Actor home, Actor middle, Actor away, float clubWidth, float sidePad) {
        if (home instanceof Label h) {
            h.setAlignment(Align.right);
        }
        if (middle instanceof Label m) {
            m.setAlignment(Align.center);
        }
        if (away instanceof Label a) {
            a.setAlignment(Align.left);
        }
        table.add(home).width(clubWidth).right();
        table.add(middle).width(UiTheme.size("col.score")).center().padLeft(sidePad).padRight(sidePad);
        return table.add(away).width(clubWidth).left();
    }

    /**
     * UXP-29b: a "Home - Away" line for a card that takes the width its column gives: the two names share it equally
     * (home right-aligned, away left-aligned, the middle centred between them), each at least half a club column wide.
     */
    public static Cell<?> fixtureRowFlex(Table table, Actor home, Actor middle, Actor away) {
        if (home instanceof Label h) {
            h.setAlignment(Align.right);
        }
        if (middle instanceof Label m) {
            m.setAlignment(Align.center);
        }
        if (away instanceof Label a) {
            a.setAlignment(Align.left);
        }
        float club = UiTheme.size("col.club");
        table.add(home).minWidth(club * 0.5f).prefWidth(club).growX().uniformX().right();
        table.add(middle).width(UiTheme.size("col.score")).center();
        return table.add(away).minWidth(club * 0.5f).prefWidth(club).growX().uniformX().left();
    }

    /** a club name (ellipsised to its cell), in the accent when it is the player's club */
    public static VisLabel club(Club club, Club own, int align) {
        String name = club == null || club.getName() == null ? "" : club.getName();
        VisLabel label = new WrapLabel(name, align);
        label.setEllipsis(true);
        if (club != null && own != null && (club == own || club.getId() != null && club.getId().equals(own.getId()))) {
            label.setColor(UiTheme.color("accent"));
        }
        return label;
    }

    // ------------------------------------------------------------------ cards

    /** the panel colour the screens are drawn on, for the current theme (opaque) */
    public static Color panel() {
        try {
            return ThemeTokens.panelOf(ShellTheme.current());
        } catch (RuntimeException noTheme) {
            return ThemeTokens.panelOf(ShellTheme.byId(ShellTheme.CLASSIC_ID));
        }
    }

    /** a thin rimmed card: a faint wash of the text colour over the panel, a hairline rim in {@code rim} */
    public static Drawable card(Color rim) {
        Color panel = panel();
        boolean light = ThemeTokens.luminance(panel) > 0.4f;
        Color fill = mix(panel, extreme(panel, light), 0.04f);
        return new RimDrawable(fill, rim, false);
    }

    /** TB-11: a card of the given fill and rim (a board skin's disc) */
    public static Drawable card(Color fill, Color rim, boolean rounded) {
        return new RimDrawable(fill, rim, rounded);
    }

    /** a card with the rim in the faint divider colour */
    public static Drawable card() {
        Color rim = UiTheme.color("text.secondary");
        Color panel = panel();
        return card(mix(panel, rim, 0.45f));
    }

    // ------------------------------------------------------------------ form chips

    /** the last results as small rounded W/D/L chips, readable on every theme */
    public static VisTable formChips(List<Character> form) {
        VisTable chips = new VisTable();
        Color panel = panel();
        float size = UiTheme.size("preview.chip");
        for (Character r : form) {
            String token = r == 'W' ? "state.positive" : r == 'L' ? "state.negative" : "state.warning";
            Color[] colors = chipColors(UiTheme.color(token), panel);
            VisLabel letter = new WrapLabel(String.valueOf(r), Align.center);
            letter.setFontScale(UiTheme.fontScale("small"));
            letter.setColor(colors[2]);
            VisTable chip = new VisTable();
            chip.setBackground(new RimDrawable(colors[0], colors[1], true));
            chip.add(letter).center();
            chips.add(chip).size(size).padRight(UiTheme.space("xxs"));
        }
        return chips;
    }

    /**
     * the colours of a chip of {@code state} on {@code panel}: {fill, rim, letter}. The letter has at least
     * {@link ThemeTokens#MIN_CONTRAST}:1 against the fill.
     */
    public static Color[] chipColors(Color state, Color panel) {
        Color base = opaque(state);
        Color ground = opaque(panel);
        boolean light = ThemeTokens.luminance(ground) > 0.4f;
        Color fill = mix(ground, base, CHIP_WASH);
        Color letter = base;
        Color toward = extreme(ground, light);
        for (int step = 0; step < 40 && ThemeTokens.contrast(letter, fill) < ThemeTokens.MIN_CONTRAST; step++) {
            letter = mix(letter, toward, 0.05f);
        }
        if (ThemeTokens.contrast(letter, fill) < ThemeTokens.MIN_CONTRAST) {
            letter = toward.cpy();
        }
        return new Color[] { fill, base, letter };
    }

    static Color mix(Color from, Color to, float t) {
        Color c = from.cpy().lerp(to, t);
        c.a = 1f;
        return c;
    }

    /** black for a light ground, white for a dark one (the colour text is pushed toward) */
    private static Color extreme(Color template, boolean lightGround) {
        float v = lightGround ? 0f : 1f;
        return template.cpy().set(v, v, v, 1f);
    }

    private static Color opaque(Color c) {
        Color o = c.cpy();
        o.a = 1f;
        return o;
    }

    /**
     * a fill with a one-pixel rim; {@code rounded} cuts the corner pixels so a small chip reads as rounded. Drawn with
     * the skin's white region, no texture of its own.
     */
    static final class RimDrawable extends BaseDrawable {
        private final Color fill;
        private final Color rim;
        private final boolean rounded;
        private TextureRegion white;

        /**
         * A 1x1 white pixel of our own: the skin has "white" only as a drawable, not as a TextureRegion, so
         * {@code getRegion("white")} threw on the match preview (Jenkins smoke #156). Made once, never disposed (tiny).
         */
        private static TextureRegion whitePixel() {
            if (sharedWhite == null) {
                com.badlogic.gdx.graphics.Pixmap p = new com.badlogic.gdx.graphics.Pixmap(1, 1,
                        com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
                p.drawPixel(0, 0, 0xFFFFFFFF); // opaque white; tinted by the batch colour when drawn
                sharedWhite = new TextureRegion(new com.badlogic.gdx.graphics.Texture(p));
                p.dispose();
            }
            return sharedWhite;
        }

        private static TextureRegion sharedWhite;

        RimDrawable(Color fill, Color rim, boolean rounded) {
            this.fill = fill.cpy();
            this.rim = rim.cpy();
            this.rounded = rounded;
            float pad = 4f;
            setLeftWidth(pad);
            setRightWidth(pad);
            setTopHeight(pad / 2);
            setBottomHeight(pad / 2);
        }

        @Override
        public void draw(Batch batch, float x, float y, float width, float height) {
            if (white == null) {
                white = whitePixel();
            }
            Color old = batch.getColor().cpy();
            float a = old.a;
            float c = rounded ? 1f : 0f;
            batch.setColor(fill.r, fill.g, fill.b, fill.a * a);
            batch.draw(white, x + 1, y + 1, width - 2, height - 2);
            batch.setColor(rim.r, rim.g, rim.b, rim.a * a);
            batch.draw(white, x + c, y, width - 2 * c, 1);
            batch.draw(white, x + c, y + height - 1, width - 2 * c, 1);
            batch.draw(white, x, y + 1, 1, height - 2);
            batch.draw(white, x + width - 1, y + 1, 1, height - 2);
            batch.setColor(old);
        }
    }
}
