package com.rndmodgames.futtoboru.tables.club;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import java.math.BigDecimal;
import com.rndmodgames.futtoboru.engine.finances.Money;
import java.text.DecimalFormat;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.jobs.StatusChip;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Club Detail Screen Table v1
 * 
 * Displays detailed information about a specific club.
 * Can be used to view any club, not just the player's current club.
 * 
 * @author Geomancer86
 */
public class ClubDetailScreenTable extends VisTable {
    
    Futtoboru game;
    SaveGame currentGame;
    JobManager jobManager;
    ClubStaffManager clubStaffManager;
    MainMenuManager menuManager;
    
    private Club displayedClub;
    
    
    public ClubDetailScreenTable(Game parent) {
        super(true);
        
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "=== CONSTRUCTOR START ===");
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] ===== CONSTRUCTOR CALLED =====");
        
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        this.jobManager = game.getJobManager();
        this.clubStaffManager = game.getClubStaffManager();
        
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Game: " + (game != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "CurrentGame: " + (currentGame != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "JobManager: " + (jobManager != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "ClubStaffManager: " + (clubStaffManager != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Game: " + (game != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] CurrentGame: " + (currentGame != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] JobManager: " + (jobManager != null ? "OK" : "NULL"));
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] ClubStaffManager: " + (clubStaffManager != null ? "OK" : "NULL"));
        
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "=== CONSTRUCTOR COMPLETE ===");
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] ===== CONSTRUCTOR COMPLETE =====");
    }
    
    /**
     * Update to display a specific club
     * 
     * @param club The club to display (can be null)
     */
    public void updateDynamicComponents(Club club) {
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "=== updateDynamicComponents START ===");
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] updateDynamicComponents called for club: " + (club != null ? club.getName() : "NULL"));
        
        this.clear();
        
        if (club == null) {
            Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Club is null, showing message");
            this.add(new VisLabel(LanguageModLoader.getValue("club_none_selected")));
            return;
        }
        
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Updating display for club: " + club.getName());
        
        this.displayedClub = club;
        
        // U-20 lane D: the club's facts and the ground's facts as aligned rows in two cards, the ground's history as
        // prose, the staff posts (with status chips and Apply) on a card; below the front page (F-18)
        VisTable clubCard = Cards.card();
        Cards.section(clubCard, LanguageModLoader.getValue("club_information"), 2);
        ClubFacts.clubFacts(clubCard, club);
        if (club.getClubBalance() != null) {
            Cards.fact(clubCard, LanguageModLoader.getValue("club_balance"), Money.format(club.getClubBalance()),
                    club.getClubBalance().signum() < 0 ? "state.negative" : null);
        }
        VisTable stadiumCard = ClubFacts.stadiumCard(club, currentGame.getCurrentClub());
        VisTable story = ClubFacts.stadiumStory(club);

        VisTable details = Cards.card();
        // Staff Positions: the post, its state as a chip, Apply (or the state of the player's application)
        Cards.section(details, LanguageModLoader.getValue("club_staff_positions"), 3);

        if (clubStaffManager != null) {
            List<Profession> vacantPositions = clubStaffManager.getVacantPositions(club);
            List<Profession> allStaffPositions = clubStaffManager.getStaffPositions(); // J-01: manager, director, scout
            
            for (Profession profession : allStaffPositions) {
                // Skip Player and Retired Player (not staff positions)
                if (profession.is(Profession.PLAYER) || profession.is(Profession.RETIRED_PLAYER)) {
                    continue;
                }
                
                boolean isVacant = vacantPositions.contains(profession);
                String status = isVacant ? LanguageModLoader.getValue("club_vacant") : LanguageModLoader.getValue("club_filled");
                
                details.row();
                details.add(new VisLabel(profession.getName())).left().minWidth(UiTheme.size("col.label"));
                details.add(new StatusChip(status, isVacant ? "status.vacant" : "status.filled")).left()
                        .minWidth(UiTheme.size("col.number")).padRight(UiTheme.space("sm"));
                
                // Apply button for vacant positions
                if (isVacant && jobManager != null && currentGame.getOwner() != null) {
                    // Check if player is unemployed
                    if (currentGame.getOwner().getCurrentClubId() == null) {
                        final Profession finalProfession = profession; // Make final for inner class
                        final Club finalClub = club; // Make final for inner class
                        
                        // Check if player has already applied for this position
                        Person owner = currentGame.getOwner();
                        boolean alreadyApplied = false;
                        ApplicationStatus applicationStatus = null;
                        com.rndmodgames.futtoboru.data.jobs.JobOpening existingOpening = jobManager.getOpenOpening(club, profession);
                        
                        if (existingOpening != null) {
                            // J-01: one application per post, also after a refusal or a declined or lapsed offer
                            com.rndmodgames.futtoboru.data.jobs.JobApplication app = jobManager.getApplicationFor(owner, existingOpening);
                            if (app != null) {
                                alreadyApplied = true;
                                applicationStatus = app.getStatus();
                            }
                        }
                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Already applied: " + alreadyApplied + ", Status: " + applicationStatus);
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Already applied: " + alreadyApplied + ", Status: " + applicationStatus);
                        
                        VisTextButton applyButton;
                        if (alreadyApplied) {
                            // Show status instead of Apply button
                            String statusText = LanguageModLoader.getValue("club_applied");
                            if (applicationStatus == ApplicationStatus.OFFER_RECEIVED) {
                                statusText = LanguageModLoader.getValue("club_offer_received");
                            } else if (applicationStatus == ApplicationStatus.REJECTED) {
                                statusText = LanguageModLoader.getValue("club_rejected");
                            } else if (applicationStatus == ApplicationStatus.PENDING) {
                                statusText = LanguageModLoader.getValue("club_pending");
                            } else if (applicationStatus != null) {
                                statusText = com.rndmodgames.futtoboru.tables.jobs.JobBoardScreenTable.statusName(applicationStatus);
                            }
                            // U-20 lane D: the state as a chip, not a dead button
                            details.add(new StatusChip(statusText, StatusChip.token(applicationStatus))).left();
                            continue;
                        } else {
                            applyButton = new VisTextButton(LanguageModLoader.getValue("club_apply"));
                        }
                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", ">>> Creating Apply button for: " + finalProfession.getName() + " at " + finalClub.getName());
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] >>> Creating Apply button");
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable]     Profession: " + finalProfession.getName());
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable]     Club: " + finalClub.getName());
                        
                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Button created successfully, adding listener...");
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Button created, adding listener...");
                        
                        // Only add listener if not already applied
                        if (!alreadyApplied) {
                                applyButton.addCaptureListener(new InputListener() {
                                    @Override
                                    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                                Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "*** TOUCH DOWN on Apply button! ***");
                                Log.info(Log.UI_CLUB, "========================================");
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] *** TOUCH DOWN EVENT ***");
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Club: " + (finalClub != null ? finalClub.getName() : "NULL"));
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Profession: " + (finalProfession != null ? finalProfession.getName() : "NULL"));
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Coordinates: x=" + x + ", y=" + y);
                                Log.info(Log.UI_CLUB, "========================================");
                                return true; // Return true to indicate we want to receive the touchUp event
                            }
                            
                                    @Override
                                    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                                if (!applyButton.isPressed()) {
                                    return; // Button was released outside, ignore
                                }
                                Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "*** CLICKED EVENT FIRED ***");
                                Log.info(Log.UI_CLUB, "========================================");
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] *** CLICKED EVENT ***");
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Club: " + (finalClub != null ? finalClub.getName() : "NULL"));
                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Profession: " + (finalProfession != null ? finalProfession.getName() : "NULL"));
                                Log.info(Log.UI_CLUB, "========================================");
                                try {
                                    Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "=== Apply button clicked ===");
                                    Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Apply button clicked for: " + finalProfession.getName() + " at " + finalClub.getName());
                                    
                                    if (jobManager == null) {
                                        Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "jobManager is NULL!");
                                        Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR: jobManager is NULL!");
                                        return;
                                    }
                                    
                                    if (currentGame == null) {
                                        Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "currentGame is NULL!");
                                        Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR: currentGame is NULL!");
                                        return;
                                    }
                                    
                                    Person owner = currentGame.getOwner();
                                    if (owner == null) {
                                        Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "currentGame.getOwner() is NULL!");
                                        Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR: currentGame.getOwner() is NULL!");
                                        return;
                                    }
                                    
                                    Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Step 1: Finding or creating job opening...");
                                    Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Step 1: Finding or creating job opening...");
                                    // Find or create job opening for this position
                                    com.rndmodgames.futtoboru.data.jobs.JobOpening jobOpening = null;
                                    
                                    try {
                                        List<com.rndmodgames.futtoboru.data.jobs.JobOpening> availableJobs = jobManager.getAvailableJobs(finalClub);
                                        if (availableJobs != null) {
                                            jobOpening = availableJobs.stream()
                                                .filter(job -> job != null && job.getProfessionId() != null && 
                                                              job.getProfessionId().equals(finalProfession.getId()))
                                                .findFirst()
                                                .orElse(null);
                                        }
                                    } catch (Exception e) {
                                        Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "Error getting available jobs", e);
                                        Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR getting available jobs:");
                                        Log.error(Log.UI_CLUB, e);
                                    }
                                    
                                    // BUG-07b: a screen never creates an opening; JobManager.updateJobOpenings does, daily
                                    if (jobOpening == null) {
                                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "No open job opening for this post");
                                        Gdx.app.postRunnable(new Runnable() {
                                            @Override
                                            public void run() {
                                                ClubDetailScreenTable.this.showMessage(LanguageModLoader.getValue("club_application_failed"),
                                                        LanguageModLoader.getValue("club_application_failed_text"));
                                            }
                                        });
                                        return;
                                    }
                                    
                                    if (jobOpening != null) {
                                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Step 2: Applying for job...");
                                        // Apply for the job
                                        try {
                                            com.rndmodgames.futtoboru.data.jobs.JobApplication result = 
                                                jobManager.applyForJob(owner, jobOpening);
                                            
                                            if (result != null) {
                                                Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Application successful: " + result.getId());
                                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Applied for " + finalProfession.getName() + " at " + finalClub.getName() + " - SUCCESS");
                                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Application ID: " + result.getId() + ", Status: " + result.getStatus());
                                                
                                                // Show success message
                                                final ClubDetailScreenTable self = ClubDetailScreenTable.this;
                                                Gdx.app.postRunnable(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        self.showMessage(LanguageModLoader.getValue("club_application_submitted"), 
                                                                      LanguageModLoader.format("club_application_submitted_text", finalClub.getName(), finalProfession.getName()));
                                                    }
                                                });
                                                
                                                // Force immediate refresh to show updated status
                                                Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Forcing immediate screen refresh...");
                                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Forcing immediate screen refresh...");
                                                
                                                // Post to main thread to ensure UI update happens
                                                Gdx.app.postRunnable(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Refreshing screen in postRunnable...");
                                                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Refreshing screen in postRunnable...");
                                                        try {
                                                            updateDynamicComponents(finalClub);
                                                            Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Display refreshed successfully in postRunnable");
                                                            Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Display refreshed successfully");
                                                        } catch (Exception e) {
                                                            Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "ERROR refreshing display in postRunnable!", e);
                                                            Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR refreshing display:");
                                                            Log.error(Log.UI_CLUB, e);
                                                        }
                                                    }
                                                });
                                            } else {
                                                Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Application returned null (may be rejected or already exists)");
                                                Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Application returned null");
                                                
                                                // Show error message
                                                final ClubDetailScreenTable self = ClubDetailScreenTable.this;
                                                Gdx.app.postRunnable(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        self.showMessage(LanguageModLoader.getValue("club_application_failed"), 
                                                                      LanguageModLoader.getValue("club_application_failed_text"));
                                                    }
                                                });
                                            }
                                        } catch (Exception e) {
                                            Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "ERROR applying for job!", e);
                                            Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR applying for job:");
                                            Log.error(Log.UI_CLUB, e);
                                            return;
                                        }
                                    }
                                    
                                    Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "=== Apply button click completed ===");
                                    
                                } catch (Exception e) {
                                    Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "CRITICAL ERROR in Apply button click!", e);
                                    Log.error(Log.UI_CLUB, "========================================");
                                    Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] CRITICAL ERROR in Apply button!");
                                    Log.error(Log.UI_CLUB, "Exception: " + e.getClass().getName());
                                    Log.error(Log.UI_CLUB, "Message: " + e.getMessage());
                                    Log.error(Log.UI_CLUB, "========================================");
                                    Log.error(Log.UI_CLUB, e);
                                    Log.error(Log.UI_CLUB, "========================================");
                                    }
                                }
                            });
                            } // End if (!alreadyApplied)
                        
                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Listener added to button, now adding button to table...");
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Adding button to table...");
                        details.add(applyButton).width(UiTheme.size("col.number"));
                        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "Button added to table successfully");
                        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] Button added to table for: " + finalProfession.getName() + " at " + finalClub.getName());
                    }
                }
            }
        }
        

        // F-18: the club's front page on top (a card); below it the facts side by side, the staff posts, the ground's
        // history and the G-10 History panel, each a card
        float gap = UiTheme.space("sm");
        VisTable page = new VisTable(true);
        page.top().left();
        VisTable front = Cards.card();
        front.add(ClubFrontPage.build(club, game, menuManager)).top().left().growX();
        page.add(front).colspan(2).top().left().growX().pad(gap).row();
        if (stadiumCard != null) {
            page.add(clubCard).top().left().growX().uniformX().fillY().pad(gap);
            page.add(stadiumCard).top().left().growX().uniformX().fillY().pad(gap).row();
        } else {
            page.add(clubCard).colspan(2).top().left().growX().pad(gap).row();
        }
        page.add(details).colspan(2).top().left().growX().pad(gap).row();
        // DEL-RIV: who answers the club's letters and how good his eye is (the player's own: a link to the Desk)
        VisTable deskCard = RivalDeskCard.build(game.getSession().getGame(), club, game.random(), menuManager);
        page.add(deskCard).colspan(2).top().left().growX().pad(gap).row();
        if (story != null) {
            page.add(story).colspan(2).top().left().growX().pad(gap).row();
        }
        VisTable historyPanel = ClubHistoryPanel.build(club, game.getSession(), menuManager);
        if (historyPanel != null) {
            VisTable historyCard = Cards.card();
            historyCard.add(historyPanel).left().growX();
            page.add(historyCard).colspan(2).top().left().growX().pad(gap).row();
        }
        // AN-02: the club's record book
        page.add(ClubRecordsPanel.records(currentGame, club)).colspan(2).top().left().growX().pad(gap).row();
        com.kotcrab.vis.ui.widget.VisScrollPane scroll = UiScroll.vertical(page);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        this.add(scroll).grow();
        Log.info(Log.UI_CLUB, "ClubDetailScreenTable", "=== updateDynamicComponents COMPLETE ===");
        Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] ===== updateDynamicComponents COMPLETE =====");
        
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    public Club getDisplayedClub() {
        return displayedClub;
    }
    
    /**
     * Show a message dialog to the user
     */
    void showMessage(String title, String message) {
        Stage stage = this.getStage();
        if (stage != null) {
            UiDialogs.info(stage, title, message);
        } else {
            // Fallback to console if stage not available
            Log.info(Log.UI_CLUB, "ClubDetailScreenTable", title + ": " + message);
            Log.info(Log.UI_CLUB, "[ClubDetailScreenTable] " + title + ": " + message);
        }
    }
}

