package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Section;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REV65-13: the Transfers hub, the one menu entry for buying and selling on a role rung above the base one. Four doors,
 * each with a line saying what is behind it: Targets (the Candidates screen), the Shortlist, Registrations, and our
 * open bids (the offers block of the Registrations screen, with their count). Nothing is decided here.
 */
public class TransfersScreenTable extends VisTable {

    /** the names of the buttons, for the headless tests */
    public static final String DOOR_NAME = "transfers-door-";

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club currentClub;

    public TransfersScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.currentClub = club;
    }

    public void updateDynamicComponents() {
        clear();
        align(Align.top);
        SaveGame save = game.getSession().getGame();
        if (currentClub == null || save == null) {
            add(new WrapLabel(LanguageModLoader.getValue("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        VisLabel title = new WrapLabel(LanguageModLoader.format("transfers_title", currentClub.getName()));
        title.setFontScale(UiTheme.fontScale("heading"));
        add(title).left().row();
        VisLabel hint = new WrapLabel(LanguageModLoader.getValue("transfers_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        add(hint).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();

        int bids = RegistrationsData.rows(save, currentClub, Section.OFFERS, today).size();
        String bidsLine = bids == 0 ? LanguageModLoader.getValue("transfers_bids_none")
                : LanguageModLoader.format("transfers_bids_count", bids);
        door("candidates", "candidates", LanguageModLoader.getValue("transfers_door_candidates"), GameScreenId.CANDIDATES);
        door("shortlist", "transfers_btn_shortlist", LanguageModLoader.getValue("transfers_door_shortlist"),
                GameScreenId.SHORTLIST);
        door("registrations", "registrations", LanguageModLoader.getValue("transfers_door_registrations"),
                GameScreenId.REGISTRATIONS);
        door("bids", "transfers_btn_bids", bidsLine, GameScreenId.REGISTRATIONS);
        add(BriefsPanel.panel(save, currentClub, Futtoboru.randomOf(game), menuManager, this::updateDynamicComponents)).left()
                .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("lg")).row();
    }

    private void door(String name, String labelKey, String why, GameScreenId screen) {
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue(labelKey));
        button.setName(DOOR_NAME + name);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(screen); // a drill-down: Back returns to the hub
                }
            }
        });
        add(button).left().minWidth(UiTheme.size("col.label")).padTop(UiTheme.space("lg")).row();
        VisLabel line = new WrapLabel(why);
        line.setWrap(true); // FIX-UXWALKER: a long line runs to a second row, never "..."
        line.setColor(UiTheme.color("text.secondary"));
        add(line).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
    }
}
