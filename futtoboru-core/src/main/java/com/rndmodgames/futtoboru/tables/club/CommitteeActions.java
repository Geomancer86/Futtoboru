package com.rndmodgames.futtoboru.tables.club;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-12: the action card at the top of the Committee page (the era's word: committee, board, comision directiva): one
 * primary button with the line on why. When a motion can be put (or the wage means asked for) the primary takes the
 * secretary down to the motions, else to the reasons they feel as they do; the quiet one goes to who sits on it.
 */
public final class CommitteeActions {

    /** the actor name of the primary button */
    public static final String PRIMARY = "committee-primary";
    /** the actor name of the quiet button beside it */
    public static final String SECONDARY = "committee-secondary";
    /** the actor name of the why line */
    public static final String WHY = "committee-primary-why";
    /** the names of the places the buttons take the page to */
    public static final String MOTIONS = "committee-motions";
    public static final String REASONS = "committee-reasons";
    public static final String MEMBERS = "committee-members";

    private CommitteeActions() {
    }

    private static VisTextButton button(String text, String name, boolean primary, String tip, Runnable go) {
        VisTextButton b = primary ? new VisTextButton(text, UiTheme.style("button.primary")) : new VisTextButton(text);
        b.setName(name);
        UiTooltips.tip(b, tip);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                go.run();
            }
        });
        return b;
    }

    /** @return true when any motion of the page can be put on the date */
    static boolean canPutMotion(SaveGame game, Club club) {
        java.time.LocalDateTime now = game.getGameDate();
        for (String kind : Motions.KINDS) {
            if (Motions.whyNot(game, club, kind, now) == null) {
                return true;
            }
        }
        return Motions.whyNot(game, club, CommitteeMotion.WAGE_MEANS, now) == null;
    }

    /** scrolls the page that holds {@code from} until the named actor under {@code root} shows (no-op out of a scroll pane) */
    public static void scrollTo(Actor from, String name) {
        Actor root = from;
        while (root.getParent() != null && !(root.getParent() instanceof ScrollPane)) {
            root = root.getParent();
        }
        if (root.getParent() == null) {
            return;
        }
        ScrollPane pane = (ScrollPane) root.getParent();
        Actor target = root instanceof com.badlogic.gdx.scenes.scene2d.Group
                ? ((com.badlogic.gdx.scenes.scene2d.Group) root).findActor(name) : null;
        if (target == null) {
            return;
        }
        pane.validate();
        Vector2 at = target.localToAscendantCoordinates(root, new Vector2(0, target.getHeight()));
        pane.setScrollY(root.getHeight() - at.y);
        pane.updateVisualScroll();
    }

    /** the card of a body that has not met yet: nothing to answer, so the primary goes to the club page */
    public static VisTable waiting(MainMenuManager menu) {
        VisTable card = Cards.card();
        card.setName("committee-actions");
        card.add(button(LanguageModLoader.getValue("uxp_com_wait"), PRIMARY, true, "tip_uxp_com_wait",
                () -> menu.setActiveMainScreen(GameScreenId.CLUB_INFO))).left().row();
        com.kotcrab.vis.ui.widget.VisLabel line = Cards.prose(LanguageModLoader.getValue("uxp_com_why_wait"), "text.secondary");
        line.setName(WHY);
        card.add(line).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return card;
    }

    /** the card; the buttons scroll the page they sit in */
    public static VisTable card(SaveGame game, Club club) {
        String body = ClubActions.bodyWord(game, club);
        VisTable buttons = new VisTable(true);
        String why;
        VisTextButton primary;
        if (canPutMotion(game, club)) {
            primary = button(LanguageModLoader.format("uxp_com_motion", body), PRIMARY, true, "tip_uxp_com_motion", () -> { });
            why = LanguageModLoader.getValue("uxp_com_why_motion");
        } else {
            primary = button(LanguageModLoader.getValue("uxp_com_read"), PRIMARY, true, "tip_uxp_com_read", () -> { });
            why = LanguageModLoader.getValue("uxp_com_why_read");
        }
        String target = canPutMotion(game, club) ? MOTIONS : REASONS;
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                scrollTo(primary, target);
            }
        });
        VisTextButton members = button(LanguageModLoader.getValue("uxp_com_members"), SECONDARY, false,
                "tip_uxp_com_members", () -> { });
        members.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                scrollTo(members, MEMBERS);
            }
        });
        buttons.add(primary);
        buttons.add(members);
        VisTable card = Cards.card();
        card.setName("committee-actions");
        card.add(buttons).left().row();
        com.kotcrab.vis.ui.widget.VisLabel line = Cards.prose(why, "text.secondary");
        line.setName(WHY);
        card.add(line).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return card;
    }
}
