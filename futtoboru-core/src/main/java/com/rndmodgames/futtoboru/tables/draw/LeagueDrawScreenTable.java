package com.rndmodgames.futtoboru.tables.draw;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * League Draw Screen Table v1.0
 * 
 * Mandatory draw screen (Football Manager style):
 * - Blocks time advancement until draw is fully viewed
 * - Shows teams being drawn one by one (step-by-step reveal)
 * - "Next" button to reveal next fixture
 * - "Draw All" button to reveal all fixtures at once
 * - PT1-08: once all fixtures are revealed the draw is made and the top bar's one main button is Continue again
 * 
 * @author Geomancer86
 */
public class LeagueDrawScreenTable extends VisTable {

    /** UXP-29b: the card of the clubs in the bag (tests) */
    public static final String BAG_NAME = "draw-bag";
    public static final String DECIDES_NAME = "draw-decides";

    private Futtoboru game;
    private SaveGame currentGame;
    private MainMenuManager menuManager;
    private League selectedLeague;
    
    // Draw state
    private List<Match> allFixtures;  // All fixtures for the league
    private int currentRevealedIndex = 0;  // How many fixtures have been revealed
    private boolean allRevealed = false;  // True when all fixtures are shown
    
    // UI components
    private VisScrollPane contentScrollPane;
    private VisTable contentTable;
    private VisTable fixturesTable;
    /** PT-B02: the actions sit in a fixed bar above the list, visible at 1280x720 without scrolling */
    private final VisTable actionBar = new VisTable();
    private VisTextButton nextButton;
    private VisTextButton drawAllButton;
    
    private DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language
    
    public LeagueDrawScreenTable(Game parent) {
        super(true);
        
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        
        // Create scrollable content table
        contentTable = new VisTable(true);
        contentTable.top(); // V-01: the draw starts under the top bar, not mid-screen
        contentScrollPane = UiScroll.vertical(contentTable);
        contentScrollPane.setFadeScrollBars(false);
        contentScrollPane.setScrollingDisabled(true, false); // U-20 lane C: no sideways scroll, the list is narrow
        
        // Add scroll pane to main table
        this.add(actionBar).growX().left().padLeft(UiTheme.space("sm")).padTop(UiTheme.space("sm")).row();
        this.add(contentScrollPane).grow().fill();
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    public void setSelectedLeague(League league) {
        this.selectedLeague = league;
        collectFixtures();
        
        // Check if draw has already been completed (message no longer mandatory)
        // If so, show all fixtures immediately to prevent redrawing
        if (isDrawAlreadyCompleted()) {
            allRevealed = true;
            currentRevealedIndex = allFixtures != null ? allFixtures.size() : 0;
        } else {
            currentRevealedIndex = 0;
            allRevealed = false;
        }
        
        updateDynamicComponents();
    }
    
    /**
     * Check if the league draw message has already been completed
     * (i.e., marked as read and no longer mandatory)
     */
    private boolean isDrawAlreadyCompleted() {
        if (currentGame == null || currentGame.getAllMessages() == null) {
            return false;
        }
        
        for (com.rndmodgames.futtoboru.data.Message message : currentGame.getAllMessages()) {
            if (message != null) {
                String messageType = message.getMessageType();
                boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();
                boolean isRead = message.getIsRead() != null && message.getIsRead();
                
                if (messageType != null && 
                    (messageType.equals("LEAGUE_DRAW") || messageType.equals("FIXTURE_DRAW")) &&
                    !isMandatory && isRead && isForSelectedLeague(message)) {
                    // Draw has been completed
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * ARG-PLAYTEST: a draw letter belongs to this league when its action data names it (letters without a league id
     * keep the old any-draw meaning); another country's read draw (the Scottish League's in an Argentine career) must
     * not mark this league's draw as made
     */
    private boolean isForSelectedLeague(com.rndmodgames.futtoboru.data.Message message) {
        if (!(message.getActionData() instanceof Long) || selectedLeague == null || selectedLeague.getId() == null) {
            return true;
        }
        return selectedLeague.getId().equals(message.getActionData());
    }

    /**
     * Collect all fixtures for the league
     */
    private void collectFixtures() {
        allFixtures = new ArrayList<>();
        
        if (selectedLeague == null || selectedLeague.getLeagueClubs() == null) {
            return;
        }
        
        // Collect all league matches
        for (Club club : selectedLeague.getLeagueClubs()) {
            if (club != null && club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null && 
                        match.getMatchType() != null && 
                        match.getMatchType() == Match.LEAGUE_MATCH &&
                        !match.getIsPlayed()) {
                        
                        // Check if not already in list
                        boolean alreadyAdded = false;
                        for (Match existing : allFixtures) {
                            if (existing.getId() != null && existing.getId().equals(match.getId())) {
                                alreadyAdded = true;
                                break;
                            }
                        }
                        if (!alreadyAdded) {
                            allFixtures.add(match);
                        }
                    }
                }
            }
        }
        
        // Sort by date
        Collections.sort(allFixtures, (m1, m2) -> {
            if (m1.getMatchDateTime() == null && m2.getMatchDateTime() == null) return 0;
            if (m1.getMatchDateTime() == null) return 1;
            if (m2.getMatchDateTime() == null) return -1;
            return m1.getMatchDateTime().compareTo(m2.getMatchDateTime());
        });
    }
    
    /**
     * PT1-08: the bar's one main button ("Make the draw") pressed on this screen: every fixture at once.
     *
     * @return true when the screen showed the whole draw; false when there is nothing to reveal here
     */
    public boolean drawAll() {
        if (selectedLeague == null || allRevealed || allFixtures == null) {
            return false;
        }
        allRevealed = true;
        currentRevealedIndex = allFixtures.size();
        updateDynamicComponents();
        return true;
    }

    public void updateDynamicComponents() {
        actionBar.clear();
        contentTable.clear();
        contentTable.top().left();
        contentTable.defaults().left();
        float pad = UiTheme.space("sm");

        if (selectedLeague == null) {
            contentTable.add(new WrapLabel(LanguageModLoader.getValue("draw_no_league_selected"))).pad(UiTheme.space("lg")).row();
            return;
        }

        // Title, the hint, then the actions (U-20 lane C: above the list, so they never sit off screen)
        contentTable.add(CompetitionUi.title(selectedLeague.getName() != null ? LanguageModLoader.format("draw_league_title", selectedLeague.getName()) : LanguageModLoader.getValue("draw_fixture_draw")))
            .padLeft(pad).padTop(pad).row();
        contentTable.add(CompetitionUi.dim(LanguageModLoader.format("draw_league_revealing", selectedLeague.getName()))).padLeft(pad).padTop(UiTheme.space("xxs")).row();
        if (!allRevealed) {
            contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("draw_league_hint"))).padLeft(pad).row();
        }
        // UXP-29: the competition is a link
        com.kotcrab.vis.ui.widget.VisLabel competition = com.rndmodgames.futtoboru.tables.widgets.EntityLink.toLeague(
                menuManager, selectedLeague, selectedLeague.getName() != null ? selectedLeague.getName()
                        : LanguageModLoader.getValue("draw_fixture_draw"));
        competition.setName(DrawTie.COMPETITION_NAME);
        contentTable.add(competition).padLeft(pad).padTop(UiTheme.space("xxs")).row();

        // Buttons
        VisTable buttonTable = new VisTable();

        // Next button (only show if not all revealed)
        if (!allRevealed && currentRevealedIndex < allFixtures.size()) {
            nextButton = new VisTextButton(LanguageModLoader.getValue("draw_next"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(nextButton, "tip_ux_draw_next");
            nextButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    // Reveal next fixture (or next 5 for faster progression)
                    currentRevealedIndex = Math.min(currentRevealedIndex + 5, allFixtures.size());
                    if (currentRevealedIndex >= allFixtures.size()) {
                        allRevealed = true;
                    }
                    updateDynamicComponents();
                }
            });
            buttonTable.add(nextButton).padRight(UiTheme.space("xs"));
        }

        // Draw All button (only show if not all revealed): the primary action
        if (!allRevealed && currentRevealedIndex < allFixtures.size()) {
            drawAllButton = new VisTextButton(LanguageModLoader.getValue("draw_all"), CompetitionUi.PRIMARY);
            drawAllButton.setName(DrawTie.PRIMARY_NAME);
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(drawAllButton, "tip_ux_draw_all");
            drawAllButton.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    // Reveal all fixtures
                    allRevealed = true;
                    currentRevealedIndex = allFixtures.size();
                    updateDynamicComponents();
                }
            });
            buttonTable.add(drawAllButton).padRight(UiTheme.space("xs"));
        }

        // PT1-08: the whole draw shown = the draw is made: the bar's one main button turns back into Continue (no
        // second Continue here beside a Draw button)
        if (allRevealed) {
            markDrawMessageAsComplete();
        }
        actionBar.add(buttonTable).left().row();
        // UXP-29: what the primary does, and what comes after it
        actionBar.add(DrawTie.why(allRevealed ? "uxp29_draw_why_after" : "uxp29_draw_why_before")).left()
                .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xxs")).row();

        if (allFixtures == null || allFixtures.isEmpty()) {
            // UXP-29: no tie to show: say why and send the secretary to the league page
            contentTable.add(new com.rndmodgames.futtoboru.ui.EmptyState(LanguageModLoader.getValue("uxp29_draw_empty"),
                    LanguageModLoader.getValue("uxp29_draw_empty_why"), menuManager == null ? null
                            : LanguageModLoader.getValue("uxp29_draw_empty_go"),
                    () -> com.rndmodgames.futtoboru.tables.widgets.EntityLink.openLeague(menuManager, selectedLeague)))
                    .top().left().pad(pad).row();
            return;
        }
        // UXP-29: his own tie first, once it is out of the bag
        Club ownClub = currentGame.getCurrentClub();
        int shown = allRevealed ? allFixtures.size() : Math.min(currentRevealedIndex, allFixtures.size());
        com.rndmodgames.futtoboru.data.Match mine = DrawTie.ownTie(ownClub, allFixtures.subList(0, shown));
        VisTable tieCard = mine == null ? null : DrawTie.card(currentGame, menuManager, ownClub, mine);

        // The fixtures: a card per match day (home - away), the player's club in the accent, the cards in columns that
        // share the width (UXP-29b); his own tie leads the flow
        contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("draw_fixture_draw"))).growX()
            .pad(UiTheme.space("md"), pad, UiTheme.space("xs"), pad).row();
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"));
        flow.setName(DrawTie.FLOW_NAME);
        if (!allRevealed) { // UXP-29b: what the draw decides, before it is made
            flow.columnCap(780f);
            flow.with(decidesCard());
            flow.with(bagCard(currentGame.getCurrentClub()));
        }
        if (tieCard != null) {
            flow.with(tieCard);
        }
        Club own = currentGame.getCurrentClub();
        int revealedCount = allRevealed ? allFixtures.size() : currentRevealedIndex;
        String lastDate = null;
        VisTable dayCard = null;
        for (int i = 0; i < revealedCount && i < allFixtures.size(); i++) {
            Match match = allFixtures.get(i);
            Club homeClub = currentGame.getClubById(match.getHomeClubId());
            Club awayClub = currentGame.getClubById(match.getAwayClubId());
            if (homeClub == null || awayClub == null) {
                continue;
            }
            String dateStr = match.getMatchDateTime() != null ?
                dateFormatter.format(match.getMatchDateTime()) : LanguageModLoader.getValue("draw_tba");
            if (!dateStr.equals(lastDate)) {
                lastDate = dateStr;
                dayCard = DrawTie.tiesCard(dateStr);
                flow.with(dayCard);
            }
            DrawTie.tie(dayCard, null, own, homeClub, awayClub, "–");
        }
        fixturesTable = new VisTable();
        fixturesTable.top().left();
        fixturesTable.add(flow).growX().row();

        // Show how many are still to come
        if (!allRevealed && currentRevealedIndex < allFixtures.size()) {
            fixturesTable.add(CompetitionUi.dim(LanguageModLoader.format("draw_more_fixtures", allFixtures.size() - currentRevealedIndex)))
                .left().padTop(UiTheme.space("sm")).row();
        }
        contentTable.add(fixturesTable).growX().padLeft(pad).padRight(pad).row();
        contentTable.add().height(UiTheme.space("lg")).row();
    }
    
    /** UXP-29b: what the draw decides: the first match day, how many clubs are in the bag, and the way on */
    private VisTable decidesCard() {
        VisTable card = com.rndmodgames.futtoboru.tables.club.Cards.card();
        card.setName(DECIDES_NAME);
        card.add(com.rndmodgames.futtoboru.tables.club.Cards.heading(LanguageModLoader.getValue("uxp27b_draw_bag_title"),
                "heading")).left().row();
        Match firstDay = allFixtures.get(0);
        int count = 0;
        for (Club c : selectedLeague.getLeagueClubs()) {
            count += c != null && c.getName() != null ? 1 : 0;
        }
        for (String line : new String[] {
                LanguageModLoader.format("uxp27b_draw_bag_first", firstDay.getMatchDateTime() != null
                        ? GameFormat.mediumDate(firstDay.getMatchDateTime()) : LanguageModLoader.getValue("draw_tba")),
                LanguageModLoader.format("uxp27b_draw_bag_clubs", count) }) {
            card.add(new WrapLabel(line)).left().growX().minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }

    /** UXP-29b: the clubs in the bag as links with their standing (words + stars), and the first match day */
    private VisTable bagCard(Club own) {
        VisTable card = com.rndmodgames.futtoboru.tables.club.Cards.card();
        card.setName(BAG_NAME);
        card.add(com.rndmodgames.futtoboru.tables.club.Cards.heading(LanguageModLoader.getValue("uxp27b_draw_bag_clubs_title"),
                "heading")).colspan(4).left().row();
        List<Club> clubs = new ArrayList<>();
        for (Club c : selectedLeague.getLeagueClubs()) {
            if (c != null && c.getName() != null) {
                clubs.add(c);
            }
        }
        int i = 0;
        for (Club c : clubs) {
            card.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, c, c.getName())).left().top().growX()
                    .padRight(UiTheme.space("sm"));
            card.add(own != null && own.getId() != null && own.getId().equals(c.getId()) ? new VisTable()
                    : com.rndmodgames.futtoboru.tables.jobs.JobBoardScreenTable.standing(currentGame, own, c)).left().growX()
                    .padRight(UiTheme.space("md"));
            if (++i % 2 == 0) {
                card.row();
            }
        }
        return card;
    }

    /**
     * Mark the draw message as read and non-mandatory
     * This allows time advancement to continue
     */
    private void markDrawMessageAsComplete() {
        if (currentGame == null || currentGame.getAllMessages() == null) {
            return;
        }

        // Find the draw message and mark it as read and non-mandatory
        for (com.rndmodgames.futtoboru.data.Message message : currentGame.getAllMessages()) {
            if (message != null) {
                String messageType = message.getMessageType();
                boolean isMandatory = message.getIsMandatory() != null && message.getIsMandatory();

                if (messageType != null &&
                    (messageType.equals("LEAGUE_DRAW") || 
                     messageType.equals("FIXTURE_DRAW")) &&
                    isMandatory) {
                    
                    message.setIsRead(true);
                    message.setIsMandatory(false);  // No longer blocks time advancement

                    // Create post-draw message with league info
                    createPostDrawMessage(selectedLeague);
                    
                    // Update UI button state by triggering getNextGameAction check
                    if (game != null && game.getGameEngine() != null) {
                        // Force refresh of button state
                        game.getGameEngine().getNextGameAction();
                    }
                    
                    // Update top menu button immediately
                    if (menuManager != null) {
                        // Get the top menu and refresh button
                        com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable topMenu = 
                            menuManager.getTopMenu();
                        if (topMenu != null) {
                            topMenu.setMainContainerButton();
                        }
                    }
                    
                    break;
                }
            }
        }
    }
    
    /**
     * Create a post-draw message with league information and match count
     */
    private void createPostDrawMessage(League league) {
        if (league == null || game == null || game.getGameEngine() == null) {
            return;
        }
        
        com.rndmodgames.futtoboru.engine.messages.MessageManager messageManager = 
            game.getGameEngine().getMessageManager();
        
        if (messageManager == null) {
            return;
        }
        
        // Count total fixtures for this league
        int totalFixtures = 0;
        if (league.getLeagueClubs() != null) {
            for (com.rndmodgames.futtoboru.data.Club club : league.getLeagueClubs()) {
                if (club != null && club.getScheduledMatches() != null) {
                    for (com.rndmodgames.futtoboru.data.Match match : club.getScheduledMatches()) {
                        if (match != null && match.getMatchType() == com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH) {
                            totalFixtures++;
                        }
                    }
                }
            }
            // Each match appears twice (once for home, once for away club), so divide by 2
            totalFixtures = totalFixtures / 2;
        }
        
        com.rndmodgames.futtoboru.data.Message postDrawMessage = new com.rndmodgames.futtoboru.data.Message();
        postDrawMessage.setCategory(com.rndmodgames.futtoboru.data.MessageCategory.LEAGUE);
        postDrawMessage.setMessageType("LEAGUE_FIXTURES_RELEASED");
        postDrawMessage.setPriority(com.rndmodgames.futtoboru.data.MessagePriority.NORMAL);
        postDrawMessage.setTitle(LanguageModLoader.format("draw_msg_fixtures_released_title", league.getName()));
        postDrawMessage.setIsMandatory(false);
        
        StringBuilder content = new StringBuilder();
        content.append(LanguageModLoader.format("draw_msg_fixtures_released_text", league.getName(), totalFixtures,
                league.getLeagueClubs() != null ? String.valueOf(league.getLeagueClubs().size())
                        : LanguageModLoader.getValue("draw_msg_multiple")));
        
        postDrawMessage.setPlainTextMessage(content.toString());
        postDrawMessage.setRemitent(null);
        postDrawMessage.setIsRead(false);
        postDrawMessage.setIsDeleted(false);
        
        // Set message ID (MessageManager will assign one if null)
        // We'll let deliverMessage handle ID assignment
        
        // Deliver immediately
        messageManager.deliverMessage(postDrawMessage);
    }
}

