package com.rndmodgames.futtoboru.tables.squad;

import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;


import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.RetainedListState;
import com.rndmodgames.futtoboru.engine.preseason.Preseason;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.person.PersonDisplay;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Main Squad Screen Table v1
 * 
 *  - This screen will be used for both the Player accessing it's own team (manager, owner, etc)
 *  - This screen will be used to see the Squad of other teams without access, but we are supposed to know the players from the public information
 *  
 *  - Design for Fog of War on Attributes should be done ASAP
 * 
 * ---
 * Sources:
 * 
 *  - https://3.bp.blogspot.com/-ADphk9k3mNs/VmiRVkpfgDI/AAAAAAAAA1g/lK3Ij3MtTmQ8D8Nkl3BrjRowVTbAGvFTgCPcB/s1600/Squad_.png
 * 
 * @author Geomancer86
 */
public class SquadScreenTable extends VisTable{

    // keep track for easy access
    Futtoboru game;
    SaveGame currentGame;
    
    // Dynamic Club
    private Club displayedClub = null;
    
    // Dynamic Components
    VisLabel clubNameValueLabel = new WrapLabel("");
    VisLabel playersCountValueLabel = new WrapLabel("");
    VisLabel averagePlayerAgeValueLabel = new WrapLabel("");
    
    //
    PlayersListTable playersList;
    VisScrollPane playersScrollPane;

    // G-01: the Players / Team Sheet tabs; CMP-UI-02: the Depth tab (the squad by the 2-3-5 lines)
    private final VisTextButton playersTab = new VisTextButton(LanguageModLoader.getValue("team_sheet_players_tab"),
            UiTheme.style("button.toggle"));
    private final VisTextButton teamSheetTab = new VisTextButton(LanguageModLoader.getValue("team_sheet"),
            UiTheme.style("button.toggle"));
    private final VisTextButton depthTab = new VisTextButton(LanguageModLoader.getValue("squad_depth_tab"),
            UiTheme.style("button.toggle"));
    /** UXP-02: the one main action of our own squad: pick the side (opens the team sheet) */
    public static final String PICK_SIDE = "squad-pick-side";
    private final VisTextButton pickSideButton = new VisTextButton(LanguageModLoader.getValue("uxp_squad_pick_side"),
            UiTheme.style("button.primary"));
    private final TeamSheetEditor teamSheetEditor = new TeamSheetEditor();
    private final VisScrollPane teamSheetScrollPane = UiScroll.vertical(teamSheetEditor);
    private SquadDepthTable depthTable;
    private VisScrollPane depthScrollPane;
    private Cell<Actor> contentCell;
    /** RET-02a: "Engagements" while the list is closed, "Retained list (9 to decide)" while open */
    private final VisTextButton retainedListButton = new VisTextButton(
            LanguageModLoader.getValue("retained_button_books"));
    
    //
    
    //
    public SquadScreenTable(Game parent) {
        
        // default vis spacing
        super (true);
        
        //
        this.game = ((Futtoboru)parent);
        this.currentGame = game.getSession().getGame();
        
        // 
        playersList = new PlayersListTable(game);
        
        // Wrap players list in scroll pane for horizontal scrolling (v1.0)
        playersScrollPane = UiScroll.both(playersList); // U-21: the wide table scrolls sideways inside itself, the screen does not
        playersScrollPane.setFadeScrollBars(false);
        
        /**
         * SQUAD SCREEN:
         * 
         *  TODO WIP:
         *  
         *      - No Players Label
         *      - List of Players Component
         *      
         *      - Players Design
         *      - Random Players Generator
         *      - Players Script Loader (for existing players/database)
         *      
         *          - Name
         *          - Nationality
         *          - Birthdate/Age
         *          - Attributes
         *          - Contracts/Salaries
         *          - History
         *          - Fitness
         *          - Training
         *          - Injuries
         *          
         * ------
         * Screen Headers:
         *  - 
         * 
         * Screen Content:
         * 
         */
        VisLabel nameLabel = new WrapLabel(LanguageModLoader.getValue("main_squad"));
        VisLabel playersAtClubLabel = new WrapLabel(LanguageModLoader.getValue("players_at_club"));
        VisLabel averageAgeLabel = new WrapLabel(LanguageModLoader.getValue("average_player_age"));
        
        // U-20: the summary as one compact row of label: value pairs on the left (it was a two-column grid
        // whose value column the wide players list pushed out of sight)
        VisTable summary = new VisTable();
        summaryPair(summary, nameLabel, clubNameValueLabel, true);
        summaryPair(summary, playersAtClubLabel, playersCountValueLabel, false);
        summaryPair(summary, averageAgeLabel, averagePlayerAgeValueLabel, false);
        this.add(summary).left().padBottom(UiTheme.space("xs"));
        this.row();

        // CMP-UI-02: the depth view (built now that game is set)
        depthTable = new SquadDepthTable(game);
        depthScrollPane = UiScroll.vertical(depthTable);
        depthScrollPane.setFadeScrollBars(false);

        // G-01 / CMP-UI-02: Players | Team Sheet | Depth
        ButtonGroup<VisTextButton> tabs = new ButtonGroup<>(playersTab, teamSheetTab, depthTab);
        tabs.setMinCheckCount(1);
        tabs.setMaxCheckCount(1);
        playersTab.setChecked(true);
        ChangeListener switchTab = new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showTab();
            }
        };
        playersTab.addListener(switchTab);
        teamSheetTab.addListener(switchTab);
        depthTab.addListener(switchTab);
        VisTable tabRow = new VisTable(true);
        tabRow.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(playersTab, "tip_ux_squad_players_tab"));
        tabRow.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(teamSheetTab, "tip_ux_squad_sheet_tab"));
        tabRow.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(depthTab, "tip_ux_squad_depth_tab"));
        this.add(tabRow).left();
        this.row();
        teamSheetScrollPane.setFadeScrollBars(false);

        // G-04: the retained list (engagements for next season; open from 16 April), beside the tabs
        retainedListButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (game.getGameEngine() != null && game.getGameEngine().getMainMenuManager() != null) {
                    game.getGameEngine().getMainMenuManager().setActiveMainScreen(
                            GameScreenId.RETAINED_LIST);
                }
            }
        });
        tabRow.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(retainedListButton, "tip_ux_squad_retained_button"));
        pickSideButton.setName(PICK_SIDE);
        pickSideButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showTeamSheet();
            }
        });
        tabRow.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(pickSideButton, "tip_uxp_squad_pick_side"));

        // Players List Component (wrapped in scroll pane for horizontal scrolling)
        this.addSeparator();
        this.row();
        contentCell = this.add((Actor) playersScrollPane).grow().fill();
    }

    /** a dim "Label:" and its value, the pairs spaced apart in one row */
    private static void summaryPair(VisTable summary, VisLabel label, VisLabel value, boolean givesWay) {
        label.setText(LanguageModLoader.format("label_with_colon", label.getText().toString()));
        label.setColor(UiTheme.color("text.secondary"));
        summary.add(label).left().padRight(UiTheme.space("xs"));
        // FIX-FITPANE: a long value (the club's name) gives way (ellipsis) instead of pinning the screen wider than the
        // content panel at 960x540; a table shrinks only the cells whose minimum is below their preference
        com.badlogic.gdx.scenes.scene2d.ui.Cell<VisLabel> cell = summary.add(value).left().padRight(UiTheme.space("lg"));
        if (givesWay) {
            value.setEllipsis(true);
            cell.minWidth(UiTheme.space("none"));
        }
    }

    /** G-01: shows the team sheet tab. */
    public void showTeamSheet() {
        teamSheetTab.setChecked(true);
        showTab();
    }

    /** G-01: shows the players list tab (what the Squad menu entry opens on). */
    public void showPlayers() {
        playersTab.setChecked(true);
        if (displayedClub != null) {
            showTab();
        }
    }

    /** CMP-UI-02: shows the squad-depth tab (the squad by the lines of the 2-3-5). */
    public void showDepth() {
        depthTab.setChecked(true);
        if (displayedClub != null) {
            showTab();
        }
    }

    /** UXP-02: "Pick the side" shows on our own club's list of men, where the next step is choosing the eleven */
    private void showPickSide() {
        boolean own = displayedClub != null && TeamSheets.isManaged(displayedClub, game.getSession().getGame());
        pickSideButton.setVisible(own && playersTab.isChecked());
    }

    private void showTab() {
        showPickSide();
        if (depthTab.isChecked()) {
            if (displayedClub != null) {
                depthTable.show(displayedClub);
            }
            contentCell.setActor(depthScrollPane);
            return;
        }
        if (teamSheetTab.isChecked()) {
            if (displayedClub != null) {
                boolean own = TeamSheets.isManaged(displayedClub, game.getSession().getGame());
                if (own) {
                    Preseason.teamSheetOpened(game.getSession().getGame()); // RET-02a: the August item is done
                }
                teamSheetEditor.setMenuManager(game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager());
                java.time.LocalDateTime today = game.getSession().getGame().getGameDate(); // MATCH-05: the laws of the day
                teamSheetEditor.setLawsDate(today != null ? today.toLocalDate() : null);
                SaveGame save = game.getSession().getGame(); // RES-01: the second eleven's last opponent by name
                teamSheetEditor.setGame(save);
                teamSheetEditor.setRandom(game.random()); // TB-09: the next-opponent overlay reads the scouts' views
                // SUB-02: the bench follows the rules of the club's next match
                teamSheetEditor.setBenchMatch(
                        com.rndmodgames.futtoboru.tables.main.HomeDashboard.nextMatch(displayedClub, today));
                teamSheetEditor.setGameData(game.getSession().database() == null ? null
                        : game.getSession().database().getGameData()); // FILLER-MARK
                teamSheetEditor.setClubNames(id -> {
                    Club c = save.getClubById(id);
                    return c != null ? c.getName() : null;
                });
                teamSheetEditor.show(displayedClub, own ? TeamSheets.standing(displayedClub) : TeamSheets.peek(displayedClub), own, null);
            }
            contentCell.setActor(teamSheetScrollPane);
        } else {
            contentCell.setActor(playersScrollPane);
        }
    }
    
    /**
     * 
     */
    public void updateDynamicComponents() {
        
        //
        clubNameValueLabel.setText(displayedClub.getName());
        
        // No Players at Club
        if (displayedClub.getPlayers().isEmpty()) {
            
            //
            playersCountValueLabel.setText(LanguageModLoader.getValue("no_players_at_club"));
            
        } else {
            
            // Count of Players & Player List Component
            playersCountValueLabel.setText(LanguageModLoader.format("squad_player_count", displayedClub.getPlayers().size()));
            
            /**
             * Average Player Age
             * 
             * TODO: this calculation might be used on many places, move elsewhere
             * 
             * TODO: count MONTHS for decimal years and a better year average
             */
            long accumulatedAge = 0;
            
            for (Player player : displayedClub.getPlayers()) {
                
                long yearsOld = Math.max(0, PersonDisplay.age(player.getPerson(), game.getSession().getGame().getGameDate()));
                
                // add up players age
                accumulatedAge += yearsOld;
            }
            
            double averagePlayerAge = (double) accumulatedAge / (double) displayedClub.getPlayers().size();
            
            //
            averagePlayerAgeValueLabel.setText(LanguageModLoader.format("squad_years_old", GameFormat.decimal(averagePlayerAge, 1)));
        }
        
        // Update Players List Component
        playersList.setClub(displayedClub);
        playersList.setCurrentPlayers(displayedClub.getPlayers());
        
        //
        playersList.updateDynamicComponents();
        UiFit.open(playersScrollPane); // QOL2-U2: the list opens at its name column

        // G-01: the team sheet tab follows the displayed club
        showTab();
        retainedListButton.setText(retainedButtonLabel());
    }

    /** RET-02a: the Squad button's label by the list's state */
    private String retainedButtonLabel() {
        ContractManager contracts = game != null && game.getGameEngine() != null
                ? game.getGameEngine().getContractManager() : null;
        SaveGame save = game != null ? game.getSession().getGame() : null;
        if (contracts == null || save == null || !contracts.retainedListState().offersActions()) {
            return LanguageModLoader.getValue("retained_button_books");
        }
        return LanguageModLoader.format("retained_button_open",
                RetainedListState.toDecide(contracts.endingContracts(save.getCurrentClub())));
    }

    public Club getCurrentClub() {
        return displayedClub;
    }

    public void setCurrentClub(Club currentClub) {
        this.displayedClub = currentClub;
    }
}