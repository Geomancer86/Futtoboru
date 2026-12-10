package com.rndmodgames.futtoboru.tables.competitions;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * League Detail Screen Table v1.0
 * 
 * Displays detailed information about a league:
 * - League name, country, number of clubs
 * - League standings (if matches have been played)
 * - Upcoming fixtures
 * - Recent results
 * 
 * @author Geomancer86
 */
public class LeagueDetailScreenTable extends VisTable {

    private Futtoboru game;
    private SaveGame currentGame;
    private MainMenuManager menuManager;
    private League selectedLeague;
    
    private VisScrollPane contentScrollPane;
    private VisTable contentTable;
    
    private LeagueStandingsManager standingsManager;
    
    private DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language
    
    public LeagueDetailScreenTable(Game parent) {
        super(true);
        
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
        
        // Initialize standings manager
        this.standingsManager = new LeagueStandingsManager();
        
        // Create scrollable content table
        contentTable = new VisTable(true);
        contentScrollPane = UiScroll.vertical(contentTable);
        contentScrollPane.setFadeScrollBars(false);
        
        // Add scroll pane to main table
        this.add(contentScrollPane).grow().fill();
    }
    
    /** GP-08a: the Statistics view is showing instead of the table */
    private boolean statsView;

    /** GP-08a: actor names of the two view buttons (layout tests) */
    public static final String VIEW_TABLE_NAME = "league-view-table";
    public static final String VIEW_STATS_NAME = "league-view-stats";

    public void setStatsView(boolean on) {
        this.statsView = on;
        updateDynamicComponents();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }
    
    public void setSelectedLeague(League league) {
        this.selectedLeague = league;
        updateDynamicComponents();
    }
    
    /**
     * Update the selected league reference without triggering a full update
     * This is useful when we just need to sync the reference but will call updateDynamicComponents separately
     */
    public void syncSelectedLeague(League league) {
        this.selectedLeague = league;
    }
    
    public void updateDynamicComponents() {
        // Refresh currentGame reference to avoid stale references
        if (game != null) {
            this.currentGame = game.getSession().getGame();
        }

        contentTable.clear();
        contentTable.top().left();
        contentTable.defaults().left().growX();

        if (selectedLeague == null) {
            contentTable.add(new WrapLabel(LanguageModLoader.getValue("league_none_selected"))).pad(UiTheme.space("lg")).row();
            return;
        }
        float gap = UiTheme.space("md");
        float pad = UiTheme.space("sm");

        // U-20 lane C: title, one info line (country, clubs), then the standings as the main element
        contentTable.add(CompetitionUi.title(selectedLeague.getName() != null
                ? com.rndmodgames.futtoboru.engine.season.Leagues.shownTitle(currentGame, selectedLeague) // FIX-ARGREV-07
                : LanguageModLoader.getValue("competitions_unnamed_league"))).padLeft(pad).padTop(pad).row();
        int clubCount = (selectedLeague.getLeagueClubs() != null) ? selectedLeague.getLeagueClubs().size() : 0;
        StringBuilder info = new StringBuilder();
        if (selectedLeague.getCountry() != null) {
            info.append(LanguageModLoader.format("league_country", selectedLeague.getCountry().getCommonName())).append("   ·   ");
        }
        info.append(LanguageModLoader.format("league_clubs", clubCount));
        contentTable.add(CompetitionUi.dim(info.toString())).padLeft(pad).padTop(UiTheme.space("xxs")).row();

        // ALL-01f: with more than one league, a link to each of the others (the table, results and fixtures switch)
        List<League> all = com.rndmodgames.futtoboru.engine.season.Leagues.all(currentGame);
        if (all.size() > 1) {
            // POL-23: five or six links (a 1965 world) flow onto more lines instead of widening the whole page
            com.kotcrab.vis.ui.layout.HorizontalFlowGroup others =
                new com.kotcrab.vis.ui.layout.HorizontalFlowGroup(UiTheme.space("sm"));
            VisLabel switchLabel = CompetitionUi.dim(LanguageModLoader.getValue("league_switch"));
            switchLabel.setWrap(false); // a flow child takes its text's width
            others.addActor(switchLabel);
            for (League other : all) {
                if (other == selectedLeague || other.getName() == null || other.isLapsed()) { // LG-1892e
                    continue;
                }
                com.kotcrab.vis.ui.widget.LinkLabel link = new com.kotcrab.vis.ui.widget.LinkLabel(other.getName());
                link.setListener(url -> {
                    selectedLeague = other;
                    updateDynamicComponents();
                });
                others.addActor(link);
            }
            contentTable.add(others).padLeft(pad).padTop(UiTheme.space("xs")).growX().row();
        }

        // GP-08a: Table / Statistics views of the division
        VisTable views = new VisTable(true);
        VisTextButton tableButton = new VisTextButton(LanguageModLoader.getValue("stats_view_table"));
        tableButton.setName(VIEW_TABLE_NAME);
        tableButton.setDisabled(!statsView);
        UiTooltips.whyOff(tableButton, "tip_help_view_shown", null); // HELP-CTX-02
        VisTextButton statsButton = new VisTextButton(LanguageModLoader.getValue("stats_view_stats"));
        statsButton.setName(VIEW_STATS_NAME);
        statsButton.setDisabled(statsView);
        UiTooltips.whyOff(statsButton, "tip_help_view_shown", null);
        tableButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                setStatsView(false);
            }
        });
        statsButton.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                setStatsView(true);
            }
        });
        views.add(tableButton).left();
        views.add(statsButton).left();
        contentTable.add(views).padLeft(pad).padTop(UiTheme.space("xs")).left().fill(false, false).row();
        if (statsView) {
            LocalDate today = currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null;
            contentTable.add(new LeagueStatsView(selectedLeague, today)).growX().row();
            return;
        }

        // Standings (F-14): position, movement, kit swatch, club, P W D L F A GAv Pts, form
        contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("league_standings"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
        List<LeagueTableData.Row> table = LeagueTableData.rows(selectedLeague, currentGame.getCurrentClub(),
                com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(currentGame, selectedLeague));
        // RS-01: a division in regional sections shows each section's own table under its name
        List<LeagueTableData.Section> sections = LeagueTableData.sections(selectedLeague,
                currentGame.getCurrentClub(), currentGame.getGameDate());
        if (table.isEmpty()) {
            addParticipatingClubs(pad);
        } else if (!sections.isEmpty()) {
            for (LeagueTableData.Section section : sections) {
                VisLabel name = CompetitionUi.dim(section.name() != null ? section.name()
                        : LanguageModLoader.getValue("competitions_unnamed_league"));
                name.setName(SECTION_NAME);
                contentTable.add(name).padLeft(pad).padTop(UiTheme.space("xs")).row();
                addStandings(section.rows(), pad, false);
            }
            addTestMatchCard(pad);
        } else {
            addStandings(table, pad, true);
            addTestMatchCard(pad); // LG-1892g
        }

        // Latest results (G-03): every club's matches, each score opens its result and report
        List<Match> latestResults = getLatestResults(selectedLeague);
        if (!latestResults.isEmpty()) {
            contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("league_latest_results"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            for (Match match : latestResults) {
                Club homeClub = currentGame.getClubById(match.getHomeClubId());
                Club awayClub = currentGame.getClubById(match.getAwayClubId());
                if (homeClub == null || awayClub == null) {
                    continue;
                }
                VisTable row = new VisTable();
                row.add(CompetitionUi.dim(match.getMatchDateTime() != null ? match.getMatchDateTime().format(dateFormatter) : ""))
                    .width(UiTheme.size("col.label")).left();
                com.kotcrab.vis.ui.widget.LinkLabel scoreLink = new com.kotcrab.vis.ui.widget.LinkLabel(
                    match.getHomeGoals() + " - " + match.getAwayGoals());
                scoreLink.setListener(url -> {
                    if (menuManager != null) {
                        menuManager.showMatchResult(match);
                    }
                });
                CompetitionUi.fixtureRow(row, ownLabel(homeClub, Align.right), scoreLink, ownLabel(awayClub, Align.left),
                    UiTheme.size("table.league.club"), UiTheme.space("sm"));
                row.setUserObject(com.rndmodgames.futtoboru.ui.shell.ShellSkin.KEEP_FONT); // a fixture line, not a data-table row
                contentTable.add(row).padLeft(pad).padTop(UiTheme.space("xxs")).fill(false, false).row();
            }
        }

        // Upcoming Fixtures Section
        List<Match> upcomingMatches = getUpcomingMatches(selectedLeague);
        if (!upcomingMatches.isEmpty()) {
            contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("league_upcoming"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            int count = 0;
            for (Match match : upcomingMatches) {
                if (count >= 5) break;
                Club homeClub = currentGame.getClubById(match.getHomeClubId());
                Club awayClub = currentGame.getClubById(match.getAwayClubId());
                if (homeClub != null && awayClub != null) {
                    VisTable row = new VisTable();
                    row.add(CompetitionUi.dim(match.getMatchDateTime() != null ? match.getMatchDateTime().format(dateFormatter) : ""))
                        .width(UiTheme.size("col.label")).left();
                    CompetitionUi.fixtureRow(row, ownLabel(homeClub, Align.right),
                        CompetitionUi.dim(LanguageModLoader.getValue("match_vs")), ownLabel(awayClub, Align.left),
                        UiTheme.size("table.league.club"), UiTheme.space("sm"));
                    row.setUserObject(com.rndmodgames.futtoboru.ui.shell.ShellSkin.KEEP_FONT); // a fixture line, not a data-table row
                    contentTable.add(row).padLeft(pad).padTop(UiTheme.space("xxs")).fill(false, false).row();
                    count++;
                }
            }
        }

        // Competition Rules Section
        com.rndmodgames.futtoboru.data.CompetitionRules rules = // LD-13: a Sandbox row comes first
                com.rndmodgames.futtoboru.engine.era.SandboxScope.rules(currentGame, selectedLeague);
        contentTable.add(UiTooltips.term(CompetitionUi.heading(LanguageModLoader.getValue("league_rules")), "league_rules")).pad(gap, pad, UiTheme.space("xs"), pad).row();
        String pointsSystem = LanguageModLoader.format("league_points_system", rules.getPointsForWin(),
                rules.getPointsForDraw(), rules.getPointsForLoss());
        contentTable.add(new WrapLabel(pointsSystem)).padLeft(pad).padTop(UiTheme.space("xxs")).row();
        StringBuilder tieBreakers = new StringBuilder();
        java.util.List<com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker> tieBreakingOrder = rules.getTieBreakingOrder();
        for (int i = 0; i < tieBreakingOrder.size(); i++) {
            if (i > 0) {
                tieBreakers.append(" → ");
            }
            tieBreakers.append(formatTieBreaker(tieBreakingOrder.get(i)));
        }
        contentTable.add(new WrapLabel(LanguageModLoader.format("league_tie_breakers", tieBreakers))).padLeft(pad).padTop(UiTheme.space("xxs")).row();
        String matchFormat = rules.getMatchFormat() == com.rndmodgames.futtoboru.data.CompetitionRules.MatchFormat.DOUBLE_ROUND_ROBIN
            ? LanguageModLoader.getValue("league_format_double")
            : LanguageModLoader.getValue("league_format_single");
        contentTable.add(new WrapLabel(LanguageModLoader.format("league_format", matchFormat))).padLeft(pad).padTop(UiTheme.space("xxs")).row();

        // Past Champions Section
        if (selectedLeague.getEditions() != null && !selectedLeague.getEditions().isEmpty()) {
            contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("competitions_past_champions"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
            int completedCount = 0;
            for (com.rndmodgames.futtoboru.data.CompetitionEdition edition : selectedLeague.getEditions()) {
                if (edition.getChampionsId() != null) {
                    completedCount++;
                    Club champion = currentGame.getClubById(edition.getChampionsId());
                    Club runnerUp = edition.getRunnersUpId() != null ? currentGame.getClubById(edition.getRunnersUpId()) : null;
                    String seasonInfo = edition.getName() != null ? edition.getName() : LanguageModLoader.format("competitions_season_n", completedCount);
                    String championName = champion != null ? champion.getName() : LanguageModLoader.getValue("unknown");
                    VisTable historyRow = new VisTable();
                    historyRow.add(CompetitionUi.dim(seasonInfo)).width(UiTheme.size("col.label")).left();
                    VisLabel champ = new WrapLabel(LanguageModLoader.format("competitions_champion", championName));
                    champ.setColor(UiTheme.color("state.winner"));
                    historyRow.add(champ).width(UiTheme.size("col.club")).left();
                    if (runnerUp != null) {
                        historyRow.add(new WrapLabel(LanguageModLoader.format("competitions_runner_up", runnerUp.getName()))).left();
                    }
                    contentTable.add(historyRow).padLeft(pad).padTop(UiTheme.space("xxs")).fill(false, false).row();
                }
            }
            if (completedCount == 0) {
                contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("league_no_completed"))).padLeft(pad).padTop(UiTheme.space("xxs")).row();
            }
        }
        contentTable.add().height(UiTheme.space("lg")).row();
    }

    /** DESK-ART: the actor name of a standings row's crest (layout tests) */
    public static final String CREST_ROW_NAME = "league-row-crest";

    /** RS-01: the actor name of a section's name line above its table (layout tests) */
    public static final String SECTION_NAME = "league-section-name";
    /** RS-01: the actor name of each standings table (layout tests) */
    public static final String STANDINGS_NAME = "league-standings";

    /**
     * the standings: a header row and one row table per club (the walker bands them), the player's club washed;
     * {@code zonesOn} false for a section's table (the division's zones are not a section's)
     */
    private void addStandings(List<LeagueTableData.Row> table, float pad, boolean zonesOn) {
        VisTable standings = new VisTable();
        standings.defaults().left().growX();
        VisTable header = new VisTable();
        header.add(UiTooltips.header(UiTooltips.LEAGUE_COLUMNS.get(0)[0], UiTooltips.LEAGUE_COLUMNS.get(0)[1]))
            .width(UiTheme.size("table.league.pos")).padRight(UiTheme.space("xs"));
        header.add().width(UiTheme.size("table.league.move"));
        int crestScale = (int) UiTheme.size("crest.row.scale");
        header.add().width(com.rndmodgames.futtoboru.ui.gfx.ClubCrest.W * crestScale).padRight(UiTheme.space("xs"));
        VisLabel clubHeader = UiTooltips.header("table_club", null);
        clubHeader.setAlignment(Align.left);
        header.add(clubHeader).width(UiTheme.size("table.league.club")).left();
        for (int c = 2; c <= 7; c++) {
            VisLabel h = UiTooltips.header(UiTooltips.LEAGUE_COLUMNS.get(c)[0], UiTooltips.LEAGUE_COLUMNS.get(c)[1]);
            h.setAlignment(Align.right);
            header.add(h).width(UiTheme.size("table.league.stat")).right();
        }
        VisLabel gavg = UiTooltips.header("table_gavg", "tip_gavg");
        gavg.setAlignment(Align.right);
        header.add(gavg).width(UiTheme.size("table.league.gavg")).right();
        VisLabel pts = UiTooltips.header("table_pts", "tip_points");
        pts.setAlignment(Align.right);
        header.add(pts).width(UiTheme.size("table.league.pts")).right();
        header.add(UiTooltips.header("table_form", "tip_form")).width(UiTheme.size("table.league.form")).padLeft(UiTheme.space("sm")).left();
        standings.add(header).row();

        LocalDate seasonDate = currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null;
        java.util.Map<Integer, LeagueZones.Kind> zones = zonesOn // LG-1892g
                ? LeagueZones.marks(currentGame, selectedLeague, table.size()) : java.util.Map.of();
        for (LeagueTableData.Row r : table) {
            Club club = r.club();
            VisTable row = new VisTable();
            if (r.own()) {
                row.setBackground(VisUI.getSkin().newDrawable("white", UiTheme.color("table.row.own")));
            }
            VisLabel place = new WrapLabel(String.valueOf(r.position()), Align.right);
            LeagueZones.Kind zone = zones.get(r.position());
            if (zone != null) {
                place.setColor(UiTheme.color(zone.colourToken)); // LG-1892g: a word and a colour, the legend names it
            }
            row.add(place).width(UiTheme.size("table.league.pos")).right().padRight(UiTheme.space("xs"));
            row.add(movementLabel(r.movement())).width(UiTheme.size("table.league.move"));
            // DESK-ART: the club's crest (its kit pattern and a charge) in place of the plain shirt swatch
            com.rndmodgames.futtoboru.ui.gfx.PixelPicture crest = com.rndmodgames.futtoboru.ui.gfx.ClubCrest.picture(club,
                    seasonDate, crestScale);
            crest.setName(CREST_ROW_NAME);
            row.add(crest).padRight(UiTheme.space("xs"));
            VisLabel name = new WrapLabel(club.getName() != null ? club.getName() : LanguageModLoader.getValue("competitions_unnamed_club"));
            name.setEllipsis(true);
            if (r.own()) {
                name.setColor(UiTheme.color("accent"));
            }
            row.add(name).width(UiTheme.size("table.league.club")).left();
            int[] stats = { r.played(), r.won(), r.drawn(), r.lost(), r.goalsFor(), r.goalsAgainst() };
            for (int v : stats) {
                row.add(new WrapLabel(String.valueOf(v), Align.right)).width(UiTheme.size("table.league.stat")).right();
            }
            row.add(new WrapLabel(goalAverageText(r.goalAverage()), Align.right)).width(UiTheme.size("table.league.gavg")).right();
            row.add(new WrapLabel(String.valueOf(r.points()), Align.right)).width(UiTheme.size("table.league.pts")).right();
            row.add(formChips(r.form())).width(UiTheme.size("table.league.form")).padLeft(UiTheme.space("sm")).left();
            row.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    if (menuManager != null) {
                        menuManager.setSelectedClubForDetail(club);
                        menuManager.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                    }
                }
            });
            standings.add(row).padTop(CompetitionUi.HAIRLINE).row();
        }
        // FIX-FITPANE: the fixed columns (~790 px) were cut off by the content panel at 960x540; they shrink (the name cuts)
        com.rndmodgames.futtoboru.ui.UiFit.fit(standings);
        standings.setName(STANDINGS_NAME);
        contentTable.add(standings).padLeft(pad).padRight(pad).fill(false, false).row();
        if (zonesOn) {
            addTieWhy(table, pad); // REV65-16
        }
        if (!zones.isEmpty()) {
            VisTable legend = new VisTable(true);
            legend.add(CompetitionUi.dim(LanguageModLoader.getValue("league_zone_legend"))).left();
            for (LeagueZones.Kind kind : LeagueZones.Kind.values()) {
                if (zones.containsValue(kind)) {
                    VisLabel word = new WrapLabel(LanguageModLoader.getValue(kind.wordKey));
                    word.setColor(UiTheme.color(kind.colourToken));
                    legend.add(word).left();
                }
            }
            contentTable.add(legend).padLeft(pad).padTop(UiTheme.space("xs")).left().row();
        }
    }

    /** REV65-16: one why line per step (head-to-head, the lot) that parted clubs level on the table's earlier steps */
    private void addTieWhy(List<LeagueTableData.Row> table, float pad) {
        java.util.Map<Long, com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker> why =
                new com.rndmodgames.futtoboru.engine.simulation.LeagueStandingsManager(
                        com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(currentGame, selectedLeague)).decidingSteps(selectedLeague);
        for (com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker step : com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.values()) {
            StringBuilder names = new StringBuilder();
            for (LeagueTableData.Row r : table) {
                if (r.club().getId() != null && why.get(r.club().getId()) == step) {
                    names.append(names.length() > 0 ? ", " : "").append(r.club().getName());
                }
            }
            if (names.length() > 0) {
                String key = step == com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.LOTS
                        ? "league_tie_why_lot" : "league_tie_why_h2h";
                contentTable.add(new WrapLabel(LanguageModLoader.format(key, names.toString()))).padLeft(pad).padTop(UiTheme.space("xs"))
                        .left().row();
            }
        }
    }

    /** LG-1892g: the test-match card of the two divisions, on either league's page once a series exists. */
    private void addTestMatchCard(float pad) {
        com.rndmodgames.futtoboru.engine.season.TestMatchReport.Series series =
                com.rndmodgames.futtoboru.engine.season.TestMatchReport.latest(currentGame);
        if (series == null || selectedLeague != series.firstDivision() && selectedLeague != series.secondDivision()) {
            return;
        }
        contentTable.add(TestMatchCard.build(series)).padLeft(pad).padRight(pad).padTop(UiTheme.space("md")).left().growX().row();
    }

    /** no standings yet: the clubs of the league, two columns */
    private void addParticipatingClubs(float pad) {
        if (selectedLeague.getLeagueClubs() == null || selectedLeague.getLeagueClubs().isEmpty()) {
            return;
        }
        contentTable.add(CompetitionUi.dim(LanguageModLoader.getValue("league_participating"))).padLeft(pad).row();
        VisTable clubs = new VisTable();
        int i = 0;
        for (Club club : selectedLeague.getLeagueClubs()) {
            if (club != null) {
                clubs.add(ownLabel(club, Align.left)).width(UiTheme.size("col.club")).left().padTop(UiTheme.space("xxs"));
                if (++i % 2 == 0) {
                    clubs.row();
                }
            }
        }
        contentTable.add(clubs).padLeft(pad).fill(false, false).row();
    }

    /** a club name, in the accent when it is the player's club */
    private VisLabel ownLabel(Club club, int align) {
        VisLabel label = new WrapLabel(club.getName() != null ? club.getName() : LanguageModLoader.getValue("competitions_unnamed_club"), align);
        label.setEllipsis(true);
        Club own = currentGame != null ? currentGame.getCurrentClub() : null;
        if (own != null && own == club) {
            label.setColor(UiTheme.color("accent"));
        }
        return label;
    }

    /** Places gained since the last matchday: "+2" green, "-1" red, "=" muted. */
    private static VisLabel movementLabel(int movement) {
        VisLabel l = new WrapLabel(movement > 0 ? "+" + movement : movement < 0 ? String.valueOf(movement) : "=");
        l.setColor(UiTheme.color(movement > 0 ? "state.positive" : movement < 0 ? "state.negative" : "text.muted"));
        return l;
    }

    /** GF / GA with two decimals, "-" while no goal was conceded. */
    private static String goalAverageText(double average) {
        return Double.isNaN(average) ? "-" : GameFormat.decimal(average, 2);
    }

    /** The last results as W/D/L chips (same look as the Match Preview): small rounded chips, readable on every theme. */
    public static VisTable formChips(List<Character> form) {
        return CompetitionUi.formChips(form);
    }

    /** How many played league matches "Latest Results" lists (a 12-club matchday is 6 matches). */
    private static final int LATEST_RESULTS = 6;

    /** The league's most recently played matches, newest first (G-03). */
    private List<Match> getLatestResults(League league) {
        List<Match> played = new java.util.ArrayList<>();
        if (league == null || league.getLeagueClubs() == null) {
            return played;
        }
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getPlayedMatches() == null) {
                continue;
            }
            for (Match match : club.getPlayedMatches()) {
                if (match != null && match.getId() != null && match.getIsPlayed() != null && match.getIsPlayed()
                        && match.getMatchType() != null && match.getMatchType() == Match.LEAGUE_MATCH
                        && match.getHomeGoals() != null && match.getAwayGoals() != null && seen.add(match.getId())) {
                    played.add(match);
                }
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime, Comparator.nullsFirst(Comparator.naturalOrder()))
            .reversed());
        return played.size() > LATEST_RESULTS ? new java.util.ArrayList<>(played.subList(0, LATEST_RESULTS)) : played;
    }

    /**
     * Get upcoming matches for the league
     */
    private List<Match> getUpcomingMatches(League league) {
        List<Match> upcoming = new java.util.ArrayList<>();
        
        if (league == null || league.getLeagueClubs() == null) {
            return upcoming;
        }
        
        java.time.LocalDateTime currentDate = currentGame.getGameDate();
        
        for (Club club : league.getLeagueClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            
            for (Match match : club.getScheduledMatches()) {
                if (match == null || match.getIsPlayed() != null && match.getIsPlayed()) {
                    continue;
                }
                
                // Only include league matches
                if (match.getMatchType() != null && match.getMatchType() == Match.LEAGUE_MATCH) {
                    // Check if not already in list
                    boolean alreadyAdded = false;
                    for (Match existing : upcoming) {
                        if (existing.getId() != null && existing.getId().equals(match.getId())) {
                            alreadyAdded = true;
                            break;
                        }
                    }
                    
                    if (!alreadyAdded && match.getMatchDateTime() != null && !match.getMatchDateTime().isBefore(currentDate)) {
                        upcoming.add(match);
                    }
                }
            }
        }
        
        // Sort by date
        upcoming.sort(Comparator.comparing(Match::getMatchDateTime, Comparator.nullsLast(Comparator.naturalOrder())));
        
        return upcoming;
    }
    
    /**
     * Format tie-breaker enum to readable string
     */
    private String formatTieBreaker(com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker breaker) {
        switch (breaker) {
            case POINTS:
                return LanguageModLoader.getValue("league_tb_points");
            case GOAL_DIFFERENCE:
                return LanguageModLoader.getValue("league_tb_goal_difference");
            case GOAL_AVERAGE:
                return LanguageModLoader.getValue("league_tb_goal_average");
            case GOALS_SCORED:
                return LanguageModLoader.getValue("league_tb_goals_scored");
            case GOALS_CONCEDED:
                return LanguageModLoader.getValue("league_tb_goals_conceded");
            case HEAD_TO_HEAD:
                return LanguageModLoader.getValue("league_tb_head_to_head");
            case ALPHABETICAL:
                return LanguageModLoader.getValue("league_tb_alphabetical");
            case HEAD_TO_HEAD_GOALS:
                return LanguageModLoader.getValue("league_tb_head_to_head_goals");
            case WINS:
                return LanguageModLoader.getValue("league_tb_wins");
            case LOTS:
                return LanguageModLoader.getValue("league_tb_lots");
            default:
                return breaker.toString();
        }
    }
}

