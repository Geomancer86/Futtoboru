package com.rndmodgames.futtoboru.tables.jobs;

import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import com.rndmodgames.localization.LanguageModLoader;
import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.jobs.ApplicationStatus;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * My Applications Screen Table v1
 * 
 * Displays all job applications with status.
 * 
 * @author Geomancer86
 */
public class MyApplicationsScreenTable extends VisTable {

    private static final int COLUMNS = 5;

    Game game;
    SaveGame currentGame;
    JobManager jobManager;
    
    VisTable applicationsListTable;
    VisScrollPane applicationsScrollPane;
    MainMenuManager menuManager;
    
    public MyApplicationsScreenTable(Game parent) {
        super(true);
        
        this.game = parent;
        this.currentGame = ((Futtoboru)game).getSession().getGame();
        this.jobManager = ((Futtoboru)game).getJobManager();
        
        // Title
        this.row();
        this.add(Cards.heading(LanguageModLoader.getValue("my_applications"), "heading")).colspan(3).left()
                .padLeft(UiTheme.space("sm"));
        this.row();
        this.addSeparator();
        
        // Applications list
        applicationsListTable = new VisTable(true);
        applicationsListTable.top(); // V-01: rows start under the title, not mid-screen
        
        applicationsScrollPane = UiScroll.vertical(applicationsListTable);
        applicationsScrollPane.setFadeScrollBars(false);
        
        this.row();
        this.add(applicationsScrollPane).grow().colspan(3);
        
        updateDynamicComponents();
    }
    
    public void updateDynamicComponents() {
        if (jobManager == null || currentGame == null) {
            return;
        }
        
        applicationsListTable.clear();
        
        List<JobApplication> applications = jobManager.getPlayerApplications(currentGame.getOwner());
        
        if (applications.isEmpty()) {
            com.rndmodgames.futtoboru.ui.EmptyState.into(applicationsListTable,
                    new com.rndmodgames.futtoboru.ui.EmptyState(LanguageModLoader.getValue("jobs_no_applications"),
                            LanguageModLoader.getValue("jobs_no_applications_why"),
                            menuManager == null ? null : LanguageModLoader.getValue("job_board"),
                            () -> menuManager.openMenuEntry(GameScreenId.JOB_BOARD)));
            return;
        }
        
        // Header
        applicationsListTable.row();
        applicationsListTable.add(Cards.header(LanguageModLoader.getValue("table_club"))).width(UiTheme.size("col.wide"));
        applicationsListTable.add(Cards.header(LanguageModLoader.getValue("jobs_position"))).width(UiTheme.size("col.label"));
        applicationsListTable.add(Cards.header(LanguageModLoader.getValue("jobs_status"))).width(UiTheme.size("col.label"));
        applicationsListTable.add(Cards.header(LanguageModLoader.getValue("jobs_match_percent"))).left().minWidth(UiTheme.size("col.number"));
        applicationsListTable.add(Cards.header(LanguageModLoader.getValue("jobs_actions"))).width(UiTheme.size("col.long"));
        applicationsListTable.row();
        applicationsListTable.addSeparator().colspan(COLUMNS); // V-01: full width, not the first column only
        
        // Applications
        for (JobApplication application : applications) {
            com.rndmodgames.futtoboru.data.jobs.JobOpening jobOpening = jobManager.getJobOpeningById(application.getJobOpeningId());
            if (jobOpening == null) {
                continue;
            }
            
            Club club = currentGame.getClubById(jobOpening.getClubId());
            Profession profession = ((Futtoboru) game).getSession().database().getProfessionById(jobOpening.getProfessionId());
            
            if (club == null || profession == null) {
                continue;
            }
            
            applicationsListTable.row();
            applicationsListTable.add(EntityLink.toClub(menuManager, club, club.getName())).width(UiTheme.size("col.wide"));
            applicationsListTable.add(new WrapLabel(
                    com.rndmodgames.futtoboru.engine.club.RoleTitles.postName(currentGame, club, profession))).width(UiTheme.size("col.label"));
            
            // Status with color
            // U-20 lane D: the state as a chip (offer green, refused red, waiting amber)
            applicationsListTable.add(StatusChip.of(application.getStatus())).left();
            
            // STARS-02 (D46): the fit to the post in words and stars; the percentage only with "Show figures" on
            Integer fit = application.getMatchPercentage();
            if (fit != null) {
                applicationsListTable.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                        LanguageModLoader.getValue(JobBoardData.fitKey(fit)), JobBoardData.fitStars(fit),
                        LanguageModLoader.format("jobs_fit_figure", fit), false)).left()
                        .minWidth(UiTheme.size("col.number"));
            } else {
                applicationsListTable.add(new WrapLabel(LanguageModLoader.getValue("not_available")))
                        .minWidth(UiTheme.size("col.number"));
            }
            
            // If an offer is waiting for an answer, add button to view offer (J-01: not for a lapsed one)
            final com.rndmodgames.futtoboru.data.jobs.JobOpening finalJobOpening = jobOpening; // Make final for inner class
            boolean offerWaiting = application.getStatus() == ApplicationStatus.OFFER_RECEIVED
                    && jobManager.getPlayerOffers(currentGame.getOwner()).stream()
                            .anyMatch(o -> finalJobOpening.getId().equals(o.getJobOpeningId()));
            if (offerWaiting) {
                VisTextButton viewOfferButton = new VisTextButton(LanguageModLoader.getValue("jobs_view_offer"), UiTheme.style("button.primary"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(viewOfferButton, "tip_ux_jobs_view_offer");
                viewOfferButton.addCaptureListener(new com.badlogic.gdx.scenes.scene2d.InputListener() {
                    @Override
                    public boolean touchDown(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y, int pointer, int button) {
                        return true;
                    }
                    
                    @Override
                    public void touchUp(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y, int pointer, int button) {
                        if (viewOfferButton.isPressed()) {
                            // Find the actual JobOffer object
                            com.rndmodgames.futtoboru.data.jobs.JobOffer offer = jobManager.getPlayerOffers(currentGame.getOwner()).stream()
                                .filter(o -> o.getJobOpeningId().equals(finalJobOpening.getId()))
                                .findFirst().orElse(null);
                            
                            if (offer != null && menuManager != null) {
                                menuManager.setCurrentNegotiationOffer(offer);
                                menuManager.setActiveMainScreen(GameScreenId.JOB_OFFER);
                            }
                        }
                    }
                });
                // in the row of its application (the primary action of the screen)
                applicationsListTable.add(viewOfferButton).left();
            } else {
                applicationsListTable.add();
            }
        }
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
}

