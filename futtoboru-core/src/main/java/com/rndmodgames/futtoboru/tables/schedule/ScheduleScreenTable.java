package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * The Fixtures screen (was Schedule + Calendar, QOL2-U4; U-08, U-21 PT-D03): the club's month on the left ({@link MonthView}: fixtures with the
 * competition colour, the club's match days filled, a click picks the day), the legend under it; on the right a card
 * of the upcoming fixtures and the card to arrange a friendly on the picked day. One vertical scroll for the whole
 * screen (no nested pane, so the wheel never goes diagonal, PT-E03).
 */
public class ScheduleScreenTable extends VisTable {

    /** POL-05: the name of the deadline line over the upcoming card (tests) */
    public static final String DEADLINE_STRIP = "pol05.fixtures.strip";
    /** REV65-14: the name of the line saying who drew the fixture list (tests) */
    public static final String WHY_LINE = "rev65-14.fixtures.why";

    /** REV65-14: the bundle key of the why line: the clubs' own arrangement (1888) or the League's drawn list */
    static String whyKey(boolean drawn) {
        return drawn ? "fixtures_why_drawn" : "fixtures_why_arranged";
    }

    private final Futtoboru game;
    private Club currentClub;
    private ShellSkin skin;
    private YearMonth month;
    private LocalDate selectedDate;
    /** QOL2-U4: Month / List toggle, kept for the session */
    private boolean listMode;

    /** UXP-07: the competition filter, kept for the session */
    private final FixturesPanel.View filter = new FixturesPanel.View();

    final ArrangeFriendlyTable arrangeFriendlyTable;
    /** QOL-13: the gate book's sort and filter, kept for the session */
    final GateBookCard.View gateBookView = new GateBookCard.View();

    public ScheduleScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
        arrangeFriendlyTable = new ArrangeFriendlyTable(game, this);
    }

    /** U-21: the theme (cards and days on its boxes); null: plain VisUI */
    public void setSkin(ShellSkin skin) {
        this.skin = skin;
        arrangeFriendlyTable.setSkin(skin);
    }

    public void updateDynamicComponents() {
        arrangeFriendlyTable.setCurrentClub(currentClub);
        arrangeFriendlyTable.setSelectedDate(selectedDate != null ? selectedDate.atStartOfDay() : null);
        arrangeFriendlyTable.updateDynamicComponents();
        rebuild();
    }

    private void rebuild() {
        clear();
        SaveGame save = game.getSession().getGame();
        if (save == null || save.getGameDate() == null) {
            return;
        }
        YearMonth thisMonth = YearMonth.from(save.getGameDate());
        if (month == null) {
            month = thisMonth;
        }
        VisTable right = new VisTable();
        right.top();
        // POL-05: the league's transfer deadline (days to it) and why, once the rule exists
        LocalDate today = save.getGameDate().toLocalDate();
        // REV65-14: why the list is what it is, in the period's words (the dated era data says who drew it)
        com.kotcrab.vis.ui.widget.VisLabel why = new com.rndmodgames.futtoboru.ui.WrapLabel(
                com.rndmodgames.localization.LanguageModLoader.getValue(whyKey(com.rndmodgames.futtoboru.engine.era.EraRules
                        .fixturesDrawn(today, currentClub != null
                                ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.leagueOf(save, currentClub)
                                : null))));
        why.setName(WHY_LINE);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.muted"));
        right.add(why).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"))
                .padBottom(UiTheme.space("sm")).row();
        String strip = currentClub != null
                ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.stripLine(save, currentClub, today) : null;
        com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.Marker marker = currentClub != null
                ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.marker(save, currentClub, today) : null;
        if (strip != null && marker != null) {
            com.kotcrab.vis.ui.widget.VisLabel line = new com.rndmodgames.futtoboru.ui.WrapLabel(
                    marker.why() + " " + strip);
            line.setName(DEADLINE_STRIP);
            line.setWrap(true);
            line.setColor(UiTheme.color("state.warning"));
            right.add(line).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"))
                    .padBottom(UiTheme.space("sm")).row();
        }
        com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() != null
                ? game.getGameEngine().getMainMenuManager() : null;
        boolean none = currentClub == null || CalendarData.fixtures(currentClub).isEmpty();
        if (none) { // UXP-07: before the list is out: why, and the way forward (the primary button is the Inbox)
            right.add(FixturesPanel.emptyState(com.rndmodgames.futtoboru.engine.era.EraRules.fixturesDrawn(today,
                    currentClub != null ? com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.leagueOf(save, currentClub)
                            : null), menu))
                    .growX().padBottom(UiTheme.space("md")).row();
        }
        right.add(MonthView.upcomingCard(save, skin, this::open, m -> FixturesPanel.passes(filter, m))).growX().row();
        if (!none && filter.competition != null && CalendarData.upcomingForGame(save, 400).stream()
                .noneMatch(d -> d.entry().match() != null && FixturesPanel.passes(filter, d.entry().match()))) {
            right.add(FixturesPanel.filterEmpty(filter, this::rebuild)).left().padTop(UiTheme.space("xs")).row();
        }
        if (!none) {
            right.add(FixturesPanel.resultsCard(save, currentClub, skin, menu, filter)).growX()
                    .padTop(UiTheme.space("md")).row();
        }
        right.add(arrangeFriendlyTable).growX().padTop(UiTheme.space("md")).row();
        if (currentClub != null) { // TOUR-01: the close-season tour (shows only when there is one to show)
            com.rndmodgames.futtoboru.system.DatabaseLoader db = game.getSession().database();
            TourCard tours = new TourCard(save, currentClub,
                    com.rndmodgames.futtoboru.engine.travel.TravelRules.of(db != null ? db.getGameData() : null),
                    this::rebuild);
            if (tours.isVisible()) {
                right.add(tours).growX().padTop(UiTheme.space("md")).row();
            }
        }
        right.add(GateBookCard.build(save, currentClub, skin, this::rebuild, gateBookView)).growX().padTop(UiTheme.space("md")).row(); // FC-01c
        right.add(GateLeakCard.build(save, currentClub, skin, Futtoboru.randomOf(game), this::rebuild)).growX()
                .padTop(UiTheme.space("md")).row(); // GRD-02

        // U-08/PT-D03: the Schedule and the Calendar share one maintained layout (MonthView.page); the day click here
        // picks a date for the arrange-a-friendly form (no onMatch, so the day takes the click).
        if (currentClub != null) { // UXP-07: the primary action and the competition filter over both columns
            add(FixturesPanel.topBar(save, currentClub, menu, filter, this::rebuild)).growX()
                    .pad(UiTheme.space("sm")).row();
        }
        add(MonthView.page(FixturesPanel.filter(CalendarData.forGame(save, month), filter), month, thisMonth, selectedDate, skin, "calendar_pick_hint",
                listMode, list -> {
                    listMode = list;
                    rebuild();
                }, save, m -> {
                    month = m;
                    rebuild();
                }, this::pick, this::open, right)).grow();
    }

    /** QOL2-U4: a click on a fixture (the old Calendar's): a played one its result, else its Match Preview (BUG-03) */
    private void open(com.rndmodgames.futtoboru.data.Match match) {
        com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() != null
                ? game.getGameEngine().getMainMenuManager() : null;
        if (menu == null) {
            return;
        }
        if (Boolean.TRUE.equals(match.getIsPlayed())) {
            menu.showMatchResult(match);
        } else {
            menu.showMatchPreview(match);
        }
    }

    /** a click on a day: the friendly form takes it */
    private void pick(LocalDate day) {
        selectedDate = day;
        updateDynamicComponents();
    }

    /** QOL-05: the Calendar's click on a free day: that day picked for Arrange a friendly (its month shown) */
    public void pickForFriendly(LocalDate day) {
        selectedDate = day;
        month = day != null ? YearMonth.from(day) : month;
    }

    /** the friendly form was sent or cleared: no day picked */
    void clearSelectedDate() {
        selectedDate = null;
        rebuild();
    }

    /** POL-28: the month as a list (true) or as the grid (false); the screen is rebuilt on the next update */
    void showList(boolean list) {
        this.listMode = list;
    }

    public Club getCurrentClub() {
        return currentClub;
    }

    public void setCurrentClub(Club currentClub) {
        this.currentClub = currentClub;
    }

    LocalDateTime getSelectedDate() {
        return selectedDate != null ? selectedDate.atStartOfDay() : null;
    }
}
