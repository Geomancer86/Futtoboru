package com.rndmodgames.futtoboru.tables.draw;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;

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
    /** UXP-29b: at most this many ties in a card (more cards, more columns) */
    private static final int CUP_TIES_PER_CARD = 8;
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
            return;
        }

        // Find all matches for this edition that haven't been played
        List<Match> editionMatches = new ArrayList<>();

        for (Club club : currentGame.getAllClubs()) {
            if (club != null && club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null &&
                        match.getCompetitionEditionId() != null &&
                        match.getCompetitionEditionId().equals(currentEdition.getId())) {

                        if (!match.getIsPlayed() && !editionMatches.contains(match)) {
                            editionMatches.add(match);
                        }
                    }
                }
            }
        }

        // BUG-07b: opening the screen only reads; the draw is made by the engine (AuthorityManager) or the button

        if (editionMatches.isEmpty()) {
            return;
        }
        
        // The round just drawn: the earliest round with an unplayed tie whose two clubs are known (round 1 at the
        // first draw; P2-14: a later round of a cup drawn round by round). Replays are not part of a draw.
        int maxRound = 0;
        for (Match m : editionMatches) {
            // FIX-CUPDRAW: a round of an open draw not drawn yet (its clubs only placed) is no draw to show
            if (m.getRound() != null && currentEdition.isOpenDraw() && m.getRound() > currentEdition.getDrawnRounds()) {
                continue;
            }
            if (m.getRound() != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !com.rndmodgames.futtoboru.engine.cup.CupBracketManager.isFollowUp(m)
                    && (maxRound == 0 || m.getRound() < maxRound)) {
                maxRound = m.getRound();
            }
        }

        // FIX-CUPDRAW: no drawn round with an unplayed tie: nothing to show (the screen says when the next draw is)
        if (maxRound == 0) {
            return;
        }

        // Collect the ties of that round (for the draw screen)
        for (Match m : editionMatches) {
            if (m.getRound() != null && m.getRound() == maxRound
                    && !com.rndmodgames.futtoboru.engine.cup.CupBracketManager.isFollowUp(m)) {
                roundFixtures.add(m);
            }
        }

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
            contentTable.add(new WrapLabel(LanguageModLoader.getValue("draw_no_cup_selected"))).pad(UiTheme.space("lg")).row();
            return;
        }

        // FIX-CUPDRAW: nothing drawn to show and no draw due today: one line saying when the next draw is (the panel
        // was blank, or offered to make a draw that is not due)
        if (drawOrder == null || drawOrder.isEmpty()) {
            java.time.LocalDate today = currentGame.getGameDate().toLocalDate();
            java.time.LocalDate next = com.rndmodgames.futtoboru.engine.AuthorityManager.nextDrawDay(currentGame,
                    currentCup, currentEdition, today);
            if (com.rndmodgames.futtoboru.engine.cup.CupDrawGuard.isDrawn(currentGame, currentEdition)
                    || (next != null && next.isAfter(today))) {
                String name = currentEdition.getName() != null ? currentEdition.getName() : currentCup.getName();
                contentTable.add(CompetitionUi.title(name)).padLeft(pad).padTop(pad).row();
                contentTable.add(new WrapLabel(nextDrawText(next))).growX().padLeft(pad).padTop(UiTheme.space("xs"))
                        .row();
                // UXP-29: the competition is a link
                VisLabel cupLink = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toCup(menuManager, currentCup,
                        currentCup.getName());
                cupLink.setName(DrawTie.COMPETITION_NAME);
                contentTable.add(cupLink).padLeft(pad).padTop(UiTheme.space("xs")).row();
                return;
            }
        }

        // Title, the hint, then the actions (U-20 lane C: above the list, so they never sit off screen)
        contentTable.add(CompetitionUi.title(LanguageModLoader.format("draw_cup_title", currentCup.getName(), roundName)))
            .padLeft(pad).padTop(pad).row();
        contentTable.add(CompetitionUi.dim(LanguageModLoader.format("draw_cup_revealing", roundName))).padLeft(pad).padTop(UiTheme.space("xxs")).row();
        if (!allRevealed) {
            contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("draw_cup_hint"))).padLeft(pad).row();
        }

        // UXP-29: the competition is a link
        VisLabel competition = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toCup(menuManager, currentCup,
                currentCup.getName());
        competition.setName(DrawTie.COMPETITION_NAME);
        contentTable.add(competition).padLeft(pad).padTop(UiTheme.space("xxs")).row();

        // Buttons
        VisTable buttonTable = new VisTable();

        // Show draw buttons if draw is not complete and we have teams to reveal
        if (!allRevealed && drawOrder != null && drawOrder.size() > 0 && currentRevealedIndex < drawOrder.size()) {
            nextButton = new VisTextButton(LanguageModLoader.getValue("draw_next"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(nextButton, "tip_ux_draw_next");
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
            drawAllButton.setName(DrawTie.PRIMARY_NAME);
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(drawAllButton, "tip_ux_draw_all");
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
        actionBar.add(buttonTable).left().row();
        // UXP-29: what the primary does, and what comes after it
        actionBar.add(DrawTie.why(allRevealed ? "uxp29_draw_why_after" : "uxp29_draw_why_before")).left()
                .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();

        // UXP-29: his own tie first, once it is out of the bag
        Club ownClub = currentGame.getCurrentClub();
        VisTable ownTieCard = null;
        int shown = allRevealed ? (drawOrder != null ? drawOrder.size() : 0) : currentRevealedIndex;
        if (drawOrder != null && ownClub != null && ownClub.getId() != null) {
            List<Match> out = new ArrayList<>();
            for (Match m : roundFixtures) {
                int h = drawOrder.indexOf(m.getHomeClubId());
                int a = drawOrder.indexOf(m.getAwayClubId());
                if (h >= 0 && a >= 0 && h < shown && a < shown) {
                    out.add(m);
                }
            }
            ownTieCard = DrawTie.card(currentGame, menuManager, ownClub, DrawTie.ownTie(ownClub, out));
        }

        // The ties: the teams come out of the hat in pairs (home, away); UXP-29b: cards of ties in columns that share the
        // width, each club with its standing as a word and stars, his own tie leading the flow
        contentTable.add(CompetitionUi.heading(roundName)).growX().pad(UiTheme.space("md"), pad, UiTheme.space("xs"), pad).row();
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"));
        flow.setName(DrawTie.FLOW_NAME);
        if (ownTieCard != null) {
            flow.with(ownTieCard);
        }
        Club own = currentGame.getCurrentClub();
        int revealedCount = allRevealed ? (drawOrder != null ? drawOrder.size() : 0) : currentRevealedIndex;
        if (drawOrder != null) {
            int ties = (Math.min(revealedCount, drawOrder.size()) + 1) / 2;
            int perCard = Math.max(1, Math.min(CUP_TIES_PER_CARD, (ties + 1) / 2));
            VisTable card = null;
            for (int i = 0, n = 0; i < revealedCount && i < drawOrder.size(); i += 2, n++) {
                if (n % perCard == 0) {
                    card = DrawTie.tiesCard(null);
                    flow.with(card);
                }
                Club home = currentGame.getClubById(drawOrder.get(i));
                Club away = i + 1 < revealedCount && i + 1 < drawOrder.size() ? currentGame.getClubById(drawOrder.get(i + 1)) : null;
                DrawTie.tie(card, currentGame, own, home, away, away == null ? "– ?" : "–");
            }
        }
        fixturesTable = new VisTable();
        fixturesTable.top().left();
        fixturesTable.add(flow).growX().row();
        if (drawOrder != null && !allRevealed && currentRevealedIndex < drawOrder.size()) {
            fixturesTable.add(CompetitionUi.dim(LanguageModLoader.format("draw_more_teams", drawOrder.size() - currentRevealedIndex)))
                .left().padTop(UiTheme.space("sm")).row();
        }
        contentTable.add(fixturesTable).growX().padLeft(pad).padRight(pad).row();
        contentTable.add().height(UiTheme.space("lg")).row();
    }
    
    /** FIX-CUPDRAW: "No draw to make yet: next draw on 7 January 1889" (no date: every round is drawn) */
    public static String nextDrawText(java.time.LocalDate next) {
        if (next == null) {
            return LanguageModLoader.getValue("draw_cup_none_left");
        }
        return LanguageModLoader.format("draw_cup_next_on", com.rndmodgames.futtoboru.engine.messages.MessageManager
                .formatDay(next.getDayOfMonth(), next.getMonthValue(), next.getYear()));
    }

    /** For tests: the text of the screen's labels */
    public String text() {
        StringBuilder out = new StringBuilder();
        for (com.badlogic.gdx.scenes.scene2d.Actor a : contentTable.getChildren()) {
            if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label) {
                out.append(((com.badlogic.gdx.scenes.scene2d.ui.Label) a).getText()).append('\n');
            }
        }
        return out.toString();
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


