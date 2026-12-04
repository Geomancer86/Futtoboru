package com.rndmodgames.futtoboru.tables.competitions;

import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.util.List;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Competitions Screen Table v1
 * 
 *  - This screen will show all the Competitions the Club is registered to play on
 *  
 *      - National Cups
 *      - Leagues
 *      - International Cups (TBD)
 *      - Relegation/Promotion (TBD)
 *      - SuperCups (league winners vs cup winners) (TBD)
 *      - Etc.
 *  
 *  - Each Competition name will be a Link Type button/label and clicking it will redirect
 *      to the Competition Detail Screen showing:
 *          
 *          - Founding Year
 *          - Past editions history:
 *              - Invited Teams
 *              - Participating Teams
 *              - Match History         (TBD)
 *              - Winner, Runner Up
 *              - Prizes
 *              
 *      The Competition Detail Page will show 
 *          
 *          - When the next edition starts and ends
 *          - When the CUP DRAW will take place
 * 
 * @author Geomancer86
 */
public class CompetitionsScreenTable extends VisTable {

    // keep track for easy access
    Futtoboru game;
    SaveGame currentGame;
    com.rndmodgames.futtoboru.menu.MainMenuManager menuManager;
    
    public CompetitionsScreenTable(Game parent) {
    
        // automatic vis spacing
        super(true);
        
        //
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
    }
    
    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    //
    public void updateDynamicComponents() {

        //
        this.clear();
        this.top().left();
        this.defaults().left();

        float pad = UiTheme.space("sm");

        // Title (U-20 lane C: left, the sections under left-aligned headings with a hairline)
        this.add(CompetitionUi.title(LanguageModLoader.getValue("competitions_title"))).padLeft(pad).padTop(pad).row();

        if (currentGame == null) {
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_game"))).padLeft(pad).padTop(pad).row();
            return;
        }

        if (currentGame.getMainAuthority() == null) {
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_association"))).padLeft(pad).padTop(pad).row();
            return;
        }

        List<League> leagues = currentGame.getMainAuthority().getLeagues();
        if (leagues == null || leagues.isEmpty()) {
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_leagues"))).padLeft(pad).padTop(pad).row();
            this.add(CompetitionUi.dim(LanguageModLoader.getValue("competitions_no_leagues_hint"))).padLeft(pad).row();
            return;
        }

        League yours = currentGame.getCurrentClub() == null ? null
            : com.rndmodgames.futtoboru.engine.season.Leagues.of(currentGame, currentGame.getCurrentClub());
        if (yours != null && yours.getName() != null && leagues.size() > 1) { // ALL-01f: which of the leagues is his
            this.add(CompetitionUi.dim(LanguageModLoader.format("competitions_your_league", yours.getName())))
                .padLeft(pad).row();
        }
        // --- LEAGUES SECTION ---
        VisTable leagueRows = section(LanguageModLoader.getValue("competitions_leagues"),
            LanguageModLoader.getValue("competitions_league_name"), LanguageModLoader.getValue("competitions_clubs"),
            LanguageModLoader.getValue("competitions_country"));
        for (League league : leagues) {
            if (league == null) {
                continue;
            }
            final League leagueForClick = league;
            int clubCount = (league.getLeagueClubs() != null) ? league.getLeagueClubs().size() : 0;
            String countryName = (league.getCountry() != null && league.getCountry().getCommonName() != null)
                ? league.getCountry().getCommonName()
                : LanguageModLoader.getValue("unknown");
            addRow(leagueRows, league.getName() != null ? league.getName() : LanguageModLoader.getValue("competitions_unnamed_league"),
                clubCount, countryName, () -> {
                    if (menuManager != null) {
                        menuManager.setSelectedLeague(leagueForClick);
                        menuManager.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
                    }
                });
        }

        // LG-1892g: the test matches between the divisions, once a series exists
        com.rndmodgames.futtoboru.engine.season.TestMatchReport.Series tests =
            com.rndmodgames.futtoboru.engine.season.TestMatchReport.latest(currentGame);
        if (tests != null) {
            this.add(TestMatchCard.build(tests)).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        }

        // --- CUPS SECTION ---
        List<com.rndmodgames.futtoboru.data.Competition> cups = currentGame.getAllCups();
        if (cups != null && !cups.isEmpty()) {
            VisTable cupRows = section(LanguageModLoader.getValue("competitions_cups"),
                LanguageModLoader.getValue("competitions_cup_name"), LanguageModLoader.getValue("competitions_teams"),
                LanguageModLoader.getValue("competitions_country"));
            for (com.rndmodgames.futtoboru.data.Competition cup : cups) {
                if (cup == null) continue;
                final com.rndmodgames.futtoboru.data.Competition cupForClick = cup;
                int participantCount = 0;
                if (cup.getEditions() != null && !cup.getEditions().isEmpty()) {
                    com.rndmodgames.futtoboru.data.CompetitionEdition latestEdition = cup.getEditions().get(cup.getEditions().size() - 1);
                    if (latestEdition.getParticipantClubs() != null) {
                        participantCount = latestEdition.getParticipantClubs();
                    }
                }
                addRow(cupRows, cup.getName() != null ? cup.getName() : LanguageModLoader.getValue("competitions_unnamed_cup"),
                    participantCount, LanguageModLoader.getValue("competitions_country_england"), () -> {
                        if (menuManager != null) {
                            menuManager.setSelectedCup(cupForClick);
                            menuManager.setActiveMainScreen(GameScreenId.CUP_DETAIL);
                        }
                    });
            }
        }

        // RES-03b: the reserve competitions of the season (second elevens and local sides)
        VisTable reserves = ReserveTableCard.section(currentGame,
            currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null);
        if (reserves != null) {
            this.add(reserves).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        }

        // Add spacing at bottom
        this.add().height(UiTheme.space("lg")).row();
    }

    /** a section: its heading over a hairline, then a table with the header row; returns the table for the rows */
    private VisTable section(String title, String nameHeader, String countHeader, String countryHeader) {
        float pad = UiTheme.space("sm");
        this.add(CompetitionUi.heading(title)).growX().pad(UiTheme.space("md"), pad, UiTheme.space("xs"), pad).row();
        VisTable rows = new VisTable();
        rows.add(CompetitionUi.header(nameHeader, com.badlogic.gdx.utils.Align.left)).width(UiTheme.size("col.xwide")).left();
        rows.add(CompetitionUi.header(countHeader, com.badlogic.gdx.utils.Align.right)).width(UiTheme.size("col.mid")).right();
        rows.add(CompetitionUi.header(countryHeader, com.badlogic.gdx.utils.Align.left)).width(UiTheme.size("col.label"))
            .padLeft(UiTheme.space("lg")).left().row();
        this.add(rows).padLeft(pad).row();
        return rows;
    }

    /** a competition row: the name as a link to its detail screen, the count right, the country */
    private static void addRow(VisTable rows, String name, int count, String country, Runnable open) {
        com.kotcrab.vis.ui.widget.LinkLabel link = new com.kotcrab.vis.ui.widget.LinkLabel(name);
        link.setListener(url -> open.run());
        float gap = UiTheme.space("xs");
        rows.add(link).left().padTop(gap);
        rows.add(new VisLabel(String.valueOf(count), com.badlogic.gdx.utils.Align.right)).right().padTop(gap);
        rows.add(new VisLabel(country)).left().padLeft(UiTheme.space("lg")).padTop(gap).row();
    }
}