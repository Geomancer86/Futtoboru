package com.rndmodgames.futtoboru.tables.jobs;

import com.badlogic.gdx.utils.Align;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import com.rndmodgames.localization.LanguageModLoader;
import java.util.ArrayList;
import java.util.Comparator;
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
import com.rndmodgames.futtoboru.tables.widgets.SortableList;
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
    
    /** UX-02: one club's line, with the figure behind its standing words (sort key only, never shown) */
    record ClubRow(Club club, String name, String country, float standing, int open) {
    }

    private final SortableList<ClubRow> sorter = new SortableList<>(List.of(
            SortableList.Column.<ClubRow>of("name", "jobs_club_name", Comparator.comparing(ClubRow::name, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<ClubRow>of("country", "jobs_country", Comparator.comparing(ClubRow::country, String.CASE_INSENSITIVE_ORDER)),
            SortableList.Column.<ClubRow>high("standing", "jobs_standing", Comparator.comparingDouble(ClubRow::standing)),
            SortableList.Column.<ClubRow>high("open", "jobs_open_positions", Comparator.comparingInt(ClubRow::open))),
            r -> r.name() + " " + r.country());
    private final List<ClubRow> rows = new ArrayList<>();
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
        
        // UX-02: the filter field sits outside the rebuilt rows so it keeps focus
        this.row();
        this.add(sorter.filterBar(this::render)).colspan(COLUMNS).left().padLeft(UiTheme.space("sm"));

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
        
        rows.clear();
        List<Club> allClubs = currentGame.getAllClubs();
        Club observer = currentGame.getCurrentClub();
        // J-01: each club once, also in a game whose club list has it twice
        java.util.Set<Long> listed = new java.util.HashSet<>();
        if (allClubs != null) {
            for (Club club : allClubs) {
                if (club == null || club.getId() == null || !listed.add(club.getId())) {
                    continue;
                }
                Country country = club.getCountry();
                String countryName = country != null ? country.getCommonName() : LanguageModLoader.getValue("unknown");
                int open = (clubStaffManager != null) ? clubStaffManager.getVacantPositions(club).size() : 0;
                rows.add(new ClubRow(club, club.getName() == null ? "" : club.getName(), countryName,
                        standingValue(observer, club), open));
            }
        }
        render();
    }

    /** the figure behind the standing words, a sort key only (D46: not shown); unknown clubs sort last */
    private float standingValue(Club observer, Club club) {
        com.rndmodgames.futtoboru.engine.recruitment.Perception.Range r = com.rndmodgames.futtoboru.engine.jobs.ClubHearsay
                .of(currentGame, observer, club);
        return r != null && r.seen() ? r.centre() : -1f;
    }

    /** UX-02: draws the rows in the sorter's order; the sorted heading carries an arrow */
    private void render() {
        drawRows();
        UiFit.fit(clubsListTable); // QOL2-U2: the columns shrink to the viewport, never outside it
        UiFit.open(clubsScrollPane);
    }

    private void drawRows() {
        clubsListTable.clear();
        Club observer = currentGame.getCurrentClub();
        if (rows.isEmpty()) {
            clubsListTable.row();
            clubsListTable.add(Cards.prose(LanguageModLoader.getValue("jobs_no_clubs"), "text.secondary")).colspan(COLUMNS)
                    .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm"));
            return;
        }
        // Header
        clubsListTable.row();
        clubsListTable.add(sorter.heading("name", this::render)).width(UiTheme.size("col.club"));
        clubsListTable.add(sorter.heading("country", this::render)).width(UiTheme.size("col.label"));
        clubsListTable.add(sorter.heading("standing", this::render)).width(UiTheme.size("col.wide"));
        clubsListTable.add(sorter.heading("open", this::render)).width(UiTheme.size("col.label"));
        UiFit.pinRight(clubsListTable.add(new WrapLabel(LanguageModLoader.getValue("jobs_actions"), Align.right))
                .width(UiTheme.size("col.wide")));
        clubsListTable.row();
        clubsListTable.addSeparator().colspan(COLUMNS); // V-01: full width, not the first column only

        List<ClubRow> shown = sorter.view(rows);
        if (shown.isEmpty()) {
            clubsListTable.row();
            clubsListTable.add(com.rndmodgames.futtoboru.tables.recruitment.ListControls.noneLine("list_filter_none"))
                    .colspan(COLUMNS).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm"));
            return;
        }
        for (ClubRow cr : shown) {
            Club club = cr.club();
            String countryName = cr.country();
            final int openPositions = cr.open();
            clubsListTable.row();
            
            // Club name with right-click support
            final Club currentClub = club; // Make final for inner class
            VisLabel clubNameLabel = new WrapLabel(club.getName());
            clubNameLabel.setName("club-row");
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
            clubsListTable.add(new WrapLabel(countryName)).width(UiTheme.size("col.label"));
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
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(viewButton, "tip_ux_jobs_view");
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
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(applyButton, "tip_ux_jobs_apply");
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
            
            UiFit.pinRight(clubsListTable.add(actionButtons).width(UiTheme.size("col.wide")));
        }
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
}

