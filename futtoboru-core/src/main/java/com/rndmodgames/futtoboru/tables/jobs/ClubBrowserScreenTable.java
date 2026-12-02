package com.rndmodgames.futtoboru.tables.jobs;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import com.rndmodgames.localization.LanguageModLoader;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * Club Browser Screen Table v1
 * 
 * Displays all clubs in the game, allowing unemployed players to browse and view club details.
 * 
 * @author Geomancer86
 */
public class ClubBrowserScreenTable extends VisTable {

    /** STARS-03: name, country, standing, open posts, actions */
    private static final int COLUMNS = 5;
    
    Game game;
    SaveGame currentGame;
    JobManager jobManager;
    ClubStaffManager clubStaffManager;
    MainMenuManager menuManager;
    
    VisTable clubsListTable;
    VisScrollPane clubsScrollPane;
    
    public ClubBrowserScreenTable(Game parent) {
        super(true);
        
        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        this.jobManager = ((Futtoboru)game).getJobManager();
        this.clubStaffManager = ((Futtoboru)game).getClubStaffManager();
        
        // Title
        this.row();
        this.add(Cards.heading(LanguageModLoader.getValue("club_browser"), "heading")).colspan(COLUMNS).left()
                .padLeft(UiTheme.space("sm"));
        this.row();
        this.addSeparator();
        
        // Clubs list
        clubsListTable = new VisTable(true);
        
        clubsScrollPane = UiScroll.vertical(clubsListTable);
        clubsScrollPane.setFadeScrollBars(false);
        
        this.row();
        this.add(clubsScrollPane).grow().colspan(COLUMNS);
        
        updateDynamicComponents();
    }
    
    public void updateDynamicComponents() {
        if (jobManager == null || currentGame == null) {
            return;
        }
        
        clubsListTable.clear();
        
        List<Club> allClubs = currentGame.getAllClubs();
        
        if (allClubs == null || allClubs.isEmpty()) {
            clubsListTable.row();
            clubsListTable.add(Cards.prose(LanguageModLoader.getValue("jobs_no_clubs"), "text.secondary")).colspan(COLUMNS)
                    .left().width(UiTheme.size("text.wrap")).pad(UiTheme.space("sm"));
            return;
        }
        
        // Header
        clubsListTable.row();
        clubsListTable.add(new VisLabel(LanguageModLoader.getValue("jobs_club_name"))).width(UiTheme.size("col.club"));
        clubsListTable.add(new VisLabel(LanguageModLoader.getValue("jobs_country"))).width(UiTheme.size("col.label"));
        clubsListTable.add(new VisLabel(LanguageModLoader.getValue("jobs_standing"))).width(UiTheme.size("col.wide"));
        clubsListTable.add(new VisLabel(LanguageModLoader.getValue("jobs_open_positions"))).width(UiTheme.size("col.label"));
        clubsListTable.add(new VisLabel(LanguageModLoader.getValue("jobs_actions"))).width(UiTheme.size("col.wide"));
        clubsListTable.row();
        clubsListTable.addSeparator().colspan(COLUMNS); // V-01: full width, not the first column only
        
        // Clubs (J-01: each club once, also in a game whose club list has it twice)
        java.util.Set<Long> listed = new java.util.HashSet<>();
        Club observer = currentGame.getCurrentClub();
        for (Club club : allClubs) {
            if (club == null || club.getId() == null || !listed.add(club.getId())) {
                continue;
            }
            
            Country country = club.getCountry();
            String countryName = country != null ? country.getCommonName() : LanguageModLoader.getValue("unknown");
            
            // Count open positions
            final int openPositions = (clubStaffManager != null) ? 
                clubStaffManager.getVacantPositions(club).size() : 0;
            
            clubsListTable.row();
            
            // Club name with right-click support
            final Club currentClub = club; // Make final for inner class
            VisLabel clubNameLabel = new VisLabel(club.getName());
            clubNameLabel.addCaptureListener(new InputListener() {
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    return true;
                }
                
                @Override
                public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                    // Left click: view details
                    if (button == Input.Buttons.LEFT) {
                        if (menuManager != null) {
                            menuManager.setSelectedClubForDetail(currentClub);
                            menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                        }
                    }
                    // Right click: apply for job (if positions available)
                    else if (button == Input.Buttons.RIGHT && openPositions > 0) {
                        if (menuManager != null) {
                            menuManager.setSelectedClubForDetail(currentClub);
                            menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                        }
                    }
                }
            });
            clubsListTable.add(clubNameLabel).width(UiTheme.size("col.club"));
            clubsListTable.add(new VisLabel(countryName)).width(UiTheme.size("col.label"));
            // STARS-03 (D46): the club's standing as he hears it, in words and stars
            clubsListTable.add(JobBoardScreenTable.standing(currentGame, observer, club)).left()
                    .width(UiTheme.size("col.wide"));
            // U-20 lane D: the open posts as a chip (vacant in the vacant colour, none muted)
            clubsListTable.add(new StatusChip(LanguageModLoader.format("jobs_vacant", openPositions),
                    openPositions > 0 ? "status.vacant" : "text.muted")).left();
            
            // Action buttons
            VisTable actionButtons = new VisTable(true);
            
            // View Details button
            VisTextButton viewButton = new VisTextButton(LanguageModLoader.getValue("jobs_view"));
            viewButton.addCaptureListener(new InputListener() {
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    return true;
                }
                
                @Override
                public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                    if (viewButton.isPressed() && menuManager != null) {
                        menuManager.setSelectedClubForDetail(club);
                        menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                    }
                }
            });
            actionButtons.add(viewButton).pad(UiTheme.space("xxs"));
            
            // Apply for Job button (only if open positions exist)
            if (openPositions > 0) {
                VisTextButton applyButton = new VisTextButton(LanguageModLoader.getValue("jobs_apply"));
                applyButton.addCaptureListener(new InputListener() {
                    @Override
                    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                        return true;
                    }
                    
                    @Override
                    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                        if (applyButton.isPressed() && menuManager != null) {
                            // Go to club detail screen to see available positions and apply
                            menuManager.setSelectedClubForDetail(club);
                            menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                        }
                    }
                });
                actionButtons.add(applyButton).pad(UiTheme.space("xxs"));
            }
            
            clubsListTable.add(actionButtons).width(UiTheme.size("col.wide"));
        }
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
}

