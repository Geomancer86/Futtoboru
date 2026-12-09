package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.widget.VisLabel;

/**
 * A label that keeps a real width when it wraps (playtest 4 Dec, sitting 3: the Travel strip and the committee's minute
 * book read one word per line; 3 Dec: the offer form's "He expects" line one letter per line).
 *
 * <p>The cause, every time: libGDX gives a wrapped {@code Label} a preferred and minimum width of 0, so in a cell
 * without an explicit {@code width(...)} the table shrinks it to nothing and the text stacks into a tall column. Fixing
 * each cell by hand let the same bug back in on every new screen. This label, when wrapping, asks for its text's natural
 * width capped at {@code text.wrap} (about 70 characters), and never less than {@code text.wrap.min} (or its text, when
 * shorter). An explicit cell width still wins.
 *
 * <p>Without wrap it is exactly a {@link VisLabel}: the constructors mirror VisLabel's (and Label's skin ones) and do
 * not turn wrap on. Every label in the game is built as a WrapLabel, so a later {@code setWrap(true)} anywhere gets the
 * real width; {@code WrapLabelGuardTest} fails the build on a raw {@code new VisLabel(} or {@code new Label(}.
 */
public class WrapLabel extends VisLabel {

    /** the floor when the theme is not loaded (headless tests) */
    static final float DEFAULT_MIN = 120f;
    /** the cap when the theme is not loaded */
    static final float DEFAULT_MAX = 600f;

    private static final GlyphLayout MEASURE = new GlyphLayout();

    {
        // REV65-01 (D31): a label that does not wrap and sits in a cell narrower than its text shows "..." instead of a
        // silent cut (Challenge the keeper, Defensive Midfielder, Visitors share received); wrapping turns it off
        setEllipsis(true);
    }

    @Override
    public void setWrap(boolean wrap) {
        super.setWrap(wrap);
        setEllipsis(!wrap);
    }

    public WrapLabel() {
        super();
    }

    public WrapLabel(CharSequence text) {
        super(text);
    }

    public WrapLabel(CharSequence text, Color textColor) {
        super(text, textColor);
    }

    public WrapLabel(CharSequence text, int alignment) {
        super(text, alignment);
    }

    public WrapLabel(CharSequence text, String styleName) {
        super(text, styleName);
    }

    public WrapLabel(CharSequence text, String fontName, Color color) {
        super(text, fontName, color);
    }

    public WrapLabel(CharSequence text, LabelStyle style) {
        super(text, style);
    }

    public WrapLabel(CharSequence text, Skin skin) {
        super(text, skin.get(LabelStyle.class));
    }

    public WrapLabel(CharSequence text, Skin skin, String styleName) {
        super(text, skin.get(styleName, LabelStyle.class));
    }

    /** a wrapping label: the text, wrap on */
    public static WrapLabel wrapped(CharSequence text) {
        WrapLabel l = new WrapLabel(text);
        l.setWrap(true);
        return l;
    }

    @Override
    public float getPrefWidth() {
        if (!getWrap()) {
            return super.getPrefWidth();
        }
        return Math.min(naturalWidth(), cap());
    }

    @Override
    public float getMinWidth() {
        if (!getWrap()) {
            return super.getMinWidth();
        }
        return Math.min(naturalWidth(), Math.min(floor(), cap()));
    }

    /** the measured one-line width, until the text, style or scale changes ({@link #invalidate}) */
    private float natural = -1f;

    @Override
    public void invalidate() {
        natural = -1f;
        super.invalidate();
    }

    /** the text's width on one line, in this label's font and scale */
    float naturalWidth() {
        if (natural < 0f) {
            natural = measure();
        }
        return natural;
    }

    private float measure() {
        LabelStyle style = getStyle();
        BitmapFont font = style == null ? null : style.font;
        CharSequence text = getText();
        if (font == null || text == null || text.length() == 0) {
            return 0f;
        }
        float oldX = font.getData().scaleX;
        float oldY = font.getData().scaleY;
        boolean scaled = getFontScaleX() != 1f || getFontScaleY() != 1f;
        if (scaled) {
            font.getData().setScale(oldX * getFontScaleX(), oldY * getFontScaleY());
        }
        synchronized (MEASURE) {
            MEASURE.setText(font, text);
            float w = MEASURE.width;
            if (scaled) {
                font.getData().setScale(oldX, oldY);
            }
            Drawable background = style.background;
            if (background != null) {
                w += background.getLeftWidth() + background.getRightWidth();
            }
            return (float) Math.ceil(w) + 1f;
        }
    }

    /**
     * FIX-UI65: the narrowest a wrapped label's cell may go. Put it after a cell's fixed width
     * ({@code .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())}): the label still reads at that width
     * where there is room, and narrows with the window instead of pinning the screen wider than the content panel,
     * which clips what is wider (U-21) and so hides the overflow from a test of the whole game.
     */
    public static float narrowest() {
        return floor();
    }

    private static float cap() {
        return token("text.wrap", DEFAULT_MAX);
    }

    private static float floor() {
        return token("text.wrap.min", DEFAULT_MIN);
    }

    private static float token(String name, float fallback) {
        try {
            float v = UiTheme.size(name);
            return v > 0 ? v : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}
