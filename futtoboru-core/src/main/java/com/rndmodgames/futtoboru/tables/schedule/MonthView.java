package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.schedule.FixtureTags;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.engine.temporal.Postponements;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.FixtureTagBadge;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-21 (PT-D03, PT-D04): the pieces the Schedule and the Calendar screens share. A month grid (Monday to Sunday) whose
 * days show the club's fixtures as short lines with a strip in the competition colour (the club's match days on the
 * own-club fill, today and the picked day marked), the month's navigation, the colour legend and a card of the
 * upcoming fixtures. Built from {@link CalendarData}; no scroll of its own (the screen has one).
 */
final class MonthView {

    static final String[] DAY_KEYS = { "schedule_mon", "schedule_tue", "schedule_wed", "schedule_thu",
            "schedule_fri", "schedule_sat", "schedule_sun" };

    /** QOL2-U4: the compact lines a day cell shows under its number (a letter marker counts as one) */
    static final int ROWS = 3;

    /** the actor name of the month grid (headless layout tests find it by it) */
    static final String GRID_NAME = "fixtures.month.grid";
    /** POL-05: the name of the transfer-deadline why line in the list view (tests) */
    static final String DEADLINE_LINE = "pol05.deadline.line";

    /** how many fixtures the upcoming card lists */
    static final int UPCOMING = 6;

    private MonthView() {
    }

    /** previous / the month / next on the left, Today on the right */
    static VisTable navigation(YearMonth month, YearMonth thisMonth, Consumer<YearMonth> go, boolean listMode,
            Consumer<Boolean> onView) {
        VisTable bar = new VisTable(true);
        bar.add(button("calendar_previous", () -> go.accept(month.minusMonths(1)))).left();
        VisLabel title = new WrapLabel(GameFormat.date(month, GameFormat.MONTH));
        title.setFontScale(UiTheme.fontScale("subheading"));
        title.setAlignment(Align.center);
        bar.add(title).width(UiTheme.size("col.wide"));
        bar.add(button("calendar_next", () -> go.accept(month.plusMonths(1)))).left();
        bar.add().expandX();
        VisTextButton today = button("calendar_today", () -> go.accept(thisMonth));
        today.setDisabled(month.equals(thisMonth));
        com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(today, "tip_help_calendar_today_off", null); // HELP-CTX-02
        bar.add(today).right().padRight(UiTheme.space("md"));
        // QOL2-U4: the Month / List toggle; the shown one is the disabled one
        VisTextButton monthButton = button("cal4_view_month", () -> onView.accept(false));
        monthButton.setDisabled(!listMode);
        com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(monthButton, "tip_help_view_shown", null);
        VisTextButton listButton = button("cal4_view_list", () -> onView.accept(true));
        listButton.setDisabled(listMode);
        com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(listButton, "tip_help_view_shown", null);
        bar.add(monthButton).right();
        bar.add(listButton).right();
        return bar;
    }

    /**
     * The two-column calendar page the Schedule and the Calendar screens are both built from, so the layout lives in
     * one place (PT-D03/PT-D04): the month navigation, grid, colour legend and a hint on the left; {@code right} (the
     * upcoming-fixtures card, and on the Schedule screen the arrange-a-friendly form and the gate cards) in a column of
     * {@code schedule.form.w} on the right; the whole in one vertical scroll (no nested pane, so the wheel never goes
     * diagonal, PT-E03).
     *
     * @param selected the picked day (marked), or null
     * @param hintKey  the bundle key of the muted hint under the legend
     * @param onMonth  a change of the shown month (previous / next / Today)
     * @param onDay    a click on a day (null: days are not clickable)
     * @param onMatch  a click on a fixture (null: the click goes to the day)
     * @param right    the right-hand column (its own width is set here)
     */
    static VisScrollPane page(List<CalendarData.Cell> cells, YearMonth month, YearMonth thisMonth, LocalDate selected,
            ShellSkin skin, String hintKey, boolean listMode, Consumer<Boolean> onView, SaveGame save,
            Consumer<YearMonth> onMonth, Consumer<LocalDate> onDay, Consumer<Match> onMatch, VisTable right) {
        VisTable left = new VisTable();
        left.top();
        left.add(navigation(month, thisMonth, onMonth, listMode, onView)).growX().padBottom(UiTheme.space("sm")).row();
        if (listMode) {
            left.add(list(cells, save, skin, onMatch)).growX().row();
        } else {
            left.add(grid(cells, selected, skin, onDay, onMatch, save)).growX().row();
            left.add(legend()).left().growX().minWidth(UiTheme.space("none")).padTop(UiTheme.space("sm")).row();
            VisLabel hint = new WrapLabel(text(hintKey), UiTheme.style("label.small"));
            hint.setColor(UiTheme.color("text.muted"));
            left.add(hint).left().padTop(UiTheme.space("xs")).row();
        }

        // FIX-FITPANE: the right-hand column moves under the month when the panel is too narrow for both (960x540);
        // the month's own minimum width counts (a zero minimum let its navigation run past the panel's edge)
        VisTable page = new com.rndmodgames.futtoboru.ui.SideBySide(left, right, UiTheme.space("md"),
                UiTheme.size("schedule.form.w"), true);
        // REV65-14: the page is taller than the panel only after its side-by-side/stacked choice, which needs the width.
        // A bar that appeared after that first layout took its width from the page one frame late (the old "not
        // filling the width until a click" TODO); the bar's lane is always reserved, so the width never changes under it
        VisScrollPane pane = UiScroll.vertical(page);
        pane.setForceScroll(false, true);
        return pane;
    }

    /** QOL2-U4: the month as a list: the club's fixtures of the shown month, one row each (the upcoming card's rows) */
    static VisTable list(List<CalendarData.Cell> cells, SaveGame save, ShellSkin skin, Consumer<Match> onMatch) {
        VisTable card = new VisTable();
        card.top().left();
        boolean any = false;
        // POL-28: where today falls among this month's fixtures (the line between played and unplayed)
        LocalDate today = save != null && save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
        List<LocalDate> rowDates = new java.util.ArrayList<>();
        List<Boolean> rowPlayed = new java.util.ArrayList<>();
        YearMonth shown = null;
        for (CalendarData.Cell cell : cells) {
            if (cell.inMonth()) {
                shown = YearMonth.from(cell.date());
                for (CalendarData.Entry entry : cell.entries()) {
                    if (entry.match() != null) {
                        rowDates.add(cell.date());
                        rowPlayed.add(entry.played());
                    }
                }
            }
        }
        int todayAt = shown == null ? -1 : todayIndex(rowDates, rowPlayed, today, shown);
        int rows = 0;
        for (CalendarData.Cell cell : cells) {
            if (!cell.inMonth()) {
                continue;
            }
            for (CalendarData.Entry entry : cell.entries()) {
                if (entry.match() != null) {
                    if (rows == todayAt) {
                        card.add(todayLine(today)).growX().padBottom(UiTheme.space("xs")).row();
                    }
                    rows++;
                    card.add(fixtureRow(cell.date(), entry, save, onMatch)).growX().fillY().padBottom(UiTheme.space("xs"))
                            .minHeight(UiTheme.size("fixtures.row.min.h")).row();
                    any = true;
                } else if (entry.kind() == CalendarData.Kind.TRANSFER_DEADLINE) { // POL-05: the deadline and its why
                    VisLabel why = new WrapLabel(longText(entry), UiTheme.style("label.small"));
                    why.setName(DEADLINE_LINE);
                    why.setWrap(true);
                    why.setColor(UiTheme.color(CalendarData.colorToken(entry.kind())));
                    card.add(why).left().growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"))
                            .padBottom(UiTheme.space("xs")).row();
                    any = true;
                }
            }
        }
        if (rows > 0 && rows == todayAt) {
            card.add(todayLine(today)).growX().padBottom(UiTheme.space("xs")).row();
        }
        if (!any) {
            VisLabel none = new WrapLabel(text("calendar_upcoming_none"), UiTheme.style("label.small"));
            none.setColor(UiTheme.color("text.muted"));
            card.add(none).left().row();
        }
        return card;
    }

    /**
     * The month's grid.
     *
     * @param selected the picked day (marked), or null
     * @param onDay    a click on a day (null: days are not clickable)
     * @param onMatch  a click on a fixture (null: the click goes to the day)
     */
    static VisTable grid(List<CalendarData.Cell> cells, LocalDate selected, ShellSkin skin, Consumer<LocalDate> onDay,
            Consumer<Match> onMatch) {
        return grid(cells, selected, skin, onDay, onMatch, null);
    }

    /** The month's grid; POL-KICKOFF-LIGHT: {@code save} (null: none) marks a fixture that runs into the dusk. */
    static VisTable grid(List<CalendarData.Cell> cells, LocalDate selected, ShellSkin skin, Consumer<LocalDate> onDay,
            Consumer<Match> onMatch, SaveGame save) {
        VisTable grid = new VisTable();
        grid.setName(GRID_NAME);
        grid.defaults().uniformX().expandX().fill().minWidth(UiTheme.space("none")).pad(UiTheme.space("xxs"));
        for (String key : DAY_KEYS) {
            VisLabel name = new WrapLabel(text(key), UiTheme.style("label.small"));
            name.setColor(UiTheme.color("text.secondary"));
            grid.add(name).left();
        }
        for (int i = 0; i < cells.size(); i++) {
            if (i % 7 == 0) {
                grid.row();
            }
            // QOL2-U4: fixed row height: a cell shows at most ROWS compact lines, so the month always fits the panel
            grid.add(dayCell(cells.get(i), selected, skin, onDay, onMatch, save)).top().left()
                    .height(UiTheme.size("calendar.day.h")).maxHeight(UiTheme.size("calendar.day.h"));
        }
        return grid;
    }

    private static VisTable dayCell(CalendarData.Cell cell, LocalDate selected, ShellSkin skin,
            Consumer<LocalDate> onDay, Consumer<Match> onMatch, SaveGame save) {
        VisTable table = new VisTable();
        table.align(Align.topLeft);
        table.pad(UiTheme.space("xs"));
        boolean matchDay = hasFixture(cell);
        if (matchDay && cell.inMonth()) {
            table.setBackground(fill("table.row.own")); // the club's match days stand out
        } else if (skin != null && !skin.isStock() && skin.box != null && cell.inMonth()) {
            table.setBackground(skin.box);
        }
        boolean picked = selected != null && selected.equals(cell.date());
        VisLabel number = new WrapLabel(String.valueOf(cell.date().getDayOfMonth()), UiTheme.style("label.small"));
        number.setColor(UiTheme.color(picked ? "selection" : cell.today() ? "accent"
                : cell.inMonth() ? "text.secondary" : "text.muted"));
        table.add(number).left();
        String mark = picked ? text("schedule_selected") : cell.today() ? text("schedule_today") : null;
        if (mark != null) {
            VisLabel markLabel = new WrapLabel(mark, UiTheme.style("label.small"));
            markLabel.setColor(UiTheme.color(picked ? "selection" : "accent"));
            markLabel.setEllipsis(true);
            table.add(markLabel).left().padLeft(UiTheme.space("xs")).expandX().fillX()
                    .minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        } else {
            table.add().expandX();
        }
        // SCHED-TAGS (kept): the derby / cup marks sit on the number row, so a match day costs no extra line
        List<FixtureTags.Tag> tags = new java.util.ArrayList<>();
        String rivalry = null; // ARGD-05: the derby's own name, when the data gives one
        for (CalendarData.Entry entry : cell.entries()) {
            if (entry.match() != null) {
                if (rivalry == null) {
                    rivalry = com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(entry.match());
                }
                for (FixtureTags.Tag tag : FixtureTags.of(entry.match())) {
                    if (!tags.contains(tag)) {
                        tags.add(tag);
                    }
                }
            }
        }
        // POL-KICKOFF-LIGHT: a fixture whose kick-off runs past sunset into a light the referee may stop for
        String dusk = null;
        for (CalendarData.Entry entry : cell.entries()) {
            String why = lateLightTip(save, entry.match());
            if (why != null) {
                dusk = why;
            }
        }
        if (!tags.isEmpty() || dusk != null) {
            VisTable marks = new VisTable();
            if (!tags.isEmpty()) {
                marks.add(FixtureTagBadge.badges(tags, rivalry)).right().minWidth(UiTheme.space("none"))
                        .prefWidth(UiTheme.space("none"));
            }
            if (dusk != null) {
                marks.add(lateLightMark(dusk)).right().padLeft(UiTheme.space("xxs"));
            }
            table.add(marks).right().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        }
        // QOL2-U4: compact lines: fixtures one line each, every letter of the day folded into one small marker
        List<CalendarData.Entry> lines = new java.util.ArrayList<>();
        List<CalendarData.Entry> letters = new java.util.ArrayList<>();
        for (CalendarData.Entry entry : cell.entries()) {
            (isLetter(entry) ? letters : lines).add(entry);
        }
        int budget = ROWS - (letters.isEmpty() ? 0 : 1);
        boolean fold = lines.size() > budget;
        int shown = fold ? Math.max(0, budget - 1) : lines.size();
        for (int i = 0; i < shown; i++) {
            table.row();
            table.add(entryLine(lines.get(i), onMatch)).left().colspan(3).growX().minWidth(UiTheme.space("none"))
                    .prefWidth(UiTheme.space("none")).padTop(UiTheme.space("xxs"));
        }
        if (fold) {
            List<CalendarData.Entry> rest = lines.subList(shown, lines.size());
            VisLabel more = new WrapLabel(LanguageModLoader.format("cal4_more", rest.size()),
                    UiTheme.style("label.small"));
            more.setColor(UiTheme.color("text.muted"));
            more.setEllipsis(true);
            UiTooltips.tipText(more, joined(rest));
            table.row();
            table.add(more).left().colspan(3).growX().minWidth(UiTheme.space("none"))
                    .prefWidth(UiTheme.space("none")).padTop(UiTheme.space("xxs"));
        }
        if (!letters.isEmpty()) {
            boolean due = false;
            for (CalendarData.Entry entry : letters) {
                due |= entry.kind() == CalendarData.Kind.REPLY_DUE;
            }
            VisLabel marker = new WrapLabel(letters.size() == 1 ? text("cal4_letter_one")
                    : LanguageModLoader.format("cal4_letters_n", letters.size()), UiTheme.style("label.small"));
            marker.setColor(UiTheme.color(due ? "state.critical" : "category.authority"));
            marker.setEllipsis(true);
            UiTooltips.tipText(marker, joined(letters));
            table.row();
            table.add(marker).left().colspan(3).growX().minWidth(UiTheme.space("none"))
                    .prefWidth(UiTheme.space("none")).padTop(UiTheme.space("xxs"));
        }
        if (onDay != null) {
            table.setTouchable(Touchable.enabled);
            table.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    onDay.accept(cell.date());
                }
            });
        }
        return table;
    }

    /** QOL2-U4: a letter-like entry (a reply to give, a scheduled authority message): folded into one marker */
    static boolean isLetter(CalendarData.Entry entry) {
        return entry.kind() == CalendarData.Kind.REPLY_DUE || entry.kind() == CalendarData.Kind.MESSAGE;
    }

    private static String joined(List<CalendarData.Entry> entries) {
        StringBuilder out = new StringBuilder();
        for (CalendarData.Entry entry : entries) {
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(longText(entry));
        }
        return out.toString();
    }

    static boolean hasFixture(CalendarData.Cell cell) {
        for (CalendarData.Entry entry : cell.entries()) {
            if (entry.match() != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * QOL2-U4: one compact line of a day cell: a strip in the entry's colour, "H Bury" cut with "..." at the cell's
     * edge (the tooltip has it all), and for a played fixture its score and W / D / L in the result colour.
     */
    private static VisTable entryLine(CalendarData.Entry entry, Consumer<Match> onMatch) {
        VisTable line = new VisTable();
        line.left();
        line.add(strip(CalendarData.colorToken(entry.kind()))).width(UiTheme.size("calendar.strip.w")).growY()
                .padRight(UiTheme.space("xs"));
        boolean score = entry.match() != null && entry.played();
        boolean fixture = entry.match() != null;
        VisLabel label = new WrapLabel(fixture ? FriendlyArranger.fill(text("calendar_chip"), side(entry),
                abbreviate(opponent(entry))) : shortText(entry), UiTheme.style("label.small"));
        label.setEllipsis(true);
        label.setAlignment(Align.left);
        label.setColor(lineColor(entry));
        VisTable body = new VisTable();
        body.left();
        body.add(label).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        if (score) {
            body.row();
            VisLabel result = new WrapLabel(FriendlyArranger.fill(text("cal4_score"), entry.own(), entry.other(),
                    text(outcomeKey(entry.outcome()))), UiTheme.style("label.small"));
            result.setEllipsis(true);
            result.setAlignment(Align.left);
            result.setColor(lineColor(entry));
            body.add(result).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        }
        line.add(body).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        UiTooltips.tipText(line, longText(entry));
        if (entry.match() != null && onMatch != null) {
            line.setTouchable(Touchable.enabled);
            line.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    event.stop(); // the fixture, not the day
                    onMatch.accept(entry.match());
                }
            });
        }
        return line;
    }

    /** QOL2-FIX: a club in a day cell is its three-letter code: initials of a long name, else its first letters */
    static String abbreviate(String name) {
        String[] words = name.trim().split("\s+");
        StringBuilder out = new StringBuilder();
        if (words.length > 1) {
            for (String word : words) {
                if (!word.isEmpty() && out.length() < 3) {
                    out.append(Character.toUpperCase(word.charAt(0)));
                }
            }
        } else {
            out.append(name.trim(), 0, Math.min(3, name.trim().length()));
        }
        return out.toString().toUpperCase();
    }

    private static String outcomeKey(CalendarData.Outcome outcome) {
        if (outcome == CalendarData.Outcome.WIN) {
            return "cal4_won";
        }
        return outcome == CalendarData.Outcome.LOSS ? "cal4_lost" : "cal4_drawn";
    }

    /** what a day shows: the side and the opponent, the score once played */
    static String shortText(CalendarData.Entry entry) {
        switch (entry.kind()) {
        case TRAINING:
            return text("calendar_training");
        case MESSAGE:
            return entry.opponent() != null ? entry.opponent() : text("calendar_message");
        case RETAINED_OPENS:
            return text("calendar_deadline_retained_opens");
        case RETAINED_CLOSES:
            return text("calendar_deadline_retained_closes");
        case TRANSFER_DEADLINE:
            return text("pol05_chip");
        case TRIAL_MATCH: // TS-02a
            return entry.played() ? FriendlyArranger.fill(text("trialmatch_calendar_played"), entry.own(), entry.other())
                    : text("trialmatch_calendar");
        case DRAW:
            return FriendlyArranger.fill(text("calendar_deadline_draw"), entry.opponent() != null ? entry.opponent() : "");
        case REPLY_DUE:
            return FriendlyArranger.fill(text("calendar_deadline_reply"), entry.opponent() != null ? entry.opponent() : "");
        default:
            // SCHED-TAGS: the derby/cup mark is a themed badge now (FixtureTagBadge), not inline text here
            String line = FriendlyArranger.fill(text("calendar_chip"), side(entry), opponent(entry));
            return entry.played() ? FriendlyArranger.fill(text("calendar_result"), line, entry.own(), entry.other())
                    : line;
        }
    }

    /** the tooltip: the competition too, and whether a friendly is fixed or waits for an answer */
    static String longText(CalendarData.Entry entry) {
        if (entry.kind() == CalendarData.Kind.TRANSFER_DEADLINE && entry.opponent() != null) {
            return entry.opponent(); // POL-05: the why line
        }
        if (entry.match() == null) {
            return shortText(entry);
        }
        String line = FriendlyArranger.fill(text("calendar_fixture"), text(kindKey(entry.kind())), side(entry),
                opponent(entry));
        return entry.played() ? FriendlyArranger.fill(text("calendar_result"), line, entry.own(), entry.other())
                : line + " - " + stateText(entry.match());
    }

    private static String side(CalendarData.Entry entry) {
        return text(entry.home() ? "calendar_home" : "calendar_away");
    }

    private static String opponent(CalendarData.Entry entry) {
        return entry.opponent() != null ? entry.opponent() : text("schedule_opponent_tbd");
    }

    static String state(Match match) {
        if (Boolean.TRUE.equals(match.getIsPlayed())) {
            return "schedule_played";
        }
        if (match.getPostponedFrom() != null) {
            return "schedule_rearranged"; // POST-01: a frozen or flooded ground put it off
        }
        return Boolean.TRUE.equals(match.getIsAccepted()) || match.getMatchType() == null
                || match.getMatchType() != Match.FRIENDLY_MATCH ? "schedule_fixed" : "schedule_awaiting_answer";
    }

    /** The state line of a fixture; POST-01: a rearranged one names the day it was first fixed for and why. */
    static String stateText(Match match) {
        String key = state(match);
        if ("schedule_rearranged".equals(key)) {
            boolean flood = Postponements.Cause.FLOOD.id.equals(match.getPostponedWhy());
            // W-10b: a match put off for a death at a club says so
            // ENG-DARKSTOP: a meeting stopped for bad light is replayed
            String why = text(flood ? "schedule_why_flood"
                    : "bereavement".equals(match.getPostponedWhy()) ? "schedule_why_bereavement"
                    : Postponements.STRIKE_WHY.equals(match.getPostponedWhy()) ? "schedule_why_strike"
                    : com.rndmodgames.futtoboru.engine.simulation.DarkStops.WHY.equals(match.getPostponedWhy())
                            ? "schedule_why_darkness"
                    // ENG-FOGSTOP: or for fog
                    : com.rndmodgames.futtoboru.engine.simulation.FogStops.WHY.equals(match.getPostponedWhy())
                            ? "schedule_why_fog" : "schedule_why_frost");
            return FriendlyArranger.fill(text(key), GameFormat.mediumDate(match.getPostponedFrom().toLocalDate()), why);
        }
        return text(key);
    }

    static String kindKey(CalendarData.Kind kind) {
        switch (kind) {
        case LEAGUE:
            return "calendar_kind_league";
        case FA_CUP:
            return "calendar_kind_fa_cup";
        case CONTINENTAL:
            return "calendar_kind_continental";
        case COUNTY_CUP:
            return "calendar_kind_county_cup";
        case TEST_MATCH:
            return "calendar_kind_test_match";
        case TRIAL_MATCH:
            return "trialmatch_calendar";
        case TRAINING:
            return "calendar_legend_training";
        case MESSAGE:
            return "calendar_message";
        case RETAINED_OPENS:
        case RETAINED_CLOSES:
        case DRAW:
        case REPLY_DUE:
        case TRANSFER_DEADLINE:
            return "calendar_deadline_legend";
        default:
            return "calendar_kind_friendly";
        }
    }

    private static com.badlogic.gdx.graphics.Color lineColor(CalendarData.Entry entry) {
        if (entry.outcome() != null) {
            switch (entry.outcome()) {
            case WIN:
                return UiTheme.color("state.positive");
            case LOSS:
                return UiTheme.color("state.negative");
            default:
                return UiTheme.color("text.secondary");
            }
        }
        if (entry.match() != null && "schedule_awaiting_answer".equals(state(entry.match()))) {
            return UiTheme.color("text.muted");
        }
        return UiTheme.color(entry.match() != null ? "text.primary" : CalendarData.colorToken(entry.kind()));
    }

    /** how many swatch-and-word pairs the legend puts on a row before it wraps (so it never runs off the panel) */
    private static final int LEGEND_PER_ROW = 4;

    /**
     * The colours of the grid, one swatch and word each. The pairs wrap onto further rows after {@link #LEGEND_PER_ROW}
     * so the legend fits the panel at 1280x720 instead of running off the side (it used to be one ever-widening row,
     * clipped by the screen's vertical scroll).
     */
    static VisTable legend() {
        VisTable legend = new VisTable();
        legend.top().left();
        String[][] items = { { "category.league", "calendar_legend_league" },
                { "category.cup", "calendar_legend_fa_cup" }, { "category.recruitment", "calendar_legend_county" },
                { "text.secondary", "calendar_legend_friendly" }, { "state.warning", "calendar_legend_training" },
                { "category.authority", "calendar_legend_letter" },
                { "state.critical", "calendar_deadline_legend" }, { "table.row.own", "calendar_legend_matchday" } };
        for (int i = 0; i < items.length; i++) {
            if (i > 0 && i % LEGEND_PER_ROW == 0) {
                legend.row();
            }
            legend.add(new Image(fill(items[i][0]))).size(UiTheme.size("preview.swatch"))
                    .padRight(UiTheme.space("xs")).padTop(UiTheme.space("xxs"));
            VisLabel word = new WrapLabel(text(items[i][1]), UiTheme.style("label.small"));
            word.setColor(UiTheme.color("text.secondary"));
            legend.add(word).left().padRight(UiTheme.space("md")).padTop(UiTheme.space("xxs"));
        }
        return legend;
    }

    /** a card on the theme's box (VisUI: plain) with its title */
    static VisTable card(String titleKey, ShellSkin skin) {
        VisTable card = new VisTable();
        card.top().left();
        card.defaults().left();
        if (skin != null && !skin.isStock() && skin.box != null) {
            card.setBackground(skin.box);
        }
        card.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(text(titleKey));
        title.setFontScale(UiTheme.fontScale("subheading"));
        card.add(title).left().padBottom(UiTheme.space("xs")).row();
        return card;
    }

    /**
     * the card of the next fixtures: the day and competition over the side, the opponent and the state
     *
     * @param onMatch a click on a fixture (BUG-03: its Match Preview); null: not clickable
     */
    static VisTable upcomingCard(SaveGame save, ShellSkin skin, Consumer<Match> onMatch) {
        return upcomingCard(save, skin, onMatch, m -> true);
    }

    /** UXP-07: the same, only the matches {@code keep} lets through (the competition filter) */
    static VisTable upcomingCard(SaveGame save, ShellSkin skin, Consumer<Match> onMatch,
            java.util.function.Predicate<Match> keep) {
        VisTable card = card("calendar_upcoming", skin);
        List<CalendarData.Dated> next = new java.util.ArrayList<>();
        for (CalendarData.Dated d : CalendarData.upcomingForGame(save, 400)) {
            if (next.size() < UPCOMING && (d.entry().match() == null || keep.test(d.entry().match()))) {
                next.add(d);
            }
        }
        if (next.isEmpty()) {
            VisLabel none = new WrapLabel(text("calendar_upcoming_none"), UiTheme.style("label.small"));
            none.setColor(UiTheme.color("text.muted"));
            card.add(none).left().row();
            return card;
        }
        for (CalendarData.Dated dated : next) {
            card.add(fixtureRow(dated.date(), dated.entry(), save, onMatch)).growX().fillY().padBottom(UiTheme.space("xs"))
                    .minHeight(UiTheme.size("fixtures.row.min.h")).row();
        }
        return card;
    }

    /** one fixture as a row: the day and competition over the side, the opponent and the state (or the result) */
    static VisTable fixtureRow(LocalDate date, CalendarData.Entry entry, SaveGame save, Consumer<Match> onMatch) {
        VisTable row = new VisTable();
        row.add(strip(CalendarData.colorToken(entry.kind()))).width(UiTheme.size("calendar.strip.w")).growY()
                .padRight(UiTheme.space("xs"));
        boolean plain = plainFixture(entry); // POL-28: the side as its own mark, the opponent after it
        if (plain) {
            row.add(sideMark(entry)).width(UiTheme.size("fixtures.mark.w")).top().padRight(UiTheme.space("xs"));
        }
        VisTable lines = new VisTable();
        lines.defaults().left();
        String day = LanguageModLoader.format("calendar_upcoming_date",
                text(DAY_KEYS[date.getDayOfWeek().getValue() - 1]),
                GameFormat.formatter("schedule_day_pattern", "d MMM").format(date));
        VisLabel when = new WrapLabel(day + "  " + text(kindKey(entry.kind())), UiTheme.style("label.small"));
        when.setColor(UiTheme.color(CalendarData.colorToken(entry.kind())));
        lines.add(when).left().row();
        VisLabel who = new WrapLabel(plain ? opponentText(entry) : shortText(entry));
        who.setEllipsis(true);
        who.setColor(lineColor(entry));
        lines.add(who).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none")).row();
        // SCHED-TAGS: the big-match marks (Derby, Cup)
        List<FixtureTags.Tag> tags = entry.match() != null ? FixtureTags.of(entry.match()) : List.of();
        if (!tags.isEmpty()) {
            lines.add(FixtureTagBadge.badges(tags, com.rndmodgames.futtoboru.engine.fans.Derbies.rivalryName(entry.match()))).left().growX().minWidth(UiTheme.space("none")).row();
        }
        String dusk = lateLightTip(save, entry.match()); // POL-KICKOFF-LIGHT
        if (dusk != null) {
            lines.add(lateLightMark(dusk)).left().row();
        }
        String where = neutralGround(entry.match(), save);
        VisLabel state = new WrapLabel(where != null ? where : stateText(entry.match()), UiTheme.style("label.small"));
        state.setColor(UiTheme.color("text.secondary"));
        state.setEllipsis(true);
        lines.add(state).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none")).row();
        row.add(lines).growX().minWidth(UiTheme.space("none"));
        row.padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("xxs"));
        UiTooltips.tipText(row, longText(entry));
        if (entry.match() != null && onMatch != null) {
            row.setTouchable(Touchable.enabled);
            row.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    onMatch.accept(entry.match());
                }
            });
        }
        return row;
    }

    /** POL-28: the name of the home / away mark of a fixture row (tests) */
    static final String SIDE_MARK = "fixtures.side.mark";
    /** POL-28: the name of the "today" line between the played and the unplayed fixtures (tests) */
    static final String TODAY_LINE = "fixtures.today.line";

    /** POL-28: a match with a side to name (a league, cup or friendly match; not a trial or a letter) */
    static boolean plainFixture(CalendarData.Entry entry) {
        return entry.match() != null && !isLetter(entry) && entry.kind() != CalendarData.Kind.TRIAL_MATCH
                && entry.kind() != CalendarData.Kind.DRAW;
    }

    /** POL-28: "Bury", and for a played match "Bury 2-1" (the side is the mark's) */
    static String opponentText(CalendarData.Entry entry) {
        String who = opponent(entry);
        return entry.played() ? FriendlyArranger.fill(text("calendar_result"), who, entry.own(), entry.other()) : who;
    }

    /** POL-28: "H" (at home) or "A" (away) in its own column, the period word on hover */
    private static VisLabel sideMark(CalendarData.Entry entry) {
        VisLabel mark = new WrapLabel(side(entry), UiTheme.style("label.small"));
        mark.setName(SIDE_MARK);
        mark.setColor(UiTheme.color(entry.home() ? "text.heading" : "text.secondary"));
        UiTooltips.tipText(mark, text(entry.home() ? "pol28_at_home" : "pol28_away"));
        return mark;
    }

    /**
     * POL-28: where the "today" line goes among the rows of a month: before the first row not played yet (or dated
     * today or later), after the last when every row is played; -1 when the month does not hold today.
     *
     * @param dates  the rows' days, in order
     * @param played whether each row is played
     */
    static int todayIndex(List<LocalDate> dates, List<Boolean> played, LocalDate today, YearMonth month) {
        if (today == null || !YearMonth.from(today).equals(month)) {
            return -1;
        }
        for (int i = 0; i < dates.size(); i++) {
            if (!played.get(i) || dates.get(i).isAfter(today)) {
                return i;
            }
        }
        return dates.size();
    }

    /** POL-28: the line between the played and the unplayed fixtures: today's date over a rule */
    static VisTable todayLine(LocalDate today) {
        VisTable line = new VisTable();
        line.setName(TODAY_LINE);
        VisLabel label = new WrapLabel(FriendlyArranger.fill(text("pol28_today"), GameFormat.mediumDate(today)),
                UiTheme.style("label.small"));
        label.setColor(UiTheme.color("accent"));
        line.add(strip("accent")).height(UiTheme.size("calendar.strip.w")).growX().padRight(UiTheme.space("xs"));
        line.add(label);
        line.add(strip("accent")).height(UiTheme.size("calendar.strip.w")).growX().padLeft(UiTheme.space("xs"));
        return line;
    }

    /** POL-KICKOFF-LIGHT: the name of the small "late light" mark on a day or a fixture row */
    static final String LATE_LIGHT = "late-light";

    /**
     * POL-KICKOFF-LIGHT: the tooltip of a fixture's "late light" mark ("Late light: sunset 15:52; the light may fail
     * (4 stars)"), or null when the fixture does not run into the dusk (or no save, played, an evening under lamps).
     */
    static String lateLightTip(SaveGame save, Match match) {
        if (save == null || match == null) {
            return null;
        }
        com.rndmodgames.futtoboru.system.data.GameData data = com.rndmodgames.futtoboru.system.DatabaseLoader
                .getInstance().getGameData();
        com.rndmodgames.futtoboru.engine.grounds.KickOffLight.Reading r = com.rndmodgames.futtoboru.engine.grounds
                .KickOffLight.of(data != null ? data.atmosphere() : null, save, match);
        if (!com.rndmodgames.futtoboru.engine.grounds.KickOffLight.lateLight(r)) {
            return null;
        }
        return LanguageModLoader.format("calendar_late_light_tip", com.rndmodgames.futtoboru.tables.recruitment
                .PerceptionStars.withText(com.rndmodgames.futtoboru.engine.grounds.KickOffLight.line(r),
                        com.rndmodgames.futtoboru.engine.grounds.KickOffLight.stars(r)));
    }

    /** POL-KICKOFF-LIGHT: the small "late light" word in the warning colour, its why on hover */
    private static VisLabel lateLightMark(String tip) {
        VisLabel mark = new WrapLabel(text("calendar_late_light"), UiTheme.style("label.small"));
        mark.setName(LATE_LIGHT);
        mark.setColor(UiTheme.color("state.warning"));
        UiTooltips.tipText(mark, tip);
        return mark;
    }

    /** P2-14: "v Bolton (at Kennington Oval)" for a cup tie at a neutral ground, else null */
    private static String neutralGround(Match match, SaveGame save) {
        if (match == null || !NeutralVenues.isNeutral(match)) {
            return null;
        }
        Stadium ground = NeutralVenues.stadiumOf(match, save);
        return FriendlyArranger.fill(text("calendar_neutral"), ground != null ? ground.getName() : match.getVenue());
    }

    static VisTextButton button(String key, Runnable action) {
        VisTextButton button = new VisTextButton(text(key));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return button;
    }

    static Image strip(String colorToken) {
        return new Image(fill(colorToken));
    }

    private static Drawable fill(String colorToken) {
        return VisUI.getSkin().newDrawable("white", UiTheme.color(colorToken));
    }

    static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
