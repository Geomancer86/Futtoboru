package com.rndmodgames.futtoboru.tables.widgets;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;

/**
 * QOL-PLAYERLINK: a player's name that opens his detail page when clicked (or Enter / Space while it has keyboard focus).
 * One widget for every screen that shows a player's name. Back returns through the navigation history.
 *
 * <p>UI-LINKS-A: the widget and its hover/focus behaviour now live in {@link EntityLink} (one link for every entity);
 * {@code PlayerLink} stays as the player-only alias the screens already use, so nothing that calls it had to change.
 */
public class PlayerLink extends EntityLink {

    /** @param open what a click does; {@link #to} builds the usual one */
    public PlayerLink(String text, Runnable open) {
        super(text, open);
    }

    public PlayerLink(String text, Runnable open, String colourToken) {
        super(text, open, colourToken);
    }

    /** a link that opens {@code player}'s detail page through {@code menu}; a null player or menu makes plain text */
    public static VisLabel to(MainMenuManager menu, Player player, String text) {
        if (menu == null || player == null) {
            return new WrapLabel(text == null ? "" : text);
        }
        return EntityLink.mention(menu, menu.futtoboru(), player, text);
    }

    /** the one navigation: select the player, show his detail page (Back returns to where the click came from) */
    public static void open(MainMenuManager menu, Player player) {
        EntityLink.openPlayer(menu, player);
    }

    /** the same navigation with the two menu calls passed in (what the headless test watches) */
    public static void open(java.util.function.Consumer<Player> select,
            java.util.function.Consumer<GameScreenId> show, Player player) {
        EntityLink.openPlayer(select, show, player);
    }
}
