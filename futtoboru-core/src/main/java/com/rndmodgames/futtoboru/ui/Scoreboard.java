package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.match.ecs.view.KitColours;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-02a: the scoreboard strip of a match view, on newsprint: home name, a shirt-colour chip, the score over the clock
 * and half ("2nd half, 63 min"), a chip, the away name (docs/design/MATCH_DAY.md 2.2). One widget for the watch
 * screen today and the minute ticker later (MD-01f); the caller feeds it the score and the clock with {@link #set}.
 * The text, the colours and the width are pure static functions, tested headless.
 */
public final class Scoreboard extends VisTable {

    /** paper and ink of the strip, the ticker's own */
    public static final String PAPER = "ticker.paper";
    public static final String INK = "ticker.ink";
    public static final String INK_SOFT = "ticker.ink.soft";
    /** a chip with no known kit colour */
    public static final String NO_KIT = "text.muted";

    private final VisLabel score = new WrapLabel();
    private final VisLabel clock = new WrapLabel();
    private Cell<?> homeCell;
    private Cell<?> awayCell;

    /**
     * @param homeKit the home shirt colour, null when unknown (the neutral grey then)
     * @param awayKit the away shirt colour, null when unknown
     */
    public Scoreboard(String homeName, Color homeKit, String awayName, Color awayKit) {
        this(homeName, homeKit, awayName, awayKit, UiTheme.size("scoreboard.name.w"));
    }

    /**
     * MD-01f: a strip whose names take {@code nameW} each ({@link #nameWidthFor}), for a card narrower than the watch
     * screen's strip (the minute ticker, the result screen).
     */
    public Scoreboard(String homeName, Color homeKit, String awayName, Color awayKit, float nameW) {
        setBackground(tinted(PAPER));
        pad(UiTheme.space("xs"), UiTheme.space("sm"), UiTheme.space("xs"), UiTheme.space("sm"));
        setTouchable(Touchable.disabled);
        float chip = UiTheme.size("scoreboard.chip");
        homeCell = add(name(homeName, Align.right)).width(nameW).right();
        add(chip(homeKit)).size(chip).padLeft(UiTheme.space("xs")).padRight(UiTheme.space("xs"));
        VisTable centre = new VisTable();
        score.setColor(UiTheme.color(INK));
        score.setFontScale(UiTheme.fontScale("heading"));
        score.setAlignment(Align.center);
        clock.setColor(UiTheme.color(INK_SOFT));
        clock.setAlignment(Align.center);
        centre.add(score).growX().row();
        centre.add(clock).growX();
        add(centre).width(UiTheme.size("scoreboard.centre.w"));
        add(chip(awayKit)).size(chip).padLeft(UiTheme.space("xs")).padRight(UiTheme.space("xs"));
        awayCell = add(name(awayName, Align.left)).width(nameW).left();
    }

    /** MATCH-UX-8: shrinks the names so the strip is no wider than {@code width} (the room over the pitch), at every size */
    public void fitTo(float width) {
        float nameW = nameWidthFor(width);
        homeCell.width(nameW);
        awayCell.width(nameW);
        invalidateHierarchy();
    }

    /** the score and the clock line (from {@link #clockText}, or a tag such as "REPLAY") */
    public void set(int homeGoals, int awayGoals, String clockLine) {
        score.setText(scoreText(homeGoals, awayGoals));
        clock.setText(clockLine == null ? "" : clockLine);
    }

    /** the width the strip takes, from the theme sizes (names past theirs are cut with an ellipsis) */
    public static float preferredWidth() {
        return 2 * UiTheme.size("scoreboard.name.w") + 2 * UiTheme.size("scoreboard.chip")
                + UiTheme.size("scoreboard.centre.w") + 4 * UiTheme.space("xs") + 2 * UiTheme.space("sm");
    }

    /** MD-01f: the strip's width with names of {@code nameW} each */
    public static float preferredWidth(float nameW) {
        return preferredWidth() - 2 * UiTheme.size("scoreboard.name.w") + 2 * nameW;
    }

    /**
     * MD-01f: the name width that makes the strip fit {@code width}: the theme's when it already fits, never below a
     * quarter of it.
     */
    public static float nameWidthFor(float width) {
        float full = UiTheme.size("scoreboard.name.w");
        float fit = (width - (preferredWidth() - 2 * full)) / 2f;
        return Math.max(full / 4f, Math.min(full, fit));
    }

    /**
     * MD-01f: both chips told apart. When the two colours are still too close after the kit-clash rule (two clubs in
     * like shirts, or two with no kit sheet and so both the neutral grey), the visitors' chip takes the neutral change
     * colour farther from the home chip ({@link KitColours#neutral}; the rule {@link KitColours#clash}
     * is a placeholder). Copies, never the cached colours.
     *
     * @return {home, away}
     */
    public static Color[] distinctChips(Color home, Color away) {
        Color h = chipColour(home);
        Color a = chipColour(away);
        int homeRgb = Color.rgb888(h);
        if (KitColours.clash(homeRgb, Color.rgb888(a))) {
            a = chipColour(KitColours.neutral(homeRgb));
        }
        return new Color[] { h, a };
    }

    /** "2 - 1" */
    public static String scoreText(int homeGoals, int awayGoals) {
        return homeGoals + " - " + awayGoals;
    }

    /** "1st half, 12 min", "2nd half, 63 min", "Full time" */
    public static String clockText(int minute, boolean secondHalf, boolean finished) {
        if (finished) {
            return LanguageModLoader.getValue("scoreboard_full_time");
        }
        return LanguageModLoader.format(secondHalf ? "scoreboard_second_half" : "scoreboard_first_half",
                Math.max(1, minute));
    }

    /** MATCH-UX-9: the clock line kept during a replay, a small tag beside it ("2nd half, 55 min  [REPLAY]") */
    public static String withReplayTag(String clockLine, String tag) {
        return (clockLine == null ? "" : clockLine) + "  [" + tag + "]";
    }

    /** the chip's colour: the shirt's (a copy), or the neutral grey for a club with no kit sheet */
    public static Color chipColour(Color kit) {
        return kit != null ? kit.cpy() : UiTheme.color(NO_KIT);
    }

    /**
     * MD-02b: a chip colour from a shirt the pitch draws (0xRRGGBB, after the kit-clash rule, see
     * {@code KitColours}), so chip and pitch always agree; the neutral grey when unknown (negative).
     */
    public static Color chipColour(int rgb) {
        Color c = UiTheme.color(NO_KIT);
        if (rgb >= 0) {
            Color.rgb888ToColor(c, rgb);
            c.a = 1f;
        }
        return c;
    }

    private VisLabel name(String text, int align) {
        VisLabel label = new WrapLabel(text == null ? "" : text);
        label.setColor(UiTheme.color(INK));
        label.setFontScale(UiTheme.fontScale("subheading"));
        label.setEllipsis(true);
        label.setAlignment(align);
        return label;
    }

    /** the shirt colour inside a thin ink edge, so a white shirt still shows on the paper */
    private VisTable chip(Color kit) {
        VisTable edge = new VisTable();
        edge.setBackground(tinted(INK));
        edge.add(new Image(VisUI.getSkin().newDrawable("white", chipColour(kit)))).grow()
                .pad(UiTheme.size("ticker.rule"));
        return edge;
    }

    private static Drawable tinted(String token) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(token));
    }
}
