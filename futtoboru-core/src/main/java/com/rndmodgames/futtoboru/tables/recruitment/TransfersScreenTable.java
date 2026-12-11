package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.RegistrationsData.Section;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REV65-13, UXP-04: the Transfers hub, the one menu entry for buying and selling on a role rung above the base one.
 * The primary action ("File a brief") and its neighbour ("Find a man") sit on top with two tabs: the overview (the four
 * doors: Candidates, the Shortlist, Registrations and our open bids; every open bid, pending terms and approach with
 * who it waits on; the Briefs panel) and the domestic Market ({@link MarketPanel}). Nothing is decided here.
 */
public class TransfersScreenTable extends VisTable {

    /** the names of the buttons, for the headless tests */
    public static final String DOOR_NAME = "transfers-door-";
    public static final String TAB_OVERVIEW = "transfers-tab-overview";
    public static final String TAB_MARKET = "transfers-tab-market";
    /** UXP-04: the primary action, file a brief, and its neighbour, find a man */
    public static final String FILE_BRIEF = "transfers-file-brief";
    public static final String FIND_MAN = "transfers-find-man";
    public static final String OPEN_PREFIX = "transfers-open-";
    public static final String NO_BUSINESS = "transfers-no-business";

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club currentClub;
    private boolean marketTab;
    private final MarketPanel.State market = new MarketPanel.State();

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

    /** UXP-04: shows the Market tab (or the overview) on the next redraw */
    public void showMarket(boolean on) {
        marketTab = on;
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
        VisTable head = new VisTable(true);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("transfers_menu") + ":");
        title.setFontScale(UiTheme.fontScale("heading"));
        head.add(title).left();
        VisLabel clubName = EntityLink.toClub(menuManager, currentClub, currentClub.getName());
        clubName.setFontScale(UiTheme.fontScale("heading"));
        head.add(clubName).left();
        add(head).left().row();
        VisLabel hint = new WrapLabel(LanguageModLoader.getValue("transfers_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        add(hint).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();

        // the one obvious action (file a brief), its neighbour (find a man), and the two tabs
        VisTable actions = new VisTable(true);
        VisTextButton file = new VisTextButton(LanguageModLoader.getValue("brief_panel_new"),
                UiTheme.style("button.primary"));
        file.setName(FILE_BRIEF);
        file.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                BriefForm.open(file.getStage(), save, currentClub, TransfersScreenTable.this::updateDynamicComponents);
            }
        });
        actions.add(UiTooltips.tip(file, "tip_uxp_tr_file"));
        VisTextButton find = new VisTextButton(LanguageModLoader.getValue("uxp_tr_find"));
        find.setName(FIND_MAN);
        find.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.CANDIDATES);
                }
            }
        });
        actions.add(UiTooltips.tip(find, "tip_uxp_tr_find")).padRight(UiTheme.space("xl"));
        tab(actions, TAB_OVERVIEW, "uxp_tr_tab_overview", false);
        tab(actions, TAB_MARKET, "uxp_tr_tab_market", true);
        add(actions).left().padTop(UiTheme.space("md")).row();

        if (marketTab) {
            add(MarketPanel.panel(save, currentClub, Futtoboru.randomOf(game), menuManager, market,
                    this::updateDynamicComponents)).left().growX().padTop(UiTheme.space("lg")).row();
            return;
        }
        int bids = RegistrationsData.rows(save, currentClub, Section.OFFERS, today).size();
        String bidsLine = bids == 0 ? LanguageModLoader.getValue("transfers_bids_none")
                : LanguageModLoader.format("transfers_bids_count", bids);
        VisTable doors = new VisTable(true);
        door(doors, "candidates", "candidates", LanguageModLoader.getValue("transfers_door_candidates"),
                GameScreenId.CANDIDATES);
        door(doors, "shortlist", "transfers_btn_shortlist", LanguageModLoader.getValue("transfers_door_shortlist"),
                GameScreenId.SHORTLIST);
        door(doors, "registrations", "registrations", LanguageModLoader.getValue("transfers_door_registrations"),
                GameScreenId.REGISTRATIONS);
        door(doors, "bids", "transfers_btn_bids", bidsLine, GameScreenId.REGISTRATIONS);
        add(doors).left().growX().padTop(UiTheme.space("lg")).row();

        // FIX-RED-1210c: the two panels stack when the content panel is too narrow for both (1280x720 clipped by 8)
        VisTable columns = new com.rndmodgames.futtoboru.ui.SideBySide(business(save),
                BriefsPanel.panel(save, currentClub, Futtoboru.randomOf(game), menuManager,
                        this::updateDynamicComponents), UiTheme.space("xl"), 0f, true);
        add(columns).left().growX().padTop(UiTheme.space("lg")).row();
    }

    private void tab(VisTable row, String name, String key, boolean toMarket) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key), UiTheme.style("button.toggle"));
        b.setName(name);
        b.setChecked(marketTab == toMarket);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (marketTab != toMarket) {
                    marketTab = toMarket;
                    updateDynamicComponents();
                }
            }
        });
        row.add(UiTooltips.tip(b, "tip_" + key));
    }

    /** every open bid, pending terms and approach, with who it waits on; an empty tray says how to begin */
    private VisTable business(SaveGame save) {
        VisTable t = new VisTable(true);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("uxp_tr_open_title"));
        title.setColor(UiTheme.color("text.heading"));
        t.add(title).left().colspan(4).row();
        List<TransfersBusiness.Line> lines = TransfersBusiness.lines(save, currentClub);
        if (lines.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("uxp_tr_open_none"));
            none.setName(NO_BUSINESS);
            none.setWrap(true);
            none.setColor(UiTheme.color("text.secondary"));
            t.add(none).left().colspan(4).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return t;
        }
        int n = 0;
        for (TransfersBusiness.Line l : lines) {
            n++;
            if (l.man() != null) {
                t.add(EntityLink.mention(menuManager, game, l.man(), CandidateSourcesText.name(l.man().getPerson())))
                        .left().top();
            } else {
                t.add();
            }
            if (l.other() != null) {
                t.add(EntityLink.toClub(menuManager, l.other(), l.other().getName())).left().top();
            } else {
                t.add();
            }
            VisLabel text = new WrapLabel(l.text());
            text.setWrap(true);
            t.add(text).left().top().width(UiTheme.size("col.xwide") + UiTheme.size("col.long"))
                    .minWidth(WrapLabel.narrowest());
            VisTextButton open = new VisTextButton(LanguageModLoader.getValue("uxp_tr_open_man"));
            open.setName(OPEN_PREFIX + n);
            Player man = l.man();
            TransfersBusiness.Where where = l.where();
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (menuManager == null) {
                        return;
                    }
                    if (where == TransfersBusiness.Where.MAN && man != null) {
                        EntityLink.openPlayer(menuManager, man);
                    } else {
                        menuManager.setActiveMainScreen(GameScreenId.REGISTRATIONS);
                    }
                }
            });
            t.add(open).right().top().row();
        }
        return t;
    }

    private void door(VisTable into, String name, String labelKey, String why, GameScreenId screen) {
        VisTable cell = new VisTable(true);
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
        cell.add(button).left().minWidth(UiTheme.size("col.label")).row();
        VisLabel line = new WrapLabel(why);
        line.setWrap(true); // FIX-UXWALKER: a long line runs to a second row, never "..."
        line.setColor(UiTheme.color("text.secondary"));
        cell.add(line).left().growX().minWidth(WrapLabel.narrowest()).row();
        into.add(cell).top().left().growX().uniformX().padRight(UiTheme.space("lg"));
    }
}
