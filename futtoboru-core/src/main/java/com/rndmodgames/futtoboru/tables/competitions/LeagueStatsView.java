package com.rndmodgames.futtoboru.tables.competitions;

import java.time.LocalDate;
import java.util.Locale;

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

    public LeagueStatsView(League league, LocalDate today) {
        super(true);
        top().left();
        defaults().left().growX();
        LeagueStatsData.Stats stats = LeagueStatsData.of(league, today);
        float pad = UiTheme.space("sm");
        float name = UiTheme.size("table.league.club");
        float num = UiTheme.size("table.league.club") * 0.5f;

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
