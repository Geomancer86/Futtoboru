package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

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
        VisTable left = new VisTable();
        left.top();
        left.add(MonthView.navigation(month, thisMonth, m -> {
            month = m;
            rebuild();
        })).growX().padBottom(UiTheme.space("sm")).row();
        left.add(MonthView.grid(CalendarData.forGame(save, month), selectedDate, skin, this::pick, null)).growX()
                .row();
        left.add(MonthView.legend()).left().padTop(UiTheme.space("sm")).row();
        VisLabel hint = new VisLabel(LanguageModLoader.getValue("calendar_pick_hint"), UiTheme.style("label.small"));
        hint.setColor(UiTheme.color("text.muted"));
        left.add(hint).left().padTop(UiTheme.space("xs")).row();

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

        VisTable page = new VisTable();
        page.top();
        page.add(left).top().grow().minWidth(UiTheme.space("none"));
        page.add(right).top().width(UiTheme.size("schedule.form.w")).padLeft(UiTheme.space("md"));
        VisScrollPane scroll = UiScroll.vertical(page);
        add(scroll).grow();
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
