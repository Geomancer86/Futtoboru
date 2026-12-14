package com.rndmodgames.futtoboru.tables.tactics;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TACUI-BLANK: what the Tactics screen shows when it has nothing to edit: no game loaded, a manager between jobs, a
 * side without a squad, or a sheet that could not be read. Always a why line in words and a way out, never a blank pane.
 */
final class TacticEmptyState {

    static final String CARD = "tacui.blank", WHY = "tacui.blank.why", EXIT = "tacui.blank.exit";

    enum Reason {
        NO_GAME("tacui_blank_nogame", "tacui_blank_home"),
        UNEMPLOYED("tacui_blank_unemployed", "tacui_blank_jobs"),
        NO_SQUAD("tacui_blank_nosquad", "tacui_blank_home"),
        UNREADABLE("tacui_blank_unreadable", "tacui_blank_home");

        final String whyKey;
        final String exitKey;

        Reason(String whyKey, String exitKey) {
            this.whyKey = whyKey;
            this.exitKey = exitKey;
        }
    }

    private TacticEmptyState() {
    }

    /** why the screen has nothing to show for {@code club} of {@code save}, or null when it has a squad to edit */
    static Reason reasonFor(SaveGame save, Club club) {
        if (club == null) {
            return save == null ? Reason.NO_GAME : Reason.UNEMPLOYED;
        }
        return club.getPlayers() == null || club.getPlayers().isEmpty() ? Reason.NO_SQUAD : null;
    }

    static VisTable card(Reason reason, MainMenuManager menu) {
        VisTable card = new VisTable(true);
        card.setName(CARD);
        card.top().left();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("xs"));
        VisLabel why = new WrapLabel(LanguageModLoader.getValue(reason.whyKey));
        why.setName(WHY);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.muted"));
        card.add(why).left().growX().minWidth(WrapLabel.narrowest()).prefWidth(WrapLabel.narrowest()).row();
        VisTextButton exit = new VisTextButton(LanguageModLoader.getValue(reason.exitKey));
        exit.setName(EXIT);
        exit.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menu != null) {
                    menu.setActiveMainScreen(reason == Reason.UNEMPLOYED ? GameScreenId.JOB_BOARD : GameScreenId.HOME);
                }
            }
        });
        card.add(exit).left();
        return card;
    }
}
