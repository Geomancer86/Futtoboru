package com.rndmodgames.futtoboru.tables.history;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.ConfederationGroups;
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
    private List<HistoryEntry> shown = java.util.List.of();
    private VisTable detail;
    private final VisScrollPane scroll;
    private String countryFilter;
    private HistoryProvider.Kind kindFilter = HistoryProvider.Kind.ALL;
    private int tierFilter;
    private java.util.Map<String, String> tiers = java.util.Map.of();
    /** widget names (headless tests find the controls by them) */
    public static final String DETAIL = "history_detail", COUNTRY_BOX = "history_country_box", VIEW_PREFIX = "history_view_",
            KIND_PREFIX = "history_kind_", TIER_PREFIX = "history_tier_", GROUP_PREFIX = "history_group_";
    private MainMenuManager menuManager;

    public HistoryScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
        scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** Reads the history again (a season may have finished) and shows it. */
    public void updateDynamicComponents() {
        entries = HistoryProvider.forGame(game.getSession().getGame(), game.getSession().database().getGameData());
        tiers = ConfederationGroups.tiers(game.getSession().database().getGameData());
        if (selected == null || !entries.contains(selected)) {
            selected = defaultSelection(entries, homeCountry(), seasonStartYear());
        }
        render();
    }

    /**
     * FIX-ARGREV-02: the table the screen opens on: the career country's newest league table (else its newest cup
     * detail), never another country's; none when that country has none yet (the neutral empty state). With no
     * career country the newest entry with a detail.
     */
    public static HistoryEntry defaultSelection(List<HistoryEntry> list, String home) {
        if (home == null) {
            return firstWithDetail(list);
        }
        HistoryEntry cup = null;
        for (HistoryEntry e : list) { // newest first
            if (home.equals(e.country) && (!e.table.isEmpty() || !e.ties.isEmpty())) {
                if (!e.cup) {
                    return e;
                }
                cup = cup == null ? e : cup;
            }
        }
        return cup;
    }

    /** the start year of the career's current season (0 when there is no game date) */
    private int seasonStartYear() {
        SaveGame save = game.getSession().getGame();
        return save == null || save.getGameDate() == null ? 0
                : com.rndmodgames.futtoboru.engine.era.LawsPage.seasonStartYear(save.getGameDate().toLocalDate());
    }

    /**
     * ENGREV-08: the same, but when the career country's newest table is older than the season before the current one
     * (a 1965 career whose country has no table since 1925-26), the screen opens on the newest table of any country,
     * the most recent season there is. {@code currentStartYear} 0 skips this.
     */
    public static HistoryEntry defaultSelection(List<HistoryEntry> list, String home, int currentStartYear) {
        HistoryEntry own = defaultSelection(list, home);
        if (currentStartYear <= 0 || home == null || (own != null && own.startYear >= currentStartYear - 1)) {
            return own;
        }
        HistoryEntry any = firstWithDetail(list);
        return any != null && (own == null || any.startYear > own.startYear) ? any : own;
    }

    private static HistoryEntry firstWithDetail(List<HistoryEntry> list) {
        for (HistoryEntry e : list) {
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

        addYours(); // UXP-23: your club first: the primary action, its honours, its records
        if (entries.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("history_none"));
            none.setWrap(true);
            none.setColor(UiTheme.color("text.secondary"));
            content.add(none).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).pad(UiTheme.space("sm")).row();
            // RES-03c: a club's first season has its own record, founding, ground and results to show
            SaveGame first = game.getSession().getGame();
            com.rndmodgames.futtoboru.ui.CardFlow own = com.rndmodgames.futtoboru.tables.club.FirstSeasonCards.build(
                    game.getSession(), first != null ? first.getCurrentClub() : null, menuManager);
            if (own != null) {
                content.add(own).left().growX().pad(UiTheme.space("sm")).row();
            }
            addYours(true);
            addMeetings(); // LG-1892g: a meeting is on the record before the first table is final
            return;
        }

        addFilters();
        shown = HistoryProvider.filter(entries, countryFilter, kindFilter, tierFilter);
        if (selected == null || !shown.contains(selected)) {
            selected = defaultSelection(shown, homeCountry(), seasonStartYear());
        }
        // FIX-HISTORY: the detail of the selected row sits above the list, so View shows it without hunting for it
        if (selected != null) {
            detail = new VisTable();
            detail.setName(DETAIL);
            detail.add(detailHeading(selected)).left().growX().row();
            detail.add(selected.cup ? ties(selected) : table(selected)).left().pad(UiTheme.space("xs")).row();
            com.rndmodgames.futtoboru.ui.UiFit.fit(detail); // the fixed columns give way in a 960x540 window
            if (!sideBySide()) {
                content.add(detail).left().growX().row();
                addOfficials(selected.season);
                content.addSeparator().pad(UiTheme.space("xs")).row();
            }
        }
        // RES-03a: from 1600 design pixels the table sits beside the honours list (no empty right half)
        VisTable honoursBlock = sideBySide() && selected != null ? new VisTable() : content;
        honoursBlock.top().left();
        heading(honoursBlock, LanguageModLoader.getValue("history_honours"));
        if (shown.isEmpty()) {
            honoursBlock.add(prose(t("history_filter_none"), "text.secondary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("xs")).row();
        }
        VisTable honours = new VisTable(true);
        List<HistoryEntry> winners = HistoryProvider.winners(shown);
        for (java.util.Map.Entry<String, List<HistoryEntry>> group : HistoryProvider.grouped(winners, homeCountry()).entrySet()) {
            HistoryEntry first = group.getValue().get(0);
            VisLabel country = new WrapLabel(first.country == null ? t("unknown") : first.countryName);
            country.setName(GROUP_PREFIX + group.getKey());
            country.setFontScale(UiTheme.fontScale("subheading"));
            country.setColor(UiTheme.color("text.heading"));
            VisTable line = new VisTable();
            line.add(country).left().minWidth(WrapLabel.narrowest());
            String ct = first.country == null ? null : tiers.get(first.country);
            if (ct != null && ConfederationGroups.TIERS.contains(ct)) {
                line.add(CompetitionsScreenTable.tierBadge(ct, group.getKey())).left().padLeft(UiTheme.space("xs"));
            }
            honours.add(line).colspan(6).left().padTop(UiTheme.space("md")).row();
            honours.add(new WrapLabel(t("history_season"))).width(UiTheme.size("col.mid")).left();
            honours.add(new WrapLabel(t("history_competition"))).width(wide()).left();
            honours.add(new WrapLabel(t("history_winner"))).width(club()).left();
            honours.add(new WrapLabel(t("history_runner_up"))).width(club()).left();
            honours.add(new WrapLabel(t("history_source"))).width(source()).left();
            honours.add().row();
            for (HistoryEntry e : group.getValue()) {
                boolean on = e == selected;
                honours.add(mark(new WrapLabel(e.season), on)).left();
                String comp = e.tier > 0 ? LanguageModLoader.format("history_competition_level", e.competition, e.tier)
                        : e.competition;
                honours.add(mark(new WrapLabel(comp), on)).left();
                VisLabel winner = mark(new WrapLabel(e.winner), on);
                honours.add(winner).left();
                honours.add(mark(new WrapLabel(e.runnerUp != null ? e.runnerUp : "-"), on)).left();
                honours.add(mark(new WrapLabel(sourceLabel(e)), on)).left();
                if (!e.table.isEmpty() || !e.ties.isEmpty()) {
                    VisTextButton view = new VisTextButton(t("history_view"));
                    view.setName(VIEW_PREFIX + winners.indexOf(e));
                    view.setDisabled(on);
                    UiTooltips.tip(view, "tip_ux_history_view");
                    view.addListener(new ChangeListener() {
                        @Override
                        public void changed(ChangeEvent event, Actor actor) {
                            select(e);
                        }
                    });
                    honours.add(view).left();
                } else {
                    honours.add();
                }
                honours.row();
            }
        }
        com.rndmodgames.futtoboru.ui.UiFit.fit(honours);
        honoursBlock.add(honours).left().pad(UiTheme.space("xs")).row();
        if (honoursBlock != content) {
            content.add(new com.rndmodgames.futtoboru.ui.SideBySide(detail, honoursBlock, UiTheme.space("lg"), 0f, false))
                    .left().growX().row();
            addOfficials(selected.season);
            content.addSeparator().pad(UiTheme.space("xs")).row();
        }
        addYours(true); // UXP-23: the honours and records cards under the list
        addSeasonPages();
        addMeetings(); // LG-1892g
    }

    /** UXP-23: the top of the screen is the player's own club (see {@link HistoryYours}) */
    private void addYours() {
        addYours(false);
    }

    private void addYours(boolean cardsPart) {
        SaveGame save = game.getSession().getGame();
        Club club = save != null ? save.getCurrentClub() : null;
        if (club != null) {
            content.add(HistoryYours.build(save, club, HistoryProvider.filter(entries, countryFilter, kindFilter, tierFilter), menuManager, this::select, cardsPart)).left().growX().row();
        }
    }

    /** @return the entries the screen holds (the ones {@link #select} takes) */
    public List<HistoryEntry> entries() {
        return entries;
    }

    /** View: select the entry, draw it again and bring the detail into the viewport (FIX-HISTORY) */
    public void select(HistoryEntry e) {
        selected = e;
        render();
        scroll.layout();
        scroll.setScrollY(0);
        scroll.updateVisualScroll();
    }

    private VisLabel mark(VisLabel label, boolean on) {
        if (on) {
            label.setColor(UiTheme.color("state.winner"));
        }
        return label;
    }

    private Actor detailHeading(HistoryEntry e) {
        VisLabel label = new WrapLabel(e.season + " " + e.competition + " - "
                + t(e.cup ? "history_results" : "history_final_table") + " (" + sourceLabel(e) + ")");
        label.setFontScale(UiTheme.fontScale("subheading"));
        label.setColor(UiTheme.color("text.heading"));
        label.setWrap(true);
        VisTable box = new VisTable();
        box.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("xs")).padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs"));
        return box;
    }

    private String homeCountry() {
        SaveGame save = game.getSession().getGame();
        Club club = save != null ? save.getCurrentClub() : null;
        return club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    /** the filter rows: country (the career's first), league or cup, league level */
    private void addFilters() {
        VisTable bar = new VisTable(true);
        List<String> countries = HistoryProvider.countries(entries, homeCountry());
        if (countries.size() > 1) {
            List<String> names = new java.util.ArrayList<>();
            names.add(t("history_filter_all_countries"));
            for (String id : countries) {
                for (HistoryEntry e : entries) {
                    if (id.equals(e.country)) {
                        names.add(e.countryName != null ? e.countryName : id);
                        break;
                    }
                }
            }
            VisSelectBox<String> box = new VisSelectBox<>();
            box.setName(COUNTRY_BOX);
            box.setItems(names.toArray(new String[0]));
            int at = countryFilter == null ? 0 : countries.indexOf(countryFilter) + 1;
            box.setSelectedIndex(Math.max(0, at));
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    int i = box.getSelectedIndex();
                    countryFilter = i <= 0 ? null : countries.get(i - 1);
                    render();
                }
            });
            bar.add(new WrapLabel(t("history_filter_country"))).left();
            bar.add(box).left().minWidth(WrapLabel.narrowest()).row();
        }
        VisTable kinds = new VisTable(true);
        kinds.add(new WrapLabel(t("history_filter_kind"))).left();
        for (HistoryProvider.Kind k : HistoryProvider.Kind.values()) {
            kinds.add(filterButton(kindLabel(k), KIND_PREFIX + k.name(),
                    k == kindFilter, () -> kindFilter = k)).left();
        }
        bar.add(kinds).colspan(2).left().row();
        List<Integer> levels = HistoryProvider.tiers(entries);
        if (levels.size() > 1) {
            VisTable tierRow = new VisTable(true);
            tierRow.add(new WrapLabel(t("history_filter_tier"))).left();
            tierRow.add(filterButton(t("history_tier_any"), TIER_PREFIX + 0, tierFilter == 0, () -> tierFilter = 0)).left();
            for (int level : levels) {
                tierRow.add(filterButton(String.valueOf(level), TIER_PREFIX + level, tierFilter == level,
                        () -> tierFilter = level)).left();
            }
            bar.add(tierRow).colspan(2).left().row();
        }
        content.add(bar).left().pad(UiTheme.space("xs")).row();
    }

    private static String kindLabel(HistoryProvider.Kind k) {
        switch (k) {
        case LEAGUE:
            return t("history_kind_league");
        case CUP:
            return t("history_kind_cup");
        default:
            return t("history_kind_all");
        }
    }

    private VisTextButton filterButton(String label, String name, boolean current, Runnable set) {
        VisTextButton b = new VisTextButton(label);
        b.setName(name);
        b.setDisabled(current);
        // POL-23: a short label ("All", "1", "2") says what it filters on hover (UX-03)
        com.rndmodgames.futtoboru.ui.UiTooltips.tipText(b, t(name.startsWith(KIND_PREFIX) ? "history_filter_kind"
                : "history_filter_tier") + " " + label);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                set.run();
                render();
            }
        });
        return b;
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
            VisTextButton open = new VisTextButton(LanguageModLoader.format("season_page_link", Season.shown(year)));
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
        heading(content, text);
    }

    private void heading(VisTable into, String text) {
        VisLabel label = new WrapLabel(text);
        label.setFontScale(UiTheme.fontScale("subheading"));
        label.setColor(UiTheme.color("text.heading"));
        label.setWrap(true);
        into.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("xs"))
                .padTop(UiTheme.space("md")).padBottom(UiTheme.space("xs")).row();
    }

    /** RES-03a: the detail and the honours list side by side (a window of 1600 design pixels or more) */
    private static boolean sideBySide() {
        return com.rndmodgames.futtoboru.ui.UiScale.isWide();
    }

    /** FIX-HISTORY: column widths that sum to less than a 960x540 window's pane (the theme's widths, capped) */
    private static float club() {
        return Math.min(UiTheme.size("col.club"), com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 190f : 140f) /* RES-01: room at 1600+ */;
    }

    private static float wide() {
        return Math.min(UiTheme.size("col.wide"), com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 200f : 130f);
    }

    private static float venue() {
        return Math.min(UiTheme.size("col.wide"), com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 240f : 130f);
    }

    private static float source() {
        return Math.max(UiTheme.size("col.short"), com.rndmodgames.futtoboru.ui.UiScale.isWide() ? 110f : 80f);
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
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_home"))).width(club()).left();
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_score"))).width(UiTheme.size("col.score"));
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_away"))).width(club()).left();
        tbl.add(new WrapLabel(LanguageModLoader.getValue("history_venue"))).width(venue()).left();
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
