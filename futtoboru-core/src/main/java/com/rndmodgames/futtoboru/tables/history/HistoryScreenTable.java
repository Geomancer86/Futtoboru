package com.rndmodgames.futtoboru.tables.history;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.history.OfficialsHistory;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.MeetingReport;
import com.rndmodgames.futtoboru.engine.season.SeasonPage;
import com.rndmodgames.futtoboru.engine.season.TestMatchReport;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * History screen (U-07): champions and cup winners, newest first, and below it the final table (league) or the
 * results (cup) of the selected entry. Seasons before the game's start come from the real results (E-00b, D17
 * reference data); played seasons from the game's own final tables. Data comes from {@link HistoryProvider}.
 */
public class HistoryScreenTable extends VisTable {

    private final Futtoboru game;
    private final VisTable content = new VisTable(true);
    private List<HistoryEntry> entries;
    private HistoryEntry selected;
    private MainMenuManager menuManager;

    public HistoryScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** Reads the history again (a season may have finished) and shows it. */
    public void updateDynamicComponents() {
        entries = HistoryProvider.forGame(game.getSession().getGame(), game.getSession().database().getGameData());
        if (selected == null || !entries.contains(selected)) {
            selected = firstWithDetail();
        }
        render();
    }

    private HistoryEntry firstWithDetail() {
        for (HistoryEntry e : entries) {
            if (!e.table.isEmpty() || !e.ties.isEmpty()) {
                return e;
            }
        }
        return null;
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }

    private void render() {
        content.clear();
        content.top().left();

        VisLabel title = new WrapLabel(LanguageModLoader.getValue("history_title"));
        // U-20 lane D: the title in the title font and the heading colour; prose left at a readable width
        title.setFontScale(UiTheme.fontScale("title"));
        title.setColor(UiTheme.color("text.heading"));
        content.add(title).left().pad(UiTheme.space("sm")).row();
        content.addSeparator().pad(UiTheme.space("xs")).row();

        if (entries.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("history_none"));
            none.setWrap(true);
            none.setColor(UiTheme.color("text.secondary"));
            content.add(none).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm")).row();
            addMeetings(); // LG-1892g: a meeting is on the record before the first table is final
            return;
        }

        addSeasonPages();
        heading(LanguageModLoader.getValue("history_honours"));
        VisTable honours = new VisTable(true);
        honours.add(new WrapLabel(LanguageModLoader.getValue("history_season"))).width(UiTheme.size("col.mid")).left();
        honours.add(new WrapLabel(LanguageModLoader.getValue("history_competition"))).width(UiTheme.size("col.wide")).left();
        honours.add(new WrapLabel(LanguageModLoader.getValue("history_winner"))).width(UiTheme.size("col.club")).left();
        honours.add(new WrapLabel(LanguageModLoader.getValue("history_runner_up"))).width(UiTheme.size("col.club")).left();
        honours.add(new WrapLabel(LanguageModLoader.getValue("history_source"))).width(UiTheme.size("col.short")).left();
        honours.add().row();
        for (HistoryEntry e : HistoryProvider.winners(entries)) {
            honours.add(new WrapLabel(e.season)).left();
            honours.add(new WrapLabel(e.competition)).left();
            VisLabel winner = new WrapLabel(e.winner);
            if (e == selected) {
                winner.setColor(UiTheme.color("state.winner"));
            }
            honours.add(winner).left();
            honours.add(new WrapLabel(e.runnerUp != null ? e.runnerUp : "-")).left();
            honours.add(new WrapLabel(sourceLabel(e))).left();
            if (!e.table.isEmpty() || !e.ties.isEmpty()) {
                VisTextButton view = new VisTextButton(LanguageModLoader.getValue("history_view"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(view, "tip_ux_history_view");
                view.addListener(new ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        selected = e;
                        render();
                    }
                });
                honours.add(view).left();
            } else {
                honours.add();
            }
            honours.row();
        }
        content.add(honours).left().pad(UiTheme.space("xs")).row();
        addMeetings(); // LG-1892g

        if (selected != null) {
            content.addSeparator().pad(UiTheme.space("xs")).row();
            heading(selected.season + " " + selected.competition + " - "
                    + t(selected.cup ? "history_results" : "history_final_table") + " (" + sourceLabel(selected) + ")");
            content.add(selected.cup ? ties(selected) : table(selected)).left().pad(UiTheme.space("xs")).row();
            addOfficials(selected.season);
        }
    }

    /** REF-02 (D68): the real officials of the selected season as the papers printed them, read-only history (D17). */
    private void addOfficials(String season) {
        List<OfficialsHistory> rows = OfficialsHistory.of(game.getSession().database().getGameData(), season);
        if (rows.isEmpty()) {
            return;
        }
        content.addSeparator().pad(UiTheme.space("xs")).row();
        heading(LanguageModLoader.format("off_title", season));
        content.add(prose(t("off_note"), "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("xs")).row();
        content.add(OfficialsView.list(rows, false)).left().pad(UiTheme.space("xs")).row();
    }

    /** LG-1892g: the annual meetings this game held (ballot one, and ballot two for the Second Division) and the test matches. */
    private void addMeetings() {
        SaveGame save = game.getSession().getGame();
        List<MeetingReport.Meeting> meetings = MeetingReport.held(save);
        TestMatchReport.Series tests = TestMatchReport.latest(save);
        if (meetings.isEmpty() && tests == null) {
            return;
        }
        if (!meetings.isEmpty()) {
            heading(t("history_meetings"));
            for (MeetingReport.Meeting m : meetings) {
                content.add(prose(LanguageModLoader.format("history_meeting_title", m.league().getName(), m.season()),
                        "text.primary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("xs")).row();
                content.add(prose(LanguageModLoader.format("history_ballot_one", m.one().places(), names(m.one().elected()),
                        names(m.one().left())), "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
                if (m.two() != null) {
                    content.add(prose(LanguageModLoader.format("history_ballot_two", m.two().places(),
                            names(m.two().elected()), names(m.two().left())), "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                            .padLeft(UiTheme.space("md")).row();
                }
                if (m.excused() != null) {
                    content.add(prose(LanguageModLoader.format("history_meeting_excused", m.excused()), "text.secondary"))
                            .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
                }
            }
        }
        if (tests != null) {
            heading(LanguageModLoader.format("history_testmatches", tests.season()));
            for (TestMatchReport.Tie tie : tests.ties()) {
                StringBuilder scores = new StringBuilder();
                for (TestMatchReport.Game g : tie.games()) {
                    scores.append(scores.length() > 0 ? "; " : "").append(g.played() ? g.score() : g.when());
                }
                String line = LanguageModLoader.format("history_testmatch_line", tie.first() + " v " + tie.second(),
                        scores + (tie.meaning() != null ? ". " + tie.meaning() : ""));
                content.add(prose(line, "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("md")).row();
            }
        }
    }

    private static String names(List<String> clubs) {
        return clubs.isEmpty() ? t("history_ballot_nobody") : String.join(", ", clubs);
    }

    private VisLabel prose(String text, String colour) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }

    /** AN-01: one line a season the club has a page for: "1888-89: the season page". */
    private void addSeasonPages() {
        SaveGame save = game.getSession().getGame();
        Club club = save != null ? save.getCurrentClub() : null;
        List<Integer> years = SeasonPage.years(save, club);
        if (years.isEmpty() || menuManager == null) {
            return;
        }
        heading(t("season_page_history"));
        VisTable lines = new VisTable(true);
        for (Integer year : years) {
            VisTextButton open = new VisTextButton(LanguageModLoader.format("season_page_link", Season.label(year)));
            open.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    menuManager.openSeasonPage(year);
                }
            });
            lines.add(open).left().row();
        }
        content.add(lines).left().pad(UiTheme.space("xs")).row();
    }

    private void heading(String text) {
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale("subheading"));
        label.setColor(UiTheme.color("text.heading"));
        label.setWrap(true);
        content.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("xs"))
                .padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
    }

    private static String sourceLabel(HistoryEntry e) {
        return t(e.source == HistoryEntry.Source.REFERENCE ? "history_source_reference" : "history_source_played");
    }

    private static VisTable table(HistoryEntry e) {
        VisTable tbl = new VisTable(true);
        tbl.add(UiTooltips.header("history_pos", "tip_pos")).width(UiTheme.size("table.league.pos"));
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_club"))).width(UiTheme.size("table.league.club")).left();
        String[][] stats = { { "history_p", "tip_played" }, { "history_w", "tip_won" }, { "history_d", "tip_drawn" },
                { "history_l", "tip_lost" }, { "history_f", "tip_goals_for" }, { "history_a", "tip_goals_against" } };
        for (String[] k : stats) {
            tbl.add(UiTooltips.header(k[0], k[1])).width(UiTheme.size("table.league.stat"));
        }
        tbl.add(UiTooltips.header("history_pts", "tip_points")).width(UiTheme.size("table.league.pts"));
        tbl.row();
        for (HistoryEntry.TableRow r : e.table) {
            tbl.add(new WrapLabel(String.valueOf(r.position)));
            VisLabel club = new WrapLabel(r.club);
            if (r.position == 1) {
                club.setColor(UiTheme.color("state.winner"));
            }
            tbl.add(club).left();
            for (int v : new int[] { r.played, r.won, r.drawn, r.lost, r.goalsFor, r.goalsAgainst, r.points }) {
                tbl.add(new WrapLabel(String.valueOf(v)));
            }
            tbl.row();
        }
        return tbl;
    }

    private static VisTable ties(HistoryEntry e) {
        VisTable tbl = new VisTable(true);
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_round"))).width(UiTheme.size("col.short")).left();
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_date"))).width(UiTheme.size("col.mid")).left();
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_home"))).width(UiTheme.size("col.club")).left();
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_score"))).width(UiTheme.size("col.score"));
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_away"))).width(UiTheme.size("col.club")).left();
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_venue"))).width(UiTheme.size("col.wide")).left();
        tbl.row();
        for (HistoryEntry.Tie tie : e.ties) {
            tbl.add(new WrapLabel(tie.round)).left();
            tbl.add(new WrapLabel(tie.date != null ? tie.date : "-")).left();
            tbl.add(new WrapLabel(tie.home)).left();
            String score = tie.walkover != null ? LanguageModLoader.getValue("history_walkover")
                    : tie.homeGoals + " - " + tie.awayGoals;
            tbl.add(new WrapLabel(score));
            tbl.add(new WrapLabel(tie.away)).left();
            tbl.add(new WrapLabel(tie.venue != null ? tie.venue : "")).left();
            tbl.row();
        }
        if (e.winner != null) {
            VisLabel w = new WrapLabel(LanguageModLoader.getValue("history_winner") + ": " + e.winner);
            w.setColor(UiTheme.color("state.winner"));
            tbl.add(w).colspan(6).left().padTop(UiTheme.space("xs")).row();
        }
        return tbl;
    }
}
