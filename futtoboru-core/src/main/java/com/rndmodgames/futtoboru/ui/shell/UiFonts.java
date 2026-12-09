package com.rndmodgames.futtoboru.ui.shell;

import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.Hinting;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.system.Log;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/screens/tables/UiFonts.java (U-20a)
/**
 * U-20a: the fonts of a front-end theme, made with FreeType at {@code size x UI scale} and drawn at {@code 1/scale},
 * so text stays sharp when the stage is scaled ({@code ui/UiScale}). {@code default} is the bitmap font of the VisUI
 * skin, shared and never disposed here; it is also the fallback when the FreeType natives cannot load (headless runs)
 * or a font file is missing. The fonts are owned by the {@link ShellSkin} and disposed with it.
 */
final class UiFonts implements Disposable {

    /** Latin-1 (Spanish included) and the few marks the bundles use */
    private static final String CHARACTERS = FreeTypeFontGenerator.DEFAULT_CHARS + "–—‘’“”"
            + "…•×←↑→↓";

    /** the FreeType natives did not load on this run: every font is the skin's */
    private static boolean freeTypeMissing;

    private final Array<BitmapFont> made = new Array<>();
    private final Map<String, BitmapFont> bySize = new HashMap<>();

    final BitmapFont body;
    final BitmapFont small;
    final BitmapFont heading;
    final BitmapFont title;
    final BitmapFont display;

    // U-20h: the in-game sizes: denser than the front end (the screens were laid out for the 13 px bitmap font), one
    // per UiTheme font role (body, small, subheading, heading, title, display)
    final BitmapFont gameBody;
    final BitmapFont gameSmall;
    final BitmapFont gameLead;
    final BitmapFont gameHeading;
    final BitmapFont gameTitle;
    final BitmapFont gameDisplay;
    /** QOL2-U5: the body font at the heading, title and display sizes, for money (Cinzel draws "s" and "d" as small capitals) */
    final BitmapFont gameMoneyHeading;
    final BitmapFont gameMoneyTitle;
    final BitmapFont gameMoneyDisplay;

    UiFonts(ShellTheme theme, int scale) {
        BitmapFont skinFont = VisUI.getSkin().getFont("default-font");
        // CRAM-ACC: the text size choice scales every size (the classic theme keeps the skin's own font)
        float k = AccessOptions.textFactor();
        body = font(theme.bodyFont, sized(theme.bodySize, k), scale, skinFont);
        small = font(theme.bodyFont, sized(theme.smallSize, k), scale, skinFont);
        heading = font(theme.headingFont, sized(theme.headingSize, k), scale, skinFont);
        title = font(theme.headingFont, sized(theme.titleSize, k), scale, skinFont);
        display = font(theme.headingFont, sized(theme.displaySize, k), scale, skinFont);

        int[] game = gameSizes(theme);
        gameBody = font(theme.bodyFont, sized(game[0], k), scale, skinFont);
        gameSmall = font(theme.bodyFont, sized(game[1], k), scale, skinFont);
        gameLead = font(theme.bodyFont, sized(game[2], k), scale, skinFont);
        gameHeading = font(theme.headingFont, sized(game[3], k), scale, skinFont);
        gameTitle = font(theme.headingFont, sized(game[4], k), scale, skinFont);
        gameDisplay = font(theme.headingFont, sized(game[5], k), scale, skinFont);
        gameMoneyHeading = font(theme.bodyFont, sized(game[3], k), scale, skinFont);
        gameMoneyTitle = font(theme.bodyFont, sized(game[4], k), scale, skinFont);
        gameMoneyDisplay = font(theme.bodyFont, sized(game[5], k), scale, skinFont);
    }

    static int sized(int size, float factor) {
        return Math.max(6, Math.round(size * factor));
    }

    /**
     * U-20h: the in-game sizes at 1x: body, small, subheading (the body font), heading, title, display (the heading
     * font). Body and small one pixel under the front end's; the headings between the front end's heading and title.
     */
    static int[] gameSizes(ShellTheme theme) {
        return new int[] { theme.bodySize - 1, theme.smallSize - 1, theme.bodySize + 1, theme.headingSize - 2,
                theme.headingSize + 2, Math.max(theme.headingSize + 4, theme.titleSize - 4) };
    }

    /** whether {@code font} is the skin's bitmap font (a theme without fonts, or the fallback) */
    static boolean isSkinFont(BitmapFont font) {
        return font == VisUI.getSkin().getFont("default-font");
    }

    private BitmapFont font(String file, int size, int scale, BitmapFont skinFont) {
        if (file == null || ShellTheme.DEFAULT_FONT.equals(file) || freeTypeMissing || Gdx.files == null
                || !Gdx.files.internal(file).exists()) {
            return skinFont;
        }
        String key = file + "@" + size;
        BitmapFont font = bySize.get(key);
        if (font != null) {
            return font;
        }
        FreeTypeFontGenerator generator;
        try {
            generator = new FreeTypeFontGenerator(Gdx.files.internal(file));
        } catch (RuntimeException | LinkageError missing) {
            // no FreeType natives (a headless run): the theme draws with the skin's font instead of failing
            freeTypeMissing = true;
            Log.warn(Log.SYSTEM_INIT, "UiFonts: FreeType cannot load, the skin font instead: " + missing.getMessage());
            return skinFont;
        }
        try {
            FreeTypeFontParameter parameter = new FreeTypeFontParameter();
            parameter.size = pixelSize(size, scale);
            parameter.characters = CHARACTERS;
            parameter.hinting = Hinting.AutoSlight;
            parameter.minFilter = TextureFilter.Linear;
            parameter.magFilter = TextureFilter.Linear;
            parameter.kerning = true;
            font = generator.generateFont(parameter);
        } finally {
            generator.dispose();
        }
        // drawn at 1/scale: the stage's units scale it back to its own pixels
        if (scale > 1) {
            font.getData().setScale(drawScale(scale));
        }
        font.getData().markupEnabled = skinFont.getData().markupEnabled;
        font.setUseIntegerPositions(scale <= 1);
        made.add(font);
        bySize.put(key, font);
        return font;
    }

    /** the pixels a font of {@code size} (at 1x) is rasterised at for a UI scale: size x scale, 6 px at least */
    static int pixelSize(int size, int scale) {
        return Math.max(6, size * Math.max(1, scale));
    }

    /** the scale the font is drawn at inside the stage (1/scale) */
    static float drawScale(int scale) {
        return 1f / Math.max(1, scale);
    }

    @Override
    public void dispose() {
        for (BitmapFont font : made) {
            font.dispose();
        }
        made.clear();
        bySize.clear();
    }
}
