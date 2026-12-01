package com.rndmodgames.futtoboru.match.watch;

import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * F-12: the team stats as three columns, home value, label, away value, the larger side in bold ink. Used by the watch
 * screen's half-time and full-time panel (newsprint tokens) and the Match Result screen (text tokens).
 */
public final class MatchStatsTable extends VisTable {

    /** @param ink colour token of the numbers and names, {@code soft} that of the labels */
    public MatchStatsTable(MatchStats stats, String homeName, String awayName, int year, String ink, String soft) {
        super(true);
        VisLabel home = new VisLabel(homeName);
        home.setColor(UiTheme.color(ink));
        VisLabel away = new VisLabel(awayName);
        away.setColor(UiTheme.color(ink));
        add(home).width(UiTheme.size("col.club")).right();
        add().width(UiTheme.size("col.value"));
        add(away).width(UiTheme.size("col.club")).left().row();
        for (MatchStats.Row row : MatchStats.rows(year)) {
            int h = stats.value(row, true);
            int a = stats.value(row, false);
            boolean percent = row == MatchStats.Row.POSSESSION;
            add(value(h, percent, h > a, ink, soft)).right();
            VisLabel label = new VisLabel(LanguageModLoader.getValue(row.labelKey()));
            label.setColor(UiTheme.color(soft));
            add(label).center().width(UiTheme.size("col.value"));
            add(value(a, percent, a > h, ink, soft)).left().row();
        }
    }

    private static VisLabel value(int v, boolean percent, boolean leads, String ink, String soft) {
        String text = v == MatchStats.UNKNOWN ? "—" : percent ? v + "%" : String.valueOf(v);
        VisLabel l = new VisLabel(text);
        l.setColor(UiTheme.color(leads ? ink : soft));
        if (leads) {
            l.setFontScale(UiTheme.fontScale("subheading.minor"));
        }
        return l;
    }
}
