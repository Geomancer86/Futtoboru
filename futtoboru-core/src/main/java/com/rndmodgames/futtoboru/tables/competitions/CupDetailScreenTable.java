package com.rndmodgames.futtoboru.tables.competitions;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.time.format.DateTimeFormatter;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.utils.Align;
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
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Cup Detail Screen Table v1.0
 * 
 * Displays detailed information about a cup competition:
 * - Cup name, country, number of participants
 * - Current round information
 * - Fixtures and Results
 * - Playoff Bracket (Graphical)
 * 
 * @author Geomancer86
 */
public class CupDetailScreenTable extends VisTable {

    private Futtoboru game;
    private SaveGame currentGame;
    private MainMenuManager menuManager;
    private Competition selectedCup;
    private CompetitionEdition currentEdition;
    
    private VisScrollPane contentScrollPane;
    private VisTable contentTable;
    
    private DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language
    
    public CupDetailScreenTable(Game parent) {
        super(true);
        
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        
        // Create scrollable content table
        contentTable = new VisTable(true);
        contentScrollPane = UiScroll.vertical(contentTable);
        contentScrollPane.setFadeScrollBars(false);
        
        // Add scroll pane to main table
        this.add(contentScrollPane).grow().fill();
    }
    
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    public void setSelectedCup(Competition cup) {
        this.selectedCup = cup;
        findCurrentEdition();
        updateDynamicComponents();
    }
    
    private void findCurrentEdition() {
        if (selectedCup == null || selectedCup.getEditions() == null || selectedCup.getEditions().isEmpty()) {
            currentEdition = null;
            return;
        }
        
        java.time.LocalDateTime currentDate = currentGame.getGameDate();
        for (CompetitionEdition edition : selectedCup.getEditions()) {
            if (edition.getStartDate() != null && edition.getEndDate() != null) {
                if (!currentDate.isBefore(edition.getStartDate()) && !currentDate.isAfter(edition.getEndDate())) {
                    currentEdition = edition;
                    return;
                }
            }
        }
        
        // Fallback: use last edition
        currentEdition = selectedCup.getEditions().get(selectedCup.getEditions().size() - 1);
    }
    
    /**
     * SCO-CUP: the "why" line of a club that is not in the cup's edition: the Scottish Cup is for Scottish FA members
     * only; else no eleven or ground; else cut from a full entry. Null when the club is in (or there is no edition).
     */
    public static String whyNotEntered(Competition cup, CompetitionEdition edition, Club club) {
        if (cup == null || club == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.cup.CupEntry.Reason reason =
                com.rndmodgames.futtoboru.engine.cup.CupEntry.reasonFor(cup, edition, club);
        if (reason == com.rndmodgames.futtoboru.engine.cup.CupEntry.Reason.NOT_MEMBER) {
            com.rndmodgames.futtoboru.data.Country country = cup.getCountryId() != null
                    ? com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryById(cup.getCountryId())
                    : null;
            return LanguageModLoader.format("cup_why_not_member", club.getName(), cup.getName(),
                    country != null ? country.getCommonName() : "");
        }
        if (edition == null) {
            return null;
        }
        switch (reason) {
        case NO_SIDE:
            return LanguageModLoader.format("cup_why_no_side", club.getName());
        case CUT:
            return LanguageModLoader.format("cup_why_cut", club.getName());
        default:
            return null;
        }
    }

    public void updateDynamicComponents() {
        if (game != null) {
            this.currentGame = game.getSession().getGame();
        }
        
        contentTable.clear();
        contentTable.top().left();
        contentTable.defaults().left().growX();

        if (selectedCup == null) {
            contentTable.add(new WrapLabel(LanguageModLoader.getValue("cup_none_selected"))).pad(UiTheme.space("lg")).row();
            return;
        }
        float gap = UiTheme.space("md");
        float pad = UiTheme.space("sm");
        float tight = UiTheme.space("xxs");

        // U-20 lane C: title, an info line, the bracket button, then the schedule round by round
        contentTable.add(CompetitionUi.title(selectedCup.getName() != null ? selectedCup.getName() : LanguageModLoader.getValue("competitions_unnamed_cup")))
            .padLeft(pad).padTop(pad).row();
        if (currentEdition != null) {
            Integer participants = currentEdition.getParticipantClubs();
            String participantsText = participants != null ? String.valueOf(participants) : "0";
            contentTable.add(CompetitionUi.dim(LanguageModLoader.format("cup_season", currentEdition.getName()) + "   ·   "
                + LanguageModLoader.format("cup_participants", participantsText))).padLeft(pad).padTop(tight).row();
            if (currentEdition.getQualifyingRounds() > 0 || !currentEdition.getExemptClubsIds().isEmpty()) {
                // CUP-02: how this season's entry was made (exempt by last season's run, qualifying for the rest)
                contentTable.add(CompetitionUi.dim(GameFormat.plural("cup_entry_line",
                    currentEdition.getQualifyingRounds(), currentEdition.getExemptClubsIds().size(),
                    currentEdition.getQualifyingRounds())))
                    .padLeft(pad).padTop(tight).row();
            }
        }
        // SCO-CUP: why the player's club is not in this cup (not a member of its association, no side, cut)
        String why = whyNotEntered(selectedCup, currentEdition, currentGame != null ? currentGame.getCurrentClub() : null);
        if (why != null) {
            VisLabel whyLine = CompetitionUi.dim(why);
            whyLine.setName("cupWhyLine");
            contentTable.add(whyLine).padLeft(pad).padTop(tight).row();
        }

        // View Bracket Button
        VisTextButton bracketButton = new VisTextButton(LanguageModLoader.getValue("cup_view_bracket"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(bracketButton, "tip_ux_cup_bracket");
        bracketButton.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.CUP_PLAYOFFS);
                }
            }
        });
        contentTable.add(bracketButton).padLeft(pad).padTop(UiTheme.space("sm")).fill(false, false).row();

        // C2-12: a groups stage's sections, each a little table, before the knock-out schedule
        if (currentEdition != null && !currentEdition.getSections().isEmpty()) {
            contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("cup_sections"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            Club own = currentGame != null ? currentGame.getCurrentClub() : null;
            contentTable.add(sectionsTable(currentEdition.getSections(),
                id -> {
                    Club c = currentGame != null ? currentGame.getClubById(id) : null;
                    return c != null ? c.getName() : LanguageModLoader.getValue("unknown");
                }, own != null ? own.getId() : null)).padLeft(pad).padRight(pad).row();
        }

        // Fixtures and Results - Show ALL rounds (complete schedule)
        contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("cup_schedule"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
        List<Match> matches = getEditionMatches();
        if (!matches.isEmpty()) {
            TieRows ties = new TieRows(currentGame, matches, Futtoboru.randomOf(game)); // POL-11
            // Group matches by round
            java.util.Map<Integer, List<Match>> matchesByRound = new java.util.HashMap<>();
            int maxRound = 0;
            for (Match m : matches) {
                if (m.getRound() == null) continue;
                int r = m.getRound();
                matchesByRound.computeIfAbsent(r, k -> new java.util.ArrayList<>()).add(m);
                if (r > maxRound) maxRound = r;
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

            // Display rounds in order
            for (int round = 1; round <= maxRound; round++) {
                List<Match> roundMatches = matchesByRound.get(round);
                if (roundMatches == null || roundMatches.isEmpty()) continue;

                // Round header
                String roundName = getRoundName(round, roundMatches.size() * 2);
                VisLabel roundLabel = new WrapLabel(LanguageModLoader.format("cup_round_heading", roundName, round));
                roundLabel.setColor(UiTheme.color("text.heading"));
                contentTable.add(roundLabel).padLeft(pad).padTop(UiTheme.space("sm")).padBottom(tight).row();

                // Matches in this round
                for (Match match : roundMatches) {
                    VisTable row = new VisTable();
                    boolean played = match.getIsPlayed() != null && match.getIsPlayed()
                        && match.getHomeGoals() != null && match.getAwayGoals() != null;

                    // Date
                    String dateStr = match.getMatchDateTime() != null ? match.getMatchDateTime().format(dateFormatter) : LanguageModLoader.getValue("competitions_tbd");
                    row.add(CompetitionUi.dim(dateStr)).width(UiTheme.size("col.label")).left();

                    // Home team or "Winner of X"
                    // Home, score or vs, away (QOL-DASH: one shared fixture row, the middle centred)
                    com.badlogic.gdx.scenes.scene2d.Actor middle;
                    if (played) {
                        // G-03: a played tie opens its result and report
                        final Match playedMatch = match;
                        com.kotcrab.vis.ui.widget.LinkLabel scoreLink = new com.kotcrab.vis.ui.widget.LinkLabel(
                            match.getHomeGoals() + " - " + match.getAwayGoals());
                        scoreLink.setListener(url -> {
                            if (menuManager != null) {
                                menuManager.showMatchResult(playedMatch);
                            }
                        });
                        middle = scoreLink;
                    } else {
                        middle = CompetitionUi.dim(LanguageModLoader.getValue("match_vs"));
                    }
                    Long went = played ? ties.winner(match) : null;
                    CompetitionUi.fixtureRow(row, teamLabel(match, true, went, Align.right), middle,
                        teamLabel(match, false, went, Align.left), UiTheme.size("col.wide"), 0f);

                    contentTable.add(row).padLeft(pad).padTop(tight).fill(false, false).row();
                    // POL-11: the tie's aggregate, and how a level tie was settled, under its latest match
                    String tieLine = ties.line(match);
                    if (tieLine != null) {
                        VisLabel tieLabel = CompetitionUi.dim(tieLine);
                        tieLabel.setName(TIE_LINE_NAME);
                        tieLabel.setWrap(true);
                        contentTable.add(tieLabel).width(UiTheme.size("col.wide") * 2f).padLeft(pad).padTop(UiTheme.space("xxs")).row();
                    }
                }
            }
        } else {
            contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("cup_no_matches"))).padLeft(pad).row();
        }

        // Past Champions Section
        if (selectedCup.getEditions() != null && !selectedCup.getEditions().isEmpty()) {
            contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("competitions_past_champions"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            int completedCount = 0;
            int abandonedCount = 0;
            for (CompetitionEdition edition : selectedCup.getEditions()) {
                if (edition.getChampionsId() != null) {
                    completedCount++;
                    Club champion = currentGame.getClubById(edition.getChampionsId());
                    Club runnerUp = edition.getRunnersUpId() != null ? currentGame.getClubById(edition.getRunnersUpId()) : null;
                    String seasonInfo = edition.getName() != null ? edition.getName() : LanguageModLoader.format("competitions_edition_n", completedCount);
                    String championName = champion != null ? champion.getName() : LanguageModLoader.getValue("unknown");
                    VisTable historyRow = new VisTable();
                    VisLabel seasonLabel = CompetitionUi.dim(seasonInfo);
                    seasonLabel.setWrap(true); // POL-23b: "East of Scotland Charity Cup 1964-65" wraps in its column
                    historyRow.add(seasonLabel).width(UiTheme.size("col.label")).left();
                    VisLabel champ = new WrapLabel(LanguageModLoader.format("competitions_champion", championName));
                    champ.setColor(UiTheme.color("state.winner"));
                    historyRow.add(champ).width(UiTheme.size("col.club")).left();
                    if (runnerUp != null) {
                        historyRow.add(new WrapLabel(LanguageModLoader.format("competitions_runner_up", runnerUp.getName()))).left();
                    }
                    contentTable.add(historyRow).padLeft(pad).padTop(tight).fill(false, false).row();
                } else if (edition.isAbandoned()) { // ARG67-19: never finished, no champion
                    abandonedCount++;
                    VisTable historyRow = new VisTable();
                    historyRow.add(CompetitionUi.dim(edition.getName() != null ? edition.getName() : "")).width(UiTheme.size("col.label")).left();
                    historyRow.add(new WrapLabel(LanguageModLoader.format("cup_edition_not_completed", edition.getAbandonedNote()))).width(UiTheme.size("col.club")).left();
                    contentTable.add(historyRow).padLeft(pad).padTop(tight).fill(false, false).row();
                }
            }
            if (completedCount == 0 && abandonedCount == 0) {
                contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("cup_no_completed"))).padLeft(pad).row();
            }
        }

        contentTable.add().height(UiTheme.space("lg")).row();

    }

    /** POL-11: the actor name of a tie's aggregate line under its latest match (tests) */
    public static final String TIE_LINE_NAME = "cupTieLine";

    /** C2-12: the actor name of the sections block (layout tests) */
    public static final String SECTIONS_NAME = "cupSections";

    /**
     * C2-12: a groups stage's sections, one small table each (position, club, played to goals against, points), the
     * clubs going through in the winner colour, the player's club in the accent; a why line on top says how many go
     * through.
     */
    public static VisTable sectionsTable(List<com.rndmodgames.futtoboru.data.CupSection> sections,
            java.util.function.Function<Long, String> name, Long ownId) {
        VisTable out = new VisTable();
        out.setName(SECTIONS_NAME);
        out.defaults().left();
        int qualify = sections.isEmpty() ? 1 : sections.get(0).getQualify();
        out.add(CompetitionUi.dim(qualify <= 1 ? LanguageModLoader.getValue("cup_sections_why_one")
            : LanguageModLoader.format("cup_sections_why", qualify))).padBottom(UiTheme.space("xs")).row();
        for (com.rndmodgames.futtoboru.data.CupSection s : sections) {
            VisTable t = new VisTable();
            t.defaults().left();
            VisLabel title = CompetitionUi.header(LanguageModLoader.format("cup_section_n", s.getNumber()), Align.left);
            t.add(title).colspan(9).left().padBottom(UiTheme.space("xxs")).row();
            t.add(CompetitionUi.header(LanguageModLoader.getValue("table_pos"), Align.left))
                .width(UiTheme.size("table.league.pos")).padRight(UiTheme.space("xs"));
            t.add(CompetitionUi.header(LanguageModLoader.getValue("table_club"), Align.left))
                .width(UiTheme.size("table.league.club"));
            for (String key : new String[] { "table_played", "table_won", "table_drawn", "table_lost", "table_gf",
                "table_ga" }) {
                t.add(CompetitionUi.header(LanguageModLoader.getValue(key), Align.right))
                    .width(UiTheme.size("table.league.stat")).right();
            }
            t.add(CompetitionUi.header(LanguageModLoader.getValue("table_pts"), Align.right))
                .width(UiTheme.size("table.league.pts")).right().row();
            for (com.rndmodgames.futtoboru.data.LeagueStandingRow r : s.getRows()) {
                boolean through = r.getPosition() != null && r.getPosition() <= s.getQualify() && r.getPlayed() != null
                    && r.getPlayed() > 0;
                boolean mine = ownId != null && ownId.equals(r.getClubId());
                com.badlogic.gdx.graphics.Color colour = mine ? UiTheme.color("accent")
                    : through ? UiTheme.color("state.winner") : null;
                t.add(cell(String.valueOf(r.getPosition()), Align.left, colour)).width(UiTheme.size("table.league.pos"))
                    .padRight(UiTheme.space("xs"));
                VisLabel club = new WrapLabel(name.apply(r.getClubId()), Align.left);
                club.setEllipsis(true);
                if (colour != null) {
                    club.setColor(colour);
                }
                t.add(club).width(UiTheme.size("table.league.club"));
                for (Integer v : new Integer[] { r.getPlayed(), r.getWon(), r.getDrawn(), r.getLost(), r.getGoalsFor(),
                    r.getGoalsAgainst() }) {
                    t.add(cell(String.valueOf(v != null ? v : 0), Align.right, colour))
                        .width(UiTheme.size("table.league.stat")).right();
                }
                t.add(cell(String.valueOf(r.getPoints() != null ? r.getPoints() : 0), Align.right, colour))
                    .width(UiTheme.size("table.league.pts")).right().row();
            }
            out.add(t).padBottom(UiTheme.space("sm")).row();
        }
        return out;
    }

    private static VisLabel cell(String text, int align, com.badlogic.gdx.graphics.Color colour) {
        VisLabel l = new WrapLabel(text);
        l.setAlignment(align);
        if (colour != null) {
            l.setColor(colour);
        }
        return l;
    }

    /** a side of a tie: the winner of a played tie in the winner colour, the player's club in the accent */
    private VisLabel teamLabel(Match match, boolean home, Long went, int align) {
        VisLabel label = new WrapLabel(getTeamNameOrWinner(match, home), align);
        label.setEllipsis(true);
        Long id = home ? match.getHomeClubId() : match.getAwayClubId();
        Club own = currentGame.getCurrentClub();
        if (id != null && id.equals(went)) {
            label.setColor(UiTheme.color("state.winner"));
        } else if (id != null && own != null && id.equals(own.getId())) {
            label.setColor(UiTheme.color("accent"));
        } else if (id == null) {
            label.setColor(UiTheme.color("text.secondary"));
        }
        return label;
    }

    /** the club that went through a played tie: the higher score (null for a draw that is replayed) */
    static Long winnerId(Match match) {
        if (match.getHomeGoals() == null || match.getAwayGoals() == null) {
            return null;
        }
        int h = match.getHomeGoals();
        int a = match.getAwayGoals();
        return h > a ? match.getHomeClubId() : a > h ? match.getAwayClubId() : null;
    }
    
    private List<Match> getEditionMatches() {
        List<Match> matches = new java.util.ArrayList<>();
        if (currentEdition == null) return matches;
        
        // Use Set to track added match IDs (more reliable than contains())
        java.util.Set<Long> matchIdsAdded = new java.util.HashSet<>();
        
        // CRITICAL: Search BOTH scheduled AND played matches
        // Matches are moved from scheduledMatches to playedMatches after simulation
        for (Club club : currentGame.getAllClubs()) {
            if (club == null) continue;
            
            // Search scheduled matches
            if (club.getScheduledMatches() != null) {
                for (Match match : club.getScheduledMatches()) {
                    if (match != null && 
                        match.getCompetitionEditionId() != null && 
                        match.getCompetitionEditionId().equals(currentEdition.getId()) &&
                        match.getId() != null && !matchIdsAdded.contains(match.getId())) {
                        matches.add(match);
                        matchIdsAdded.add(match.getId());
                    }
                }
            }
            
            // Search played matches (where completed matches are stored)
            if (club.getPlayedMatches() != null) {
                for (Match match : club.getPlayedMatches()) {
                    if (match != null && 
                        match.getCompetitionEditionId() != null && 
                        match.getCompetitionEditionId().equals(currentEdition.getId()) &&
                        match.getId() != null && !matchIdsAdded.contains(match.getId())) {
                        matches.add(match);
                        matchIdsAdded.add(match.getId());
                    }
                }
            }
        }
        return matches;
    }
    
    /**
     * Get team name or "Winner of X" label for a match
     */
    private String getTeamNameOrWinner(Match match, boolean isHome) {
        Long teamId = isHome ? match.getHomeClubId() : match.getAwayClubId();
        Long parentMatchId = isHome ? match.getParentMatch1Id() : match.getParentMatch2Id();
        
        if (teamId != null) {
            Club club = currentGame.getClubById(teamId);
            if (club != null) {
                return club.getName();
            }
        }
        
        // Team not determined - show "Winner of X"
        if (parentMatchId != null) {
            Match parentMatch = findMatchById(parentMatchId);
            if (parentMatch != null && parentMatch.getBracketPath() != null) {
                return LanguageModLoader.format("cup_winner_of", parentMatch.getBracketPath());
            }
            return LanguageModLoader.format("cup_winner_of_match", parentMatchId);
        }

        return LanguageModLoader.getValue("competitions_tbd");
    }
    
    /**
     * Find a match by ID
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
    
    /**
     * Get round name (First Round, Semi-Final, Final, etc.)
     */
    private String getRoundName(int roundNumber, int participants) {
        // CUP-02: an edition with qualifying rounds names them and counts the proper rounds after them
        int qualifying = currentEdition != null ? currentEdition.getQualifyingRounds() : 0;
        if (roundNumber <= qualifying) {
            return LanguageModLoader.format("msg_round_qualifying", roundNumber);
        }
        roundNumber -= qualifying;
        if (participants == 2) return LanguageModLoader.getValue("cup_round_final");
        if (participants == 4) return LanguageModLoader.getValue("cup_round_semi_final");
        if (participants == 8) return LanguageModLoader.getValue("cup_round_quarter_final");

        String[] ordinals = {"", LanguageModLoader.getValue("cup_round_first"), LanguageModLoader.getValue("cup_round_second"),
                LanguageModLoader.getValue("cup_round_third"), LanguageModLoader.getValue("cup_round_fourth"),
                LanguageModLoader.getValue("cup_round_fifth"), LanguageModLoader.getValue("cup_round_sixth")};
        if (roundNumber > 0 && roundNumber < ordinals.length) {
            return ordinals[roundNumber];
        }
        return LanguageModLoader.format("cup_round_n", roundNumber);
    }
}

