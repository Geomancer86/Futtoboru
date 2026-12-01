package com.rndmodgames.futtoboru.tables.schedule;

import java.time.YearMonth;
import java.util.List;

import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * F-15, U-21 (PT-D04): the Calendar screen. The month grid of the club's fixtures, training weeks away and scheduled
 * authority messages ({@link MonthView}, {@link CalendarData}) with previous / next month and Today, the colour legend
 * under it, and the upcoming fixtures in a card on the right. A click on a fixture opens the Match Preview (not played)
 * or the Match Result (played). One vertical scroll for the whole screen.
 */
public class CalendarScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private YearMonth month;

    public CalendarScreenTable(com.badlogic.gdx.Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** U-20 polish: the theme (each day on a faint rimmed box); null: plain VisUI */
    private com.rndmodgames.futtoboru.ui.shell.ShellSkin skin;

    public void setSkin(com.rndmodgames.futtoboru.ui.shell.ShellSkin skin) {
        this.skin = skin;
    }

    /** Rebuilds the screen; shows the month of the current date the first time. */
    public void updateDynamicComponents() {
        clear();
        SaveGame save = game.getSession().getGame();
        if (save == null || save.getGameDate() == null) {
            return;
        }
        YearMonth thisMonth = YearMonth.from(save.getGameDate());
        if (month == null) {
            month = thisMonth;
        }
        VisTable left = new VisTable();
        left.top();
        left.add(MonthView.navigation(month, thisMonth, m -> {
            month = m;
            updateDynamicComponents();
        })).growX().padBottom(UiTheme.space("sm")).row();
        List<CalendarData.Cell> cells = CalendarData.forGame(save, month);
        java.time.LocalDate today = save.getGameDate().toLocalDate();
        left.add(MonthView.grid(cells, null, skin, day -> pickDay(cells, day, today), this::open)).growX().row();
        left.add(MonthView.legend()).left().padTop(UiTheme.space("sm")).row();
        com.kotcrab.vis.ui.widget.VisLabel hint = new com.kotcrab.vis.ui.widget.VisLabel(
                com.rndmodgames.localization.LanguageModLoader.getValue("calendar_free_day_hint"), UiTheme.style("label.small"));
        hint.setColor(UiTheme.color("text.muted"));
        left.add(hint).left().padTop(UiTheme.space("xs")).row();

        VisTable page = new VisTable();
        page.top();
        page.add(left).top().grow().minWidth(UiTheme.space("none"));
        page.add(MonthView.upcomingCard(save, skin, this::open)).top().width(UiTheme.size("schedule.form.w"))
                .padLeft(UiTheme.space("md"));
        VisScrollPane scroll = UiScroll.vertical(page);
        add(scroll).grow();
        Log.debug(Log.UI_SCHEDULE, "CalendarScreenTable", "Calendar " + month + ", " + cells.size() + " days");
    }

    /** QOL-05: a click on a free day opens Arrange a friendly on that date (the Schedule's form) */
    private void pickDay(List<CalendarData.Cell> cells, java.time.LocalDate day, java.time.LocalDate today) {
        if (menuManager == null) {
            return;
        }
        for (CalendarData.Cell cell : cells) {
            if (cell.date().equals(day) && CalendarData.isFreeDay(cell, today)) {
                Log.info(Log.UI_SCHEDULE, "CalendarScreenTable", "Arrange a friendly from the calendar on " + day);
                menuManager.arrangeFriendlyOn(day);
                return;
            }
        }
    }

    private void open(Match match) {
        if (menuManager == null) {
            return;
        }
        if (Boolean.TRUE.equals(match.getIsPlayed())) {
            menuManager.showMatchResult(match);
        } else {
            Log.info(Log.UI_SCHEDULE, "CalendarScreenTable", "Open preview from calendar, match " + match.getId());
            menuManager.showMatchPreview(match); // BUG-03: this match's preview, not the next playable one
        }
    }
}
