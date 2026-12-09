package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-08a: the Statistics view of a division: top scorers, form over the last six, crowds, fouls (only where stored).
 * Built from {@link LeagueStatsData}; the section tables carry the names below for the layout test.
 */
public final class LeagueStatsView extends VisTable {

    public static final String SCORERS_NAME = "stats-scorers";
    public static final String FORM_NAME = "stats-form";
    public static final String CROWDS_NAME = "stats-crowds";
    public static final String DISCIPLINE_NAME = "stats-discipline";
    /** GP-08b: the per-team table, and a header cell's name prefix (+ the column's enum name) */
    public static final String NAME = "stats-view";
    public static final String TEAMS_NAME = "stats-teams";
    public static final String SORT_PREFIX = "stats-sort-";

    private final java.util.List<LeagueTeamStats.Row> teamRows;
    private final java.util.List<LeagueTeamStats.Col> teamCols;
    private final VisTable teamHolder = new VisTable();
    private LeagueTeamStats.Col sortBy;

    public LeagueStatsView(League league, LocalDate today) {
        super(true);
        setName(NAME);
        this.teamRows = LeagueTeamStats.of(league, today);
        this.teamCols = LeagueTeamStats.columns(league, today);
        top().left();
        defaults().left().growX();
        LeagueStatsData.Stats stats = LeagueStatsData.of(league, today);
        float pad = UiTheme.space("sm");
        float name = UiTheme.size("table.league.club");
        float num = UiTheme.size("table.league.club") * 0.5f;

        section(LanguageModLoader.getValue("stats_teams"));
        buildTeams();
        add(teamHolder).padLeft(pad).left().fill(false, false).row();

        section(LanguageModLoader.getValue("stats_scorers"));
        if (stats.scorers().isEmpty()) {
            none(pad);
        } else {
            VisTable t = table(SCORERS_NAME);
            float[] w = { name, name, num };
            row(t, true, w, "stats_player", "stats_club", "stats_goals");
            for (LeagueStatsData.Scorer s : stats.scorers()) {
                row(t, false, w, s.name(), clubName(s.club()), String.valueOf(s.goals()));
            }
            add(t).padLeft(pad).left().fill(false, false).row();
        }

        section(LanguageModLoader.getValue("stats_form"));
        VisTable form = table(FORM_NAME);
        for (LeagueStatsData.Form f : stats.form()) {
            VisLabel n = new WrapLabel(clubName(f.club()));
            n.setEllipsis(true);
            form.add(n).width(name).left();
            form.add(LeagueDetailScreenTable.formChips(f.results())).left().padLeft(UiTheme.space("sm")).row();
        }
        add(form).padLeft(pad).left().fill(false, false).row();

        section(LanguageModLoader.getValue("stats_crowds"));
        if (stats.crowds().isEmpty()) {
            none(pad);
        } else {
            VisTable t = table(CROWDS_NAME);
            float[] w = { name, num, num, num };
            row(t, true, w, "stats_club", "stats_crowd_avg", "stats_crowd_high", "stats_crowd_low");
            for (LeagueStatsData.Crowd c : stats.crowds()) {
                row(t, false, w, clubName(c.club()), String.valueOf(c.average()), String.valueOf(c.highest()),
                        String.valueOf(c.lowest()));
            }
            add(t).padLeft(pad).left().fill(false, false).row();
        }

        if (stats.hasDiscipline()) {
            section(LanguageModLoader.getValue("stats_discipline"));
            VisTable t = table(DISCIPLINE_NAME);
            float[] w = { name, num, num };
            row(t, true, w, "stats_club", "stats_fouls", "stats_fouls_per");
            for (LeagueStatsData.Fouls f : stats.fouls()) {
                row(t, false, w, clubName(f.club()), String.valueOf(f.fouls()),
                        String.format(Locale.ROOT, "%.1f", (double) f.fouls() / f.games()));
            }
            add(t).padLeft(pad).left().fill(false, false).row();
            add(CompetitionUi.dim(LanguageModLoader.getValue("stats_discipline_note"))).padLeft(pad)
                    .padTop(UiTheme.space("xxs")).row();
        }
        add().height(UiTheme.space("lg")).row();
    }

    /** GP-08b: a click on a column heading sorts the team table by it (highest first, "-" last); again restores */
    public void sortBy(LeagueTeamStats.Col col) {
        sortBy = col == sortBy ? null : col;
        buildTeams();
    }

    public LeagueTeamStats.Col sortedBy() {
        return sortBy;
    }

    private void buildTeams() {
        teamHolder.clearChildren();
        float club = UiTheme.size("table.league.club") * 0.65f;
        float scorer = UiTheme.size("table.league.club") * 0.55f;
        float num = UiTheme.size("table.league.stat") * 0.65f;
        float gap = UiTheme.space("xs");
        VisTable t = table(TEAMS_NAME);
        VisLabel h0 = CompetitionUi.header(LanguageModLoader.getValue("stats_club"), Align.left);
        h0.setEllipsis(true);
        t.add(h0).width(club).left().padRight(gap);
        for (LeagueTeamStats.Col c : teamCols) {
            String text = LanguageModLoader.getValue(c.labelKey()) + (c == sortBy ? "*" : "");
            VisLabel h = CompetitionUi.header(text, Align.right);
            h.setName(SORT_PREFIX + c.name());
            h.setEllipsis(true);
            h.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    sortBy(c);
                }
            });
            t.add(h).width(num).padRight(gap);
        }
        VisLabel hs = CompetitionUi.header(LanguageModLoader.getValue("stats_t_top_scorer"), Align.left);
        hs.setEllipsis(true);
        t.add(hs).width(scorer).left();
        t.row();
        for (LeagueTeamStats.Row r : LeagueTeamStats.sorted(teamRows, sortBy)) {
            VisLabel n = new WrapLabel(clubName(r.club()), Align.left);
            n.setEllipsis(true);
            t.add(n).width(club).left().padRight(gap);
            for (LeagueTeamStats.Col c : teamCols) {
                String text = r.text(c);
                if (c == LeagueTeamStats.Col.POSSESSION && r.value(c) != LeagueTeamStats.UNKNOWN) {
                    text += "%";
                }
                VisLabel l = new WrapLabel(text, Align.right);
                l.setEllipsis(true);
                t.add(l).width(num).padRight(gap);
            }
            String top = r.topScorer() == null ? "-" : r.topScorer() + " (" + r.topScorerGoals() + ")";
            VisLabel ts = new WrapLabel(top, Align.left);
            ts.setEllipsis(true);
            t.add(ts).width(scorer).left();
            t.row();
        }
        teamHolder.add(t).left().row();
        VisLabel note = CompetitionUi.dim(LanguageModLoader.getValue(teamCols.contains(LeagueTeamStats.Col.CAUTIONS)
                ? "stats_teams_note_cards" : "stats_teams_note"));
        note.setWrap(true);
        teamHolder.add(note).left().width(club + scorer + (num + gap) * teamCols.size() + gap)
                .padTop(UiTheme.space("xxs")).row();
    }

    private void section(String title) {
        add(CompetitionUi.heading(title)).pad(UiTheme.space("md"), UiTheme.space("sm"), UiTheme.space("xs"),
                UiTheme.space("sm")).row();
    }

    private void none(float pad) {
        add(CompetitionUi.dim(LanguageModLoader.getValue("stats_none_yet"))).padLeft(pad).row();
    }

    private static VisTable table(String name) {
        VisTable t = new VisTable();
        t.setName(name);
        return t;
    }

    private static String clubName(Club c) {
        return c == null || c.getName() == null ? LanguageModLoader.getValue("competitions_unnamed_club") : c.getName();
    }

    /** one line: the first column left, the others right (a header's cells are bundle keys); every cell its width */
    private static void row(VisTable t, boolean header, float[] widths, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            String text = header ? LanguageModLoader.getValue(cells[i]) : cells[i];
            boolean left = i == 0 || (widths[i] == widths[0]); // a name column
            int align = left ? Align.left : Align.right;
            VisLabel l = header ? CompetitionUi.header(text, align) : new WrapLabel(text == null ? "" : text, align);
            l.setEllipsis(true);
            t.add(l).width(widths[i]).left().padRight(UiTheme.space("xs"));
        }
        t.row();
    }
}
