package com.rndmodgames.futtoboru.tables.draw;

import com.rndmodgames.futtoboru.ui.UiScroll;

import com.rndmodgames.localization.LanguageModLoader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Cup Draw Screen Table v1.0
 * 
 * Mandatory draw screen for cup competitions:
 * - Reveals matchups for a specific round step-by-step
 * - Similar flow to League Draw Screen
 * 
 * @author Geomancer86
 */
public class CupDrawScreenTable extends VisTable {

    private Futtoboru game;
    private SaveGame currentGame;
    private MainMenuManager menuManager;
    private CompetitionEdition currentEdition;
    private Competition currentCup;
    
    // Draw state
    private List<Match> roundFixtures;
    private List<Long> drawOrder; // Teams in draw order (for one-by-one reveal)
    private int currentRevealedIndex = 0;
    private boolean allRevealed = false;
    private String roundName = LanguageModLoader.getValue("draw_round_first");
    
    // UI components
    private VisScrollPane contentScrollPane;
    private VisTable contentTable;
    private VisTable fixturesTable;
    /** PT-B02: the actions sit in a fixed bar above the list, visible at 1280x720 without scrolling */
    private final VisTable actionBar = new VisTable();
    private VisTextButton nextButton;
    private VisTextButton drawAllButton;
    
    public CupDrawScreenTable(Game parent) {
        super(true);
        
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        
        // Create scrollable content table
        contentTable = new VisTable(true);
        contentTable.top(); // V-01: the draw starts under the top bar, not mid-screen
        contentScrollPane = UiScroll.vertical(contentTable);
        contentScrollPane.setFadeScrollBars(false);
        contentScrollPane.setScrollingDisabled(true, false); // U-20 lane C: no sideways scroll, the list is narrow
        
        this.add(actionBar).growX().left().padLeft(UiTheme.space("sm")).padTop(UiTheme.space("sm")).row();
        this.add(contentScrollPane).grow().fill();
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    /**
     * Set the edition to show draw for
     */
    public void setCompetitionEdition(CompetitionEdition edition) {
        this.currentEdition = edition;
        
        findCupForEdition();
        collectRoundFixtures();
        
        // Check if draw has already been completed (message no longer mandatory)
        // If so, show all fixtures immediately to prevent redrawing
        if (isDrawAlreadyCompleted()) {
            allRevealed = true;
            currentRevealedIndex = roundFixtures != null ? roundFixtures.size() : 0;
        } else {
            currentRevealedIndex = 0;
            allRevealed = false;
        }
        
        updateDynamicComponents();
    }
    
    /**
     * Check if the cup draw message has already been completed
     * (i.e., marked as read and no longer mandatory)
     */
    private boolean isDrawAlreadyCompleted() {
        if (currentGame == null || currentGame.getAllMessages() == null) {
            return false;
        }
        
        for (Message message : currentGame.getAllMessages()) {
            if (message != null) {
                String messageType = message.getMessageType();
                boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                boolean isRead = message.getIsRead() != null && message.getIsRead();
                
                if (messageType != null && 
                    "CUP_DRAW".equals(messageType) &&
                    !isMandatory && isRead) {
                    // Draw has been completed
                    return true;
                }
            }
        }
        
        return false;
    }
    
    private void findCupForEdition() {
        if (currentEdition == null) return;
        
        List<Competition> cups = currentGame.getAllCups();
        for (Competition cup : cups) {
            if (cup != null && cup.getEditions() != null) {
                if (cup.getEditions().contains(currentEdition)) {
                    currentCup = cup;
                    return;
                }
            }
        }
    }
    
    private void collectRoundFixtures() {
        roundFixtures = new ArrayList<>();
        drawOrder = new ArrayList<>();
        if (currentEdition == null) {
            Log.info(Log.UI_DRAW, "CupDrawScreenTable: currentEdition is null!");
            return;
        }
        
        Log.info(Log.UI_DRAW, "CupDrawScreenTable: Collecting fixtures for edition: " + currentEdition.getName() + " (ID: " + currentEdition.getId() + ")");
        
        // Find all matches for this edition that haven't been played
        List<Match> editionMatches = new ArrayList<>();
        int totalClubsChecked = 0;
        int matchesFoundForEdition = 0;
        
        for (Club club : currentGame.getAllClubs()) {
            totalClubsChecked++;
            if (club != null && club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null && 
                        match.getCompetitionEditionId() != null && 
                        match.getCompetitionEditionId().equals(currentEdition.getId())) {
                        
                        matchesFoundForEdition++;
                        if (!match.getIsPlayed() && !editionMatches.contains(match)) {
                            editionMatches.add(match);
                        }
                    }
                }
            }
        }
        
        Log.info(Log.UI_DRAW, "CupDrawScreenTable: Checked " + totalClubsChecked + " clubs, found " + matchesFoundForEdition + " total matches for edition, " + editionMatches.size() + " are unplayed.");
        
        // BUG-07b: opening the screen only reads; the draw is made by the engine (AuthorityManager) or the button

        if (editionMatches.isEmpty()) {
            Log.info(Log.UI_DRAW, "CupDrawScreenTable: Still no matches after generation attempt!");
            return;
        }
        
        // The round just drawn: the earliest round with an unplayed tie whose two clubs are known (round 1 at the
        // first draw; P2-14: a later round of a cup drawn round by round). Replays are not part of a draw.
        int maxRound = 0;
        for (Match m : editionMatches) {
            if (m.getRound() != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && (m.getBracketPath() == null || !m.getBracketPath().endsWith("R"))
                    && (maxRound == 0 || m.getRound() < maxRound)) {
                maxRound = m.getRound();
            }
        }

        // If no round found, default to round 1 (first round)
        if (maxRound == 0) {
            maxRound = 1;
            Log.info(Log.UI_DRAW, "CupDrawScreenTable: No round found in matches, defaulting to round 1");
        }

        Log.info(Log.UI_DRAW, "CupDrawScreenTable: Round drawn: " + maxRound);

        // Collect the ties of that round (for the draw screen)
        for (Match m : editionMatches) {
            if (m.getRound() != null && m.getRound() == maxRound
                    && (m.getBracketPath() == null || !m.getBracketPath().endsWith("R"))) {
                roundFixtures.add(m);
            }
        }
        
        Log.info(Log.UI_DRAW, "CupDrawScreenTable: Collected " + roundFixtures.size() + " matches for round " + maxRound);
        
        // Build draw order: teams in the order they were drawn (team1, team2, team3, team4...)
        // This allows revealing teams one by one like Football Manager
        // Extract teams from matches in order: home1, away1, home2, away2, etc.
        // This creates pairs: team1 vs team2, team3 vs team4, etc.
        drawOrder = new ArrayList<>();
        for (Match match : roundFixtures) {
            if (match.getHomeClubId() != null) {
                drawOrder.add(match.getHomeClubId());
            }
            if (match.getAwayClubId() != null) {
                drawOrder.add(match.getAwayClubId());
            }
        }
        
        Log.info(Log.UI_DRAW, "CupDrawScreenTable: Built drawOrder with " + drawOrder.size() + " teams");
        
        // Sort matches for deterministic display (e.g. by home club name)
        Collections.sort(roundFixtures, (m1, m2) -> {
            Club c1 = currentGame.getClubById(m1.getHomeClubId());
            Club c2 = currentGame.getClubById(m2.getHomeClubId());
            if (c1 == null || c2 == null) return 0;
            return c1.getName().compareTo(c2.getName());
        });
        
        // Determine round name
        roundName = getRoundName(maxRound, roundFixtures.size() * 2);
    }
    
    private String getRoundName(int roundNumber, int participants) {
        // CUP-02: an edition with qualifying rounds names them and counts the proper rounds after them
        int qualifying = currentEdition != null ? currentEdition.getQualifyingRounds() : 0;
        if (roundNumber <= qualifying) {
            return LanguageModLoader.format("msg_round_qualifying", roundNumber);
        }
        roundNumber -= qualifying;
        if (participants == 2) return LanguageModLoader.getValue("draw_round_final");
        if (participants == 4) return LanguageModLoader.getValue("draw_round_semi_final");
        if (participants == 8) return LanguageModLoader.getValue("draw_round_quarter_final");
        
        String[] ordinals = {"", LanguageModLoader.getValue("draw_round_first"),
                LanguageModLoader.getValue("draw_round_second"), LanguageModLoader.getValue("draw_round_third"),
                LanguageModLoader.getValue("draw_round_fourth"), LanguageModLoader.getValue("draw_round_fifth"),
                LanguageModLoader.getValue("draw_round_sixth")};
        if (roundNumber > 0 && roundNumber < ordinals.length) {
            return ordinals[roundNumber];
        }
        return LanguageModLoader.format("draw_round_n", roundNumber);
    }
    
    /** Generate the cup draw if matches don't exist yet; PT-B02: engine-side, a drawn edition is never drawn again */
    private void generateCupDraw() {
        if (currentCup == null || currentEdition == null) {
            return;
        }
        com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.draw(currentGame, currentCup, currentEdition,
            currentGame.getGameDate().plusWeeks(2), 2,
            Futtoboru.randomOf(game).fork("cup-draw:" + currentCup.getId() + ":" + currentEdition.getId()));
    }

    /**
     * PT1-08: the bar's one main button ("Make the draw") pressed on this screen: the draw is made when still due
     * (once, {@link com.rndmodgames.futtoboru.engine.cup.CupDrawGuard}) and every tie comes out of the hat at once.
     *
     * @return true when the screen showed the whole draw; false when there is nothing to draw here
     */
    public boolean drawAll() {
        if (currentCup == null || currentEdition == null || allRevealed) {
            return false;
        }
        if (drawOrder == null || drawOrder.isEmpty()) {
            if (!com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.isDrawn(currentGame, currentEdition)) {
                generateCupDraw();
            }
            collectRoundFixtures();
            if (!com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.isDrawn(currentGame, currentEdition)) {
                return false; // never skipped: no ties, no Continue
            }
        }
        allRevealed = true;
        currentRevealedIndex = drawOrder != null ? drawOrder.size() : 0;
        updateDynamicComponents();
        return true;
    }

    public void updateDynamicComponents() {
        actionBar.clear();
        contentTable.clear();
        contentTable.top().left();
        contentTable.defaults().left();
        float pad = UiTheme.space("sm");

        if (currentCup == null || currentEdition == null) {
            contentTable.add(new VisLabel(LanguageModLoader.getValue("draw_no_cup_selected"))).pad(UiTheme.space("lg")).row();
            return;
        }

        // Title, the hint, then the actions (U-20 lane C: above the list, so they never sit off screen)
        contentTable.add(CompetitionUi.title(LanguageModLoader.format("draw_cup_title", currentCup.getName(), roundName)))
            .padLeft(pad).padTop(pad).row();
        contentTable.add(CompetitionUi.dim(LanguageModLoader.format("draw_cup_revealing", roundName))).padLeft(pad).padTop(UiTheme.space("xxs")).row();
        if (!allRevealed) {
            contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("draw_cup_hint"))).padLeft(pad).row();
        }

        // Buttons
        VisTable buttonTable = new VisTable();

        // Debug: Log button state
        Log.info(Log.UI_DRAW, "CupDrawScreenTable: Button state - allRevealed: " + allRevealed +
            ", drawOrder: " + (drawOrder != null ? drawOrder.size() + " teams" : "null") +
            ", currentRevealedIndex: " + currentRevealedIndex);

        // Show draw buttons if draw is not complete and we have teams to reveal
        if (!allRevealed && drawOrder != null && drawOrder.size() > 0 && currentRevealedIndex < drawOrder.size()) {
            nextButton = new VisTextButton(LanguageModLoader.getValue("draw_next"));
            nextButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    currentRevealedIndex++;
                    if (currentRevealedIndex >= drawOrder.size()) {
                        allRevealed = true;
                    }
                    updateDynamicComponents();
                }
            });
            buttonTable.add(nextButton).padRight(UiTheme.space("xs"));

            drawAllButton = new VisTextButton(LanguageModLoader.getValue("draw_all"), CompetitionUi.PRIMARY);
            drawAllButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    allRevealed = true;
                    currentRevealedIndex = drawOrder != null ? drawOrder.size() : 0;
                    updateDynamicComponents();
                }
            });
            buttonTable.add(drawAllButton).padRight(UiTheme.space("xs"));
        } else if (drawOrder == null || drawOrder.isEmpty()) {
            // If no draw order, show a message and allow manual generation
            contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("draw_generating"))).padLeft(pad).padTop(pad).row();
            // PT-B02: once drawn the button stays, disabled, as "Drawn" (also after leaving the screen or a load)
            boolean drawn = com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.isDrawn(currentGame, currentEdition);
            VisTextButton generateButton = new VisTextButton(drawn ? LanguageModLoader.getValue("draw_done") : LanguageModLoader.getValue("draw_generate"), CompetitionUi.PRIMARY);
            generateButton.setDisabled(drawn);
            generateButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.isDrawn(currentGame, currentEdition)) {
                        return;
                    }
                    generateCupDraw();
                    collectRoundFixtures(); // Re-collect after generation
                    updateDynamicComponents();
                }
            });
            buttonTable.add(generateButton).padRight(UiTheme.space("xs"));
        }

        // PT1-08: the whole draw shown = the draw is made: the bar's one main button turns back into Continue (no
        // second Continue here beside a Draw button)
        if (allRevealed || (drawOrder != null && drawOrder.size() > 0 && currentRevealedIndex >= drawOrder.size())) {
            markDrawMessageAsComplete();
        }
        actionBar.add(buttonTable).left();

        // The ties: the teams come out of the hat in pairs (home, away), shown as a two-column fixture list
        contentTable.add(CompetitionUi.heading(roundName)).growX().pad(UiTheme.space("md"), pad, UiTheme.space("xs"), pad).row();
        fixturesTable = new VisTable();
        fixturesTable.top().left();
        Club own = currentGame.getCurrentClub();
        int revealedCount = allRevealed ? (drawOrder != null ? drawOrder.size() : 0) : currentRevealedIndex;
        if (drawOrder != null) {
            for (int i = 0; i < revealedCount && i < drawOrder.size(); i += 2) {
                Club home = currentGame.getClubById(drawOrder.get(i));
                Club away = i + 1 < revealedCount && i + 1 < drawOrder.size() ? currentGame.getClubById(drawOrder.get(i + 1)) : null;
                CompetitionUi.fixture(fixturesTable, home, away, away == null ? "– ?" : "–", own);
            }
            if (!allRevealed && currentRevealedIndex < drawOrder.size()) {
                fixturesTable.add(CompetitionUi.dim(LanguageModLoader.format("draw_more_teams", drawOrder.size() - currentRevealedIndex)))
                    .colspan(3).left().padTop(UiTheme.space("sm")).row();
            }
        }
        contentTable.add(fixturesTable).padLeft(pad).row();
        contentTable.add().height(UiTheme.space("lg")).row();
    }
    
    private void markDrawMessageAsComplete() {
        if (currentGame == null || currentGame.getAllMessages() == null) return;
        
        for (Message message : currentGame.getAllMessages()) {
            if (message != null && 
                message.getIsMandatory() != null && message.getIsMandatory() &&
                "CUP_DRAW".equals(message.getMessageType())) {
                
                message.setIsRead(true);
                message.setIsMandatory(false);
                
                // Refresh top menu button
                if (menuManager != null && menuManager.getTopMenu() != null) {
                    menuManager.getTopMenu().setMainContainerButton();
                }
                break;
            }
        }
    }
}


