package com.rndmodgames.futtoboru.tables.widgets;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * QOL-PLAYERLINK: a player's name that opens his detail page when clicked (or Enter / Space while it has keyboard focus).
 * One widget for every screen that shows a player's name. Drawn in the body font; the colour change on hover or focus is
 * instant (no animation, so reduced motion needs nothing). Back returns through the navigation history.
 */
public class PlayerLink extends VisLabel {

    private final Runnable open;
    private boolean hover;
    private boolean focused;
    private final String token;

    /** @param open what a click does; {@link #to} builds the usual one */
    public PlayerLink(String text, Runnable open) {
        this(text, open, "text.primary");
    }

    public PlayerLink(String text, Runnable open, String colourToken) {
        super(text == null ? "" : text);
        this.open = open;
        this.token = colourToken;
        setColor(UiTheme.color(colourToken));
        setTouchable(Touchable.enabled);
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (getStage() != null) {
                    getStage().setKeyboardFocus(PlayerLink.this);
                }
                activate();
            }

            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer == -1) {
                    hover = true;
                    paint();
                    if (Gdx.graphics != null) {
                        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Hand);
                    }
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer == -1) {
                    hover = false;
                    paint();
                    if (Gdx.graphics != null) {
                        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
                    }
                }
            }
        });
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (focused && (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE)) {
                    activate();
                    return true;
                }
                return false;
            }
        });
        addListener(new com.badlogic.gdx.scenes.scene2d.utils.FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focus) {
                if (actor == PlayerLink.this) {
                    focused = focus;
                    paint();
                }
            }
        });
    }

    /** a link that opens {@code player}'s detail page through {@code menu}; a null player or menu makes plain text */
    public static VisLabel to(MainMenuManager menu, Player player, String text) {
        if (menu == null || player == null) {
            return new VisLabel(text == null ? "" : text);
        }
        return new PlayerLink(text, () -> open(menu, player));
    }

    /** the one navigation: select the player, show his detail page (Back returns to where the click came from) */
    public static void open(MainMenuManager menu, Player player) {
        if (menu == null || player == null) {
            return;
        }
        open(menu::setSelectedPlayer, menu::setActiveMainScreen, player);
    }

    /** the same navigation with the two menu calls passed in (what the headless test watches) */
    public static void open(java.util.function.Consumer<Player> select,
            java.util.function.Consumer<GameScreenId> show, Player player) {
        select.accept(player);
        show.accept(GameScreenId.PLAYER_DETAIL);
    }

    /** runs the click action; also what Enter and Space do */
    public void activate() {
        if (open != null) {
            open.run();
        }
    }

    private void paint() {
        setColor(UiTheme.color(hover || focused ? "accent" : token));
    }
}
