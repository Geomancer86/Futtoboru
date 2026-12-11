package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-07: what the Fixtures screen adds to the month: the primary action on top (the next match: its preview), the
 * club's competition filter (all, or one), the results card (score, opponent and competition as links, a rearranged
 * match with its why) and the empty state before the fixture list is out. The month and the upcoming card take the
 * same filter.
 */
public final class FixturesPanel {

    static final String NEXT = "uxp07.next";
    static final String SHEET = "uxp07.sheet";
    static final String FILTER = "uxp07.filter";
    static final String RESULTS = "uxp07.results";
    static final String RESULT_ROW = "uxp07.result.row.";
    static final String EMPTY = "uxp07.empty";
    static final String NO_RESULTS = "uxp07.results.none";
    static final String FILTER_EMPTY = "uxp07.filter.empty";
    static final String SHOW_ALL = "uxp07.show.all";

    /** how many results the card lists, newest first */
    static final int RESULTS_SHOWN = 8;
    /** the filter key of the matches that belong to no competition (friendlies, tours) */
    static final long FRIENDLIES = -1L;

    /** the screen's filter, kept for the session: null = every competition */
    static final class View {
        Long competition;
    }

    private FixturesPanel() {
    }

    static long keyOf(Match match) {
        Integer type = match.getMatchType();
        boolean competitive = type != null && (type == Match.LEAGUE_MATCH || type == Match.CUP_MATCH);
        return competitive && match.getCompetitionId() != null ? match.getCompetitionId() : FRIENDLIES;
    }

    static boolean passes(View view, Match match) {
        return view == null || view.competition == null || match == null || keyOf(match) == view.competition;
    }

    /** the month's cells with the other competitions' matches left out (letters, training and deadlines stay) */
    static List<CalendarData.Cell> filter(List<CalendarData.Cell> cells, View view) {
        if (view == null || view.competition == null) {
            return cells;
        }
        List<CalendarData.Cell> out = new ArrayList<>();
        for (CalendarData.Cell cell : cells) {
            List<CalendarData.Entry> kept = new ArrayList<>();
            for (CalendarData.Entry entry : cell.entries()) {
                if (entry.match() == null || MonthView.isLetter(entry) || passes(view, entry.match())) {
                    kept.add(entry);
                }
            }
            out.add(new CalendarData.Cell(cell.date(), cell.inMonth(), cell.today(), kept));
        }
        return out;
    }

    /** the competitions the club's fixtures are in, by key, in the order of first date; friendlies last */
    static Map<Long, String> competitionsOf(SaveGame save, Club club) {
        List<Match> all = new ArrayList<>(CalendarData.fixtures(club));
        all.sort(Comparator.comparing(Match::getMatchDateTime));
        Map<Long, String> out = new LinkedHashMap<>();
        boolean friendly = false;
        for (Match m : all) {
            long key = keyOf(m);
            if (key == FRIENDLIES) {
                friendly = true;
            } else if (!out.containsKey(key)) {
                String name = HomeDashboard.competitionName(save, key);
                out.put(key, name != null ? name : LanguageModLoader.getValue("uxp07_competition_other"));
            }
        }
        if (friendly) {
            out.put(FRIENDLIES, LanguageModLoader.getValue("uxp07_friendlies"));
        }
        return out;
    }

    /** the top row: the next match (primary), the team sheet, and the competition filter */
    static VisTable topBar(SaveGame save, Club club, MainMenuManager menu, View view, Runnable onChange) {
        VisTable bar = new VisTable(true);
        List<CalendarData.Dated> next = CalendarData.upcomingForGame(save, 1);
        VisTextButton primary;
        if (next.isEmpty()) {
            primary = new VisTextButton(LanguageModLoader.getValue("uxp07_inbox"));
            primary.addListener(click(() -> {
                if (menu != null) {
                    menu.setActiveMainScreen(GameScreenId.INBOX);
                }
            }));
            UiTooltips.tip(primary, "tip_uxp07_inbox");
        } else {
            CalendarData.Dated dated = next.get(0);
            LocalDate date = dated.date();
            String opponent = dated.entry().opponent() != null ? dated.entry().opponent()
                    : LanguageModLoader.getValue("schedule_opponent_tbd");
            primary = new VisTextButton(LanguageModLoader.format("uxp07_next", day(date), opponent));
            primary.addListener(click(() -> {
                if (menu != null && dated.entry().match() != null) {
                    menu.showMatchPreview(dated.entry().match());
                }
            }));
            UiTooltips.tip(primary, "tip_uxp07_next");
        }
        primary.setName(NEXT);
        bar.add(primary).left();
        VisTextButton sheet = new VisTextButton(LanguageModLoader.getValue("uxp07_sheet"));
        sheet.setName(SHEET);
        sheet.addListener(click(() -> {
            if (menu != null) {
                menu.openTeamSheet();
            }
        }));
        UiTooltips.tip(sheet, "tip_uxp07_sheet");
        bar.add(sheet).left();
        bar.add().expandX();
        Map<Long, String> competitions = competitionsOf(save, club);
        if (competitions.size() > 1 || view.competition != null) {
            VisLabel label = new WrapLabel(LanguageModLoader.getValue("uxp07_filter"));
            label.setColor(UiTheme.color("text.secondary"));
            bar.add(label).right();
            List<Long> keys = new ArrayList<>();
            List<String> names = new ArrayList<>();
            keys.add(null);
            names.add(LanguageModLoader.getValue("uxp07_all"));
            for (Map.Entry<Long, String> e : competitions.entrySet()) {
                keys.add(e.getKey());
                names.add(e.getValue());
            }
            VisSelectBox<String> box = new VisSelectBox<>();
            box.setName(FILTER);
            box.setItems(names.toArray(new String[0]));
            box.setSelectedIndex(Math.max(keys.indexOf(view.competition), 0));
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    view.competition = keys.get(box.getSelectedIndex());
                    onChange.run();
                }
            });
            UiTooltips.tip(box, "tip_uxp07_filter");
            bar.add(box).right().minWidth(UiTheme.size("col.wide"));
        }
        return bar;
    }

    /** "Sat 14 Aug": the weekday and the day in the language's pattern */
    static String day(LocalDate date) {
        return LanguageModLoader.getValue(MonthView.DAY_KEYS[date.getDayOfWeek().getValue() - 1]) + " "
                + com.rndmodgames.localization.GameFormat.formatter("schedule_day_pattern", "d MMM").format(date);
    }

    /** the whole-screen empty state: no fixtures at all yet */
    static VisTable emptyState(boolean drawn, MainMenuManager menu) {
        VisTable card = new VisTable(true);
        card.top().left();
        card.setName(EMPTY);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("uxp07_empty_title"));
        title.setFontScale(UiTheme.fontScale("subheading"));
        card.add(title).left().row();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue(drawn ? "uxp07_empty_drawn" : "uxp07_empty_arranged"));
        why.setWrap(true);
        why.setColor(UiTheme.color("text.muted"));
        card.add(why).growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none")).row();
        return card;
    }

    /** the card of the last results: day, side, opponent (link), score (opens the match), competition (link) */
    static VisTable resultsCard(SaveGame save, Club club, ShellSkin skin, MainMenuManager menu, View view) {
        VisTable card = MonthView.card("uxp07_results", skin);
        card.setName(RESULTS);
        List<Match> played = new ArrayList<>();
        for (Match m : CalendarData.fixtures(club)) {
            if (Boolean.TRUE.equals(m.getIsPlayed()) && passes(view, m)) {
                played.add(m);
            }
        }
        played.sort(Comparator.comparing(Match::getMatchDateTime).reversed());
        if (played.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("uxp07_results_none"), UiTheme.style("label.small"));
            none.setName(NO_RESULTS);
            none.setColor(UiTheme.color("text.muted"));
            card.add(none).left().row();
            return card;
        }
        List<Competition> competitions = CalendarData.competitionsOf(save);
        Function<Long, String> names = CalendarData.clubNames(save);
        int shown = 0;
        for (Match m : played) {
            if (shown++ >= RESULTS_SHOWN) {
                break;
            }
            card.add(resultRow(save, club, m, competitions, names, menu)).growX().padBottom(UiTheme.space("xs")).row();
        }
        return card;
    }

    private static VisTable resultRow(SaveGame save, Club club, Match match, List<Competition> competitions,
            Function<Long, String> names, MainMenuManager menu) {
        CalendarData.Entry entry = CalendarData.fixtureEntry(match, club, competitions, names);
        VisTable row = new VisTable(true);
        row.setName(RESULT_ROW + match.getId());
        row.add(MonthView.strip(CalendarData.colorToken(entry.kind()))).width(UiTheme.size("calendar.strip.w")).growY();
        VisLabel day = new WrapLabel(day(match.getMatchDateTime().toLocalDate()), UiTheme.style("label.small"));
        day.setColor(UiTheme.color("text.secondary"));
        row.add(day).width(UiTheme.size("col.value")).left();
        VisLabel side = new WrapLabel(LanguageModLoader.getValue(entry.home() ? "calendar_home" : "calendar_away"),
                UiTheme.style("label.small"));
        side.setColor(UiTheme.color(entry.home() ? "text.heading" : "text.secondary"));
        row.add(side).width(UiTheme.size("fixtures.mark.w")).left();
        Long opponentId = entry.home() ? match.getAwayClubId() : match.getHomeClubId();
        Club opponent = opponentId != null ? save.getClubById(opponentId) : null;
        String opponentName = entry.opponent() != null ? entry.opponent()
                : LanguageModLoader.getValue("schedule_opponent_tbd");
        VisLabel who = opponent != null ? EntityLink.toClub(menu, opponent, opponentName) : new WrapLabel(opponentName);
        row.add(who).left().growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        String token = entry.outcome() == CalendarData.Outcome.WIN ? "state.positive"
                : entry.outcome() == CalendarData.Outcome.LOSS ? "state.negative" : "text.heading";
        String score = FriendlyArranger.fill(LanguageModLoader.getValue("uxp07_score"), entry.own(), entry.other());
        row.add(new EntityLink(score, () -> {
            if (menu != null) {
                menu.showMatchResult(match);
            }
        }, token)).right();
        row.row();
        row.add();
        VisTable second = new VisTable(true);
        second.add(competitionLink(save, match, menu)).left();
        if (match.getPostponedFrom() != null) { // POST-01: put off or replayed, and why
            VisLabel why = new WrapLabel(MonthView.stateText(match), UiTheme.style("label.small"));
            why.setColor(UiTheme.color("state.warning"));
            why.setWrap(true);
            second.add(why).left().growX().minWidth(UiTheme.space("none")).prefWidth(UiTheme.space("none"));
        }
        row.add(second).colspan(4).left().growX().minWidth(UiTheme.space("none")).row();
        return row;
    }

    /** the competition of a match as a link to its page (friendlies: plain) */
    public static VisLabel competitionLink(SaveGame save, Match match, MainMenuManager menu) {
        Long id = keyOf(match) == FRIENDLIES ? null : match.getCompetitionId();
        String name = id == null ? LanguageModLoader.getValue("uxp07_friendlies") : HomeDashboard.competitionName(save, id);
        if (name == null) {
            name = LanguageModLoader.getValue("uxp07_competition_other");
        }
        if (id != null) {
            if (save.getMainAuthority() != null) {
                for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(save)) {
                    if (league != null && id.equals(league.getId())) {
                        return EntityLink.toLeague(menu, league, name);
                    }
                }
            }
            if (save.getAllCups() != null) {
                for (Competition cup : save.getAllCups()) {
                    if (cup != null && id.equals(cup.getId())) {
                        return EntityLink.toCup(menu, cup, name);
                    }
                }
            }
        }
        VisLabel plain = new WrapLabel(name, UiTheme.style("label.small"));
        plain.setColor(UiTheme.color("text.secondary"));
        return plain;
    }

    /** the filter has hidden every fixture: say so and offer the way back */
    static VisTable filterEmpty(View view, Runnable onChange) {
        VisTable card = new VisTable(true);
        card.setName(FILTER_EMPTY);
        VisLabel none = new WrapLabel(LanguageModLoader.getValue("uxp07_filter_none"), UiTheme.style("label.small"));
        none.setColor(UiTheme.color("text.muted"));
        card.add(none).left();
        VisTextButton all = new VisTextButton(LanguageModLoader.getValue("uxp07_show_all"));
        all.setName(SHOW_ALL);
        all.addListener(click(() -> {
            view.competition = null;
            onChange.run();
        }));
        UiTooltips.tip(all, "tip_uxp07_show_all");
        card.add(all).left();
        return card;
    }

    private static ChangeListener click(Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        };
    }
}
