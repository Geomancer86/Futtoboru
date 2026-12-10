package com.rndmodgames.futtoboru.ui.shell;

import java.util.IdentityHashMap;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.Map;
import java.util.function.IntConsumer;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox.SelectBoxStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.badlogic.gdx.scenes.scene2d.ui.Window.WindowStyle;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.Scaling;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.LinkLabel.LinkLabelStyle;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisCheckBox.VisCheckBoxStyle;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextButton.VisTextButtonStyle;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.kotcrab.vis.ui.widget.VisTextField.VisTextFieldStyle;
import com.rndmodgames.futtoboru.ui.UiScale;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/screens/tables/SettingsSkin.java (U-20a)
/**
 * U-20a: the code-drawn skin of the front end (docs/design/FRONTEND_MENUS.md section 2). Every drawable is rasterised
 * here from the {@link ShellTheme} tokens into a {@link Pixmap} with supersampled anti-aliasing (no image files):
 * buttons (plain, primary, quiet, each with a keyboard-focus look), panels and cards, the heading rule, the radial
 * backdrop with its glow and grain, the side veil and vignette, switch, select box, scroll bar and text field.
 * The {@link ShellTheme.Frame#STOCK STOCK} frame (classic) keeps the VisUI/tixel styles as they are.
 *
 * <p>Screens keep building ordinary VisUI widgets and call {@link #shell(Actor)} on the finished tree; extra pieces are
 * {@link #primary}, {@link #quiet}, {@link #heading}, {@link #panel}, {@link #card} and {@link #backdrop(Stage)}.
 *
 * <p>One skin per (theme, UI scale), reference counted: each screen {@link #acquire()}s it and {@link #release}s it in
 * {@code dispose}; the last release disposes its textures and fonts. A screen whose skin is no longer
 * {@link #isCurrent(ShellSkin) current} (the theme or the UI scale changed) builds itself again.
 */
public final class ShellSkin implements Disposable {

    /** supersamples per pixel side of the rasteriser */
    private static final int SAMPLES = 4;
    private static final int SWITCH_W = 40;
    private static final int SWITCH_H = 20;

    private static ShellSkin shared;

    private int owners;
    private final Array<Texture> textures = new Array<>();
    private final Map<LabelStyle, LabelStyle> restyled = new IdentityHashMap<>();

    public final ShellTheme theme;
    public final int scale;
    /** CRAM-ACC: the text size and contrast this skin was made for ({@link AccessOptions#skinKey()}) */
    final String accessKey = AccessOptions.skinKey();
    /** FIX-FONT-LEAK: the VisUI skin this one borrows its bitmap font and drawables from; a reloaded VisUI (a new
     *  application in the same JVM, as the screen tests do) makes a new skin, else {@link GameDress} no longer finds
     *  the bitmap font by identity and the labels keep it instead of the theme's fonts */
    private final Skin visSkin = VisUI.getSkin();
    private final boolean stock;
    private final UiFonts fonts;

    public final Color text;
    public final Color textDim;
    public final Color accent;

    public final BitmapFont font;
    public final BitmapFont smallFont;
    public final BitmapFont headingFont;
    public final BitmapFont titleFont;
    public final BitmapFont displayFont;

    public final Drawable backdrop;
    public final Drawable panel;
    /** the panel of a dialog or window over a screen: as {@link #panel} but opaque, so nothing behind reads through */
    public final Drawable dialogPanel;
    public final Drawable card;
    public final Drawable rule;
    /** a veil in the background colour, opaque on the left and clear on the right (keeps a left column readable) */
    public final Drawable sideVeil;
    /** the corners darkened to the background edge colour */
    public final Drawable vignette;
    /** a small round badge in the accent (club initials) */
    public final Drawable badge;

    public final VisTextButtonStyle buttonStyle;
    public final VisTextButtonStyle buttonFocusStyle;
    public final VisTextButtonStyle primaryStyle;
    public final VisTextButtonStyle primaryFocusStyle;
    public final VisTextButtonStyle quietStyle;
    public final VisTextButtonStyle quietFocusStyle;
    public final VisCheckBoxStyle switchStyle;
    public final SelectBoxStyle selectStyle;
    public final ScrollPaneStyle scrollStyle;
    /** a scroll pane without a background (a whole screen that scrolls when it does not fit) */
    public final ScrollPaneStyle scrollBareStyle;
    public final VisTextFieldStyle textFieldStyle;
    public final ListStyle listStyle;
    public final LinkLabelStyle linkStyle;
    /** a dialog: the panel, the title in the heading font and the accent, the scrim behind */
    public final WindowStyle windowStyle;

    public final LabelStyle textStyle;
    public final LabelStyle dimStyle;
    public final LabelStyle smallDimStyle;
    public final LabelStyle accentStyle;
    public final LabelStyle headingStyle;
    public final LabelStyle titleStyle;
    public final LabelStyle displayStyle;
    public final LabelStyle onAccentStyle;
    public final LabelStyle onAccentSmallStyle;
    /** the heading font in the dim text (a subtitle) */
    public final LabelStyle headingDimStyle;
    /** the heading font in the text colour (a name on a card) */
    public final LabelStyle headingTextStyle;
    /** the tint a picture (the ground art) is drawn with behind the veil, so it reads as dusk; null: no picture */
    public final Color pictureTint;

    // U-20c / U-20d: the pieces of the load and settings windows
    /** an option of a segmented control: the accent fill when checked */
    public final VisTextButtonStyle segmentStyle;
    /** a tab of a tab bar: the accent text and underline when checked */
    public final VisTextButtonStyle tabStyle;
    /** a destructive action (Delete...): the danger colour */
    public final VisTextButtonStyle dangerStyle;
    /** a selectable row (a save of the load list): a faint fill under the mouse, the accent rim when checked */
    public final Button.ButtonStyle rowStyle;
    public final LabelStyle smallTextStyle;
    public final LabelStyle smallAccentStyle;
    public final LabelStyle dangerTextStyle;
    public final LabelStyle smallDangerStyle;
    /** a box around a warning (a damaged save): the danger rim */
    public final Drawable dangerBox;
    // U-20f: the pieces of the new career wizard
    /** a selectable card (a season, a country, a club): a thin rim, the accent rim and a wash when checked */
    public final Button.ButtonStyle cardStyle;
    /** a chip (a background): a small rimmed button, the accent text and rim when checked */
    public final VisTextButtonStyle chipStyle;
    /** a step of a stepper: the current one as a checked tab, the ones not reached yet off (dim) */
    public final VisTextButtonStyle stepStyle;
    /** a finished step of a stepper: the text colour (a press goes back to it) */
    public final VisTextButtonStyle stepDoneStyle;
    /** the thickness of a {@link #divider()} */
    public final float hairline = 1f;
    private final Drawable dotDrawable;
    private final Drawable dividerDrawable;
    private final Drawable segmentFrame;
    private final Drawable tagFrame;
    private final Drawable tagDangerFrame;

    // U-20h: the in-game pieces (docs/design/FRONTEND_MENUS.md section 4, U-20h)
    /** the in-game fonts, one per UiTheme font role: body, small, subheading, heading, title, display */
    public final BitmapFont gameFont;
    public final BitmapFont gameSmallFont;
    public final BitmapFont gameLeadFont;
    public final BitmapFont gameHeadingFont;
    public final BitmapFont gameTitleFont;
    public final BitmapFont gameDisplayFont;
    private final BitmapFont gameMoneyHeadingFont;
    private final BitmapFont gameMoneyTitleFont;
    private final BitmapFont gameMoneyDisplayFont;
    /** the in-game buttons: the front end's faces in the in-game font; a toggle has the accent rim when checked */
    public final VisTextButtonStyle gameButtonStyle;
    public final VisTextButtonStyle gameToggleStyle;
    public final VisTextButtonStyle gamePrimaryStyle;
    public final VisTextButtonStyle gameQuietStyle;
    /** an entry of the in-game menu: flat, a wash under the mouse, the accent bar and text when checked */
    public final VisTextButtonStyle navStyle;
    public final VisCheckBoxStyle gameSwitchStyle;
    public final SelectBoxStyle gameSelectStyle;
    public final VisTextFieldStyle gameTextFieldStyle;
    public final ListStyle gameListStyle;
    /** the header of a data table: the small font (dim through the label colour) */
    public final LabelStyle gameHeaderStyle;
    /** a tooltip: a small opaque panel with a hairline rim; null keeps the skin's */
    public final Drawable tooltipBackground;
    /** a box around a few lines inside a screen (the old dark "button" background); null keeps the skin's */
    public final Drawable box;
    /** the faint fill of every other row of a data table, and of the row under the mouse; null: no bands */
    public final Drawable rowZebra;
    public final Drawable rowHover;
    /** the colour separators are drawn in (a hairline of the border); null keeps the skin's */
    public final Color dividerTint;
    /** U-20 polish: a VisUI separator as a 1 px hairline (drawn white, tinted {@link #dividerTint}); null keeps VisUI's */
    public final com.kotcrab.vis.ui.widget.Separator.SeparatorStyle separatorStyle;
    /** U-20 polish: a row of an in-game list (a message, a filter): flat, a wash under the mouse, the accent bar when
     * checked; small padding */
    public final Button.ButtonStyle listRowStyle;
    /** U-20 polish: a toast: the tooltip panel; null keeps VisUI's */
    public final com.kotcrab.vis.ui.widget.toast.Toast.ToastStyle toastStyle;
    /** U-20 polish: the busy bar under the top bar's action: a thin accent segment */
    public final com.kotcrab.vis.ui.widget.BusyBar.BusyBarStyle busyBarStyle;
    /** the skin's bitmap font and the VisUI styles the in-game walker maps to the theme's */
    final BitmapFont skinFont;
    final LabelStyle visSmallLabel;
    final VisTextButtonStyle visToggle;
    final VisTextButtonStyle visBlue;
    final Drawable visButton;
    private GameDress gameDress;

    // ------------------------------------------------------------------ sharing

    /** the skin for a new owner (a screen); give it back with {@link #release(ShellSkin)} in its dispose */
    public static synchronized ShellSkin acquire() {
        ShellSkin skin = shared();
        skin.owners++;
        return skin;
    }

    /** an owner went away: the last one disposes the textures and the fonts of that skin */
    public static synchronized void release(ShellSkin skin) {
        if (skin == null) {
            return;
        }
        if (skin.owners > 0) {
            skin.owners--;
        }
        if (skin.owners == 0) {
            if (shared == skin) {
                shared = null;
            }
            skin.dispose();
        }
    }

    /** whether {@code skin} is still the one of the current theme and UI scale (else the screen rebuilds) */
    public static synchronized boolean isCurrent(ShellSkin skin) {
        ShellTheme theme = ShellTheme.current();
        return skin != null && skin.theme == theme && skin.scale == scaleFor(theme)
                && skin.accessKey.equals(AccessOptions.skinKey()) && skin.visSkin == loadedVisSkin();
    }

    /** the skin of the current theme and scale, made on the first call (GL thread) and again when either changes */
    static synchronized ShellSkin shared() {
        ShellTheme theme = ShellTheme.current();
        int scale = scaleFor(theme);
        if (shared == null || shared.theme != theme || shared.scale != scale
                || !shared.accessKey.equals(AccessOptions.skinKey()) || shared.visSkin != loadedVisSkin()) {
            if (shared != null && shared.owners == 0) {
                shared.dispose();
            }
            shared = new ShellSkin(theme, scale);
        }
        return shared;
    }

    /** the loaded VisUI skin, null when VisUI is not loaded */
    private static Skin loadedVisSkin() {
        return VisUI.isLoaded() ? VisUI.getSkin() : null;
    }

    private static int scaleFor(ShellTheme theme) {
        return theme.ownFonts() ? Math.max(1, Math.round(UiScale.currentScale())) : 1;
    }

    private ShellSkin(ShellTheme theme, int scale) {
        this.theme = theme;
        this.scale = scale;
        this.stock = theme.isStock();

        text = AccessOptions.shellText(new Color(theme.text));
        textDim = AccessOptions.shellText(new Color(theme.textDim));
        accent = new Color(theme.accent);

        fonts = new UiFonts(theme, scale);
        font = fonts.body;
        smallFont = fonts.small;
        headingFont = fonts.heading;
        titleFont = fonts.title;
        displayFont = fonts.display;

        Skin vis = VisUI.getSkin();

        if (stock) {
            backdrop = tint(theme.background);
            panel = vis.getDrawable("window");
            dialogPanel = panel;
            card = vis.newDrawable("white", alpha(theme.panel, theme.panelAlpha));
            pads(card, 10, 10, 10, 10);
            rule = vis.newDrawable("white", alpha(theme.border, theme.borderAlpha));
            sideVeil = tint(alpha(theme.background, 0f));
            vignette = sideVeil;
            badge = vis.getDrawable("button");

            buttonStyle = new VisTextButtonStyle(vis.get(VisTextButtonStyle.class));
            primaryStyle = new VisTextButtonStyle(vis.get("blue", VisTextButtonStyle.class));
            quietStyle = new VisTextButtonStyle(buttonStyle);
            quietStyle.fontColor = textDim;
            quietStyle.overFontColor = text;
            switchStyle = vis.get(VisCheckBoxStyle.class);
            selectStyle = vis.get(SelectBoxStyle.class);
            scrollStyle = vis.get("list", ScrollPaneStyle.class);
            scrollBareStyle = new ScrollPaneStyle(vis.get(ScrollPaneStyle.class));
            scrollBareStyle.background = null;
            textFieldStyle = vis.get(VisTextFieldStyle.class);
            listStyle = vis.get(ListStyle.class);
            linkStyle = vis.get(LinkLabelStyle.class);
        } else {
            backdrop = new TextureRegionDrawable(new TextureRegion(backdropTexture()));
            panel = panelPatch(theme.shadow, theme.panelAlpha);
            dialogPanel = panelPatch(theme.shadow, 1f);
            card = panelPatch(0f, theme.panelAlpha);
            rule = new TextureRegionDrawable(new TextureRegion(ruleTexture()));
            sideVeil = new TextureRegionDrawable(new TextureRegion(sideVeilTexture()));
            vignette = new TextureRegionDrawable(new TextureRegion(vignetteTexture()));
            badge = badgeDrawable();

            buttonStyle = new VisTextButtonStyle();
            buttonStyle.up = button(Look.UP, Rank.PLAIN);
            buttonStyle.over = button(Look.OVER, Rank.PLAIN);
            buttonStyle.down = button(Look.DOWN, Rank.PLAIN);
            buttonStyle.disabled = button(Look.DISABLED, Rank.PLAIN);
            buttonStyle.font = font;
            buttonStyle.fontColor = text;
            buttonStyle.overFontColor = accent;
            buttonStyle.downFontColor = accent;
            buttonStyle.disabledFontColor = textDim;

            primaryStyle = new VisTextButtonStyle(buttonStyle);
            primaryStyle.up = button(Look.UP, Rank.PRIMARY);
            primaryStyle.over = button(Look.OVER, Rank.PRIMARY);
            primaryStyle.down = button(Look.DOWN, Rank.PRIMARY);
            primaryStyle.fontColor = new Color(theme.onAccent);
            primaryStyle.overFontColor = new Color(theme.onAccent);
            primaryStyle.downFontColor = new Color(theme.onAccent);

            quietStyle = new VisTextButtonStyle(buttonStyle);
            quietStyle.up = button(Look.UP, Rank.QUIET);
            quietStyle.over = button(Look.OVER, Rank.QUIET);
            quietStyle.down = button(Look.DOWN, Rank.QUIET);
            quietStyle.fontColor = textDim;
            quietStyle.overFontColor = text;
            quietStyle.downFontColor = text;

            switchStyle = themeSwitch();
            scrollStyle = themeScroll(themeInset());
            scrollBareStyle = themeScroll(null);
            selectStyle = themeSelect();
            textFieldStyle = themeTextField();
            listStyle = selectStyle.listStyle;
            linkStyle = new LinkLabelStyle(smallFont, textDim, tint(accent));
        }

        windowStyle = new WindowStyle(vis.get(WindowStyle.class));
        if (!stock) {
            windowStyle.background = dialogPanel;
            windowStyle.titleFont = headingFont;
            windowStyle.titleFontColor = new Color(theme.accent);
            // the scrim: black on the dark themes, the ink on the paper of a light one
            windowStyle.stageBackground = tint(alpha(light() ? theme.text : Color.BLACK, theme.scrim));
        }

        buttonFocusStyle = focusOf(buttonStyle, Rank.PLAIN);
        primaryFocusStyle = focusOf(primaryStyle, Rank.PRIMARY);
        quietFocusStyle = focusOf(quietStyle, Rank.QUIET);

        textStyle = new LabelStyle(font, text);
        dimStyle = new LabelStyle(font, textDim);
        smallDimStyle = new LabelStyle(smallFont, textDim);
        accentStyle = new LabelStyle(font, accent);
        headingStyle = new LabelStyle(headingFont, accent);
        titleStyle = new LabelStyle(titleFont, text);
        displayStyle = new LabelStyle(displayFont, text);
        onAccentStyle = new LabelStyle(font, stock ? text : theme.onAccent);
        onAccentSmallStyle = new LabelStyle(smallFont, stock ? textDim : alpha(theme.onAccent, 0.78f));
        headingDimStyle = new LabelStyle(headingFont, textDim);
        headingTextStyle = new LabelStyle(headingFont, text);
        smallTextStyle = new LabelStyle(smallFont, text);
        smallAccentStyle = new LabelStyle(smallFont, accent);
        dangerTextStyle = new LabelStyle(font, new Color(theme.danger));
        smallDangerStyle = new LabelStyle(smallFont, new Color(theme.danger));
        if (stock) {
            VisTextButtonStyle toggle = vis.get("toggle", VisTextButtonStyle.class);
            segmentStyle = new VisTextButtonStyle(toggle);
            tabStyle = new VisTextButtonStyle(toggle);
            rowStyle = new VisTextButtonStyle(toggle);
            dangerStyle = new VisTextButtonStyle(buttonStyle);
            dangerStyle.fontColor = new Color(theme.danger);
            dangerBox = card;
            Drawable dot = vis.newDrawable("white", accent);
            dot.setMinWidth(6);
            dot.setMinHeight(6);
            dotDrawable = dot;
            dividerDrawable = rule;
            segmentFrame = null;
            tagFrame = null;
            tagDangerFrame = null;
            cardStyle = new VisTextButtonStyle(toggle);
            chipStyle = new VisTextButtonStyle(toggle);
            stepStyle = new VisTextButtonStyle(toggle);
            stepDoneStyle = new VisTextButtonStyle(toggle);
        } else {
            segmentStyle = new VisTextButtonStyle();
            segmentStyle.font = font;
            segmentStyle.up = flat(alpha(theme.accent, 0f), 14, 6);
            segmentStyle.over = flat(alpha(theme.accent, 0.10f), 14, 6);
            segmentStyle.down = flat(alpha(theme.accent, 0.22f), 14, 6);
            segmentStyle.checked = flat(theme.accent, 14, 6);
            segmentStyle.checkedOver = flat(mix(theme.accent, Color.WHITE, 0.12f), 14, 6);
            segmentStyle.disabled = segmentStyle.up;
            segmentStyle.fontColor = textDim;
            segmentStyle.overFontColor = text;
            segmentStyle.downFontColor = text;
            segmentStyle.checkedFontColor = new Color(theme.onAccent);
            segmentStyle.checkedOverFontColor = new Color(theme.onAccent);
            segmentStyle.disabledFontColor = alpha(theme.textDim, 0.5f);

            tabStyle = new VisTextButtonStyle();
            tabStyle.font = font;
            tabStyle.up = flat(alpha(theme.accent, 0f), 2, 10);
            tabStyle.checked = underline();
            tabStyle.fontColor = textDim;
            tabStyle.overFontColor = text;
            tabStyle.checkedFontColor = accent;
            tabStyle.checkedOverFontColor = accent;

            dangerStyle = new VisTextButtonStyle(buttonStyle);
            dangerStyle.up = rimmed(theme.danger, 0f, 0.45f, 14, 7);
            dangerStyle.over = rimmed(theme.danger, 0.10f, 0.8f, 14, 7);
            dangerStyle.down = rimmed(theme.danger, 0.2f, 0.9f, 14, 7);
            dangerStyle.fontColor = new Color(theme.danger);
            dangerStyle.overFontColor = new Color(theme.danger);
            dangerStyle.downFontColor = new Color(theme.danger);

            Button.ButtonStyle row = new Button.ButtonStyle();
            row.up = flat(alpha(theme.accent, 0f), 14, 10);
            row.over = flat(alpha(theme.accent, 0.07f), 14, 10);
            row.down = flat(alpha(theme.accent, 0.14f), 14, 10);
            row.checked = rimmed(theme.accent, 0.10f, 0.9f, 14, 10);
            row.checkedOver = row.checked;
            rowStyle = row;

            dangerBox = rimmed(theme.danger, 0.06f, 0.9f, 16, 12);
            Pixmap dot = pixmap(6, 6);
            paint(dot, circle(3, 3, 3), theme.accent);
            dotDrawable = new TextureRegionDrawable(new TextureRegion(texture(dot, true)));
            dividerDrawable = tint(alpha(theme.border, Math.max(0.25f, theme.borderAlpha)));
            segmentFrame = rimmed(theme.accent, 0f, 0.38f, 1, 1);
            tagFrame = rimmed(theme.accent, 0f, 0.9f, 6, 1);
            tagDangerFrame = rimmed(theme.danger, 0f, 0.9f, 6, 1);

            float rim = Math.max(0.25f, theme.borderAlpha);
            Button.ButtonStyle cardFace = new Button.ButtonStyle();
            cardFace.up = rimmed(theme.border, 0f, rim, 16, 12);
            cardFace.over = rimmed(theme.accent, 0.07f, 0.8f, 16, 12);
            cardFace.down = rimmed(theme.accent, 0.14f, 0.9f, 16, 12);
            cardFace.checked = rimmed(theme.accent, 0.10f, 0.9f, 16, 12);
            cardFace.checkedOver = cardFace.checked;
            cardFace.disabled = rimmed(theme.border, 0f, rim * 0.5f, 16, 12);
            cardStyle = cardFace;

            chipStyle = new VisTextButtonStyle();
            chipStyle.font = font;
            chipStyle.up = rimmed(theme.border, 0f, rim, 14, 6);
            chipStyle.over = rimmed(theme.accent, 0.07f, 0.8f, 14, 6);
            chipStyle.down = rimmed(theme.accent, 0.14f, 0.9f, 14, 6);
            chipStyle.checked = rimmed(theme.accent, 0.10f, 0.9f, 14, 6);
            chipStyle.checkedOver = chipStyle.checked;
            chipStyle.fontColor = text;
            chipStyle.overFontColor = accent;
            chipStyle.downFontColor = accent;
            chipStyle.checkedFontColor = accent;
            chipStyle.checkedOverFontColor = accent;
            chipStyle.disabledFontColor = alpha(theme.textDim, 0.5f);

            stepStyle = new VisTextButtonStyle(tabStyle);
            stepStyle.disabledFontColor = alpha(theme.textDim, 0.5f);
            stepDoneStyle = new VisTextButtonStyle(stepStyle);
            stepDoneStyle.fontColor = text;
            stepDoneStyle.overFontColor = accent;
        }

        // U-20h: the in-game pieces
        gameFont = fonts.gameBody;
        gameSmallFont = fonts.gameSmall;
        gameLeadFont = fonts.gameLead;
        gameHeadingFont = fonts.gameHeading;
        gameTitleFont = fonts.gameTitle;
        gameDisplayFont = fonts.gameDisplay;
        gameMoneyHeadingFont = fonts.gameMoneyHeading;
        gameMoneyTitleFont = fonts.gameMoneyTitle;
        gameMoneyDisplayFont = fonts.gameMoneyDisplay;
        skinFont = vis.getFont("default-font");
        visSmallLabel = vis.has("small", LabelStyle.class) ? vis.get("small", LabelStyle.class) : null;
        visToggle = vis.get("toggle", VisTextButtonStyle.class);
        visBlue = vis.get("blue", VisTextButtonStyle.class);
        visButton = vis.getDrawable("button");
        gameHeaderStyle = new LabelStyle(gameSmallFont, Color.WHITE);
        if (stock) {
            gameButtonStyle = buttonStyle;
            gameToggleStyle = visToggle;
            gamePrimaryStyle = primaryStyle;
            gameQuietStyle = quietStyle;
            navStyle = visToggle;
            gameSwitchStyle = switchStyle;
            gameSelectStyle = selectStyle;
            gameTextFieldStyle = textFieldStyle;
            gameListStyle = listStyle;
            tooltipBackground = null;
            box = null;
            rowZebra = null;
            rowHover = null;
            dividerTint = null;
            separatorStyle = null;
            listRowStyle = vis.get("toggle", VisTextButtonStyle.class);
            toastStyle = null;
            busyBarStyle = vis.get(com.kotcrab.vis.ui.widget.BusyBar.BusyBarStyle.class);
        } else {
            gameButtonStyle = withFont(buttonStyle, gameFont);
            gamePrimaryStyle = withFont(primaryStyle, gameFont);
            gameQuietStyle = withFont(quietStyle, gameFont);
            gameToggleStyle = withFont(buttonStyle, gameFont);
            gameToggleStyle.checked = rimmed(theme.accent, 0.16f, 0.95f, 14, 7);
            gameToggleStyle.checkedOver = gameToggleStyle.checked;
            gameToggleStyle.checkedFontColor = accent;
            gameToggleStyle.checkedOverFontColor = accent;

            navStyle = new VisTextButtonStyle();
            navStyle.font = font;
            navStyle.up = navFace(0f, 0f);
            navStyle.over = navFace(0.07f, 0f);
            navStyle.down = navFace(0.14f, 0f);
            navStyle.checked = navFace(0.12f, 1f);
            navStyle.checkedOver = navFace(0.16f, 1f);
            navStyle.fontColor = textDim;
            navStyle.overFontColor = text;
            navStyle.downFontColor = text;
            navStyle.checkedFontColor = accent;
            navStyle.checkedOverFontColor = accent;
            navStyle.disabledFontColor = alpha(theme.textDim, 0.5f);

            gameSwitchStyle = new VisCheckBoxStyle(switchStyle);
            gameSwitchStyle.font = gameFont;
            gameSelectStyle = new SelectBoxStyle(selectStyle);
            gameSelectStyle.font = gameFont;
            gameSelectStyle.listStyle = new ListStyle(selectStyle.listStyle);
            gameSelectStyle.listStyle.font = gameFont;
            gameListStyle = gameSelectStyle.listStyle;
            gameTextFieldStyle = new VisTextFieldStyle(textFieldStyle);
            gameTextFieldStyle.font = gameFont;
            gameTextFieldStyle.messageFont = gameFont;

            tooltipBackground = tooltipFace();
            float rim = Math.max(0.25f, theme.borderAlpha);
            box = rimmed(theme.border, light() ? 0.05f : 0.06f, rim, 8, 5);
            rowZebra = tint(alpha(light() ? Color.BLACK : Color.WHITE, light() ? 0.04f : 0.03f));
            rowHover = tint(alpha(theme.accent, 0.12f));
            dividerTint = alpha(theme.border, rim);
            separatorStyle = new com.kotcrab.vis.ui.widget.Separator.SeparatorStyle(tint(Color.WHITE), 1);

            Button.ButtonStyle listRow = new Button.ButtonStyle();
            listRow.up = navFace(0f, 0f, 10, 8, 4);
            listRow.over = navFace(0.07f, 0f, 10, 8, 4);
            listRow.down = navFace(0.14f, 0f, 10, 8, 4);
            listRow.checked = navFace(0.12f, 1f, 10, 8, 4);
            listRow.checkedOver = navFace(0.16f, 1f, 10, 8, 4);
            listRowStyle = listRow;

            com.kotcrab.vis.ui.widget.toast.Toast.ToastStyle visToast = vis.get(
                    com.kotcrab.vis.ui.widget.toast.Toast.ToastStyle.class);
            toastStyle = new com.kotcrab.vis.ui.widget.toast.Toast.ToastStyle(tooltipBackground,
                    visToast.closeButtonStyle);

            com.kotcrab.vis.ui.widget.BusyBar.BusyBarStyle visBusy = vis.get(
                    com.kotcrab.vis.ui.widget.BusyBar.BusyBarStyle.class);
            busyBarStyle = new com.kotcrab.vis.ui.widget.BusyBar.BusyBarStyle(tint(alpha(theme.accent, 0.9f)),
                    visBusy.segmentOverflow, visBusy.segmentWidth, 3);
        }

        // dark themes: the picture in the glow colour, dim (dusk); the light theme: a faded sepia print
        pictureTint = stock ? null
                : light() ? alpha(mix(theme.background, Color.WHITE, 0.2f), 0.30f)
                        : alpha(mix(theme.glow, Color.WHITE, 0.35f), 0.42f);
    }

    // ------------------------------------------------------------------ what screens call

    /** the skin on every widget under {@code actor} and the plain white labels in the theme text; after building */
    public void shell(Actor actor) {
        dress(actor);
        plainText(actor);
    }

    /** the skin on buttons, switches, select boxes, scroll panes, fields, lists and links under the actor */
    public void dress(Actor actor) {
        if (actor instanceof com.kotcrab.vis.ui.widget.VisRadioButton) {
            return; // QOL2-U9: a one-of-several choice keeps its round radio look, never a switch
        }
        if (actor instanceof VisCheckBox) {
            VisCheckBox box = (VisCheckBox) actor;
            if (!stock && box.getStyle() != switchStyle) {
                box.setStyle(switchStyle);
                box.setFocusBorderEnabled(false);
                box.getBackgroundImage().setDrawable(switchStyle.checkBackground);
                box.getTickImage().setDrawable(switchStyle.tick);
                box.getImageStackCell().size(SWITCH_W, SWITCH_H);
                box.invalidateHierarchy();
            }
            return;
        }
        if (actor instanceof TextButton) {
            TextButton button = (TextButton) actor;
            if (!ranked(button)) {
                button.setStyle(buttonStyle);
            }
            if (button instanceof VisTextButton) {
                ((VisTextButton) button).setFocusBorderEnabled(false);
            }
            return;
        }
        if (actor instanceof SelectBox) {
            ((SelectBox<?>) actor).setStyle(selectStyle);
            ((SelectBox<?>) actor).getList().validate();
            return;
        }
        if (actor instanceof ScrollPane) {
            ScrollPane scroll = (ScrollPane) actor;
            if (scroll.getStyle() != scrollStyle && scroll.getStyle() != scrollBareStyle) {
                scroll.setStyle(scrollStyle);
            }
            if (scroll.getActor() != null) {
                dress(scroll.getActor());
            }
            return;
        }
        if (actor instanceof VisTextField) {
            VisTextField field = (VisTextField) actor;
            if (field.getStyle() != textFieldStyle) {
                field.setStyle(textFieldStyle);
            }
            field.setFocusBorderEnabled(false);
            return;
        }
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.List) {
            ((com.badlogic.gdx.scenes.scene2d.ui.List<?>) actor).setStyle(listStyle);
            return;
        }
        if (actor instanceof LinkLabel) {
            ((LinkLabel) actor).setStyle(linkStyle);
            return;
        }
        if (actor instanceof Label) {
            Label label = (Label) actor;
            LabelStyle style = label.getStyle();
            if (style.font != font && UiFonts.isSkinFont(style.font)) {
                label.setStyle(restyled.computeIfAbsent(style, old -> new LabelStyle(font, old.fontColor)));
            }
            return;
        }
        if (actor instanceof Group) {
            com.badlogic.gdx.utils.SnapshotArray<Actor> children = ((Group) actor).getChildren();
            Actor[] items = children.begin();
            for (int i = 0, n = children.size; i < n; i++) {
                dress(items[i]);
            }
            children.end();
        }
    }

    /** marks a label whose font and font scale the in-game walker leaves alone (a badge's initials) */
    public static final Object KEEP_FONT = new Object();

    /**
     * QOL2-U5: marks a label of money (or any text with lowercase letters that must stay lowercase) in a large size: it
     * gets the body font at the role's size, not the heading font, whose lowercase is small capitals ("-£12 7S 1D").
     */
    public static final Object MONEY = new Object();

    /**
     * U-20h: the in-game walker: the theme on every widget under {@code actor} in the in-game sizes (UiTheme font roles
     * mapped to the theme's fonts), VisUI toggles and primary buttons to the theme's, separators and tooltips in the
     * theme, data tables with row bands and a hover highlight. Cheap when nothing changed: the game screen calls it on
     * its stage every frame, so content built or rebuilt later is dressed before it is drawn. Classic: nothing.
     */
    public void dressGame(Actor actor) {
        if (stock) {
            return;
        }
        if (gameDress == null) {
            gameDress = new GameDress(this);
        }
        gameDress.walk(actor);
    }

    /** U-20h: a dialog on the game stage not dressed yet (UiDialogs.info/confirm, VisUI's own) gets the theme frame */
    public void dressDialogs(Stage stage) {
        for (Actor actor : stage.getRoot().getChildren()) {
            if (actor instanceof Window && ((Window) actor).getStyle() != windowStyle) {
                dialog((Window) actor);
            }
        }
    }

    /** the in-game font of a UiTheme font role scale (display 1.5, title 1.3, heading 1.2, subheading 1.1, small 0.9) */
    public BitmapFont gameRoleFont(float roleScale) {
        switch (GameDress.role(roleScale)) {
        case GameDress.DISPLAY:
            return gameDisplayFont;
        case GameDress.TITLE:
            return gameTitleFont;
        case GameDress.HEADING:
            return gameHeadingFont;
        case GameDress.SUBHEADING:
            return gameLeadFont;
        case GameDress.SMALL:
            return gameSmallFont;
        default:
            return gameFont;
        }
    }

    /** QOL2-U5: like {@link #gameRoleFont} but the body font at the big sizes (money keeps its lowercase s and d) */
    public BitmapFont gameMoneyFont(float roleScale) {
        switch (GameDress.role(roleScale)) {
        case GameDress.DISPLAY:
            return gameMoneyDisplayFont;
        case GameDress.TITLE:
            return gameMoneyTitleFont;
        case GameDress.HEADING:
            return gameMoneyHeadingFont;
        default:
            return gameRoleFont(roleScale);
        }
    }

    /** the scale a font of this skin is drawn at in the stage (1 / UI scale for a FreeType font, 1 for the skin's) */
    public float baseScale(BitmapFont f) {
        return f == skinFont ? 1f : UiFonts.drawScale(scale);
    }

    /** whether {@code f} is one of the in-game fonts */
    boolean isGameFont(BitmapFont f) {
        return f != skinFont && (f == gameFont || f == gameSmallFont || f == gameLeadFont || f == gameHeadingFont
                || f == gameTitleFont || f == gameDisplayFont || f == gameMoneyHeadingFont || f == gameMoneyTitleFont
                || f == gameMoneyDisplayFont);
    }

    /** the label style {@code old} in {@code f} (the colour kept), one per pair */
    LabelStyle restyle(LabelStyle old, BitmapFont f) {
        Map<BitmapFont, LabelStyle> byFont = gameRestyled.computeIfAbsent(old, o -> new IdentityHashMap<>());
        return byFont.computeIfAbsent(f, k -> new LabelStyle(k, old.fontColor));
    }

    private final Map<LabelStyle, Map<BitmapFont, LabelStyle>> gameRestyled = new IdentityHashMap<>();

    /** the main action of a screen: filled in the accent (one per screen) */
    public <T extends TextButton> T primary(T button) {
        return rank(button, primaryStyle);
    }

    /** a secondary action: no frame until the mouse or the focus is on it, the text dim */
    public <T extends TextButton> T quiet(T button) {
        return rank(button, quietStyle);
    }

    /**
     * Shows or hides the keyboard-focus look on a button styled by this skin (plain, primary or quiet): the hover face
     * with a ring and the accent bar. Other buttons are left as they are.
     */
    public void focus(Button button, boolean focused) {
        Button.ButtonStyle style = button.getStyle();
        Button.ButtonStyle wanted = style;
        if (style == buttonStyle || style == buttonFocusStyle) {
            wanted = focused ? buttonFocusStyle : buttonStyle;
        } else if (style == primaryStyle || style == primaryFocusStyle) {
            wanted = focused ? primaryFocusStyle : primaryStyle;
        } else if (style == quietStyle || style == quietFocusStyle) {
            wanted = focused ? quietFocusStyle : quietStyle;
        }
        if (wanted != style) {
            button.setStyle(wanted);
        }
    }

    /**
     * A dialog (a VisUI one, already shown) in the frame of the theme: the panel with the title in the heading font
     * and the accent, the scrim behind, its buttons and text dressed, centred again and popped in. Classic keeps it
     * as it is.
     */
    public void dialog(Window dialog) {
        if (stock) {
            // a dialog shown in another theme before keeps no drawable of that (disposed) skin
            dialog.setStyle(windowStyle);
            return;
        }
        dialog.setStyle(windowStyle);
        dialog.getTitleLabel().setAlignment(Align.left);
        dialog.pad(panel.getTopHeight() + headingFont.getLineHeight() + 6, panel.getLeftWidth(), panel.getBottomHeight(),
                panel.getRightWidth());
        shell(dialog);
        if (dialog instanceof VisDialog) {
            // QOL2-U9: the question's first answer is its main one (Quit, Save first, Delete...): the primary look,
            // and air between the text and the buttons
            TextButton first = firstButton((VisDialog) dialog);
            if (first != null && (first.getStyle() == buttonStyle || first.getStyle() == buttonFocusStyle)) {
                primary(first);
            }
            ((VisDialog) dialog).getButtonsTable().padTop(10).padBottom(4);
            ((VisDialog) dialog).getContentTable().pad(4, 6, 4, 6);
        }
        dialog.pack();
        Stage stage = dialog.getStage();
        if (stage != null) {
            dialog.setPosition(Math.round((stage.getWidth() - dialog.getWidth()) / 2f),
                    Math.round((stage.getHeight() - dialog.getHeight()) / 2f));
        }
        pop(dialog);
    }

    /** a heading: the text in the heading font and the accent, a thin rule fading to the right */
    public Table heading(String title) {
        Label label = new WrapLabel(title, headingStyle);
        Image line = new Image(rule, Scaling.stretch);
        Table heading = new Table();
        heading.add(label).left().padRight(12);
        heading.add(line).growX().height(1).padTop(3);
        return heading;
    }

    /** a word with its letters spaced by {@code gap} pixels (the wordmark) */
    public Table spaced(String word, LabelStyle style, float gap) {
        Table table = new Table();
        for (int i = 0; i < word.length(); i++) {
            table.add(new WrapLabel(String.valueOf(word.charAt(i)), style)).padRight(i < word.length() - 1 ? gap : 0);
        }
        return table;
    }

    /**
     * U-20d: a segmented control: one button per label side by side in a thin frame, {@code selected} checked;
     * {@code onPick} gets the index of an option the player presses.
     */
    public ShellChoice segmented(String[] labels, int selected, IntConsumer onPick) {
        ShellChoice choice = new ShellChoice();
        if (segmentFrame != null) {
            choice.setBackground(segmentFrame);
        }
        for (int i = 0; i < labels.length; i++) {
            if (i > 0 && !stock) {
                choice.add(new Image(dividerDrawable, Scaling.stretch)).width(hairline).growY();
            }
            VisTextButton button = new VisTextButton(labels[i], segmentStyle);
            button.setFocusBorderEnabled(false);
            choice.add(button).growY();
            choice.addOption(button);
        }
        choice.select(selected);
        choice.onPick(onPick);
        return choice;
    }

    /** U-20d: a tab bar: the labels in a row, {@code selected} underlined in the accent; {@code onPick} on a press */
    public ShellChoice tabs(String[] labels, int selected, IntConsumer onPick) {
        ShellChoice choice = new ShellChoice();
        choice.left();
        for (int i = 0; i < labels.length; i++) {
            VisTextButton button = new VisTextButton(labels[i], tabStyle);
            button.setFocusBorderEnabled(false);
            choice.add(button).padRight(i < labels.length - 1 ? 28 : 0);
            choice.addOption(button);
        }
        choice.select(selected);
        choice.onPick(onPick);
        return choice;
    }

    /**
     * U-20f: the steps of a wizard in a row ("1  Season"): {@code current} underlined in the accent, the finished
     * ones before it in the text colour (a press goes back to one: {@code onPick} gets its index), the ones after it
     * off.
     */
    public ShellChoice stepper(String[] labels, int current, IntConsumer onPick) {
        ShellChoice choice = new ShellChoice();
        choice.left();
        for (int i = 0; i < labels.length; i++) {
            VisTextButton button = new VisTextButton((i + 1) + "  " + labels[i], i < current ? stepDoneStyle : stepStyle);
            button.setFocusBorderEnabled(false);
            button.setDisabled(i > current);
            choice.add(button).padRight(i < labels.length - 1 ? 28 : 0);
            choice.addOption(button);
        }
        choice.select(current);
        choice.onPick(onPick);
        return choice;
    }

    /** U-20f: a chip (one of a few choices that wrap, a background): checked in the accent */
    public <T extends TextButton> T chip(T button) {
        return rank(button, chipStyle);
    }

    /** U-20c: a small badge (AUTO, DAMAGED): the word in capitals in a thin frame, the accent or the danger colour */
    public Table tag(String word, boolean danger) {
        Table tag = new Table();
        Drawable frame = danger ? tagDangerFrame : tagFrame;
        if (frame != null) {
            tag.setBackground(frame);
        }
        tag.add(new WrapLabel(word, danger ? smallDangerStyle : smallAccentStyle));
        return tag;
    }

    /**
     * A club badge of {@code size}: the initials in {@code style} on the round {@link #badge}. Three letters ("WBA")
     * are drawn smaller so they stay inside the ring; one or two keep the style's size.
     */
    public Table badge(String initials, LabelStyle style, float size) {
        Table badge = new Table();
        badge.setBackground(this.badge);
        Label label = new WrapLabel(initials == null ? "" : initials, style);
        float scale = badgeFontScale(label.getPrefWidth(), size);
        if (scale < 1f) {
            // relative to the font's own scale (1/UI scale for a FreeType font): an absolute 0.8 would draw it 2x at 200%
            label.setFontScale(scale * style.font.getData().scaleX);
        }
        label.setUserObject(KEEP_FONT);
        badge.add(label);
        return badge;
    }

    /** the share of a badge's width its initials may take (inside the ring, with a little air) */
    static final float BADGE_TEXT_SHARE = 0.68f;

    /** the font scale that fits text {@code textWidth} wide in a badge {@code size} across: 1 when it fits already */
    static float badgeFontScale(float textWidth, float size) {
        float room = size * BADGE_TEXT_SHARE;
        if (textWidth <= room || textWidth <= 0f) {
            return 1f;
        }
        return Math.max(0.5f, room / textWidth);
    }

    /** U-20d: the changed-from-default dot of a settings row (hide it, the space stays) */
    public Image dot() {
        return new Image(dotDrawable, Scaling.none);
    }

    /** a hairline in the border colour; give its cell {@link #hairline} as height (or width) */
    public Image divider() {
        return new Image(dividerDrawable, Scaling.stretch);
    }

    /** QOL2-U9: the first text button of a dialog's button row (its main answer), or null */
    public static TextButton firstButton(VisDialog dialog) {
        for (Actor actor : dialog.getButtonsTable().getChildren()) {
            if (actor instanceof TextButton) {
                return (TextButton) actor;
            }
        }
        return null;
    }

    /** a destructive action (Delete...): the text and the rim in the danger colour */
    public <T extends TextButton> T danger(T button) {
        return rank(button, dangerStyle);
    }

    /** a plain rule in the accent fading to the right, {@code width} pixels long */
    public Image rule() {
        return new Image(rule, Scaling.stretch);
    }

    /** the backdrop of the theme under everything on the stage */
    public Image backdrop(Stage stage) {
        Image image = new Image(backdrop, Scaling.stretch);
        image.setFillParent(true);
        image.setTouchable(Touchable.disabled);
        stage.getRoot().addActorAt(0, image);
        return image;
    }

    /** the duration of a transition in this theme now, capped; 0 for none (reduced motion, a theme without motion) */
    public float motion(float cap) {
        return Motion.duration(theme.motionFast, cap, ShellOptions.reducedMotion());
    }

    /** the actor fades in within the cap; at once without motion */
    public void fadeIn(Actor actor, float cap) {
        float duration = motion(cap);
        actor.clearActions();
        if (duration <= 0f) {
            actor.getColor().a = 1f;
            return;
        }
        actor.getColor().a = 0f;
        actor.addAction(Actions.fadeIn(duration, Interpolation.smooth));
    }

    /** a dialog or a panel opens growing a little and fading in; at once without motion */
    public void pop(Actor actor) {
        float duration = motion(Motion.DIALOG_MAX);
        actor.clearActions();
        if (duration <= 0f) {
            actor.setScale(1f);
            actor.getColor().a = 1f;
            return;
        }
        PopAction pop = Actions.action(PopAction.class);
        pop.setDuration(duration);
        actor.addAction(pop);
    }

    public boolean isStock() {
        return stock;
    }

    @Override
    public void dispose() {
        for (Texture texture : textures) {
            texture.dispose();
        }
        textures.clear();
        fonts.dispose();
        restyled.clear();
        gameRestyled.clear();
    }

    // ------------------------------------------------------------------ ranks and focus

    private enum Rank {
        PLAIN, PRIMARY, QUIET
    }

    private enum Look {
        UP, OVER, DOWN, DISABLED, FOCUS
    }

    private <T extends TextButton> T rank(T button, VisTextButtonStyle style) {
        button.setStyle(style);
        if (button instanceof VisTextButton) {
            ((VisTextButton) button).setFocusBorderEnabled(false);
        }
        return button;
    }

    private boolean ranked(TextButton button) {
        Button.ButtonStyle style = button.getStyle();
        return style == buttonStyle || style == buttonFocusStyle || style == primaryStyle || style == primaryFocusStyle
                || style == quietStyle || style == quietFocusStyle || style == segmentStyle || style == tabStyle
                || style == dangerStyle || style == chipStyle || style == stepStyle || style == stepDoneStyle
                || style == gameButtonStyle || style == gameToggleStyle || style == gamePrimaryStyle
                || style == gameQuietStyle || style == navStyle;
    }

    /** the focus variant of a style: the focus face as its up face, the hover text colour */
    private VisTextButtonStyle focusOf(VisTextButtonStyle base, Rank rank) {
        VisTextButtonStyle style = new VisTextButtonStyle(base);
        if (stock) {
            style.up = base.over != null ? base.over : base.up;
        } else {
            style.up = button(Look.FOCUS, rank);
            style.over = style.up;
        }
        style.fontColor = base.overFontColor != null ? base.overFontColor : base.fontColor;
        return style;
    }

    /** the plain white labels (not on buttons, not with a colour of their own) in the theme text */
    private void plainText(Actor actor) {
        if (actor instanceof Label) {
            Label label = (Label) actor;
            LabelStyle style = label.getStyle();
            if (!(actor instanceof LinkLabel) && style != textStyle && style.font == font
                    && Color.WHITE.equals(style.fontColor) && Color.WHITE.equals(label.getColor())) {
                label.setStyle(textStyle);
            }
            return;
        }
        if (actor instanceof Group && !(actor instanceof Button)) {
            for (Actor child : ((Group) actor).getChildren()) {
                plainText(child);
            }
        }
    }

    // ------------------------------------------------------------------ the rasteriser

    /** a shape, in pixels from the top left corner of the pixmap */
    private interface Area {
        boolean contains(float x, float y);
    }

    private static Area rect(final float x, final float y, final float w, final float h) {
        return (px, py) -> px >= x && px < x + w && py >= y && py < y + h;
    }

    private static Area rounded(final float x, final float y, final float w, final float h, final float r) {
        return (px, py) -> {
            if (px < x || px >= x + w || py < y || py >= y + h) {
                return false;
            }
            float cx = Math.max(x + r, Math.min(px, x + w - r));
            float cy = Math.max(y + r, Math.min(py, y + h - r));
            float dx = px - cx;
            float dy = py - cy;
            return dx * dx + dy * dy <= r * r;
        };
    }

    private static Area circle(final float cx, final float cy, final float r) {
        return (px, py) -> (px - cx) * (px - cx) + (py - cy) * (py - cy) <= r * r;
    }

    /** a polygon (even-odd rule), the points as x0, y0, x1, y1... */
    private static Area poly(final float... xy) {
        return (px, py) -> {
            boolean inside = false;
            for (int i = 0, j = xy.length - 2; i < xy.length; j = i, i += 2) {
                float xi = xy[i];
                float yi = xy[i + 1];
                float xj = xy[j];
                float yj = xy[j + 1];
                if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) {
                    inside = !inside;
                }
            }
            return inside;
        };
    }

    private static Area minus(final Area a, final Area b) {
        return (px, py) -> a.contains(px, py) && !b.contains(px, py);
    }

    private static Area ring(float x, float y, float w, float h, float r, float width) {
        return minus(rounded(x, y, w, h, r), rounded(x + width, y + width, w - 2 * width, h - 2 * width,
                Math.max(0, r - width)));
    }

    private static Pixmap pixmap(int w, int h) {
        Pixmap pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(0, 0, 0, 0);
        pixmap.fill();
        pixmap.setBlending(Pixmap.Blending.SourceOver);
        return pixmap;
    }

    /** paints the shape (supersampled) with a vertical gradient from top (at y0) to bottom (at y1) */
    private static void paint(Pixmap pixmap, Area area, Color top, Color bottom, float y0, float y1) {
        float step = 1f / SAMPLES;
        float all = (float) SAMPLES * SAMPLES;
        for (int y = 0; y < pixmap.getHeight(); y++) {
            float t = y1 <= y0 ? 0f : Math.max(0f, Math.min(1f, (y + 0.5f - y0) / (y1 - y0)));
            float r = top.r + (bottom.r - top.r) * t;
            float g = top.g + (bottom.g - top.g) * t;
            float b = top.b + (bottom.b - top.b) * t;
            float a = top.a + (bottom.a - top.a) * t;
            for (int x = 0; x < pixmap.getWidth(); x++) {
                int hits = 0;
                for (int sy = 0; sy < SAMPLES; sy++) {
                    for (int sx = 0; sx < SAMPLES; sx++) {
                        if (area.contains(x + (sx + 0.5f) * step, y + (sy + 0.5f) * step)) {
                            hits++;
                        }
                    }
                }
                if (hits > 0) {
                    pixmap.setColor(r, g, b, a * hits / all);
                    pixmap.drawPixel(x, y);
                }
            }
        }
    }

    private static void paint(Pixmap pixmap, Area area, Color color) {
        paint(pixmap, area, color, color, 0, 0);
    }

    private Texture texture(Pixmap pixmap, boolean smooth) {
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        TextureFilter filter = smooth ? TextureFilter.Linear : TextureFilter.Nearest;
        texture.setFilter(filter, filter);
        textures.add(texture);
        return texture;
    }

    private NinePatchDrawable smoothPatch(Pixmap pixmap, int left, int right, int top, int bottom) {
        return new NinePatchDrawable(new NinePatch(texture(pixmap, true), left, right, top, bottom));
    }

    private static void pads(Drawable drawable, float left, float right, float top, float bottom) {
        drawable.setLeftWidth(left);
        drawable.setRightWidth(right);
        drawable.setTopHeight(top);
        drawable.setBottomHeight(bottom);
    }

    private Drawable tint(Color color) {
        Pixmap pixmap = pixmap(1, 1);
        pixmap.setBlending(Pixmap.Blending.None);
        pixmap.setColor(color);
        pixmap.fill();
        return new TextureRegionDrawable(new TextureRegion(texture(pixmap, false)));
    }

    private static Color alpha(Color color, float a) {
        return new Color(color.r, color.g, color.b, a);
    }

    private static Color mix(Color from, Color to, float t) {
        return new Color(from.r + (to.r - from.r) * t, from.g + (to.g - from.g) * t, from.b + (to.b - from.b) * t,
                from.a + (to.a - from.a) * t);
    }

    private float smallRadius() {
        return Math.min(theme.radius, 6f);
    }

    /** whether the theme is light (dark text on a light ground): shadows and wells are lighter then */
    private boolean light() {
        return theme.background.r + theme.background.g + theme.background.b > 1.5f;
    }

    // ------------------------------------------------------------------ the pieces

    /** a button face of a rank and a look (the hairline in the accent; primary filled with it) */
    private NinePatchDrawable button(Look look, Rank rank) {
        final float size = 24;
        final float r = smallRadius();
        Pixmap p = pixmap((int) size, (int) size);
        Color white = Color.WHITE;
        Color black = Color.BLACK;
        if (rank == Rank.PRIMARY) {
            Color fill = look == Look.OVER || look == Look.FOCUS ? mix(theme.accent, white, 0.12f)
                    : look == Look.DOWN ? mix(theme.accent, black, 0.15f) : theme.accent;
            paint(p, rounded(0, 0, size, size, r), mix(fill, white, 0.05f), mix(fill, black, 0.06f), 0, size);
            if (look == Look.FOCUS) {
                paint(p, ring(2, 2, size - 4, size - 4, Math.max(0, r - 1), 1), alpha(theme.onAccent, 0.55f));
            }
        } else {
            float fill;
            float rim;
            switch (look) {
            case OVER:
                fill = 0.08f;
                rim = 0.6f;
                break;
            case DOWN:
                fill = 0.2f;
                rim = 0.75f;
                break;
            case FOCUS:
                fill = 0.12f;
                rim = 0.8f;
                break;
            case DISABLED:
                fill = 0f;
                rim = rank == Rank.QUIET ? 0f : 0.12f;
                break;
            case UP:
            default:
                fill = rank == Rank.QUIET ? 0f : light() ? 0.04f : 0.03f;
                rim = rank == Rank.QUIET ? 0f : 0.38f;
                break;
            }
            if (fill > 0f) {
                paint(p, rounded(0, 0, size, size, r), alpha(theme.accent, fill));
            }
            if (rim > 0f) {
                paint(p, ring(0, 0, size, size, r, 1), alpha(theme.accent, rim));
            }
            if (look == Look.FOCUS || look == Look.OVER && rank != Rank.QUIET) {
                // the accent bar on the left of the hovered or focused button
                paint(p, rect(1, 4, 2, size - 8), alpha(theme.accent, look == Look.FOCUS ? 1f : 0.7f));
            }
        }
        NinePatchDrawable drawable = smoothPatch(p, 7, 7, 7, 7);
        pads(drawable, 14, 14, 7, 7);
        return drawable;
    }

    /** a flat face in one colour with the given side and top/bottom padding */
    private NinePatchDrawable flat(Color color, float padX, float padY) {
        Pixmap p = pixmap(8, 8);
        if (color.a > 0f) {
            paint(p, rounded(0, 0, 8, 8, Math.min(3, smallRadius())), color);
        }
        NinePatchDrawable drawable = smoothPatch(p, 3, 3, 3, 3);
        pads(drawable, padX, padX, padY, padY);
        return drawable;
    }

    /** a face washed in {@code color} at {@code fill} with a 1 px rim of it at {@code rim} */
    private NinePatchDrawable rimmed(Color color, float fill, float rim, float padX, float padY) {
        final float size = 16;
        final float r = smallRadius();
        Pixmap p = pixmap((int) size, (int) size);
        if (fill > 0f) {
            paint(p, rounded(0, 0, size, size, r), alpha(color, fill));
        }
        paint(p, ring(0, 0, size, size, r, 1), alpha(color, rim));
        NinePatchDrawable drawable = smoothPatch(p, 5, 5, 5, 5);
        pads(drawable, padX, padX, padY, padY);
        return drawable;
    }

    /** a copy of {@code base} in {@code f} */
    private static VisTextButtonStyle withFont(VisTextButtonStyle base, BitmapFont f) {
        VisTextButtonStyle style = new VisTextButtonStyle(base);
        style.font = f;
        return style;
    }

    /** an entry of the in-game menu: a wash of the accent at {@code fill}, a 3 px accent bar on the left at {@code bar} */
    private NinePatchDrawable navFace(float fill, float bar) {
        return navFace(fill, bar, 16, 12, 7);
    }

    /** {@link #navFace(float, float)} with its own padding (a list row is smaller than a menu entry) */
    private NinePatchDrawable navFace(float fill, float bar, float padLeft, float padRight, float padY) {
        Pixmap p = pixmap(16, 16);
        if (fill > 0f) {
            paint(p, rounded(0, 0, 16, 16, Math.min(3, smallRadius())), alpha(theme.accent, fill));
        }
        if (bar > 0f) {
            paint(p, rect(0, 2, 3, 12), alpha(theme.accent, bar));
        }
        NinePatchDrawable drawable = smoothPatch(p, 4, 4, 4, 4);
        pads(drawable, padLeft, padRight, padY, padY);
        return drawable;
    }

    /** a tooltip: the panel colour, opaque, with a hairline rim */
    private NinePatchDrawable tooltipFace() {
        final float size = 16;
        final float r = smallRadius();
        Pixmap p = pixmap((int) size, (int) size);
        paint(p, rounded(0, 0, size, size, r), mix(alpha(theme.panel, 1f), light() ? Color.WHITE : Color.BLACK, 0.1f));
        paint(p, ring(0, 0, size, size, r, 1), alpha(theme.border, Math.max(0.4f, theme.borderAlpha)));
        NinePatchDrawable drawable = smoothPatch(p, 5, 5, 5, 5);
        pads(drawable, 10, 10, 6, 6);
        return drawable;
    }

    /** the checked tab: a 2 px accent line along the bottom */
    private NinePatchDrawable underline() {
        Pixmap p = pixmap(8, 8);
        paint(p, rect(0, 6, 8, 2), theme.accent);
        NinePatchDrawable drawable = smoothPatch(p, 1, 1, 1, 3);
        pads(drawable, 2, 2, 10, 10);
        return drawable;
    }

    /** a panel with a soft shadow (0: a flat card), a hairline rim and a fainter inner hairline */
    private NinePatchDrawable panelPatch(float shadow, float bodyAlpha) {
        final float sh = shadow;
        final float r = theme.radius;
        final float bw = theme.borderWidth;
        final int corner = (int) Math.ceil(sh + Math.max(r, 8) + 2);
        final float w = corner * 2f + 4f;
        final float h = w;
        Pixmap p = pixmap((int) w, (int) h);

        float bx = sh;
        float by = sh * 0.7f;
        float bwid = w - 2 * sh;
        float bh = h - sh * 0.7f - sh * 1.3f;

        Color shade = light() ? alpha(theme.backgroundEdge, 1f) : Color.BLACK;
        for (int i = 0; i < (int) sh; i++) {
            float grow = sh - i;
            float a = (light() ? 0.25f : 0.5f) * 2f / sh * ((i + 1f) / sh);
            paint(p, rounded(bx - grow, by - grow + sh * 0.35f, bwid + 2 * grow, bh + 2 * grow, r + grow),
                    alpha(shade, a));
        }

        Color body = alpha(theme.panel, bodyAlpha);
        p.setBlending(Pixmap.Blending.None);
        paint(p, rounded(bx, by, bwid, bh, r), alpha(Color.BLACK, 0f));
        p.setBlending(Pixmap.Blending.SourceOver);
        paint(p, rounded(bx, by, bwid, bh, r), body);
        if (bw > 0) {
            paint(p, ring(bx, by, bwid, bh, r, bw), alpha(theme.border, theme.borderAlpha));
        }
        float in = 4;
        paint(p, minus(rect(bx + in, by + in, bwid - 2 * in, bh - 2 * in),
                rect(bx + in + 1, by + in + 1, bwid - 2 * in - 2, bh - 2 * in - 2)),
                alpha(theme.border, theme.borderAlpha * 0.4f));

        NinePatchDrawable drawable = smoothPatch(p, corner, corner, corner, corner);
        pads(drawable, bx + 18, w - bx - bwid + 18, by + 16, h - by - bh + 16);
        return drawable;
    }

    /** the backdrop: the background to its edge (radial), a soft glow at the upper right and a fine grain */
    private Texture backdropTexture() {
        int size = 256;
        Pixmap p = pixmap(size, size);
        p.setBlending(Pixmap.Blending.None);
        Color centre = theme.background;
        Color edge = theme.backgroundEdge;
        Color glow = theme.glow;
        // a fixed pattern for the grain (presentation only, the same every run)
        long seed = 1888L;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float u = (x + 0.5f) / size;
                float v = (y + 0.5f) / size;
                float dx = u - 0.58f;
                float dy = v - 0.42f;
                float t = Math.max(0f, Math.min(1f, ((float) Math.sqrt(dx * dx + dy * dy) / 0.72f - 0.1f) / 0.9f));
                t = t * t * (3f - 2f * t);
                float g1 = glowAt(u, v, 0.70f, 0.30f, 0.50f) * glow.a * 0.35f;
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                float grain = (((seed >>> 40) & 0xffff) / 65535f - 0.5f) * 0.006f;
                float r = centre.r + (edge.r - centre.r) * t + glow.r * g1 + grain;
                float g = centre.g + (edge.g - centre.g) * t + glow.g * g1 + grain;
                float b = centre.b + (edge.b - centre.b) * t + glow.b * g1 + grain;
                p.setColor(Math.min(1f, Math.max(0f, r)), Math.min(1f, Math.max(0f, g)), Math.min(1f, Math.max(0f, b)), 1f);
                p.drawPixel(x, y);
            }
        }
        return texture(p, true);
    }

    private static float glowAt(float u, float v, float cu, float cv, float radius) {
        float d = (float) Math.sqrt((u - cu) * (u - cu) + (v - cv) * (v - cv)) / radius;
        float t = Math.max(0f, 1f - d);
        return t * t * (3f - 2f * t);
    }

    /** the rule of a heading: the accent fading to the right */
    private Texture ruleTexture() {
        int w = 64;
        Pixmap p = pixmap(w, 2);
        p.setBlending(Pixmap.Blending.None);
        for (int x = 0; x < w; x++) {
            float a = 1f - (float) x / (w - 1);
            p.setColor(theme.accent.r, theme.accent.g, theme.accent.b, 0.7f * a);
            p.drawPixel(x, 0);
            p.drawPixel(x, 1);
        }
        return texture(p, true);
    }

    /** the background colour, opaque on the left, clear from 70 % of the width on */
    private Texture sideVeilTexture() {
        int w = 256;
        Pixmap p = pixmap(w, 1);
        p.setBlending(Pixmap.Blending.None);
        Color c = theme.background;
        for (int x = 0; x < w; x++) {
            float t = Math.min(1f, x / (w * 0.7f));
            t = t * t * (3f - 2f * t);
            p.setColor(c.r, c.g, c.b, 0.94f * (1f - t));
            p.drawPixel(x, 0);
        }
        return texture(p, true);
    }

    /** the corners darkened to the background edge colour, clear in the middle */
    private Texture vignetteTexture() {
        int size = 128;
        Pixmap p = pixmap(size, size);
        p.setBlending(Pixmap.Blending.None);
        Color c = theme.backgroundEdge;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x + 0.5f) / size - 0.5f;
                float dy = (y + 0.5f) / size - 0.5f;
                float d = (float) Math.sqrt(dx * dx + dy * dy) / 0.7071f;
                float t = Math.max(0f, Math.min(1f, (d - 0.45f) / 0.55f));
                t = t * t * (3f - 2f * t);
                p.setColor(c.r, c.g, c.b, 0.85f * t);
                p.drawPixel(x, y);
            }
        }
        return texture(p, true);
    }

    /** a round badge: the accent ring on a faint wash of it */
    private Drawable badgeDrawable() {
        int size = 48;
        Pixmap p = pixmap(size, size);
        paint(p, circle(size / 2f, size / 2f, size / 2f - 0.5f), alpha(theme.accent, 0.14f));
        paint(p, minus(circle(size / 2f, size / 2f, size / 2f - 0.5f), circle(size / 2f, size / 2f, size / 2f - 2f)),
                alpha(theme.accent, 0.85f));
        return new TextureRegionDrawable(new TextureRegion(texture(p, true)));
    }

    /** a switch of 40 x 20 */
    private VisCheckBoxStyle themeSwitch() {
        VisCheckBoxStyle style = new VisCheckBoxStyle();
        style.checkBackground = switchFace(false, false, false);
        style.checkBackgroundOver = switchFace(false, true, false);
        style.checkBackgroundDown = style.checkBackgroundOver;
        style.tick = switchFace(true, false, false);
        style.tickDisabled = switchFace(true, false, true);
        style.font = font;
        style.fontColor = text;
        style.disabledFontColor = textDim;
        return style;
    }

    private Drawable switchFace(boolean on, boolean over, boolean disabled) {
        float w = SWITCH_W;
        float h = SWITCH_H;
        float r = h / 2f;
        Pixmap p = pixmap(SWITCH_W, SWITCH_H);
        Color track = disabled ? alpha(theme.textDim, 0.4f) : on ? theme.accent : null;
        paint(p, rounded(0, 0, w, h, r), track != null ? track : alpha(Color.BLACK, light() ? 0.12f : 0.55f));
        paint(p, ring(0, 0, w, h, r, 1), over ? alpha(theme.accent, 0.85f)
                : track != null ? alpha(Color.WHITE, 0.15f) : alpha(theme.accent, 0.35f));
        paint(p, circle(on ? w - r : r, r, r - 3.5f), on ? theme.onAccent : theme.textDim);
        return new TextureRegionDrawable(new TextureRegion(texture(p, true)));
    }

    /**
     * the scroll bar: a faint track and a slim rounded knob, 6 px inside an 8 px lane. The horizontal bar has patches of
     * its own (U-20 polish: it used the vertical ones, so it stood 24 px tall: the thick gold bar under the content).
     */
    private ScrollPaneStyle themeScroll(Drawable background) {
        ScrollPaneStyle style = new ScrollPaneStyle();
        Color trackColor = alpha(theme.text, 0.06f);
        Color knobColor = alpha(theme.accent, 0.55f);
        Pixmap vTrack = pixmap(SCROLL_LANE, 16);
        Pixmap vKnob = pixmap(SCROLL_LANE, 24);
        paint(vTrack, rounded(1, 0, SCROLL_BAR, 16, SCROLL_BAR / 2f), trackColor);
        paint(vKnob, rounded(1, 0, SCROLL_BAR, 24, SCROLL_BAR / 2f), knobColor);
        Pixmap hTrack = pixmap(16, SCROLL_LANE);
        Pixmap hKnob = pixmap(24, SCROLL_LANE);
        paint(hTrack, rounded(0, 1, 16, SCROLL_BAR, SCROLL_BAR / 2f), trackColor);
        paint(hKnob, rounded(0, 1, 24, SCROLL_BAR, SCROLL_BAR / 2f), knobColor);
        style.vScroll = smoothPatch(vTrack, 3, 3, 4, 4);
        style.vScrollKnob = smoothPatch(vKnob, 3, 3, 6, 6);
        style.hScroll = smoothPatch(hTrack, 4, 4, 3, 3);
        style.hScrollKnob = smoothPatch(hKnob, 6, 6, 3, 3);
        style.background = background;
        return style;
    }

    /** the width of a scroll bar's lane and of the knob inside it */
    private static final int SCROLL_LANE = 8;
    private static final int SCROLL_BAR = 6;

    /** the well rows sit in */
    private NinePatchDrawable themeInset() {
        Pixmap p = pixmap(16, 16);
        paint(p, rect(0, 0, 16, 16), alpha(Color.BLACK, light() ? 0.06f : 0.3f));
        NinePatchDrawable drawable = smoothPatch(p, 7, 7, 7, 7);
        pads(drawable, 4, 4, 4, 4);
        return drawable;
    }

    /** a select box: a field with a chevron on the right, and its list on the panel */
    private SelectBoxStyle themeSelect() {
        SelectBoxStyle style = new SelectBoxStyle();
        style.background = field(false, true, true);
        style.backgroundOver = field(true, true, true);
        style.backgroundOpen = style.backgroundOver;
        style.backgroundDisabled = field(false, false, true);
        style.font = font;
        style.fontColor = text;
        style.overFontColor = accent;
        style.disabledFontColor = textDim;

        ListStyle list = new ListStyle();
        list.font = font;
        list.fontColorSelected = new Color(theme.onAccent);
        list.fontColorUnselected = text;
        list.over = tint(alpha(theme.accent, 0.15f));
        Pixmap selection = pixmap(8, 8);
        paint(selection, rounded(0, 0, 8, 8, Math.min(3, smallRadius())), theme.accent);
        NinePatchDrawable selected = smoothPatch(selection, 3, 3, 3, 3);
        pads(selected, 8, 8, 3, 3);
        list.selection = selected;
        list.down = selected;
        Pixmap back = pixmap(12, 12);
        paint(back, rect(0, 0, 12, 12), alpha(theme.border, Math.max(0.3f, theme.borderAlpha)));
        paint(back, rect(1, 1, 10, 10), mix(alpha(theme.panel, 1f), light() ? Color.WHITE : Color.BLACK, 0.15f));
        NinePatchDrawable listBack = smoothPatch(back, 3, 3, 3, 3);
        pads(listBack, 4, 4, 4, 4);
        list.background = listBack;
        style.listStyle = list;
        style.scrollStyle = themeScroll(null);
        return style;
    }

    /** a sunken field, its rim brighter under the mouse; with a chevron for a select box */
    private NinePatchDrawable field(boolean over, boolean enabled, boolean chevron) {
        final float w = 48;
        final float h = 24;
        final float r = smallRadius();
        Pixmap p = pixmap((int) w, (int) h);
        paint(p, rounded(0, 0, w, h, r), alpha(Color.BLACK, light() ? 0.06f : 0.4f));
        paint(p, ring(0, 0, w, h, r, 1), over ? alpha(theme.accent, 0.85f) : alpha(theme.accent, enabled ? 0.35f : 0.15f));
        if (chevron) {
            float cx = w - 12f;
            paint(p, minus(poly(cx - 5f, 9.5f, cx + 5f, 9.5f, cx, 14.5f), poly(cx - 3f, 9.5f, cx + 3f, 9.5f, cx, 12.5f)),
                    enabled ? theme.accent : theme.textDim);
        }
        NinePatchDrawable drawable = chevron ? smoothPatch(p, 7, 23, 7, 7) : smoothPatch(p, 7, 7, 7, 7);
        pads(drawable, 10, chevron ? 27 : 10, 5, 5);
        return drawable;
    }

    /** a text field: sunken, a brighter rim with the focus, a cursor and a selection in the accent */
    private VisTextFieldStyle themeTextField() {
        VisTextFieldStyle style = new VisTextFieldStyle();
        style.font = font;
        style.messageFont = font;
        style.fontColor = text;
        style.focusedFontColor = text;
        style.disabledFontColor = textDim;
        style.messageFontColor = textDim;
        style.background = field(false, true, false);
        style.focusedBackground = field(true, true, false);
        style.disabledBackground = field(false, false, false);
        style.backgroundOver = style.focusedBackground;
        Pixmap error = pixmap(24, 24);
        paint(error, ring(0, 0, 24, 24, smallRadius(), 1), theme.danger);
        style.errorBorder = smoothPatch(error, 7, 7, 7, 7);
        Drawable cursor = tint(accent);
        cursor.setMinWidth(1f);
        style.cursor = cursor;
        style.selection = tint(alpha(accent, 0.35f));
        return style;
    }
}
