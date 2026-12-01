package com.rndmodgames.futtoboru.tables.match.result;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.match.watch.MatchStatsTable;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.engine.simulation.GoalMinutes;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.GroundArt;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Match Result Screen Table v1
 *
 *  - Shown right after the player's match is played (the top bar), or for any played match picked in Match History,
 *    a cup's schedule or a league's latest results (G-03: AI matches too)
 *
 *  - Displays match details: teams, score, date, attendance, venue; the goals with their minutes in order with the
 *    half-time line, and the match report (headline and paragraph, {@link MatchReport})
 *
 * @author Geomancer86
 */
public class MatchResultScreenTable extends VisTable {

    //
    Futtoboru game;

    /** The match to show; null = the current club's latest played match (the one just played). */
    private Match selectedMatch;

    //
    public MatchResultScreenTable(Game parent) {

        //
        super(true);

        this.game = (Futtoboru) parent;
    }

    /** G-03: show this played match (null: the current club's latest). */
    public void setSelectedMatch(Match match) {
        this.selectedMatch = match;
        this.olderEngineNote = false;
        this.ticker = null;
    }

    // ------------------------------------------------------------------ CMP-01: the minute ticker

    /** Set by Play match: the next build tells the result minute by minute before the report. */
    private boolean tickerNext;
    private MinuteTicker ticker;
    private VisLabel tickerScore;
    private VisLabel tickerMinute;
    private VisTable tickerLines;
    private int tickerLinesShown;

    /** CMP-01: the next build (the match just played) starts with the minute ticker. */
    public void playTickerNext() {
        this.tickerNext = true;
    }

    /** @return true while the ticker runs (tests and the top bar) */
    public boolean tickerRunning() {
        return ticker != null && !ticker.finished();
    }

    /** CMP-01: one press: the final score and the report. */
    public void skipTicker() {
        if (ticker != null) {
            ticker.skip();
            ticker = null;
            updateDynamicComponents();
        }
    }

    private static List<MinuteTicker.Goal> tickerGoals(MatchReport report) {
        List<MinuteTicker.Goal> out = new ArrayList<>();
        for (MatchReport.GoalLine g : report.getGoals()) {
            out.add(new MinuteTicker.Goal(g.minute(), g.home(), g.scorer()));
        }
        return out;
    }

    private void buildTicker(Club homeClub, Club awayClub) {
        float column = CompetitionUi.PARAGRAPH_WIDTH + UiTheme.space("lg") * 4;
        VisTable card = new VisTable();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("md"));
        VisTable scoreTable = new VisTable();
        VisLabel homeLabel = CompetitionUi.title(homeClub.getName());
        homeLabel.setAlignment(Align.right);
        homeLabel.setEllipsis(true);
        scoreTable.add(homeLabel).width(UiTheme.size("col.club")).right();
        tickerScore = new VisLabel("", Align.center);
        tickerScore.setFontScale(UiTheme.fontScale("display"));
        scoreTable.add(tickerScore).width(UiTheme.size("col.long")).center();
        VisLabel awayLabel = CompetitionUi.title(awayClub.getName());
        awayLabel.setEllipsis(true);
        scoreTable.add(awayLabel).width(UiTheme.size("col.club")).left();
        card.add(scoreTable).center().row();
        tickerMinute = new VisLabel("");
        tickerMinute.setColor(UiTheme.color("text.heading"));
        card.add(tickerMinute).center().padTop(UiTheme.space("xs")).row();
        tickerLines = new VisTable(true);
        tickerLinesShown = 0;
        card.add(tickerLines).center().padTop(UiTheme.space("sm")).row();
        VisTextButton skip = new VisTextButton(LanguageModLoader.getValue("ticker_skip"), UiTheme.style("button.primary"));
        skip.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                skipTicker();
            }
        });
        card.add(skip).center().padTop(UiTheme.space("md")).row();
        this.row().padTop(UiTheme.space("md"));
        this.add(card).width(column).row();
        refreshTicker();
    }

    private void refreshTicker() {
        if (ticker == null || tickerScore == null) {
            return;
        }
        tickerScore.setText(ticker.homeScore() + " - " + ticker.awayScore());
        int minute = ticker.minute();
        tickerMinute.setText(minute >= ticker.length() ? LanguageModLoader.getValue("ticker_full_time")
                : minute == MinuteTicker.HALF ? LanguageModLoader.getValue("ticker_half_time")
                : LanguageModLoader.format("ticker_minute", minute));
        List<MinuteTicker.Goal> shown = ticker.shown();
        for (int i = tickerLinesShown; i < shown.size(); i++) {
            MinuteTicker.Goal g = shown.get(i);
            String scorer = g.scorer() != null ? g.scorer() : LanguageModLoader.getValue("match_scorer_unknown");
            String minuteText = LanguageModLoader.format("match_goal_minute", g.minute());
            tickerLines.add(new VisLabel(g.home() ? scorer + "  " + minuteText : "")).width(UiTheme.size("col.club")).right();
            tickerLines.add(new VisLabel(g.home() ? "" : minuteText + "  " + scorer)).width(UiTheme.size("col.club")).left().row();
        }
        tickerLinesShown = shown.size();
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        if (ticker != null) {
            ticker.advance(delta);
            if (ticker.finished()) {
                ticker = null;
                updateDynamicComponents(); // the final score is the report's header
            } else {
                refreshTicker();
            }
        }
    }

    @Override
    protected void setStage(com.badlogic.gdx.scenes.scene2d.Stage stage) {
        super.setStage(stage);
        if (stage == null) {
            ticker = null; // left the screen: the next visit shows the report
        }
    }

    /** F-07: show "played with an older engine" over the report; cleared by the next {@link #setSelectedMatch}. */
    public void setOlderEngineNote(boolean note) {
        this.olderEngineNote = note;
    }

    private boolean olderEngineNote;

    public Match getSelectedMatch() {
        return selectedMatch;
    }

    /** The match this screen shows now. */
    Match matchToShow() {
        if (selectedMatch != null) {
            return selectedMatch;
        }
        Club currentClub = game.getSession().getGame().getCurrentClub();
        if (currentClub == null || currentClub.getPlayedMatches() == null || currentClub.getPlayedMatches().isEmpty()) {
            return null;
        }
        // the most recently played match (last in chronological order)
        return currentClub.getPlayedMatches().get(currentClub.getPlayedMatches().size() - 1);
    }

    //
    public void updateDynamicComponents() {

        //
        this.clear();
        this.top();

        Match match = matchToShow();
        if (match == null) {
            this.add(LanguageModLoader.getValue("match_no_results"));
            return;
        }

        // Get clubs
        Club homeClub = game.getSession().getGame().getClubById(match.getHomeClubId());
        Club awayClub = game.getSession().getGame().getClubById(match.getAwayClubId());

        if (homeClub == null || awayClub == null) {
            this.add(LanguageModLoader.getValue("match_load_error"));
            Log.error(Log.UI_MATCH, "MatchResultScreenTable", "Home or away club not found for match");
            return;
        }

        MatchReport report = MatchReport.of(game.getSession().getGame(), match);

        // CMP-01: right after Play match the score builds minute by minute first (stored goal minutes only)
        if (tickerNext) {
            tickerNext = false;
            ticker = report.isMinutesKnown() ? new MinuteTicker(tickerGoals(report)) : null;
        }
        if (ticker != null && !ticker.finished()) {
            buildTicker(homeClub, awayClub);
            return;
        }
        ticker = null;

        // Format date
        DateTimeFormatter dateFormatter = GameFormat.formatter(GameFormat.MEDIUM); // U-12: the game language, not the machine's
        DateTimeFormatter timeFormatter = GameFormat.formatter(GameFormat.TIME);
        String matchDate = match.getMatchDateTime() != null ? match.getMatchDateTime().format(dateFormatter) : LanguageModLoader.getValue("unknown");
        String matchTime = match.getMatchDateTime() != null ? match.getMatchDateTime().format(timeFormatter) : LanguageModLoader.getValue("unknown");

        // U-20 lane C: a header card: both clubs (kit swatch, name) either side of the score in the display role,
        // the result line and the date under it
        float column = CompetitionUi.PARAGRAPH_WIDTH + UiTheme.space("lg") * 4;
        int homeGoals = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
        int awayGoals = match.getAwayGoals() != null ? match.getAwayGoals() : 0;
        java.time.LocalDate day = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null;
        VisTable card = new VisTable();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("md"));
        VisTable scoreTable = new VisTable();
        VisLabel homeLabel = CompetitionUi.title(homeClub.getName());
        homeLabel.setAlignment(Align.right);
        homeLabel.setEllipsis(true);
        scoreTable.add(homeLabel).width(UiTheme.size("col.club")).right();
        scoreTable.add(swatch(MatchPreviewScreenTable.kitColour(homeClub, day))).size(UiTheme.size("preview.chip")).padLeft(UiTheme.space("xs"));
        VisLabel scoreLabel = new VisLabel(homeGoals + " - " + awayGoals, Align.center);
        scoreLabel.setFontScale(UiTheme.fontScale("display"));
        scoreTable.add(scoreLabel).width(UiTheme.size("col.long")).center();
        scoreTable.add(swatch(MatchPreviewScreenTable.kitColour(awayClub, day))).size(UiTheme.size("preview.chip")).padRight(UiTheme.space("xs"));
        VisLabel awayLabel = CompetitionUi.title(awayClub.getName());
        awayLabel.setEllipsis(true);
        scoreTable.add(awayLabel).width(UiTheme.size("col.club")).left();
        card.add(scoreTable).center().row();

        // Result
        String result;
        if (match.getHomeGoals() != null && match.getAwayGoals() != null) {
            if (match.getHomeGoals() > match.getAwayGoals()) {
                result = LanguageModLoader.format("match_won", homeClub.getName());
            } else if (match.getAwayGoals() > match.getHomeGoals()) {
                result = LanguageModLoader.format("match_won", awayClub.getName());
            } else {
                result = LanguageModLoader.getValue("match_draw");
            }
        } else {
            result = LanguageModLoader.getValue("match_no_result");
        }
        VisLabel resultLabel = new VisLabel(result);
        resultLabel.setColor(UiTheme.color("text.heading"));
        card.add(resultLabel).center().padTop(UiTheme.space("xs")).row();
        card.add(CompetitionUi.dim(LanguageModLoader.format("match_date_time", matchDate, matchTime))).center()
            .padTop(UiTheme.space("xxs")).row();
        this.row().padTop(UiTheme.space("md"));
        this.add(card).width(column).row();

        // Details: ground, type, attendance, capacity. P2-14: the ground played at is the match's neutral
        // venue (a cup semi-final or final), else the home club's, shown with its picture
        Stadium ground = NeutralVenues.stadiumOf(match, game.getSession().getGame());
        VisTable details = new VisTable();
        details.defaults().padTop(UiTheme.space("xxs"));
        String venueName = ground != null && ground.getName() != null
            ? ground.getName()
            : LanguageModLoader.getValue("match_unknown_ground");
        if (NeutralVenues.isNeutral(match)) {
            venueName += " " + LanguageModLoader.getValue("ground_neutral_suffix");
        }
        String matchType = match.getMatchType() != null && match.getMatchType() == Match.FRIENDLY_MATCH
            ? LanguageModLoader.getValue("match_type_friendly")
            : LanguageModLoader.getValue("match_type_competition");
        String attendance = match.getAttendance() != null ? GameFormat.integer(match.getAttendance()) : LanguageModLoader.getValue("unknown");
        VisTable facts = new VisTable();
        facts.top().left();
        addFact(facts, LanguageModLoader.getValue("match_venue"), venueName);
        addFact(facts, LanguageModLoader.getValue("match_type_label"), matchType);
        addFact(facts, LanguageModLoader.getValue("match_attendance"), attendance);
        if (ground != null && ground.getCapacity() != null) {
            addFact(facts, LanguageModLoader.getValue("match_capacity"), GameFormat.integer(ground.getCapacity()));
        }
        // P2-14: who took the gate at a neutral ground (1888-89: the Football Association)
        if (NeutralVenues.isNeutral(match)) {
            NeutralVenues.Gate gate = NeutralVenues.gateOf(match, game.getSession().getGame());
            addFact(facts, LanguageModLoader.getValue("match_gate"), LanguageModLoader.getValue(gate == NeutralVenues.Gate.ASSOCIATION ? "match_gate_association"
                    : gate == NeutralVenues.Gate.SHARED ? "match_gate_shared" : "match_gate_home"));
        }
        details.add(game.getGroundArt().picture(GroundArt.groundId(ground), true, UiTheme.size("art.thumb.w"),
                UiTheme.size("art.thumb.h"))).top().padRight(UiTheme.space("md"));
        details.add(facts).top().left().growX();
        this.add(details).width(column).padTop(UiTheme.space("sm")).row();

        // PT-C02b: why it went so (both sides, when the match stored its causes) and the men hurt
        VisTable why = whyTable(match, homeClub, awayClub);
        if (why != null) {
            this.add(CompetitionUi.heading(LanguageModLoader.getValue("match_why_heading"))).width(column).padTop(UiTheme.space("md")).row();
            this.add(why).width(column).padTop(UiTheme.space("xs")).row();
        }

        // Goals (G-03): both sides in minute order, the half-time line between the halves
        this.add(CompetitionUi.heading(LanguageModLoader.getValue("match_goals_heading"))).width(column).padTop(UiTheme.space("md")).row();
        this.add(goalsTable(report)).padTop(UiTheme.space("xs")).row();

        // F-06: the ratings of both XIs, the man of the match highlighted
        this.add(CompetitionUi.heading(LanguageModLoader.getValue("match_ratings_heading"))).width(column).padTop(UiTheme.space("md")).row();
        this.add(ratingsTable(match)).padTop(UiTheme.space("xs")).row();

        // F-12: the team stats (an instant match: goals only, a dash elsewhere)
        this.add(CompetitionUi.heading(LanguageModLoader.getValue("match_stats_heading"))).width(column).padTop(UiTheme.space("md")).row();
        int year = match.getMatchDateTime() != null ? match.getMatchDateTime().getYear() : 0;
        this.add(new MatchStatsTable(MatchStats.of(match), homeClub.getName(), awayClub.getName(), year,
            "text.primary", "text.secondary")).padTop(UiTheme.space("xs")).row();

        // Report (G-03): the headline and the paragraph left-aligned at a readable width
        this.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(CompetitionUi.heading(LanguageModLoader.getValue("match_report_heading")), "match_report_heading")).width(column).padTop(UiTheme.space("md")).row();
        VisTable reportTable = new VisTable();
        reportTable.top().left();
        if (olderEngineNote) {
            reportTable.add(CompetitionUi.dim(LanguageModLoader.getValue("match_older_engine"))).left().padTop(UiTheme.space("xs")).row();
        }
        VisLabel headline = new VisLabel(report.getHeadline());
        headline.setFontScale(UiTheme.fontScale("subheading"));
        headline.setWrap(true);
        headline.setAlignment(Align.left);
        reportTable.add(headline).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("xs")).row();
        VisLabel paragraph = new VisLabel(report.getParagraph());
        paragraph.setWrap(true);
        paragraph.setAlignment(Align.left);
        reportTable.add(paragraph).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("sm")).row();
        this.add(reportTable).width(column).padBottom(UiTheme.space("lg")).row();
    }

    /** PT-C02b: "Preston North End: three men out of their places; a tired eleven" per side, then the men hurt. */
    private VisTable whyTable(Match match, Club homeClub, Club awayClub) {
        VisTable table = new VisTable();
        table.top().left();
        boolean any = false;
        any |= addWhy(table, homeClub, match.getHomeWhy());
        any |= addWhy(table, awayClub, match.getAwayWhy());
        any |= addHurt(table, homeClub, match.getHomeInjuries());
        any |= addHurt(table, awayClub, match.getAwayInjuries());
        return any ? table : null;
    }

    private boolean addWhy(VisTable table, Club club, java.util.List<String> codes) {
        String line = MatchWhy.line(codes, id -> playerName(club, id));
        if (line == null) {
            return false;
        }
        VisLabel label = new VisLabel(LanguageModLoader.format("match_why_line", club.getName(), line));
        label.setWrap(true);
        table.add(label).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("xxs")).row();
        return true;
    }

    private boolean addHurt(VisTable table, Club club, java.util.List<com.rndmodgames.futtoboru.data.MatchInjury> hurt) {
        if (hurt == null || hurt.isEmpty()) {
            return false;
        }
        for (com.rndmodgames.futtoboru.data.MatchInjury injury : hurt) {
            String name = personName(club, injury.getPersonId());
            String kind = injury.getKindEnum() != null ? LanguageModLoader.getValue(injury.getKindEnum().labelKey()) : "";
            int days = injury.getDaysOut() != null ? injury.getDaysOut() : 0;
            String out = days > 0 ? LanguageModLoader.format("match_hurt_days", GameFormat.integer(days))
                    : LanguageModLoader.getValue("match_hurt_fit");
            VisLabel label = new VisLabel(LanguageModLoader.format("match_hurt_line", club.getName(),
                    name != null ? name : "?", kind, out));
            label.setColor(UiTheme.color("state.warning"));
            label.setWrap(true);
            table.add(label).width(CompetitionUi.PARAGRAPH_WIDTH).left().padTop(UiTheme.space("xxs")).row();
        }
        return true;
    }

    private static String playerName(Club club, Long playerId) {
        if (club == null || club.getPlayers() == null || playerId == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && playerId.equals(p.getId())) {
                return fullName(p);
            }
        }
        return null;
    }

    private static String personName(Club club, Long personId) {
        if (club == null || club.getPlayers() == null || personId == null) {
            return null;
        }
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                return fullName(p);
            }
        }
        return null;
    }

    private static String fullName(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String first = p.getPerson().getName() == null ? "" : p.getPerson().getName();
        String last = p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname();
        return (first + " " + last).trim();
    }

    /** a label/value line of the match facts */
    private static void addFact(VisTable facts, String label, String value) {
        facts.add(CompetitionUi.dim(label)).left().width(UiTheme.size("col.long")).padTop(UiTheme.space("xxs"));
        facts.add(new VisLabel(value)).left().padTop(UiTheme.space("xxs")).row();
    }

    private static com.badlogic.gdx.scenes.scene2d.ui.Image swatch(com.badlogic.gdx.graphics.Color colour) {
        return new com.badlogic.gdx.scenes.scene2d.ui.Image(com.kotcrab.vis.ui.VisUI.getSkin().newDrawable("white", colour));
    }

    /** Home scorers right of the centre column (running score), away scorers left of it. */
    private VisTable goalsTable(MatchReport report) {
        VisTable table = new VisTable(true);

        if (report.getGoals().isEmpty()) {
            VisLabel none = new VisLabel(LanguageModLoader.getValue("match_no_goals"));
            none.setColor(UiTheme.color("text.muted"));
            table.add(none).colspan(3).row();
            return table;
        }

        boolean halfTimeShown = false;
        for (MatchReport.GoalLine goal : report.getGoals()) {
            if (report.isMinutesKnown() && !halfTimeShown && goal.minute() > GoalMinutes.HALF) {
                addHalfTime(table, report);
                halfTimeShown = true;
            }
            String scorer = goal.scorer() != null ? goal.scorer() : LanguageModLoader.getValue("match_scorer_unknown");
            String minute = report.isMinutesKnown() ? LanguageModLoader.format("match_goal_minute", goal.minute()) : "";
            String homeText = goal.home() ? (minute.isEmpty() ? scorer : scorer + "  " + minute) : "";
            String awayText = goal.home() ? "" : (minute.isEmpty() ? scorer : minute + "  " + scorer);
            String running = report.isMinutesKnown() ? goal.homeScore() + " - " + goal.awayScore() : "";
            table.add(new VisLabel(homeText)).width(UiTheme.size("col.club")).right();
            table.add(new VisLabel(running)).width(UiTheme.size("col.value")).center();
            table.add(new VisLabel(awayText)).width(UiTheme.size("col.club")).left().row();
        }
        if (report.isMinutesKnown() && !halfTimeShown) {
            addHalfTime(table, report);
        }
        if (!report.isMinutesKnown()) {
            VisLabel note = new VisLabel(LanguageModLoader.getValue("match_no_minutes"));
            note.setColor(UiTheme.color("text.muted"));
            table.add(note).colspan(3).padTop(UiTheme.space("xs")).row();
        }
        return table;
    }

    /** F-06: one line per place, the home XI left and the away XI right, each "Name (7.4)"; the best man in gold. */
    private VisTable ratingsTable(Match match) {
        VisTable table = new VisTable(true);
        MatchRatings ratings = MatchRatings.of(match);
        if (ratings == null) {
            VisLabel none = new VisLabel(LanguageModLoader.getValue("match_ratings_none"));
            none.setColor(UiTheme.color("text.muted"));
            table.add(none).colspan(2).row();
            return table;
        }
        for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
            table.add(ratingLabel(match, ratings, true, slot)).width(UiTheme.size("col.club")).left();
            table.add(ratingLabel(match, ratings, false, slot)).width(UiTheme.size("col.club")).left().row();
        }
        VisLabel legend = new VisLabel(LanguageModLoader.getValue("match_ratings_motm"));
        legend.setColor(UiTheme.color("state.winner"));
        table.add(legend).colspan(2).padTop(UiTheme.space("xs")).row();
        return table;
    }

    private VisLabel ratingLabel(Match match, MatchRatings ratings, boolean home, int slot) {
        if (ratings.tenths((home ? 0 : TeamShape.SLOTS) + slot) == 0) {
            return new VisLabel("");
        }
        String name = MatchEvents.surname(game.getSession().getGame(), match,
                MatchEvent.ref(home ? 0 : 1, slot));
        VisLabel label = new VisLabel(LanguageModLoader.format("match_ratings_row", name != null ? name : "?",
                GameFormat.decimal(ratings.rating(home, slot), 1)));
        if (ratings.isMotm(home, slot)) {
            label.setColor(UiTheme.color("state.winner"));
        }
        return label;
    }

    private static void addHalfTime(VisTable table, MatchReport report) {
        VisLabel halfTime = new VisLabel(LanguageModLoader.format("match_half_time", report.getHalfTimeHome(),
            report.getHalfTimeAway()));
        halfTime.setColor(UiTheme.color("text.muted"));
        table.add(halfTime).colspan(3).padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("xxs")).row();
    }
}
