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
 * The Schedule screen (U-08, U-21 PT-D03): the club's month on the left ({@link MonthView}: fixtures with the
 * competition colour, the club's match days filled, a click picks the day), the legend under it; on the right a card
 * of the upcoming fixtures and the card to arrange a friendly on the picked day. One vertical scroll for the whole
 * screen (no nested pane, so the wheel never goes diagonal, PT-E03).
 */
public class ScheduleScreenTable extends VisTable {

    private final Futtoboru game;
    private Club currentClub;
    private ShellSkin skin;
    private YearMonth month;
    private LocalDate selectedDate;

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
        right.add(MonthView.upcomingCard(save, skin, m -> {
            // BUG-03: a fixture in the list opens its own preview (a played one its result)
            com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() != null
                    ? game.getGameEngine().getMainMenuManager() : null;
            if (menu != null) {
                menu.showMatchPreview(m);
            }
        })).growX().row();
        right.add(arrangeFriendlyTable).growX().padTop(UiTheme.space("md")).row();
        right.add(GateBookCard.build(save, currentClub, skin, this::rebuild, gateBookView)).growX().padTop(UiTheme.space("md")).row(); // FC-01c
        right.add(GateLeakCard.build(save, currentClub, skin, Futtoboru.randomOf(game), this::rebuild)).growX()
                .padTop(UiTheme.space("md")).row(); // GRD-02

        // U-08/PT-D03: the Schedule and the Calendar share one maintained layout (MonthView.page); the day click here
        // picks a date for the arrange-a-friendly form (no onMatch, so the day takes the click).
        add(MonthView.page(CalendarData.forGame(save, month), month, thisMonth, selectedDate, skin, "calendar_pick_hint",
                m -> {
                    month = m;
                    rebuild();
                }, this::pick, null, right)).grow();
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
