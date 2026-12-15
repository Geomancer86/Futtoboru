package com.rndmodgames.futtoboru.tables.competitions;

import com.rndmodgames.futtoboru.tables.widgets.MarkedText;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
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
    /** UXP-06: where the helpers add (the table column, the side column, or the page) */
    private Table into;
    /** UXP-06: the rules the shown league plays by (its points and its goal measure) */
    private com.rndmodgames.futtoboru.data.CompetitionRules eraRules;
    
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
        into = contentTable;
        eraRules = com.rndmodgames.futtoboru.engine.era.SandboxScope.rules(currentGame, selectedLeague); // LD-13: a Sandbox row comes first

        // U-20 lane C: title, one info line (country, clubs), then the standings as the main element
        contentTable.add(CompetitionUi.title(selectedLeague.getName() != null
                ? com.rndmodgames.futtoboru.engine.season.Leagues.shownTitle(currentGame, selectedLeague) // FIX-ARGREV-07
                : LanguageModLoader.getValue("competitions_unnamed_league"))).padLeft(pad).padTop(pad).row();
        // FIX-NAC67-G (NAC67-18/19/21): a stage's page (the Nacional, the Reclasificatorio) counts and tables its own clubs
        stage = com.rndmodgames.futtoboru.engine.season.StageTables.of(currentGame, selectedLeague,
                currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null);
        int clubCount = stage != null ? stage.clubs().size()
                : (selectedLeague.getLeagueClubs() != null) ? selectedLeague.getLeagueClubs().size() : 0;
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
            contentTable.add(new LeagueStatsView(selectedLeague, today, currentGame.getCurrentClub(), menuManager, game)).growX().row();
            return;
        }

        // UXP-06: the primary action first (the next fixture), then the table with form, results and scorers beside it
        addPrimary(pad);

        // Standings (F-14): position, zone mark, movement, crest, club, P W D L F A GD or GAv Pts, form
        contentTable.add(CompetitionUi.heading(LanguageModLoader.getValue("league_standings"))).pad(gap, pad, UiTheme.space("xs"), pad).row();
        List<LeagueTableData.Row> table = stage != null
                ? LeagueTableData.rows(currentGame, stage.rows(), currentGame.getCurrentClub())
                : LeagueTableData.rows(selectedLeague, currentGame.getCurrentClub(),
                        com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(currentGame, selectedLeague));
        // RS-01: a division in regional sections shows each section's own table under its name
        List<LeagueTableData.Section> sections = stage != null ? List.of() : LeagueTableData.sections(selectedLeague,
                currentGame.getCurrentClub(), currentGame.getGameDate());
        VisTable left = new VisTable();
        left.top().left();
        left.defaults().left();
        into = left;
        boolean started = false;
        for (LeagueTableData.Row r : table) {
            started |= r.played() > 0;
        }
        if (!started) {
            addEmptyState(pad);
        }
        if (stage != null && stage.finished()) { // NAC67-19: the decided stage's table stays until the next opens
            Club champion = currentGame.getClubById(stage.champion());
            WrapLabel done = new WrapLabel(LanguageModLoader.format("league_stage_final_open", stage.name(),
                    champion != null ? champion.getName() : LanguageModLoader.getValue("unknown")));
            done.setName(STAGE_FINAL_NAME);
            left.add(done).padLeft(pad).padTop(UiTheme.space("xs")).left().growX().row();
        }
        if (stage != null) {
            addStandings(table, pad, false);
        } else if (table.isEmpty()) {
            addParticipatingClubs(pad);
        } else if (!sections.isEmpty()) {
            for (LeagueTableData.Section section : sections) {
                VisLabel name = new WrapLabel(section.name() != null ? section.name()
                        : LanguageModLoader.getValue("competitions_unnamed_league"));
                name.setFontScale(UiTheme.fontScale("subheading")); // UXP-06: a zone or section reads as a heading
                name.setColor(UiTheme.color("text.heading"));
                name.setName(SECTION_NAME);
                left.add(name).padLeft(pad).padTop(UiTheme.space("md")).left().row();
                left.add(CompetitionUi.dim(LanguageModLoader.format("uxp_league_section_clubs", section.rows().size())))
                        .padLeft(pad).padTop(UiTheme.space("xxs")).left().row();
                addStandings(section.rows(), pad, false);
            }
            addTestMatchCard(pad);
        } else {
            addStandings(table, pad, true);
            addTestMatchCard(pad); // LG-1892g
        }

        VisTable side = new VisTable();
        side.top().left();
        side.defaults().left().growX();
        into = side;
        addScorers(pad);
        addResultsAndFixtures(pad, gap);
        into = contentTable;
        if (UiScale.isWide()) { // 1600 logical and more: the table, then form, results and scorers beside it
            contentTable.add(new SideBySide(left, side, UiTheme.space("lg"), UiTheme.size("table.league.side"), false))
                    .growX().row();
        } else {
            contentTable.add(left).growX().row();
            contentTable.add(side).growX().row();
        }

        // Competition Rules Section
        com.rndmodgames.futtoboru.data.CompetitionRules rules = eraRules;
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
                    // UXP-17: the champion and the runner-up are club links
                    String championMark = champion != null ? LetterTokens.club(champion) : championName;
                    historyRow.add(MarkedText.line(currentGame, LanguageModLoader.format("competitions_champion", championMark),
                            "state.winner", "leagueChampion", MarkedText.via(menuManager))).width(UiTheme.size("col.club")).left();
                    if (runnerUp != null) {
                        historyRow.add(MarkedText.line(currentGame, LanguageModLoader.format("competitions_runner_up",
                                LetterTokens.club(runnerUp)), "text.primary", "leagueRunnerUp", MarkedText.via(menuManager))).left();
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

    /** FIX-NAC67-G: the stage table the page shows (the Nacional, the Reclasificatorio), or null for the division's */
    private com.rndmodgames.futtoboru.engine.season.StageTables.View stage;

    /** NAC67-19: the actor name of the "final table of a decided stage" line (layout tests) */
    public static final String STAGE_FINAL_NAME = "league-stage-final";

    /** DESK-ART: the actor name of a standings row's crest (layout tests) */
    public static final String CREST_ROW_NAME = "league-row-crest";

    /** RS-01: the actor name of a section's name line above its table (layout tests) */
    public static final String SECTION_NAME = "league-section-name";
    /** RS-01: the actor name of each standings table (layout tests) */
    public static final String STANDINGS_NAME = "league-standings";

    private static String nextText(boolean home, String opponent, String date) {
        return home ? LanguageModLoader.format("uxp_league_next_home", opponent, date)
                : LanguageModLoader.format("uxp_league_next_away", opponent, date);
    }

    /** UXP-06: what a marked place means for the club that ends the season on it */
    private static String zoneWhy(LeagueZones.Kind zone) {
        switch (zone) {
            case PROMOTION:
                return LanguageModLoader.getValue("uxp_zone_why_promotion");
            case TEST_MATCH:
                return LanguageModLoader.getValue("uxp_zone_why_test_match");
            case PLAY_OFF:
                return LanguageModLoader.getValue("uxp_zone_why_play_off");
            case RELEGATION:
                return LanguageModLoader.getValue("uxp_zone_why_relegation");
            default:
                return LanguageModLoader.getValue("uxp_zone_why_re_election");
        }
    }

    /** UXP-06: the actor name of a zone mark beside a place (layout tests) */
    public static final String ZONE_MARK_NAME = "league-zone-mark";
    /** UXP-06: the actor names of the primary action, the empty-state line and its way forward, the side column */
    public static final String NEXT_FIXTURE_NAME = "league-next-fixture";
    public static final String EMPTY_LINE_NAME = "league-empty-line";
    public static final String EMPTY_FIXTURES_NAME = "league-empty-fixtures";
    public static final String SCORERS_NAME = "league-side-scorers";
    public static final String RESULTS_NAME = "league-side-results";

    /** UXP-06: true when the league's rules part clubs by goal difference first (else goal average, the 1888 way) */
    private boolean byGoalDifference() {
        if (eraRules == null || eraRules.getTieBreakingOrder() == null) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker t : eraRules.getTieBreakingOrder()) {
            if (t == com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.GOAL_DIFFERENCE) {
                return true;
            }
            if (t == com.rndmodgames.futtoboru.data.CompetitionRules.TieBreaker.GOAL_AVERAGE) {
                return false;
            }
        }
        return false;
    }

    private static String signed(int n) {
        return n > 0 ? "+" + n : String.valueOf(n);
    }

    /**
     * the standings: a header row and one row table per club (the walker bands them), the player's club washed;
     * {@code zonesOn} false for a section's table (the division's zones are not a section's)
     */
    private void addStandings(List<LeagueTableData.Row> table, float pad, boolean zonesOn) {
        boolean gd = byGoalDifference();
        VisTable standings = new VisTable();
        standings.defaults().left().growX();
        VisTable header = new VisTable();
        header.add(UiTooltips.header(UiTooltips.LEAGUE_COLUMNS.get(0)[0], UiTooltips.LEAGUE_COLUMNS.get(0)[1]))
            .width(UiTheme.size("table.league.pos")).padRight(UiTheme.space("xs"));
        header.add().width(UiTheme.size("table.league.mark")).padRight(UiTheme.space("xs"));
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
        // UXP-06: the era's goal measure: the difference where the rules part clubs by it, the average (GF / GA) where not
        VisLabel measure = gd ? UiTooltips.header("table_gd", "tip_goal_difference") : UiTooltips.header("table_gavg", "tip_gavg");
        measure.setAlignment(Align.right);
        header.add(measure).width(UiTheme.size(gd ? "table.league.gd" : "table.league.gavg")).right();
        VisLabel pts = UiTooltips.header("table_pts", "tip_points");
        pts.setAlignment(Align.right);
        if (eraRules != null) { // the era's own points, not a fixed "2 for a win"
            com.kotcrab.vis.ui.widget.Tooltip.removeTooltip(pts);
            new com.kotcrab.vis.ui.widget.Tooltip.Builder(LanguageModLoader.format("uxp_league_pts_tip",
                    eraRules.getPointsForWin(), eraRules.getPointsForDraw(), eraRules.getPointsForLoss())).target(pts).build();
        }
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
            row.add(zoneMark(zone)).width(UiTheme.size("table.league.mark")).height(UiTheme.size("table.league.markh"))
                    .padRight(UiTheme.space("xs"));
            row.add(movementLabel(r.movement())).width(UiTheme.size("table.league.move"));
            // DESK-ART: the club's crest (its kit pattern and a charge) in place of the plain shirt swatch
            com.rndmodgames.futtoboru.ui.gfx.PixelPicture crest = com.rndmodgames.futtoboru.ui.gfx.ClubCrest.picture(club,
                    seasonDate, crestScale);
            crest.setName(CREST_ROW_NAME);
            row.add(crest).padRight(UiTheme.space("xs"));
            row.add(ownLabel(club, Align.left)).width(UiTheme.size("table.league.club")).left(); // UXP-06: an EntityLink
            int[] stats = { r.played(), r.won(), r.drawn(), r.lost(), r.goalsFor(), r.goalsAgainst() };
            for (int v : stats) {
                row.add(new WrapLabel(String.valueOf(v), Align.right)).width(UiTheme.size("table.league.stat")).right();
            }
            row.add(new WrapLabel(gd ? signed(r.goalDifference()) : goalAverageText(r.goalAverage()), Align.right))
                    .width(UiTheme.size(gd ? "table.league.gd" : "table.league.gavg")).right();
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
        into.add(standings).padLeft(pad).padRight(pad).fill(false, false).left().row();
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
            into.add(legend).padLeft(pad).padTop(UiTheme.space("xs")).left().row();
        }
    }

    /** UXP-06: the coloured bar beside a marked place; hover says why the place is marked (what happens to a club there) */
    private static Actor zoneMark(LeagueZones.Kind zone) {
        if (zone == null) {
            return new Actor();
        }
        Drawable bar = VisUI.getSkin().newDrawable("white", UiTheme.color(zone.colourToken));
        Image mark = new Image(bar);
        mark.setName(ZONE_MARK_NAME);
        mark.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        new com.kotcrab.vis.ui.widget.Tooltip.Builder(zoneWhy(zone)).target(mark).build();
        return mark;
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
                into.add(new WrapLabel(LanguageModLoader.format(key, names.toString()))).padLeft(pad).padTop(UiTheme.space("xs"))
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
        into.add(TestMatchCard.build(series)).padLeft(pad).padRight(pad).padTop(UiTheme.space("md")).left().growX().row();
    }

    /** no standings yet: the clubs of the league, two columns */
    private void addParticipatingClubs(float pad) {
        if (selectedLeague.getLeagueClubs() == null || selectedLeague.getLeagueClubs().isEmpty()) {
            return;
        }
        into.add(CompetitionUi.dim(LanguageModLoader.getValue("league_participating"))).padLeft(pad).left().row();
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
        into.add(clubs).padLeft(pad).fill(false, false).left().row();
    }

    /** UXP-06: before the first match: what the table is waiting for, and a way forward (the fixtures) */
    private void addEmptyState(float pad) {
        List<Match> upcoming = getUpcomingMatches(selectedLeague);
        Match first = upcoming.isEmpty() ? null : upcoming.get(0);
        WrapLabel line = new WrapLabel(first != null && first.getMatchDateTime() != null
                ? LanguageModLoader.format("uxp_league_empty", first.getMatchDateTime().format(dateFormatter))
                : LanguageModLoader.getValue("uxp_league_empty_nodate"));
        line.setName(EMPTY_LINE_NAME);
        into.add(line).padLeft(pad).padTop(UiTheme.space("xs")).left().growX().row();
        VisTextButton fixtures = new VisTextButton(LanguageModLoader.getValue("uxp_league_see_fixtures"));
        fixtures.setName(EMPTY_FIXTURES_NAME);
        UiTooltips.tip(fixtures, "tip_uxp_league_see_fixtures");
        fixtures.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.SCHEDULE);
                }
            }
        });
        into.add(fixtures).padLeft(pad).padTop(UiTheme.space("xs")).left().row();
    }

    /**
     * UXP-06: the one primary action of the page: the player's next fixture in this league (opens its preview), or, from
     * another league's page, the way back to his own; with a line saying where his club stands.
     */
    private void addPrimary(float pad) {
        Club own = currentGame.getCurrentClub();
        if (own == null) {
            return;
        }
        VisTable bar = new VisTable(true);
        boolean mine = stage != null ? stage.clubs().contains(own.getId())
                : selectedLeague.getLeagueClubs() != null && selectedLeague.getLeagueClubs().contains(own);
        VisTextButton primary;
        if (mine) {
            Match next = HomeDashboard.nextMatch(own, currentGame.getGameDate());
            if (next != null && next.getMatchDateTime() != null) {
                boolean home = java.util.Objects.equals(own.getId(), next.getHomeClubId());
                Club other = currentGame.getClubById(home ? next.getAwayClubId() : next.getHomeClubId());
                primary = new VisTextButton(nextText(home, other != null && other.getName() != null ? other.getName() : LanguageModLoader.getValue("competitions_unnamed_club"),
                        next.getMatchDateTime().format(dateFormatter)), CompetitionUi.PRIMARY);
                UiTooltips.tip(primary, "tip_uxp_league_next");
                primary.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        if (menuManager != null) {
                            menuManager.showMatchPreview(next);
                        }
                    }
                });
            } else {
                primary = null;
                bar.add(CompetitionUi.dim(LanguageModLoader.getValue("uxp_league_season_done"))).left();
            }
        } else {
            League home = com.rndmodgames.futtoboru.engine.season.Leagues.of(currentGame, own);
            if (home == null || home == selectedLeague) {
                return;
            }
            primary = new VisTextButton(LanguageModLoader.format("uxp_league_back_to_mine", home.getName() != null ? home.getName()
                    : LanguageModLoader.getValue("competitions_unnamed_league")), CompetitionUi.PRIMARY);
            UiTooltips.tip(primary, "tip_uxp_league_back");
            primary.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    selectedLeague = home;
                    updateDynamicComponents();
                }
            });
        }
        if (primary != null) {
            primary.setName(NEXT_FIXTURE_NAME);
            bar.add(primary).left();
        }
        if (mine) { // where the club stands
            for (LeagueTableData.Row r : stage != null ? LeagueTableData.rows(currentGame, stage.rows(), own)
                    : LeagueTableData.rows(selectedLeague, own,
                            com.rndmodgames.futtoboru.engine.season.Leagues.competitionIdOf(currentGame, selectedLeague))) {
                if (r.own()) {
                    int clubs = stage != null ? stage.clubs().size() : selectedLeague.getLeagueClubs().size();
                    bar.add(CompetitionUi.dim(LanguageModLoader.format("uxp_league_your_row", r.position(), clubs, r.points())))
                            .left();
                    break;
                }
            }
        }
        contentTable.add(bar).padLeft(pad).padTop(UiTheme.space("sm")).left().fill(false, false).row();
    }

    /** UXP-06: the division's top scorers beside the table (the Statistics view keeps the full list) */
    private void addScorers(float pad) {
        LocalDate today = currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null;
        LeagueStatsData.Stats stats = LeagueStatsData.of(selectedLeague, today);
        VisTable box = new VisTable();
        box.setName(SCORERS_NAME);
        box.top().left();
        box.add(CompetitionUi.heading(LanguageModLoader.getValue("stats_scorers"))).colspan(3).growX().padBottom(UiTheme.space("xs")).row();
        if (stats.scorers().isEmpty()) {
            box.add(CompetitionUi.dim(LanguageModLoader.getValue("uxp_league_no_scorers"))).colspan(3).left().row();
        } else {
            int n = 0;
            for (LeagueStatsData.Scorer sc : stats.scorers()) {
                if (n++ >= SIDE_SCORERS) {
                    break;
                }
                box.add(new WrapLabel(sc.name())).left().growX().padRight(UiTheme.space("sm"));
                box.add(sc.club() != null ? ownLabel(sc.club(), Align.left) : new WrapLabel("")).left().width(UiTheme.size("col.club"))
                        .padRight(UiTheme.space("sm"));
                box.add(new WrapLabel(String.valueOf(sc.goals()), Align.right)).right().row();
            }
        }
        into.add(box).padLeft(pad).fill(false, false).left().growX().row();
    }

    /** how many top scorers the side column lists */
    private static final int SIDE_SCORERS = 5;

    /** the latest results and the upcoming fixtures (Latest results G-03: each score opens its result and report) */
    private void addResultsAndFixtures(float pad, float gap) {
        List<Match> latestResults = getLatestResults(selectedLeague);
        if (!latestResults.isEmpty()) {
            VisTable results = new VisTable();
            results.setName(RESULTS_NAME);
            results.top().left();
            results.add(CompetitionUi.heading(LanguageModLoader.getValue("league_latest_results"))).growX().padBottom(UiTheme.space("xs")).row();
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
                results.add(row).padTop(UiTheme.space("xxs")).left().row();
            }
            into.add(results).padLeft(pad).padTop(gap).fill(false, false).left().row();
        }

        List<Match> upcomingMatches = getUpcomingMatches(selectedLeague);
        if (!upcomingMatches.isEmpty()) {
            VisTable fixtures = new VisTable();
            fixtures.top().left();
            fixtures.add(CompetitionUi.heading(LanguageModLoader.getValue("league_upcoming"))).growX().padBottom(UiTheme.space("xs")).row();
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
                    fixtures.add(row).padTop(UiTheme.space("xxs")).left().row();
                    count++;
                }
            }
            into.add(fixtures).padLeft(pad).padTop(gap).fill(false, false).left().row();
        }
    }

    /** a club name as a link to its page (UXP-06), in the accent when it is the player's club; plain without a menu */
    private VisLabel ownLabel(Club club, int align) {
        String name = club.getName() != null ? club.getName() : LanguageModLoader.getValue("competitions_unnamed_club");
        Club own = currentGame != null ? currentGame.getCurrentClub() : null;
        boolean mine = own != null && own == club;
        VisLabel label;
        if (menuManager != null) {
            label = new EntityLink(name, () -> EntityLink.openClub(menuManager, club), mine ? "accent" : "text.primary");
        } else {
            label = new WrapLabel(name, align);
            if (mine) {
                label.setColor(UiTheme.color("accent"));
            }
        }
        label.setAlignment(align);
        label.setEllipsis(true);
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

