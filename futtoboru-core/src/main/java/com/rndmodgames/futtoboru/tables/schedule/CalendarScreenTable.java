package com.rndmodgames.futtoboru.tables.schedule;

import java.time.YearMonth;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-15: the Calendar screen. A month grid (Monday to Sunday) of the club's fixtures, training weeks away and
 * scheduled authority messages ({@link CalendarData}); previous / next month and "today". A click on a fixture opens
 * the Match Preview (not played) or the Match Result (played).
 */
public class CalendarScreenTable extends VisTable {

    private static final String[] DAY_KEYS = { "schedule_mon", "schedule_tue", "schedule_wed", "schedule_thu",
            "schedule_fri", "schedule_sat", "schedule_sun" };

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

    /** Rebuilds the grid; shows the month of the current date the first time. */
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
        add(navigation(thisMonth)).growX().pad(UiTheme.space("sm"));
        row();
        VisTable grid = new VisTable(true);
        for (String key : DAY_KEYS) {
            grid.add(new VisLabel(LanguageModLoader.getValue(key), UiTheme.style("label.small"))).width(
                    UiTheme.size("col.long"));
        }
        List<CalendarData.Cell> cells = CalendarData.forGame(save, month);
        for (int i = 0; i < cells.size(); i++) {
            if (i % 7 == 0) {
                grid.row();
            }
            grid.add(dayCell(cells.get(i))).top().left().width(UiTheme.size("col.long"))
                    .minHeight(UiTheme.size("col.mid"));
        }
        add(grid).top().left().expand();
        Log.debug(Log.UI_SCHEDULE, "CalendarScreenTable", "Calendar " + month + ", " + cells.size() + " days");
    }

    private VisTable navigation(YearMonth thisMonth) {
        VisTable bar = new VisTable(true);
        VisTextButton previous = new VisTextButton(LanguageModLoader.getValue("calendar_previous"));
        previous.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                month = month.minusMonths(1);
                updateDynamicComponents();
            }
        });
        VisTextButton next = new VisTextButton(LanguageModLoader.getValue("calendar_next"));
        next.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                month = month.plusMonths(1);
                updateDynamicComponents();
            }
        });
        VisTextButton today = new VisTextButton(LanguageModLoader.getValue("calendar_today"));
        today.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                month = thisMonth;
                updateDynamicComponents();
            }
        });
        VisLabel title = new VisLabel(GameFormat.date(month, GameFormat.MONTH));
        bar.add(previous);
        bar.add(title).width(UiTheme.size("col.wide")).center();
        bar.add(next);
        bar.add(today).padLeft(UiTheme.space("lg"));
        return bar;
    }

    private VisTable dayCell(CalendarData.Cell cell) {
        VisTable table = new VisTable(true);
        table.align(Align.topLeft);
        VisLabel number = new VisLabel(String.valueOf(cell.date().getDayOfMonth()), UiTheme.style("label.small"));
        if (cell.today()) {
            number.setColor(UiTheme.color("accent"));
            table.add(number).left();
            table.add(new VisLabel(LanguageModLoader.getValue("schedule_today"), UiTheme.style("label.small")))
                    .left();
        } else {
            number.setColor(UiTheme.color(cell.inMonth() ? "text.secondary" : "text.muted"));
            table.add(number).left();
        }
        for (CalendarData.Entry entry : cell.entries()) {
            table.row();
            table.add(chip(entry)).left().colspan(2);
        }
        return table;
    }

    private VisLabel chip(CalendarData.Entry entry) {
        VisLabel chip = new VisLabel(chipText(entry), UiTheme.style("label.small"));
        chip.setColor(chipColor(entry));
        if (entry.match() != null) {
            chip.setTouchable(Touchable.enabled);
            chip.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    open(entry.match());
                }
            });
        }
        return chip;
    }

    private static String chipText(CalendarData.Entry entry) {
        switch (entry.kind()) {
        case TRAINING:
            return LanguageModLoader.getValue("calendar_training");
        case MESSAGE:
            return entry.opponent() != null ? entry.opponent() : LanguageModLoader.getValue("calendar_message");
        default:
            String kind = LanguageModLoader.getValue(kindKey(entry.kind()));
            String opponent = entry.opponent() != null ? entry.opponent()
                    : LanguageModLoader.getValue("schedule_opponent_tbd");
            String side = LanguageModLoader.getValue(entry.home() ? "calendar_home" : "calendar_away");
            String line = FriendlyArranger.fill(LanguageModLoader.getValue("calendar_fixture"), kind, side, opponent);
            return entry.played()
                    ? FriendlyArranger.fill(LanguageModLoader.getValue("calendar_result"), line, entry.own(),
                            entry.other())
                    : line;
        }
    }

    private static String kindKey(CalendarData.Kind kind) {
        switch (kind) {
        case LEAGUE:
            return "calendar_kind_league";
        case FA_CUP:
            return "calendar_kind_fa_cup";
        case COUNTY_CUP:
            return "calendar_kind_county_cup";
        default:
            return "calendar_kind_friendly";
        }
    }

    private static Color chipColor(CalendarData.Entry entry) {
        switch (entry.kind()) {
        case TRAINING:
            return UiTheme.color("state.warning");
        case MESSAGE:
            return UiTheme.color("category.authority");
        default:
            if (entry.outcome() == null) {
                return UiTheme.color("text.primary");
            }
            switch (entry.outcome()) {
            case WIN:
                return UiTheme.color("state.positive");
            case LOSS:
                return UiTheme.color("state.negative");
            default:
                return UiTheme.color("text.secondary");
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
            menuManager.setActiveMainScreen(GameScreenId.MATCH_PREVIEW);
        }
    }
}
