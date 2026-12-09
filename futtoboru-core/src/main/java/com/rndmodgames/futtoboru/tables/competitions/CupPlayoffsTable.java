package com.rndmodgames.futtoboru.tables.competitions;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Cup Playoffs Table v1.0
 * 
 * Graphical representation of the tournament bracket:
 * - Shows rounds as columns
 * - Shows matches as connected boxes
 * - Displays results and progression
 * 
 * @author Geomancer86
 */
public class CupPlayoffsTable extends VisTable {

    /** POL-11: the actor name of a tie's aggregate line in its bracket card (tests) */
    public static final String TIE_LINE_NAME = "bracketTieLine";

    private Futtoboru game;
    private SaveGame currentGame;
    private MainMenuManager menuManager;
    private Competition currentCup;
    private CompetitionEdition currentEdition;
    
    private VisScrollPane scrollPane;
    private VisTable bracketContainer;
    
    public CupPlayoffsTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
        this.currentGame = game.getSession().getGame();
        
        bracketContainer = new VisTable(true);
        scrollPane = new VisScrollPane(bracketContainer);
        scrollPane.setFadeScrollBars(false);
        
        this.add(scrollPane).grow().fill();
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    public void setCompetitionEdition(CompetitionEdition edition) {
        this.currentEdition = edition;
        findCupForEdition();
        updateDynamicComponents();
    }
    
    private void findCupForEdition() {
        if (currentEdition == null) return;
        for (Competition cup : currentGame.getAllCups()) {
            if (cup != null && cup.getEditions() != null && cup.getEditions().contains(currentEdition)) {
                currentCup = cup;
                return;
            }
        }
    }
    
    public void updateDynamicComponents() {
        // Refresh currentGame reference
        if (game != null) {
            this.currentGame = game.getSession().getGame();
        }
        
        bracketContainer.clear();
        bracketContainer.top().left();
        float pad = UiTheme.space("sm");

        if (currentEdition == null || currentCup == null) {
            bracketContainer.add(CompetitionUi.dim(LanguageModLoader.getValue("cup_no_edition"))).left().pad(pad);
            return;
        }

        // Header (U-20 lane C: title left, a hairline under it like the other competition screens)
        bracketContainer.add(CompetitionUi.title(LanguageModLoader.format("cup_bracket_title", currentCup.getName(), currentEdition.getName())))
            .left().padLeft(pad).padTop(pad).row();
        bracketContainer.add(CompetitionUi.hairline()).growX().height(CompetitionUi.HAIRLINE).pad(UiTheme.space("xs"), pad, 0, pad).row();

        // Collect matches by round
        Map<Integer, List<Match>> matchesByRound = new HashMap<>();
        int maxRound = 0;

        List<Match> allMatches = getEditionMatches();

        for (Match m : allMatches) {
            if (m.getRound() == null) continue;
            int r = m.getRound();
            matchesByRound.computeIfAbsent(r, k -> new ArrayList<>()).add(m);
            if (r > maxRound) maxRound = r;
        }

        if (maxRound == 0) {
            bracketContainer.add(CompetitionUi.dim(LanguageModLoader.getValue("cup_not_drawn"))).left().pad(pad).row();
            return;
        }

        // Sort matches within each round by bracket position
        for (List<Match> roundMatches : matchesByRound.values()) {
            roundMatches.sort((m1, m2) -> {
                Integer pos1 = m1.getBracketPosition();
                Integer pos2 = m2.getBracketPosition();
                if (pos1 == null && pos2 == null) return 0;
                if (pos1 == null) return 1;
                if (pos2 == null) return -1;
                return pos1.compareTo(pos2);
            });
        }

        TieRows ties = new TieRows(currentGame, allMatches, Futtoboru.randomOf(game)); // POL-11

        // Draw rounds as columns
        VisTable columnsTable = new VisTable();
        columnsTable.top().left();

        for (int r = 1; r <= maxRound; r++) {
            List<Match> roundMatches = matchesByRound.get(r);
            if (roundMatches == null || roundMatches.isEmpty()) continue;

            VisTable roundColumn = new VisTable();
            roundColumn.top();

            // Round Title
            VisLabel roundTitle = new WrapLabel(LanguageModLoader.format("cup_round_n", r));
            roundTitle.setColor(UiTheme.color("text.heading"));
            roundColumn.add(roundTitle).left().padBottom(UiTheme.space("xs")).row();

            // Matches in this round
            for (Match match : roundMatches) {
                roundColumn.add(createMatchBox(match, ties)).width(UiTheme.size("col.club")).padBottom(UiTheme.space("xs")).row();
            }

            columnsTable.add(roundColumn).top().padRight(UiTheme.space("lg"));
        }

        bracketContainer.add(columnsTable).left().top().pad(UiTheme.space("md"), pad, pad, pad).row();

    }

    /** a tie as a thin rimmed card: one line per club with its score, the winner in the winner colour */
    private VisTable createMatchBox(Match match, TieRows ties) {
        VisTable box = new VisTable();
        box.setBackground(CompetitionUi.card());
        box.pad(UiTheme.space("xs"));

        Club home = match.getHomeClubId() != null ? currentGame.getClubById(match.getHomeClubId()) : null;
        Club away = match.getAwayClubId() != null ? currentGame.getClubById(match.getAwayClubId()) : null;

        String homeName;
        String awayName;

        // Determine team names or "Winner of X" labels
        if (home != null) {
            homeName = home.getName();
        } else if (match.getParentMatch1Id() != null) {
            homeName = getWinnerLabel(match, match.getParentMatch1Id());
        } else {
            homeName = LanguageModLoader.getValue("competitions_tbd");
        }

        if (away != null) {
            awayName = away.getName();
        } else if (match.getParentMatch2Id() != null) {
            awayName = getWinnerLabel(match, match.getParentMatch2Id());
        } else {
            awayName = LanguageModLoader.getValue("competitions_tbd");
        }

        boolean played = match.getIsPlayed() != null && match.getIsPlayed()
            && match.getHomeGoals() != null && match.getAwayGoals() != null;
        Long winner = played ? ties.winner(match) : null; // POL-11: a two-legged tie marks its winner on the aggregate
        addSide(box, homeName, home, played ? String.valueOf(match.getHomeGoals()) : "", winner);
        box.add(CompetitionUi.hairline()).colspan(2).growX().height(CompetitionUi.HAIRLINE).padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("xxs")).row();
        addSide(box, awayName, away, played ? String.valueOf(match.getAwayGoals()) : "", winner);
        String tieLine = ties.line(match); // POL-11: the aggregate and how a level tie was settled
        if (tieLine != null) {
            VisLabel tieLabel = CompetitionUi.dim(tieLine);
            tieLabel.setName(TIE_LINE_NAME);
            tieLabel.setWrap(true);
            box.add(tieLabel).colspan(2).growX().padTop(UiTheme.space("xxs")).row();
        }

        return box;
    }

    /** one club line of a bracket card: the name (muted while unknown), the score at the right */
    private void addSide(VisTable box, String name, Club club, String score, Long winner) {
        VisLabel nameLabel = new WrapLabel(name);
        nameLabel.setEllipsis(true);
        VisLabel scoreLabel = new WrapLabel(score, com.badlogic.gdx.utils.Align.right);
        Club own = currentGame.getCurrentClub();
        if (club == null) {
            nameLabel.setColor(UiTheme.color("text.muted"));
        } else if (winner != null && winner.equals(club.getId())) {
            nameLabel.setColor(UiTheme.color("state.winner"));
            scoreLabel.setColor(UiTheme.color("state.winner"));
        } else if (own != null && own == club) {
            nameLabel.setColor(UiTheme.color("accent"));
        }
        box.add(nameLabel).width(UiTheme.size("col.club") - UiTheme.size("col.short") - UiTheme.space("xs") * 2).left();
        box.add(scoreLabel).width(UiTheme.size("col.short")).right().row();
    }
    
    /**
     * Get label for winner of a parent match (e.g., "Winner of R1M1")
     */
    private String getWinnerLabel(Match currentMatch, Long parentMatchId) {
        if (parentMatchId == null) {
            return LanguageModLoader.getValue("competitions_tbd");
        }
        
        // Find the parent match to get its bracket path
        Match parentMatch = findMatchById(parentMatchId);
        if (parentMatch != null && parentMatch.getBracketPath() != null) {
            return LanguageModLoader.format("cup_winner_of", parentMatch.getBracketPath());
        }

        return LanguageModLoader.format("cup_winner_of_match", parentMatchId);
    }
    
    /**
     * Find a match by ID from all edition matches
     */
    private Match findMatchById(Long matchId) {
        if (matchId == null) return null;
        
        List<Match> allMatches = getEditionMatches();
        for (Match match : allMatches) {
            if (match != null && match.getId() != null && match.getId().equals(matchId)) {
                return match;
            }
        }
        
        return null;
    }
    
    private List<Match> getEditionMatches() {
        List<Match> matches = new ArrayList<>();
        if (currentEdition == null) {
            return matches;
        }

        if (currentGame == null) {
            return matches;
        }

        if (currentGame.getAllClubs() == null) {
            return matches;
        }

        // Use Set to track added match IDs (more reliable than contains())
        java.util.Set<Long> matchIdsAdded = new java.util.HashSet<>();

        // CRITICAL: Search BOTH scheduled AND played matches
        // Matches are moved from scheduledMatches to playedMatches after simulation
        for (Club club : currentGame.getAllClubs()) {
            if (club == null) continue;

            // Search scheduled matches
            if (club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null && match.getCompetitionEditionId() != null) {
                        if (match.getCompetitionEditionId().equals(currentEdition.getId()) &&
                            match.getId() != null && !matchIdsAdded.contains(match.getId())) {
                            matches.add(match);
                            matchIdsAdded.add(match.getId());
                        }
                    }
                }
            }

            // Search played matches (where completed matches are stored)
            if (club.getPlayedMatches() != null) {
                for (Match match : club.getPlayedMatches()) {
                    if (match != null && match.getCompetitionEditionId() != null) {
                        if (match.getCompetitionEditionId().equals(currentEdition.getId()) &&
                            match.getId() != null && !matchIdsAdded.contains(match.getId())) {
                            matches.add(match);
                            matchIdsAdded.add(match.getId());
                        }
                    }
                }
            }
        }

        return matches;
    }
}

