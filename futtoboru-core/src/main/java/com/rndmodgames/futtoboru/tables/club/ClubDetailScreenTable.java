package com.rndmodgames.futtoboru.tables.club;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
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

        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        this.jobManager = game.getJobManager();
        this.clubStaffManager = game.getClubStaffManager();
    }

    /**
     * Update to display a specific club
     *
     * @param club The club to display (can be null)
     */
    public void updateDynamicComponents(Club club) {
        this.clear();

        if (club == null) {
            this.add(new WrapLabel(LanguageModLoader.getValue("club_none_selected")));
            return;
        }

        this.displayedClub = club;

        // U-20 lane D: the club's facts and the ground's facts as aligned rows in two cards, the ground's history as
        // prose, the staff posts (with status chips and Apply) on a card; below the front page (F-18)
        VisTable clubCard = Cards.card();
        Cards.sectionKey(clubCard, "club_information", 2);
        ClubFacts.clubFacts(clubCard, club, currentGame == null || currentGame.getGameDate() == null ? null
                : currentGame.getGameDate().toLocalDate());
        if (club.getClubBalance() != null) {
            Cards.fact(clubCard, LanguageModLoader.getValue("club_balance"), com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, club.getClubBalance()),
                    club.getClubBalance().signum() < 0 ? "state.negative" : null);
        }
        VisTable stadiumCard = ClubFacts.stadiumCard(club, currentGame.getCurrentClub(),
                game.getSession().database() == null ? null : game.getSession().database().getGameData(),
                currentGame.getGameDate() == null ? null : currentGame.getGameDate().toLocalDate());
        VisTable story = ClubFacts.stadiumStory(club);

        VisTable details = Cards.card();
        // Staff Positions: the post, its state as a chip, Apply (or the state of the player's application)
        Cards.sectionKey(details, "club_staff_positions", 3);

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
                details.add(new WrapLabel(profession.getName())).left().minWidth(UiTheme.size("col.label"));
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

                        // LD-05 (D73): a club of an AI-only level takes no application from the player: the why line
                        String aiOnly = com.rndmodgames.futtoboru.system.newgame.LeagueDetail.whyNotPlayable(currentGame, club);
                        if (!alreadyApplied && !aiOnly.isEmpty()) {
                            WrapLabel why = new WrapLabel(aiOnly);
                            why.setName("club-ai-only-why");
                            details.add(why).left();
                            continue;
                        }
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
                            com.rndmodgames.futtoboru.ui.UiTooltips.tip(applyButton, "tip_ux_club_apply");
                        }

                        // Only add listener if not already applied
                        if (!alreadyApplied) {
                                applyButton.addCaptureListener(new InputListener() {
                                    @Override
                                    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                                return true; // Return true to indicate we want to receive the touchUp event
                            }

                                    @Override
                                    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                                if (!applyButton.isPressed()) {
                                    return; // Button was released outside, ignore
                                }
                                try {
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
                                        // Apply for the job
                                        try {
                                            com.rndmodgames.futtoboru.data.jobs.JobApplication result =
                                                jobManager.applyForJob(owner, jobOpening);

                                            if (result != null) {
                                                // Show success message
                                                final ClubDetailScreenTable self = ClubDetailScreenTable.this;
                                                Gdx.app.postRunnable(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        self.showMessage(LanguageModLoader.getValue("club_application_submitted"),
                                                                      LanguageModLoader.format("club_application_submitted_text", finalClub.getName(), finalProfession.getName()));
                                                    }
                                                });

                                                // Post to main thread to ensure UI update happens
                                                Gdx.app.postRunnable(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        try {
                                                            updateDynamicComponents(finalClub);
                                                        } catch (Exception e) {
                                                            Log.error(Log.UI_CLUB, "ClubDetailScreenTable", "ERROR refreshing display in postRunnable!", e);
                                                            Log.error(Log.UI_CLUB, "[ClubDetailScreenTable] ERROR refreshing display:");
                                                            Log.error(Log.UI_CLUB, e);
                                                        }
                                                    }
                                                });
                                            } else {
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

                        details.add(applyButton).width(UiTheme.size("col.number"));
                    }
                }
            }
        }


        // F-18: the club's front page on top (a card); below it the facts side by side, the staff posts, the ground's
        // history and the G-10 History panel, each a card
        float gap = UiTheme.space("sm");
        VisTable page = new VisTable(true);
        page.top().left();
        details.setName(POSTS_NAME);
        VisTable front = Cards.card();
        front.add(ClubFrontPage.build(club, game, menuManager)).top().left().growX();
        // UXP-05: one obvious thing to do with another club (look at its squad; a man without a club: its posts)
        final VisTable pageRef = page;
        final com.badlogic.gdx.scenes.scene2d.Actor squad = front.findActor(ClubFrontPage.SQUAD_NAME);
        boolean hasSquad = squad != null && club.getPlayers() != null && !club.getPlayers().isEmpty();
        com.rndmodgames.futtoboru.data.League inLeague = com.rndmodgames.futtoboru.engine.season.Leagues.of(currentGame, club);
        VisTable actions = ClubActions.other(currentGame, club, inLeague, menuManager,
                hasSquad ? () -> scrollTo(pageRef, squad) : null, () -> scrollTo(pageRef, details));
        page.add(actions).top().left().growX().pad(gap).row();
        page.add(front).top().left().growX().pad(gap).row();
        // RES-01/UXP-05: the cards side by side in as many columns as the width holds (one column at 1280x720)
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(gap);
        flow.with(clubCard);
        if (stadiumCard != null) {
            flow.with(stadiumCard);
        }
        flow.with(details);
        // DEL-RIV: who answers the club's letters and how good his eye is (the player's own: a link to the Desk)
        flow.with(RivalDeskCard.build(game.getSession().getGame(), club, game.random(), menuManager));
        if (story != null) {
            flow.with(story);
        }
        VisTable historyPanel = ClubHistoryPanel.build(club, game.getSession(), menuManager);
        if (historyPanel != null) {
            VisTable historyCard = Cards.card();
            historyCard.add(historyPanel).left().growX();
            flow.with(historyCard);
        }
        // AN-02: the club's record book
        flow.with(ClubRecordsPanel.records(currentGame, club));
        page.add(flow).top().left().growX().pad(gap).row();
        com.kotcrab.vis.ui.widget.VisScrollPane scroll = UiScroll.vertical(page);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        this.scroll = scroll;
        this.add(scroll).grow();

    }

    /** UXP-05: the name of the staff-posts card (the primary action of a man without a club scrolls to it) */
    public static final String POSTS_NAME = "club-detail-posts";

    private com.kotcrab.vis.ui.widget.VisScrollPane scroll;

    /** brings {@code target} (a child of {@code page}) to the top of the page's scroll pane */
    private void scrollTo(VisTable page, com.badlogic.gdx.scenes.scene2d.Actor target) {
        if (scroll == null || target == null) {
            return;
        }
        page.validate();
        com.badlogic.gdx.math.Vector2 at = target.localToAscendantCoordinates(page, new com.badlogic.gdx.math.Vector2(0, target.getHeight()));
        scroll.setScrollY(page.getHeight() - at.y); // the target's top edge at the top of the view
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
        }
    }
}
