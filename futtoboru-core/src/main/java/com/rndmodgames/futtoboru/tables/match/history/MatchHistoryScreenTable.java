package com.rndmodgames.futtoboru.tables.match.history;

import java.time.format.DateTimeFormatter;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryData.Column;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryData.Row;
import com.rndmodgames.futtoboru.tables.recruitment.ListControls;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Match History Screen Table v1
 * 
 * Displays all played matches with scores and allows clicking to view details. QOL-13: a click on Date or Opponent
 * sorts, a filter row keeps one competition, home or away, and one result (the shared {@link ListControls}, the
 * data work {@link MatchHistoryData}); the choices stay for the session.
 * 
 * sources:
 *      - https://cdn.footballmanager.com/site/inline-images/Watford_%20Supporters.png
 *      - https://content.invisioncic.com/Msigames/monthly_2021_01/Example01.jpg.657daeda224e917f2763020b2c0e443e.jpg
 *      - https://fminside.net/resources/uploads/img/Home-screen-2-1536x932.png
 * 
 * @author Geomancer86
 */
public class MatchHistoryScreenTable extends VisTable {

    //
    Futtoboru game;
    private MainMenuManager mainMenuManager;
    
    // Dynamic Club
    private Club currentClub;
    
    // Selected match for viewing details
    private Match selectedMatch;
    
    /** CONT-07: actor name of a continental tie's competition cell (badge and name), for layout tests */
    public static final String CONTINENTAL_CELL_NAME = "history-continental";

    /** date, competition, opponent, ground, score, result, watch again */
    private static final int COLUMNS = 7;
    /** the ground filter's words: any, home, away (also the Ground column's words) */
    private static final String[] GROUND_KEYS = { "history_filter_any_ground", "history_home", "history_away" };
    /** the result filter's words: any, won, drawn, lost (also the Result column's words) */
    private static final String[] RESULT_KEYS = { "history_filter_any_result", "history_filter_won",
            "history_filter_drawn", "history_filter_lost" };

    /** QOL-13: sort (newest first) and filters, kept while the screen lives (the session) */
    private final ListControls<Column> controls = new ListControls<>(Column.DATE,
            MatchHistoryData::defaultDescending, false);
    private String competition;
    private MatchHistoryData.Venue venue;
    private MatchHistoryData.Result result;
    /** UXP-22: the season shown (its start year), null = every season; kept for the session */
    private Integer season;

    /** UXP-22: actor names of the primary action, its why line, the record lines, the season bar (tests) */
    public static final String PRIMARY_NAME = "history-primary";
    public static final String PRIMARY_WHY_NAME = "history-primary-why";
    public static final String COMPETITION_RECORDS_NAME = "history-competition-records";
    public static final String SEASON_BOX_NAME = "history-season";

    // Dynamic Components
    VisTable mainTable = new VisTable(true);
    
    public MatchHistoryScreenTable(Game parent) {
        
        //
        super(true);
        
        this.game = (Futtoboru) parent;
    }
    
    public void setMainMenuManager(MainMenuManager mainMenuManager) {
        this.mainMenuManager = mainMenuManager;
    }
    
    // 
    public void updateDynamicComponents() {
        
        // Refresh current club reference from game state
        if (game != null && game.getSession().getGame() != null) {
            Club refreshedClub = game.getSession().getGame().getCurrentClub();
            if (refreshedClub != null && (currentClub == null || !refreshedClub.getId().equals(currentClub.getId()))) {
                currentClub = refreshedClub;
            }
        }
        
        if (currentClub == null) {
            this.clear();
            this.add(LanguageModLoader.getValue("match_no_club"));
            return;
        }

        this.clear();
        
        if (currentClub.getPlayedMatches() == null || currentClub.getPlayedMatches().isEmpty()) {
            // UXP-22: an empty state says what fills the list and where the next match is
            this.top().left();
            this.row();
            this.add(new com.rndmodgames.futtoboru.ui.EmptyState(LanguageModLoader.getValue("match_none_played"),
                    LanguageModLoader.getValue("uxp22_history_none_why"), null, null)).top().left()
                    .pad(UiTheme.space("sm"));
            return;
        }
        
        SaveGame save = game.getSession().getGame();
        List<Row<Match>> all = new ArrayList<>();
        for (Match match : currentClub.getPlayedMatches()) {
            Row<Match> row = row(save, match);
            if (row != null) {
                all.add(row);
            }
        }
        List<String> competitions = MatchHistoryData.competitions(all);
        if (competition != null && !competitions.contains(competition)) {
            competition = null;
        }
        // UXP-22: the seasons played, newest first, from the club's own calendar
        List<Integer> seasons = new ArrayList<>();
        for (Row<Match> r : all) {
            Integer sn = seasonOf(r);
            if (sn != null && !seasons.contains(sn)) {
                seasons.add(sn);
            }
        }
        seasons.sort(java.util.Comparator.reverseOrder());
        if (season != null && !seasons.contains(season)) {
            season = null;
        }
        List<Row<Match>> inSeason = new ArrayList<>();
        for (Row<Match> r : all) {
            if (season == null || season.equals(seasonOf(r))) {
                inSeason.add(r);
            }
        }

        // Header
        this.row().padTop(UiTheme.space("sm")).padBottom(UiTheme.space("sm"));
        VisLabel headerLabel = new WrapLabel(LanguageModLoader.getValue("match_history_title"));
        headerLabel.setFontScale(UiTheme.fontScale("title"));
        this.add(headerLabel).colspan(COLUMNS).left().padBottom(UiTheme.space("xs")); // U-20 polish: left, like every title
        addPrimary(all);

        // QOL-13: the filter row (competition, ground, result), remembered for the session
        Runnable refresh = this::updateDynamicComponents;
        VisTable bar = ListControls.bar();
        bar.setName(SEASON_BOX_NAME);
        if (seasons.size() > 1) { // UXP-22: the season, newest first
            List<String> seasonNames = new ArrayList<>();
            seasonNames.add(LanguageModLoader.getValue("uxp22_history_every_season"));
            for (Integer sn : seasons) {
                seasonNames.add(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonName(currentClub, sn));
            }
            ListControls.choice(bar, "uxp22_history_season", seasonNames, season == null ? 0 : seasons.indexOf(season) + 1,
                    i -> season = i == 0 ? null : seasons.get(i - 1), refresh);
        }
        List<String> names = new ArrayList<>();
        names.add(LanguageModLoader.getValue("list_filter_every_competition"));
        names.addAll(competitions);
        ListControls.choice(bar, "list_filter_competition", names,
                competition == null ? 0 : competitions.indexOf(competition) + 1,
                i -> competition = i == 0 ? null : competitions.get(i - 1), refresh);
        ListControls.choice(bar, "history_filter_ground", keys(GROUND_KEYS),
                venue == null ? 0 : venue.ordinal() + 1,
                i -> venue = i == 0 ? null : MatchHistoryData.Venue.values()[i - 1], refresh);
        ListControls.choice(bar, "history_filter_result", keys(RESULT_KEYS),
                result == null ? 0 : result.ordinal() + 1,
                i -> result = i == 0 ? null : MatchHistoryData.Result.values()[i - 1], refresh);
        this.row();
        this.add(bar).colspan(COLUMNS).left().padBottom(UiTheme.space("xs"));

        List<Row<Match>> shown = MatchHistoryData.apply(inSeason, controls.column(), controls.descending(), competition,
                venue, result);
        if (!inSeason.isEmpty()) { // UXP-22: the record of each competition of the season shown
            this.row();
            this.add(competitionRecords(inSeason)).colspan(COLUMNS).left().growX().padBottom(UiTheme.space("sm"));
        }
        if (com.rndmodgames.futtoboru.ui.UiScale.isWide() && !shown.isEmpty()) {
            // RES-03a: from 1600 design pixels the record of the matches listed stands above them, one card per figure
            this.row();
            this.add(recordStrip(shown)).colspan(COLUMNS).growX().padBottom(UiTheme.space("sm"));
        }

        // Column headers: date and opponent sort
        this.row().padBottom(UiTheme.space("xs"));
        this.add(controls.heading("history_date", Column.DATE, refresh)).width(UiTheme.size("col.long")).left();
        this.add(new WrapLabel(LanguageModLoader.getValue("history_competition"))).width(UiTheme.size("col.wide")).left();
        this.add(controls.heading("history_opponent", Column.OPPONENT, refresh)).expandX().fillX().left();
        this.add(new WrapLabel(LanguageModLoader.getValue("history_ground"))).width(UiTheme.size("col.value")).left();
        this.add(new WrapLabel(LanguageModLoader.getValue("history_score"))).width(UiTheme.size("col.value")).center();
        this.add(new WrapLabel(LanguageModLoader.getValue("history_result"))).width(UiTheme.size("col.value")).left();
        UiFit.pinRight(this.add(new WrapLabel("")).minWidth(UiTheme.size("col.number"))); // QOL2-U2: room for "Watch again"

        // Separator
        this.row();
        this.addSeparator().colspan(COLUMNS);

        if (shown.isEmpty()) {
            this.row();
            this.add(ListControls.noneLine("history_filter_none")).colspan(COLUMNS).left().growX();
            return;
        }

        // Date formatter
        DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language, not the machine's

        // Display matches
        for (Row<Match> r : shown) {
            Match match = r.ref();

            // Date
            this.row().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs"));
            String matchDate = r.date() != null
                ? r.date().format(dateFormatter)
                : LanguageModLoader.getValue("unknown");
            VisLabel dateLabel = matchLink(matchDate, match);
            dateLabel.setColor(UiTheme.color("text.secondary"));
            this.add(dateLabel).width(UiTheme.size("col.long")).left();
            VisLabel comp = competitionLink(r.competition(), match);
            comp.setEllipsis(true);
            if (com.rndmodgames.futtoboru.engine.schedule.FixtureTags.isContinental(match)) {
                // CONT-07: a continental tie carries its badge before the competition's name
                VisTable cell = new VisTable();
                cell.add(com.rndmodgames.futtoboru.ui.FixtureTagBadge.badge(
                        com.rndmodgames.futtoboru.engine.schedule.FixtureTags.Tag.CONTINENTAL))
                        .left().padRight(UiTheme.space("xs")).minWidth(UiTheme.space("none"));
                cell.add(comp).left().growX().minWidth(UiTheme.space("none"));
                cell.setName(CONTINENTAL_CELL_NAME);
                this.add(cell).width(UiTheme.size("col.wide")).left();
            } else {
                this.add(comp).width(UiTheme.size("col.wide")).left();
            }

            // Opponent, score and result open the match result and report (G-03)
            VisLabel opponent = opponentLink(r.opponent(), match); // UXP-22: the club, its page
            opponent.setName("history-row");
            this.add(opponent).expandX().fillX().left();
            this.add(new WrapLabel(LanguageModLoader.getValue(r.home() ? GROUND_KEYS[1] : GROUND_KEYS[2])))
                    .width(UiTheme.size("col.value")).left();
            int homeGoals = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
            int awayGoals = match.getAwayGoals() != null ? match.getAwayGoals() : 0;
            this.add(matchLink(homeGoals + " - " + awayGoals, match)).width(UiTheme.size("col.value")).center();
            this.add(new WrapLabel(LanguageModLoader.getValue(RESULT_KEYS[r.result().ordinal() + 1])))
                    .width(UiTheme.size("col.value")).left();
            // F-07: a match the ECS engine played can be watched again
            if (com.rndmodgames.futtoboru.engine.FuttoboruGameEngine.canWatchAgain(match)) {
                VisTextButton again = new VisTextButton(LanguageModLoader.getValue("history_watch_again"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(again, "tip_ux_history_watch_again");
                again.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        if (mainMenuManager != null) {
                            mainMenuManager.watchAgain(match);
                        }
                    }
                });
                UiFit.pinRight(this.add(again).minWidth(UiTheme.size("col.number")).padLeft(UiTheme.space("xs")));
            } else {
                this.add();
            }
        }
    }

    /** UXP-22: the club's season (start year) of a row, null for a match without a date */
    private Integer seasonOf(Row<Match> r) {
        return r.date() == null ? null
                : com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(currentClub, r.date().toLocalDate());
    }

    /** UXP-22: the club's goals and the opponent's in a played match */
    private int goalsFor(Row<Match> r) {
        Integer g = r.home() ? r.ref().getHomeGoals() : r.ref().getAwayGoals();
        return g != null ? g : 0;
    }

    private int goalsAgainst(Row<Match> r) {
        Integer g = r.home() ? r.ref().getAwayGoals() : r.ref().getHomeGoals();
        return g != null ? g : 0;
    }

    /**
     * UXP-22: the primary action: open the last match (its goals with minutes and report), with the result in the
     * button and a why line under it.
     */
    private void addPrimary(List<Row<Match>> all) {
        Row<Match> last = MatchHistoryData.latest(all);
        if (last == null) {
            return;
        }
        Match match = last.ref();
        String score = goalsFor(last) + " - " + goalsAgainst(last); // our goals first
        String date = last.date() != null ? GameFormat.mediumDate(last.date().toLocalDate())
                : LanguageModLoader.getValue("unknown");
        VisTextButton primary = new VisTextButton(LanguageModLoader.format("uxp22_history_primary",
                LanguageModLoader.getValue(RESULT_KEYS[last.result().ordinal() + 1]), score, last.opponent(), date),
                com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.PRIMARY);
        primary.setName(PRIMARY_NAME);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(primary, "tip_uxp22_history_primary");
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                viewMatchDetails(match);
            }
        });
        this.row();
        this.add(primary).colspan(COLUMNS).left().padBottom(UiTheme.space("xxs"));
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("uxp22_history_primary_why"));
        why.setName(PRIMARY_WHY_NAME);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        this.row();
        this.add(why).colspan(COLUMNS).left().growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("sm"));
    }

    /** UXP-22: one line per competition of the rows: its name (a link) and played, won, drawn, lost, goals */
    private VisTable competitionRecords(List<Row<Match>> rows) {
        VisTable box = new VisTable(true);
        box.setName(COMPETITION_RECORDS_NAME);
        box.defaults().left();
        for (String name : MatchHistoryData.competitions(rows)) {
            List<Row<Match>> ofIt = MatchHistoryData.ofCompetition(rows, name);
            MatchHistoryData.Tally t = MatchHistoryData.tally(ofIt, this::goalsFor, this::goalsAgainst);
            box.add(competitionLink(name, ofIt.get(0).ref())).width(UiTheme.size("col.wide")).left();
            VisLabel line = new WrapLabel(LanguageModLoader.format("uxp22_history_record", t.played(), t.won(),
                    t.drawn(), t.lost(), t.goalsFor(), t.goalsAgainst()));
            line.setColor(UiTheme.color("text.secondary"));
            box.add(line).left().growX().minWidth(UiTheme.space("none")).row();
        }
        return box;
    }

    /** UXP-22: the competition's name as a link to its page when the game knows it, else plain text */
    private VisLabel competitionLink(String name, Match match) {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        Long id = match.getCompetitionId();
        if (save != null && id != null && match.getMatchType() != null && match.getMatchType() != Match.FRIENDLY_MATCH) {
            for (com.rndmodgames.futtoboru.data.League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(save)) {
                if (league != null && id.equals(league.getId())) {
                    return com.rndmodgames.futtoboru.tables.widgets.EntityLink.toLeague(mainMenuManager, league, name);
                }
            }
            if (save.getAllCups() != null) {
                for (com.rndmodgames.futtoboru.data.Competition cup : save.getAllCups()) {
                    if (cup != null && id.equals(cup.getId())) {
                        return com.rndmodgames.futtoboru.tables.widgets.EntityLink.toCup(mainMenuManager, cup, name);
                    }
                }
            }
        }
        VisLabel plain = new WrapLabel(name);
        plain.setColor(UiTheme.color("text.secondary"));
        return plain;
    }

    /** UXP-22: the opponent's name as a link to his club; the score still opens the match */
    private VisLabel opponentLink(String name, Match match) {
        com.rndmodgames.futtoboru.system.SaveGame save = game.getSession().getGame();
        Long id = currentClub.getId().equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId();
        Club other = save != null ? save.getClubById(id) : null;
        return other != null ? com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(mainMenuManager, other, name)
                : matchLink(name, match);
    }

    /** RES-03a: played, won, drawn, lost, goals for and against of the rows shown, one card each across the width */
    private VisTable recordStrip(List<Row<Match>> rows) {
        int[] n = new int[3];
        int forGoals = 0;
        int againstGoals = 0;
        for (Row<Match> r : rows) {
            n[r.result().ordinal()]++;
            int h = r.ref().getHomeGoals() != null ? r.ref().getHomeGoals() : 0;
            int a = r.ref().getAwayGoals() != null ? r.ref().getAwayGoals() : 0;
            forGoals += r.home() ? h : a;
            againstGoals += r.home() ? a : h;
        }
        VisTable strip = new VisTable(true);
        strip.setName("history-record");
        String[] words = { "res03a_played", RESULT_KEYS[1], RESULT_KEYS[2], RESULT_KEYS[3], "res03a_goals_for",
                "res03a_goals_against" };
        String[] figures = { String.valueOf(rows.size()), String.valueOf(n[0]), String.valueOf(n[1]),
                String.valueOf(n[2]), String.valueOf(forGoals), String.valueOf(againstGoals) };
        for (int i = 0; i < words.length; i++) {
            VisTable card = new VisTable();
            card.setBackground(com.rndmodgames.futtoboru.tables.competitions.CompetitionUi.card());
            card.pad(UiTheme.space("sm"));
            VisLabel figure = new WrapLabel(figures[i], com.badlogic.gdx.utils.Align.center);
            figure.setFontScale(UiTheme.fontScale("title"));
            figure.setColor(UiTheme.color("text.heading"));
            card.add(figure).growX().row();
            VisLabel word = new WrapLabel(LanguageModLoader.getValue(words[i]), com.badlogic.gdx.utils.Align.center);
            word.setColor(UiTheme.color("text.secondary"));
            card.add(word).growX();
            strip.add(card).growX().uniformX().top();
        }
        return strip;
    }

    /** QOL-13: one played match as a row of the pure list data; null when a club is missing. */
    private Row<Match> row(SaveGame save, Match match) {
        if (match == null || save == null) {
            return null;
        }
        Club homeClub = save.getClubById(match.getHomeClubId());
        Club awayClub = save.getClubById(match.getAwayClubId());
        if (homeClub == null || awayClub == null) {
            Log.error(Log.UI_MATCH, "MatchHistoryScreenTable", "Could not find clubs for match");
            return null;
        }
        boolean home = currentClub.getId().equals(homeClub.getId());
        int homeGoals = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
        int awayGoals = match.getAwayGoals() != null ? match.getAwayGoals() : 0;
        boolean friendly = match.getMatchType() == null || match.getMatchType() == Match.FRIENDLY_MATCH;
        String name = friendly ? null : HomeDashboard.competitionName(save, match.getCompetitionId());
        String competitionName = name != null ? name
                : LanguageModLoader.getValue(friendly ? "list_filter_friendly" : "unknown");
        return new Row<>(match, match.getMatchDateTime(), (home ? awayClub : homeClub).getName(), competitionName,
                home, MatchHistoryData.resultOf(home, homeGoals, awayGoals));
    }

    private static List<String> keys(String[] keys) {
        List<String> out = new ArrayList<>();
        for (String k : keys) {
            out.add(LanguageModLoader.getValue(k));
        }
        return out;
    }
    /**
     * A link that opens the match. A LinkLabel without its own listener opens its text as a web address (VisUI's
     * default), so the row's links used to send "Preston North End" to the browser as well.
     */
    private VisLabel matchLink(String text, Match match) {
        // U-20 polish: a plain label in the body font and text colour (a LinkLabel is drawn small and dim by the
        // theme), clickable with the hand cursor; the row's hover band shows it can be clicked
        VisLabel link = new WrapLabel(text);
        link.setColor(UiTheme.color("text.primary"));
        link.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
        link.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
            @Override
            public void clicked(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y) {
                viewMatchDetails(match);
            }

            @Override
            public void enter(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y, int pointer,
                    Actor fromActor) {
                super.enter(event, x, y, pointer, fromActor);
                if (pointer == -1 && com.badlogic.gdx.Gdx.graphics != null) {
                    com.badlogic.gdx.Gdx.graphics.setSystemCursor(com.badlogic.gdx.graphics.Cursor.SystemCursor.Hand);
                }
            }

            @Override
            public void exit(com.badlogic.gdx.scenes.scene2d.InputEvent event, float x, float y, int pointer,
                    Actor toActor) {
                super.exit(event, x, y, pointer, toActor);
                if (pointer == -1 && com.badlogic.gdx.Gdx.graphics != null) {
                    com.badlogic.gdx.Gdx.graphics.setSystemCursor(com.badlogic.gdx.graphics.Cursor.SystemCursor.Arrow);
                }
            }
        });
        return link;
    }

    /**
     * View match details by navigating to match result screen
     */
    private void viewMatchDetails(Match match) {
        if (match == null || mainMenuManager == null) {
            return;
        }
        
        selectedMatch = match;

        // G-03: the result screen shows this match, its goals with minutes and its report
        mainMenuManager.showMatchResult(match);
    }

    public Club getCurrentClub() {
        return currentClub;
    }

    public void setCurrentClub(Club currentClub) {
        this.currentClub = currentClub;
    }
    
    public Match getSelectedMatch() {
        return selectedMatch;
    }
}